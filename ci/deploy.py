"""Build a Tomcat multi-file bundle from the known V2 platform and a fresh WAR."""
import json
import os
from pathlib import Path
import re
import subprocess
import time
import urllib.request
import uuid
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

APP, ENV, REGION = "MilkCollectionSystem", "milkapp-green", "ap-southeast-2"
BASE = "milkapp-v2-20261228"
WAR = APP + ".war"
URL = "https://narendramilkapp.duckdns.org/MilkCollectionSystem/"
HERE = Path(__file__).resolve().parent
FILES = (
    ".platform/hooks/prebuild/01-rds-truststore.sh",
    ".platform/hooks/prebuild/02-setup-https.sh",
    ".platform/hooks/postdeploy/03-ssl-renewal.sh",
    ".platform/milkapp/duckdns-hook.py",
    ".platform/nginx/conf.d/elasticbeanstalk/99_milkapp_tls.conf",
)


def aws(*args):
    cmd = ["aws", "--region", REGION, "--no-cli-pager", "--output", "json", *args]
    return json.loads(subprocess.check_output(cmd, timeout=90) or b"{}")


def eb(operation, *args):
    return aws("elasticbeanstalk", operation, *args)


def version(label):
    result = eb("describe-application-versions", "--application-name", APP,
                "--version-labels", label)["ApplicationVersions"]
    if len(result) != 1 or result[0]["VersionLabel"] != label:
        raise RuntimeError("Release missing: " + label)
    return result[0]


def state():
    results = eb("describe-environments", "--application-name", APP,
                 "--environment-names", ENV)["Environments"]
    if len(results) != 1 or results[0]["EnvironmentName"] != ENV:
        raise RuntimeError("Expected one active Green environment")
    return results[0]


def bundle(base, war, output):
    with ZipFile(war) as app:
        if app.testzip() or b'LoginServlet' not in app.read("index.html"):
            raise RuntimeError("WAR integrity or login form check failed")
        app.getinfo("WEB-INF/classes/com/milkapp/servlet/LoginServlet.class")
    with ZipFile(base) as source, ZipFile(output, "x", ZIP_DEFLATED) as target:
        names = [i.filename for i in source.infolist() if not i.is_dir()]
        if sorted(names) != sorted([WAR, *FILES]):
            raise RuntimeError("Unexpected V2 bundle layout")
        target.write(war, WAR)
        for path in FILES:
            data = source.read(path)
            if not data.strip():
                raise RuntimeError("Empty platform file: " + path)
            entry = ZipInfo(path)
            entry.create_system = 3
            entry.external_attr = (0o100755 if path.endswith((".sh", ".py")) else 0o100644) << 16
            target.writestr(entry, data)
        for name, dest in [("login-limits.conf", "milkapp-limits.conf"),
                           ("session.conf", "elasticbeanstalk/98_milkapp_session.conf")]:
            target.writestr(".platform/nginx/conf.d/" + dest, (HERE / name).read_bytes())
    with ZipFile(output) as check:
        if check.testzip():
            raise RuntimeError("Deployment ZIP failed integrity check")


def register(label, bucket, key, output):
    # Validate the uploaded bytes using the same credentials used for deployment.
    copy = output.with_suffix(".download.zip")
    aws("s3api", "get-object", "--bucket", bucket, "--key", key, str(copy))
    if copy.read_bytes() != output.read_bytes():
        raise RuntimeError("S3 release differs from the verified local ZIP")
    # This allowlisted bundle contains neither env.yaml nor .ebextensions.
    # Beanstalk validates the S3 source at deployment time.
    eb("create-application-version", "--application-name", APP, "--version-label", label,
       "--source-bundle", f"S3Bucket={bucket},S3Key={key}", "--no-process")
    for _ in range(12):
        info = version(label)
        status = str(info.get("Status", "")).upper()
        if info.get("SourceBundle") != {"S3Bucket": bucket, "S3Key": key}:
            raise RuntimeError("Unexpected Beanstalk source for " + label)
        if status in ("UNPROCESSED", "PROCESSED"):
            print("Registered", label, status, flush=True)
            return
        if status != "PROCESSING":
            raise RuntimeError(f"Unexpected status for {label}: {status}")
        time.sleep(5)
    raise TimeoutError("Version registration timed out")


def healthy(info):
    return info.get("Status") == "Ready" and info.get("Health") == "Green"


def smoke():
    with urllib.request.urlopen(URL, timeout=12) as response:
        if response.status != 200 or response.url != URL or b"LoginServlet" not in response.read(65536):
            raise RuntimeError("Unexpected HTTPS login page")


def wait_live(label, previous):
    for _ in range(72):
        time.sleep(10)
        info = state()
        current = info.get("VersionLabel")
        if current not in (label, previous):
            raise RuntimeError("Unexpected concurrent deployment")
        if current == label and healthy(info):
            for attempt in range(3):
                try:
                    smoke()
                    return
                except (OSError, RuntimeError):
                    if attempt == 2:
                        raise
                    time.sleep(5)
    raise TimeoutError("Green did not become healthy on " + label)


def switch(label):
    eb("update-environment", "--environment-name", ENV, "--version-label", label)


def deploy(label, previous):
    current = state()
    if not healthy(current) or current["VersionLabel"] != previous:
        raise RuntimeError("Green changed while preparing the release")
    print("Deploying", label, "previous version", previous, flush=True)
    switch(label)
    try:
        wait_live(label, previous)
    except Exception:
        info = state()
        if info.get("Status") == "Ready" and info.get("VersionLabel") == label:
            print("Rolling back to", previous, flush=True)
            switch(previous)
            wait_live(previous, label)
        else:
            print("No forced rollback. Check Green events and version before retrying.")
        raise


def main():
    sha = os.environ["SOURCE_SHA"]
    if not re.fullmatch("[0-9a-fA-F]{40}", sha):
        raise ValueError("Expected a checked out Git commit")
    account = aws("sts", "get-caller-identity")["Account"]
    base = version(BASE)["SourceBundle"]
    bucket = base["S3Bucket"]
    if bucket != f"elasticbeanstalk-{REGION}-{account}" or base["S3Key"] != f"milkapp/{BASE}.zip":
        raise RuntimeError("Unexpected source bucket or key")
    current = state()
    if not healthy(current):
        raise RuntimeError("Green must be Ready and Green before deployment")
    previous = current["VersionLabel"]
    version(previous)
    smoke()
    label = f"milkapp-{sha[:12]}-{uuid.uuid4().hex[:10]}"
    source, output = Path("target/base.zip"), Path("target/release.zip")
    aws("s3api", "get-object", "--bucket", bucket, "--key", base["S3Key"], str(source))
    bundle(source, Path("target") / WAR, output)
    key = f"milkapp/jenkins/{label}.zip"
    aws("s3api", "put-object", "--bucket", bucket, "--key", key, "--body", str(output))
    register(label, bucket, key, output)
    deploy(label, previous)
    print("Verified Green HTTPS and version", label)


if __name__ == "__main__":
    main()
