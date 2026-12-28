import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch, call
from zipfile import ZipFile
import deploy as d


class ReleaseTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        folder = Path(temp.name)
        self.base, self.war, self.out = [folder / x for x in ("base.zip", d.WAR, "release.zip")]
        with ZipFile(self.base, "w") as z:
            z.writestr(d.WAR, b"old")
            for name in d.FILES:
                z.writestr(name, b"platform")
        with ZipFile(self.war, "w") as z:
            z.writestr("index.html", b"LoginServlet")
            z.writestr("WEB-INF/classes/com/milkapp/servlet/LoginServlet.class", b"test")

    def test_preserve_platform_and_replace_war(self):
        d.bundle(self.base, self.war, self.out)
        with ZipFile(self.out) as z:
            self.assertEqual(z.read(d.WAR), self.war.read_bytes())
            for name in d.FILES:
                self.assertEqual(z.read(name), b"platform")
                if name.endswith((".sh", ".py")):
                    self.assertEqual(z.getinfo(name).external_attr >> 16 & 0o777, 0o755)
            self.assertIn(b"proxy_cookie_flags", z.read(".platform/nginx/conf.d/elasticbeanstalk/98_milkapp_session.conf"))
            self.assertIn(b"limit_req_zone", z.read(".platform/nginx/conf.d/milkapp-limits.conf"))

    def test_reject_unknown_files(self):
        with ZipFile(self.base, "a") as z:
            z.writestr("unexpected", "test")
        with self.assertRaises(RuntimeError):
            d.bundle(self.base, self.war, self.out)

    def register(self, status, key="release", data=b"zip"):
        self.out.write_bytes(b"zip")
        def download(*args):
            Path(args[-1]).write_bytes(data)
        info = {"Status": status, "SourceBundle": {"S3Bucket": "bucket", "S3Key": key}}
        with patch.object(d, "aws", side_effect=download), patch.object(d, "eb") as eb, patch.object(d, "version", return_value=info):
            d.register("v3", "bucket", "release", self.out)
            self.assertIn("--no-process", eb.call_args.args)

    def test_s3_registration(self):
        self.register("UNPROCESSED")
        self.register("Processed")

    def test_failed_processing(self):
        for status in ("FAILED", "Unknown", None):
            with self.assertRaises(RuntimeError):
                self.register(status)

    def test_wrong_source(self):
        with self.assertRaisesRegex(RuntimeError, "Unexpected Beanstalk source"):
            self.register("UNPROCESSED", key="other")

    def test_wrong_bytes(self):
        with self.assertRaisesRegex(RuntimeError, "differs"):
            self.register("UNPROCESSED", data=b"wrong")

    def test_release(self):
        with patch.object(d, "state", return_value=self.info("old")), patch.object(d, "switch") as switch, patch.object(d, "wait_live") as verify:
            d.deploy("new", "old")
            switch.assert_called_once_with("new")
            verify.assert_called_once_with("new", "old")

    def info(self, label):
        return {"VersionLabel": label, "Status": "Ready", "Health": "Green"}

    def test_failed_check_rolls_back_and_fails_build(self):
        with patch.object(d, "state", side_effect=[self.info("old"), self.info("new")]), patch.object(d, "switch") as switch, patch.object(d, "wait_live", side_effect=[RuntimeError(), None]) as verify:
            with self.assertRaises(RuntimeError):
                d.deploy("new", "old")
            self.assertEqual(switch.call_args_list, [call("new"), call("old")])
            self.assertEqual(verify.call_args_list, [call("new", "old"), call("old", "new")])

    def test_leave_concurrent_release_alone(self):
        with patch.object(d, "state", side_effect=[self.info("old"), self.info("other")]), patch.object(d, "switch") as switch, patch.object(d, "wait_live", side_effect=RuntimeError()):
            with self.assertRaises(RuntimeError):
                d.deploy("new", "old")
            switch.assert_called_once_with("new")
