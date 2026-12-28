# MilkApp release from Windows Jenkins

Only deploy from a trusted, reviewed main branch. This job runs repository code that can change the production site. Use a dedicated Windows agent and job with no concurrent untrusted builds. Leave App-env alone.

## One-time setup

1. On the Jenkins agent running as the Jenkins service identity, make Git, a JDK 11, Python 3.10+ (python.exe) and AWS CLI v2 available on PATH. Restart the agent after changing PATH. In Manage Jenkins → Tools → Maven installations, add a Maven 3.x installation named exactly `MilkApp-Maven`. Select Install automatically. The pipeline makes this tool available on PATH during the build. Assign the agent the label `milkapp-windows`. Its public IP needs HTTPS access to the site for preflight checks while the site is restricted.
2. In Jenkins install Pipeline, Git, Credentials Binding and JUnit support. Create a Pipeline job named MilkApp-Green. Choose Pipeline script from SCM, Git, the GitHub clone URL for this repository, branch specifier `*/main`, script path `Jenkinsfile`. If needed use separate read-only GitHub credentials. Do not run deployments on pull requests. Use a fresh workspace.
3. With MILKAPP_DEPLOY unset, click Build Now. Check the two test suites and the WAR. A skipped Deploy Green stage is expected. The initial run registers SCM polling every five minutes. The agent and controller must stay online.
4. For a dedicated deployment identity, restrict AWS permissions to this app and region. Review the starter policy below with an AWS administrator. In the Jenkins job's restricted folder, add a Username with password credential ID `milkapp-deploy` using the deployment access key ID as username and secret key as password. Never use account root keys, database credentials or DuckDNS tokens. If your agent uses a dedicated temporary role instead, remove the withCredentials wrapper and keep the Python command inside it. Do not mix a session token from another identity with these credentials.
5. Keep the original V2 application version and its S3 object. Each release copies only its known platform files. Do not allow the Jenkins principal to overwrite the V2 object. Check the baseline and restrict changes to its bucket. The EC2 role handles DB and DNS access. Jenkins does not need SSM or DB access directly.
6. Set the dedicated node's environment variable `MILKAPP_DEPLOY` to `true` after confirming the site resolves to Green. Click Build Now. Watch the log for the version and HTTPS check. Future changes to main are picked up by polling. The job rebuilds the WAR and packages it at the same context path. Keep HTTPS restricted to your IP during the first deployment.

## Failure handling

The pipeline checks the live login form before releasing, waits for processing, then verifies the exact environment version, Green health and HTTPS page. It does not log in or change customer records. A failed verification triggers rollback to the previous application version only if Green is Ready and still on this job's release. Busy environments, concurrent deployments, AWS API errors and killed jobs can require manual recovery. Check the Elastic Beanstalk events and the running version before taking action. Use Application versions in MilkCollectionSystem to redeploy the prior version to milkapp-green if needed. Rollback does not undo schema changes. V2 rollback removes the new nginx safeguards, so restrict public access first.

## Before opening HTTPS

Rotate the database application password privately and confirm the application uses the new value. Check the previous password has been discarded. Use a fresh browser session to test administrator and customer login, logout, access separation and cookie flags. Test without changing customer data. Keep RDS private. Add only an inbound HTTPS TCP 443 rule on the app security group for intended clients. Do not broaden SSH, Tomcat or database access. Monitor the first deployment. To revert public access remove only the new rule. The login limit allows a burst of ten excess requests per IP and may need adjustment for shared networks.

## AWS permissions

The starter policy in `ci/jenkins-policy.json` uses ACCOUNT_ID as a placeholder. Replace every instance locally. Validate in your account. Some environments require scoped dependent AWS permissions beyond the direct APIs, such as platform-specific CloudFormation access. Resolve explicit errors with your administrator. Never attach AdministratorAccess as a workaround.
