# Purrecious & Pawsome – Pet Boarding and Grooming System
CSC584 Enterprise Programming · **Java (Servlet + JSP + JDBC) · PostgreSQL · Maven** · MVC

## Project structure
```
src/main/java/com/purrecious/
  web/          HTTP controllers (Servlets) + SecurityFilter (CSRF and login checks)
  service/      Authentication, customer, staff, booking, and receipt workflows and rules
  repository/   JDBC queries and persistence operations
  util/         Db (JDBC helper) · Sql (shared queries) · Fmt (EL functions) · Json
src/main/webapp/
  WEB-INF/views/   JSP pages (View)      WEB-INF/tags/  layout, csrf, flash
  assets/          css + js
database/database.sql          legacy MySQL schema
database/database_heroku.sql   legacy MySQL schema for hosted databases
```

The web application follows MVC: servlets handle HTTP requests and select JSP views, services apply workflow and validation rules, and repositories isolate database access. JSPs are stored under `WEB-INF` so they are rendered through the controllers.

## REST API for Postman
The standalone Spring Boot API is in [`api-service/`](./api-service/README.md). It exposes customer, staff, booking, payment, service, outlet, and schedule workflows as JSON and includes an importable Postman collection. It shares the existing PostgreSQL database and runs separately from the Servlet/JSP web application.

## Run in Eclipse (local)
1. Install **Eclipse IDE for Enterprise Java and Web Developers** (has Maven + Tomcat support) and **Apache Tomcat 9** (NOT 10 – it uses javax.servlet) and **JDK 11 or newer**.
2. Start PostgreSQL and create/load a schema compatible with the application. The SQL files in `database/` are MySQL-specific and cannot be imported into PostgreSQL as-is.
3. Eclipse: **File → Import → Maven → Existing Maven Projects** → select this folder → Finish. Wait for Maven to download libraries.
4. Right-click project → **Run As → Run on Server** → choose Tomcat 9 → Finish.
5. Open http://localhost:8080/purrecious/

For local PostgreSQL, set `DB_URL`, `DB_USER`, and `DB_PASS` in **Run → Run Configurations → Tomcat → Environment** if you are not using the default local connection.

## Demo accounts
| Role | Email | Password |
|---|---|---|
| Customer | customer@demo.com | customer123 |
| Staff (Admin) | staff@purrecious.com | staff123 |
| Staff (normal) | amir@purrecious.com | staff123 |

## Deploy to Heroku (via GitHub)
1. Push this folder to GitHub. On Heroku: **New → Create new app**.
2. **Resources** → attach Heroku Postgres (sets `DATABASE_URL`; `Db.java` reads it automatically).
3. Ensure the Postgres database contains a schema compatible with the application. The included SQL scripts are MySQL-specific and must be converted before use with Postgres.
4. **Deploy** tab → connect GitHub repo → Deploy Branch. Heroku's Java buildpack builds with Maven and starts the app using `Procfile`.

## Use case → code
| Use case | Controller | JSP |
|---|---|---|
| Register / Login / Logout | AuthServlet | register, login |
| View & update account | CustomerServlet /customer/account | customer/account |
| Create / view / update pet | /customer/pets, /customer/pet-form | customer/pets, pet-form |
| View service / schedule | /customer/services | customer/services |
| Create booking → Make payment → Receive receipt | /customer/book → /customer/payment → /receipt | customer/book, payment, receipt |
| View / update (cancel) booking | /customer/bookings, /customer/booking | customer/bookings, booking |
| Staff dashboard | StaffServlet /staff/dashboard | staff/dashboard |
| Customer / pet records | /staff/customers, /staff/pets | staff/customers, pets |
| Bookings (update status) | /staff/bookings | staff/bookings |
| View payment + receipt | /staff/payments | staff/payments |
| Schedule / Outlet / Service CRUD | /staff/schedules, /outlets, /services | staff/* |
| Staff account CRUD (Admin only) | /staff/staff-accounts | staff/staff-accounts |

## Differences from the proposal ERD
- Proposal schema says `Package`; ERD + use cases say `Service`. This follows the **ERD** (`service` + `boarding` / `grooming`, with a `serviceType` column).
- Added: `staff.staffEmail` (login), `pet.vaccinationStatus`, `schedule.scheduleDate`, `schedule.totalSlot`, and `booking.checkInDate/checkOutDate` (dates differ per booking).
- Payment is simulated (no real gateway).

## Security
PreparedStatements everywhere (no SQL injection), BCrypt password hashing, CSRF token checked on every POST, HTML escaping in JSPs (`f:h`), role checks in `SecurityFilter`, DB transactions for booking / cancelling so slots stay correct.
