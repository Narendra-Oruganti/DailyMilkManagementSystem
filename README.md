# Milk Collection & Payment Management System

A web application for a dairy milk-collection business to digitize daily
milk intake, fat-based rate lookup, and monthly customer billing.

## Problem

The business collects milk twice a day (morning/evening) from ~400-500
customers. Payment per litre depends on the fat percentage of that day's
milk, looked up against a fat-rate chart the business maintains. At month
end, all daily entries must be summed into a bill per customer. Doing this
on paper is slow and error-prone; customers also have no way to check their
own running bill.

## What it does

- **Admin** manages customers and the fat-rate chart, and enters
  morning/evening milk quantity + fat % per customer per day.
- On each entry, the system looks up the rate for the given fat % from the
  `fat_rate` table and computes `amount = milk_qty * rate`.
- **Admin** can pull up any customer's monthly bill (day-wise breakdown +
  total).
- **Customer** logs in with read-only access to their own bill history.

## Tech stack

- Java 11, Servlet API (`javax.servlet`), deployed on Tomcat 9
- JDBC + MySQL 8, plain DAO pattern (no ORM/framework)
- Server-rendered HTML (no JSP/templating engine) via a small shared
  `HtmlPage` helper for header/nav/footer
- Session-based auth with a `Filter` gating `/admin/*` and `/customer/*`
- Maven build, packaged as a WAR

## Architecture

```
Browser -> Servlet (doGet/doPost) -> DAO (JDBC) -> MySQL
```

- `model/` - POJOs (Customer, FatRate, MilkCollection, User)
- `dao/` - one DAO per table, plain JDBC (`DBConnection`, `CustomerDAO`,
  `FatRateDAO`, `MilkCollectionDAO`, `UserDAO`)
- `filter/AuthFilter` - session + role check for protected paths
- `servlet/` - one servlet per screen; each `doGet` renders the page and
  `doPost` processes the form and redirects back (POST-redirect-GET)
- `util/HtmlPage` - shared header/footer/escape helpers
- `webapp/` - login page + stylesheet

## Database

See `database/schema.sql` for full DDL, seed data, and the exact SQL used
by each DAO method. Core tables: `customer`, `fat_rate`, `users`,
`milk_collection` (unique per customer/date/shift, so re-entering a shift
updates rather than duplicates).

Default seeded login for a fresh installation: `admin` / `admin123`. The first successful login transparently upgrades the legacy SHA-256 hash to BCrypt. Change the default password immediately after first login.

## Building

```
mvn clean package
```

Produces `target/MilkCollectionSystem.war`.

## Running locally

1. Create the database: `mysql -u root -p < database/schema.sql`
2. Set the required `DB_URL`, `DB_USER`, and `DB_PASS` environment variables in the Tomcat process before starting Tomcat. The application intentionally fails closed if any are missing.
3. Deploy the WAR to a local Tomcat 9, or run via `mvn tomcat7:run` with
   the Tomcat Maven plugin
4. Visit `/MilkCollectionSystem/index.html`

## Deploying to AWS

See `DEPLOYMENT.md` for the full Elastic Beanstalk deployment guide.

## Known limitations / future scope

- Passwords are hashed with SHA-256 for simplicity; a production system
  should use BCrypt/Argon2 with per-user salt.
- No HTTPS termination configured (would sit at the ALB/CloudFront layer).
- No pagination on customer/entry lists — fine at ~500 customers, would
  need it at larger scale.
