# Purrecious REST API

A standalone Spring Boot 3 service exposing the existing Purrecious PostgreSQL data and workflows as JSON endpoints for Postman or other clients. It runs alongside the existing Servlet/JSP application and uses the same database.

## Run locally

Requires JDK 17+ and Maven 3.9+.

```powershell
$env:API_TOKEN_SECRET = "<a random secret of at least 32 characters>"
$env:DB_URL = "jdbc:postgresql://localhost:5432/pet_booking_db?stringtype=unspecified"
$env:DB_USER = "postgres"
$env:DB_PASS = "<local database password>"
mvn spring-boot:run
```

The API listens on `http://localhost:8080`. `GET /api/health` is a liveness check; it does not check database connectivity. Heroku's `DATABASE_URL` is also supported directly. The API requires `API_TOKEN_SECRET` to be set and does not use a committed or built-in signing key.

Run its tests with `mvn test`.

## Postman

Import [`postman/Purrecious API.postman_collection.json`](./postman/Purrecious%20API.postman_collection.json). Set the collection's `baseUrl` to the server URL, call **Auth / Login** with a customer or staff account, then send the returned access token as a Bearer token on protected requests. The collection stores the login token automatically.

```json
{
  "email": "customer@demo.com",
  "password": "customer123"
}
```

Tokens expire after 12 hours. Responses are JSON. Invalid input returns `400`, missing or invalid authentication returns `401`, insufficient role returns `403`, missing records return `404`, and conflicting state changes return `409`.
Because tokens are stateless, logging out in a client means removing its saved bearer token; tokens otherwise expire automatically.

## Endpoints

All IDs in paths are database IDs. Protected endpoints require `Authorization: Bearer <accessToken>`.

| Method | Path | Access | Purpose |
|---|---|---|---|
| GET | `/api/health` | Public | Liveness |
| POST | `/api/auth/register` | Public | Register customer (`name`, `email`, `phone`, `password`) |
| POST | `/api/auth/login` | Public | Login; returns a bearer token |
| GET | `/api/catalog/services` | Public | Boarding and grooming services |
| GET | `/api/catalog/outlets` | Public | Branches |
| GET | `/api/catalog/schedules?from=YYYY-MM-DD` | Public | Future schedules with available slots |
| GET | `/api/customer/me` | Customer | Current customer profile |
| GET | `/api/customer/dashboard` | Customer | Booking, pet, grooming, and spending summary |
| GET, PUT | `/api/customer/account` | Customer | Read or update profile; password changes require `currentPassword` and `newPassword` |
| GET, POST | `/api/customer/pets` | Customer | List or add the caller's pets |
| GET, PUT | `/api/customer/pets/{petId}` | Customer | Read or update an owned pet |
| GET, POST | `/api/customer/bookings` | Customer | List bookings or create one |
| GET | `/api/customer/bookings/{bookingId}` | Customer | Read an owned booking |
| POST | `/api/customer/bookings/{bookingId}/payment` | Customer | Simulate payment (`paymentMethod`) |
| POST | `/api/customer/bookings/{bookingId}/cancel` | Customer | Cancel an eligible booking and release its slot |
| GET | `/api/customer/bookings/{bookingId}/receipt` | Customer | Read an owned paid receipt |
| GET | `/api/staff/dashboard` | Staff | Dashboard statistics and today's schedule |
| GET, PUT | `/api/staff/customers[/{customerId}]` | Staff | Search customers or update a customer |
| GET, PUT | `/api/staff/pets[/{petId}]` | Staff | Search pets or update a pet |
| GET, GET by ID, PATCH | `/api/staff/bookings[/{bookingId}]` | Staff | Search/read bookings or change `status` |
| GET | `/api/staff/bookings/{bookingId}/receipt` | Staff | Read any paid receipt |
| GET | `/api/staff/payments?q=...` | Staff | Payment totals and filtered payments |
| GET, POST, PUT, DELETE | `/api/staff/schedules[/{scheduleId}]` | Staff | Manage schedules |
| GET, POST, PUT, DELETE | `/api/staff/outlets[/{outletId}]` | Staff | Manage branches |
| GET, POST, PUT, DELETE | `/api/staff/services[/{serviceId}]` | Staff | Manage boarding/grooming services |
| GET, POST, PUT, DELETE | `/api/staff/staff-accounts[/{staffId}]` | Admin | Manage staff accounts |

Example booking request:

```json
{
  "petId": 1,
  "serviceId": 1,
  "scheduleId": 4,
  "checkOutDate": "2026-12-20"
}
```

`checkOutDate` is required for Boarding and determines the number of nights billed. Payment is simulated, matching the existing application; this API does not charge a real payment method. Staff/customer role checks and pet/booking ownership checks are enforced server-side.

## Deploy API to the existing Heroku app

The API has its own `Procfile`, Java runtime setting, and Maven project so it can be deployed from this subdirectory without restructuring the existing web project. The current Heroku app already provides `DATABASE_URL`. Set a new random `API_TOKEN_SECRET` in Heroku Config Vars, then push the API subtree to the Heroku remote:

```powershell
heroku config:set API_TOKEN_SECRET=<random-secret-of-at-least-32-characters> -a calm-waters-12440
git subtree push --prefix=api-service heroku main
```

Pushing this subtree replaces the current web application running on that Heroku app with the API service. The repository's web application remains in the `main` branch and is not included in the Heroku subtree deployment.
