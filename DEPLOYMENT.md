# Deploying to AWS Elastic Beanstalk

This guide deploys the WAR to Elastic Beanstalk's Tomcat 9 platform, backed
by an RDS MySQL database.

> **Context path constraint:** `HtmlPage.java` hardcodes internal links with
> the prefix `/MilkCollectionSystem` (not `req.getContextPath()`). Do **not**
> rename the WAR to `ROOT.war`. Deploy it as `MilkCollectionSystem.war` so
> the app is served under context path `/MilkCollectionSystem` and
> navigation links resolve correctly.

## 1. Provision RDS MySQL

- Console: RDS -> Create database -> Standard create -> MySQL 8.x ->
  Templates: Free tier / Dev-Test as appropriate.
- Set DB instance identifier (e.g. `milkapp-db`), master username, master
  password — note these down.
- Under Connectivity, either let Beanstalk create/attach a security group
  later, or note the VPC so the Beanstalk environment can be placed in it.
- Once available, copy the endpoint hostname from the RDS console.

Open port 3306 on the RDS security group to allow inbound traffic from the
Elastic Beanstalk environment's security group (add it as a source after
the environment exists, or add your own IP temporarily to run schema.sql
from your machine).

## 2. Prepare the database safely

For a brand-new empty database only, review `database/schema.sql`. It contains DROP TABLE statements and is destructive if run against an existing installation. Never run it as an upgrade on a database containing real records.

For an existing installation, take a verified backup first, then apply the additive payment migration:

```bash
mysql -h <rds-endpoint> -u <migration-user> -p milkapp < database/migrations/001_create_payment_table.sql
```

This creates the payment table if it does not exist and does not drop or rewrite existing customer, user, rate or milk collection records. Verify the new table and foreign key after migration. Use a least-privilege migration account and a separate least-privilege application account; do not run the application as the RDS master user.

## 3. Configure DB environment variables

`DBConnection.java` requires `DB_URL`, `DB_USER`, and `DB_PASS` from the Tomcat process environment; it has no hardcoded credential fallback. Do not bake
credentials into the WAR.

`DB_URL` should be:

```
jdbc:mysql://<rds-endpoint>:3306/milkapp
```

These are set on the Beanstalk environment (step 5) under Configuration ->
Software -> Environment properties: `DB_URL`, `DB_USER`, `DB_PASS`.

## 4. Build the WAR

```
mvn clean package
```

This produces `target/MilkCollectionSystem.war`. Keep the filename as-is
(see the context-path constraint above).

## 5. Create the Elastic Beanstalk environment and deploy

### Option A: AWS Console

1. Elastic Beanstalk -> Create application.
2. Application name: `MilkCollectionSystem`.
3. Platform: **Tomcat** -> platform branch **Tomcat 9 running on 64bit
   Amazon Linux 2**.
4. Application code: Upload your code -> select `target/MilkCollectionSystem.war`.
5. Configure more options -> Software -> Environment properties: add
   `DB_URL`, `DB_USER`, `DB_PASS` (from step 3).
6. Configure more options -> Instances/VPC: place the environment in the
   same VPC as the RDS instance (so they can reach each other privately).
7. Create environment and wait for it to go green (Health: Ok).
8. Once up, go to the environment's EC2 security group and add an inbound
   rule on the RDS security group allowing MySQL (3306) from it.

### Option B: EB CLI

```
eb init -p "Tomcat 9 running on 64bit Amazon Linux 2" MilkCollectionSystem
eb create milkapp-env
eb setenv DB_URL="jdbc:mysql://<rds-endpoint>:3306/milkapp" DB_USER=<user> DB_PASS=<pass>
eb deploy
```

`eb deploy` picks up `target/MilkCollectionSystem.war` if the Maven build
artifact is configured, or you can point EB CLI at the WAR directly via
the console upload path above for the first deploy.

## 6. Post-deploy checklist

1. Confirm HTTPS is enabled, the RDS instance is not publicly accessible, and only the application security group can connect to port 3306.
2. Visit `http://<eb-environment-url>/MilkCollectionSystem/index.html`.
3. For a fresh installation only, log in as `admin` / `admin123` and immediately change the password. For an upgraded installation, use the existing admin credentials.
4. Add a test customer, enter a morning milk entry, confirm the amount
   calculates correctly against the fat-rate chart.
5. Pull up that customer's monthly bill and confirm the total matches.
6. Change the admin password using the authenticated Change Password page.
7. Log in as a customer (create a `users` row with `role='CUSTOMER'` and
   a matching `customer_id`) and confirm read-only bill access works and
   that admin routes are not reachable.

## 7. Production hardening still required

- Enforce HTTPS and secure session cookies at the load balancer/Tomcat layer.
- Keep RDS private and allow inbound MySQL only from the Beanstalk security group.
- Rotate any database credentials that were ever committed to Git history; removing them from the current source does not remove historical copies. Use a new least-privilege application password before deployment.
- Move DB credentials to AWS Secrets Manager and rotate them.
- The in-memory active-session registry revokes reset customer sessions only on the Tomcat instance handling the reset. For multi-instance/load-balanced deployments, use shared session storage or a distributed revocation mechanism.
- Configure automated backups and perform a restore test.
- Add monitoring, alerting, and a rollback procedure before public launch.
