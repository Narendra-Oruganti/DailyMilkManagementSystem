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

## 2. Load the schema

From a machine that can reach the RDS endpoint (e.g. your laptop with the
security group temporarily opened to your IP):

```
mysql -h <rds-endpoint> -u <master-username> -p < database/schema.sql
```

This creates the `milkapp` database, all tables, seed fat-rate rows, and
the default `admin` / `admin123` login.

## 3. Configure DB environment variables

`DBConnection.java` reads `DB_URL`, `DB_USER`, `DB_PASS` from environment
variables (falling back to `localhost`/`root` for local dev). Do not bake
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

1. Visit `http://<eb-environment-url>/MilkCollectionSystem/index.html`.
2. Log in as `admin` / `admin123`.
3. Add a test customer, enter a morning milk entry, confirm the amount
   calculates correctly against the fat-rate chart.
4. Pull up that customer's monthly bill and confirm the total matches.
5. Change the admin password (via a direct SQL update for now — there is
   no self-service password-change screen in this version).
6. Log in as a customer (create a `users` row with `role='CUSTOMER'` and
   a matching `customer_id`) and confirm read-only bill access works and
   that admin routes are not reachable.

## 7. Future-scope hardening (not implemented in this version)

- Put RDS in a private subnet with no public accessibility; access it only
  from the Beanstalk environment's security group.
- Terminate TLS with an Application Load Balancer + ACM certificate in
  front of the Beanstalk environment.
- Replace SHA-256 password hashing with BCrypt/Argon2 and add a
  self-service password-change flow.
- Move DB credentials from environment properties to AWS Secrets Manager
  and read them at startup.
