# AeroVista Airline Reservation Management System

A full stack airline reservation demonstration application. The Angular client uses the existing NgModule architecture and calls a Spring Boot REST API backed by MySQL.

## Requirements

- Java 21 or later (the Maven project targets Java 21)
- Node.js supported by Angular 22 and npm
- MySQL 8 or compatible MariaDB

## Local setup

### 1. Create and configure the database

Create the application database if it does not exist:

```sql
CREATE DATABASE IF NOT EXISTS airline_db;
```

The backend defaults to `jdbc:mysql://localhost:3306/airline_db`, user `root`, and an empty password. If that does not match your local MySQL account, update `spring.datasource.url`, `spring.datasource.username`, and `spring.datasource.password` in `airline-backend/src/main/resources/application.properties` before starting the backend. Hibernate uses `ddl-auto=update` to apply entity schema updates; do not use this setting as a production migration process.

The legacy `sql-demo/Airline_Management.sql` file targets a different database (`airline_demo_db`) and contains `DROP TABLE` statements. It is not needed to start the application and must not be run against a database whose records should be preserved. Use the repository-backed demo seeder below for repeatable sample records.

### 2. Start the backend with demonstration data

In a terminal, set a private JWT signing key and demo administrator credentials, then run Spring Boot:

```sh
cd airline-backend
export JWT_SECRET_BASE64="$(openssl rand -base64 48)"
export DEMO_ADMIN_EMAIL="admin@example.test"
export DEMO_ADMIN_PASSWORD="choose-a-local-demo-password"
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

The backend serves `http://localhost:8081/api`. The `demo` profile enables an idempotent JPA seeder that adds missing Indian airport, aircraft, seat, flight, passenger, booking, ticket, payment, check-in, baggage, refund, and notification records. It does not clear existing rows. The demo administrator is created only when both admin environment variables are set; an existing account is not overwritten. Disable demo seeding by starting without the `demo` profile:

```sh
cd airline-backend
./mvnw spring-boot:run
```

See [backend demo data notes](airline-backend/DEMO_DATA.md), [authentication setup](airline-backend/AUTHENTICATION.md), and [simulated payments](airline-backend/PAYMENTS_DEMO.md) for details.

### 3. Start the Angular application

In another terminal:

```sh
cd airline-frontend
npm ci
npm start
```

Open `http://localhost:4200`. The development API URL is configured in `src/environments/environment.ts`. The backend allows browser CORS requests from this development origin.

## Main workflows

### Customer

1. Register or sign in at `/register` or `/login`.
2. Search public flights and choose seats at `/` and `/book`.
3. Complete a simulated payment and view bookings/payment history at `/payment` and `/my-bookings`.
4. Check in and retrieve boarding passes at `/check-in` when a flight is within the configured check-in window (default: 48 hours to 1 hour before departure).
5. Register and track baggage at `/baggage`.

Bookings, payments, check-in, boarding passes, and customer baggage operations use authenticated customer ownership checks. The demo payment flow accepts simulated success/failure only; it is not connected to a payment provider and must not be given real card or banking credentials.

### Record deletion and history

Admin deletion is dependency-aware. Airports, terminals, aircraft, flights, seats, passengers, bookings, and baggage records can be deleted only when their protected dependent records are absent. A blocked deletion returns HTTP 409 with a readable `message` and a `dependencies` array containing dependent entity types and counts. Cancel bookings through the cancellation workflow. Tickets, payments, refunds, check-ins, boarding passes, and baggage tracking history are retained and cannot be deleted through CRUD. Foreign-key constraints remain enabled as a final integrity guard.

### Administrator

Sign in with the configured demo administrator to access `/admin`. The workspace includes analytics, date filtering, CSV reports, resource management, check-in manifests, and baggage operations at `/admin/check-ins` and `/admin/baggage-management`. Administrative REST endpoints require the `ADMIN` role.

## Architecture

- **Frontend:** Angular 22, TypeScript, RxJS, HTML/CSS, NgModules and lazy-loaded feature modules. Authentication is held in browser local storage and attached to API calls by an HTTP interceptor. Route guards are a user-experience boundary; backend Spring Security remains authoritative.
- **Backend:** Java 21, Spring Boot 4.2, Spring MVC, validation, Spring Data JPA/Hibernate, Spring Security and signed JWT bearer tokens.
- **Database:** MySQL/MariaDB. Entities and repositories define persistence and relationships. The demo seeder uses those repositories rather than handwritten insert SQL.
- **Authorization:** public flight/network reads and registration/login; customer-owned booking, payment, check-in and baggage operations; admin-only management, analytics and reports. CORS is restricted to `http://localhost:4200` for local development.

## Checks

Run the backend checks from `airline-backend`:

```sh
./mvnw clean package
```

Run frontend unit/component tests and production build from `airline-frontend`:

```sh
npm test -- --watch=false
npm run build
```

Backend workflow integration tests use an isolated in-memory H2 database and do not modify MySQL. Frontend tests use Vitest. The repository does not currently configure a browser-based end-to-end runner, so a passing build or unit test suite does not itself prove a real browser-to-MySQL session.

## Local demonstration limitations

- Payments and refund processing are simulations. There is no live payment gateway.
- Check-in uses a configured demonstration gate; it is not connected to airport systems.
- JWTs are stored in `localStorage` by the client. For a production deployment, use a hardened token/session design, production secrets, HTTPS, and database migrations.
- The checked-in database defaults are for a local developer setup. Change credentials and configuration for your environment; do not commit secrets.
