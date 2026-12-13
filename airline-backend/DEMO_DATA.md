# Development demo data

`DemoDataSeeder` is a Spring `ApplicationRunner` that is active only when the `demo` profile is enabled. It uses the existing JPA repositories and entity relationships; it does not issue SQL, clear tables, or overwrite records.

## Enable seeding

From `airline-backend`:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

The seeder runs after the application connects to MySQL and the JPA repositories are ready. It creates any missing sample rows, then the normal REST API is available on `http://localhost:8081/api`.

## Disable seeding

Start the backend without the `demo` profile:

```bash
./mvnw spring-boot:run
```

The demo profile is not enabled by default. Existing sample rows remain in the database when the profile is disabled.

## Seed contents and repeatability

The seed provides the eight requested airports, twelve terminals, five aircraft, all modeled seats for each aircraft, twenty upcoming flight schedules, fifteen passengers, ten bookings, fifteen booking-passenger links and tickets, ten payments and notifications, and related baggage, baggage items, check-ins, and two cancellation/refund records.

The runner checks natural identifiers before inserting: airport code, aircraft registration, aircraft/seat number, flight number, passenger passport, PNR, ticket number, payment reference, composite keys, and existing one-to-one or related records. It is safe to restart with the `demo` profile and does not delete rows. Demo flights are anchored by their stable demo flight numbers; their first inserted dates are retained on later starts.

The entities use strings rather than Java enums for status and category fields. Seeded values follow the current frontend labels. Flight arrival is always after departure, each route uses different airports, ticket seats belong to that flight's aircraft, and all foreign keys refer to saved entities.
