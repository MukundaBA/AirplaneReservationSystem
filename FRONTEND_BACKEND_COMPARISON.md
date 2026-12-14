# Frontend/Backend Comparison and Database Gap Analysis

## Scope and evidence

This report compares the current `airline-backend/` source and the original backend snapshot preserved in this repository. It uses source code and SQL committed to Git; it does not treat a similarly named directory as an original project without history to support that choice.

The strongest available baseline is commit **`93edde6` — “Intial Commit and Entire Backend”** (2026-12-13). It contains the original backend entities, repositories, CRUD controllers, configuration and `sql-demo/Airline_Management.sql`. Commit **`fead931` — “Implemented and Integrated Frontend with backend”** follows it. The later history includes authentication (`a087b11`) and a larger feature expansion (`eea61d6`). No other archived backend copy, migration history, or original schema dump was found in the project.

The initial commit also contains an Angular starter tree. The backend baseline above is identified from the initial commit contents and the subsequent integration commit, not from the names of the current folders or root-level Angular files.

The baseline is therefore reliable as the **original repository version**. There is no independent pre-Git source or original live-database snapshot, so this report cannot prove that the initial commit is identical to any external/original project copy.

The source tree inspected includes uncommitted working-tree changes. Those include the existing deletion-integrity work and the check-in-status change. The working tree is treated as “current” below; these uncommitted edits do not add or remove JPA entities or database columns.

Evidence labels used below:

- **Original SQL**: the schema and constraints declared by the SQL file in `93edde6`.
- **Current JPA**: current entity annotations and the explicit startup schema-upgrade code.
- **Live DB**: verified by connecting to and inspecting the configured MySQL database. No live `SHOW CREATE TABLE` inspection was performed, so live-schema statements are not claimed.

## 1. Original and current backend overview

The original backend already modeled passengers, airports, terminals, aircraft, seats, flights, bookings, booking-passenger links, tickets, payments, baggage, check-ins, cancellations/refunds, baggage items and notifications. It exposed general CRUD APIs for those records. The original SQL also contained multi-valued passenger phone/email tables.

The original SQL declares **17 tables and 104 columns**. The current JPA model projects to **20 tables and 129 columns**: 18 entity tables plus the two passenger collection tables. The net difference is **three tables and 25 columns**. Of the 25 columns, 19 belong to the three new tables and six were added to four existing tables.

The original SQL script creates `airline_demo_db`, while both the original and current Spring datasource configuration point at `airline_db`. The application uses `spring.jpa.hibernate.ddl-auto=update`; no Flyway or Liquibase migration set was found. `BookingSchemaUpgrade` has one explicit compatibility operation: it makes `ticket.seat_id` nullable on MySQL so cancellation can retain ticket history while releasing the seat. These facts mean the checked-in SQL script is not proof of the current `airline_db` schema.

**The SQL script is destructive if run:** it contains `DROP TABLE IF EXISTS` statements. It was inspected only and was not executed. No records or schema were changed for this analysis.

## 2. Database table comparison

Column names below are the current mapped column names (using the project’s snake-case naming convention). The `passenger_phones` and `passenger_emails` tables are JPA collection tables, not entity classes. Keys for those two tables are shown as declared in the original SQL; the live database was not inspected.

| Table | Original? / purpose | Current mapped columns | Primary key | Foreign keys and relationships |
|---|---|---|---|---|
| `passenger` | Yes. Traveler identity/contact details. | `passenger_id`, `first_name`, `middle_name`, `last_name`, `date_of_birth`, `gender`, `street`, `city`, `state`, `postal_code`, `country`, `passport_number` | `passenger_id` | Referenced by passenger collection tables, `booking_passenger`, `ticket`, `notification`, and the new `app_user.passenger_id`. |
| `passenger_phones` | Yes. Passenger multi-valued phone numbers. | `passenger_id`, `phone_number` | Original SQL: `(passenger_id, phone_number)` | `passenger_id` → `passenger`. JPA `@ElementCollection`. |
| `passenger_emails` | Yes. Passenger multi-valued email addresses. | `passenger_id`, `email_address` | Original SQL: `(passenger_id, email_address)` | `passenger_id` → `passenger`. JPA `@ElementCollection`. |
| `airport` | Yes. Airport directory. | `airport_id`, `airport_code`, `airport_name`, `city`, `state`, `country` | `airport_id` | Referenced by `terminal` and both flight airport roles. |
| `terminal` | Yes. Airport terminal directory. | `terminal_id`, `airport_id`, `terminal_name`, `terminal_number`, `terminal_type` | `terminal_id` | `airport_id` → `airport`; a terminal can be used by flights as departure or arrival terminal. |
| `aircraft` | Yes. Aircraft/fleet records. | `aircraft_id`, `registration_number`, `aircraft_model`, `manufacturer`, `manufacturing_year`, `seating_capacity` | `aircraft_id` | Referenced by `seat` and `flight`. |
| `seat` | Yes. Seat definitions per aircraft. | `seat_id`, `aircraft_id`, `seat_number`, `seat_class`, `seat_type` | `seat_id` | `aircraft_id` → `aircraft`; referenced optionally by `ticket` in the current model. |
| `flight` | Yes. Scheduled flight and route. | `flight_id`, `aircraft_id`, `departure_airport_id`, `arrival_airport_id`, `departure_terminal_id`, `arrival_terminal_id`, `flight_number`, `base_fare`, `departure_datetime`, `arrival_datetime`, `flight_status` | `flight_id` | Aircraft, departure/arrival airports, and optional departure/arrival terminals. `base_fare` is new. |
| `booking` | Yes. Reservation header. | `booking_id`, `pnr_code`, `booking_date`, `booking_status`, `total_amount`, `owner_user_id` | `booking_id` | New nullable `owner_user_id` → `app_user`; one-to-many to passengers, tickets, payments and notifications; one-to-one with refund record. |
| `booking_passenger` | Yes. Passenger-to-booking association with sequence/type/request. | `booking_id`, `passenger_id`, `passenger_sequence`, `passenger_type`, `special_request` | `(booking_id, passenger_id)` | Both key columns reference their parent tables. This is an association entity, not a direct booking/passenger many-to-many mapping. |
| `ticket` | Yes. Passenger’s flight/seat assignment. | `ticket_id`, `booking_id`, `passenger_id`, `flight_id`, `seat_id`, `seat_number_snapshot`, `ticket_number`, `issue_date`, `ticket_status`, `fare_amount` | `ticket_id` | Booking, passenger and flight are required; `seat_id` is nullable now. New `seat_number_snapshot` preserves the seat label after a seat is released. One-to-one with check-in; baggage and boarding-pass records reference tickets. |
| `payment` | Yes. Payment attempt and status. | `payment_id`, `booking_id`, `payment_date`, `payment_amount`, `payment_method`, `payment_status`, `transaction_reference` | `payment_id` | `booking_id` → `booking`. `transaction_reference` now has a unique constraint in JPA. |
| `baggage` | Yes. Baggage associated with a ticket. | `baggage_id`, `ticket_id`, `baggage_type`, `total_weight`, `baggage_status`, `baggage_tag`, `excess_fee_amount`, `registered_at` | `baggage_id` | `ticket_id` → `ticket`; one-to-many to baggage items and new status-history records. Three columns are new. |
| `baggage_status_history` | **No. Added.** Audit trail for baggage status changes. | `history_id`, `baggage_id`, `status`, `updated_at`, `note`, `updated_by_user_id` | `history_id` | `baggage_id` → `baggage`; optional `updated_by_user_id` → `app_user`. |
| `check_in` | Yes. Check-in record for a ticket. | `checkin_id`, `ticket_id`, `checkin_datetime`, `checkin_method`, `checkin_status`, `boarding_group` | `checkin_id` | Unique required `ticket_id` → `ticket`; one-to-one with a boarding pass. |
| `boarding_pass` | **No. Added.** Issued boarding-pass identity and gate. | `boarding_pass_id`, `boarding_pass_number`, `checkin_id`, `ticket_id`, `boarding_gate`, `issued_at` | `boarding_pass_id` | Required, unique `checkin_id` → `check_in` and required, unique `ticket_id` → `ticket`. |
| `cancellation_refund` | Yes. Booking cancellation/refund record. | `cancellation_id`, `booking_id`, `cancellation_date`, `cancellation_reason`, `refund_amount`, `refund_status` | `cancellation_id` | Unique required `booking_id` → `booking`. |
| `baggage_item` | Yes. Component item within a baggage record. | `baggage_id`, `baggage_sequence`, `weight`, `baggage_category`, `baggage_item_status` | `(baggage_id, baggage_sequence)` | `baggage_id` → `baggage`. |
| `notification` | Yes. Notification associated with a passenger and optionally a booking. | `notification_id`, `passenger_id`, `booking_id`, `notification_type`, `notification_message`, `notification_date`, `notification_status`, `delivery_method` | `notification_id` | Required `passenger_id` → `passenger`; optional `booking_id` → `booking`. |
| `app_user` | **No. Added.** Login identity, role and passenger link. | `user_id`, `full_name`, `email`, `phone_number`, `password_hash`, `role`, `passenger_id` | `user_id` | Unique nullable `passenger_id` → `passenger`; `email` is unique. Referenced by `booking.owner_user_id` and `baggage_status_history.updated_by_user_id`. |

No original table is removed or renamed in the current source. Existing table names remain the same. The new Java class `AuthUser` explicitly maps to the table name `app_user`.

## 3. Entity, column, type and constraint differences

### New JPA entities

| Entity | Table | Purpose and declared constraints |
|---|---|---|
| `AuthUser` | `app_user` | Required name, email, phone, password hash and role; unique email; one-to-one optional passenger link with a unique FK. Password hash is excluded from JSON. |
| `BoardingPass` | `boarding_pass` | Required unique pass number, check-in FK and ticket FK; the latter two are each unique, enforcing one pass per check-in and per ticket. |
| `BaggageStatusHistory` | `baggage_status_history` | Required baggage FK, status and timestamp; optional note and optional user FK. |

The remaining 15 entity classes already existed in the initial commit. No original entity was deleted.

### Columns added to existing entity tables

| Table / entity | Added column | Mapping evidence |
|---|---|---|
| `booking` / `Booking` | `owner_user_id` | Nullable `ManyToOne` to `AuthUser`, to bind reservations to the authenticated account. |
| `flight` / `Flight` | `base_fare` | `BigDecimal`, explicitly mapped as `DECIMAL(12,2)`. |
| `ticket` / `Ticket` | `seat_number_snapshot` | Nullable string with declared length 16; preserves the former seat label. |
| `baggage` / `Baggage` | `baggage_tag` | Nullable unique string, length 40. |
| `baggage` / `Baggage` | `excess_fee_amount` | `BigDecimal`, explicitly mapped as `DECIMAL(12,2)`. |
| `baggage` / `Baggage` | `registered_at` | Nullable `LocalDateTime`. |

These six additions plus the 19 columns in the three new tables account for the 25-column projected increase. No removed or renamed column was found in the entity diff.

No existing entity field was found changing its Java data type between the baseline and current source. Exact live SQL types remain unverified where the mappings rely on Hibernate defaults.

### Nullability and unique constraints

- **Changed nullability:** original SQL declares `ticket.seat_id` `NOT NULL`; the current `Ticket.seat` mapping has no `nullable=false`, and `BookingSchemaUpgrade` explicitly alters the MySQL column to `BIGINT NULL` when needed. The booking cancellation flow retains the ticket while releasing its seat.
- **Mapping drift, not a verified schema relaxation:** original SQL also marks `passenger.first_name`, `passenger.last_name`, `passenger.date_of_birth`, `airport.airport_code`, `aircraft.registration_number`, `flight.flight_number`, `flight.departure_datetime`, `flight.arrival_datetime` and `ticket.ticket_number` `NOT NULL`. Several corresponding JPA fields do not declare `nullable=false`. A fresh schema generated only from those entity annotations may therefore differ from the original SQL; with the configured `update` mode, the live database may still retain its original not-null constraints. No relaxation of those columns is asserted without live metadata.
- **New unique declarations:** `app_user.email`, `app_user.passenger_id`, `baggage.baggage_tag`, `boarding_pass.boarding_pass_number`, `boarding_pass.checkin_id`, `boarding_pass.ticket_id`, and `payment.transaction_reference` (seven declared uniqueness constraints across the new mappings).
- Existing uniqueness remains declared for airport code, aircraft registration, booking PNR, check-in ticket, cancellation booking, seat number per aircraft, ticket number and flight/seat, and the two composite association keys.
- No explicit `@Index` declarations were found. Primary keys and unique constraints create database indexes in MySQL; foreign-key indexes can also be dialect/database dependent.
- The original SQL declares `passenger.passport_number` unique and has a `CHECK (arrival_datetime > departure_datetime)` on `flight`. These constraints are not expressed in the current entity annotations. With `ddl-auto=update`, absence from the annotation does **not** prove a live constraint was dropped. The live schema must be inspected to know whether either remains.
- Some Java properties without explicit `@Column` lengths/precision rely on Hibernate defaults. The original SQL defines concrete sizes, so a projected mapping is not proof of the live column type or width.

### Enums

The current backend adds one Java enum, `BaggageStatus` (`REGISTERED`, `CHECKED_IN`, `SECURITY_CLEARED`, `LOADED`, `IN_TRANSIT`, `ARRIVED`, `DELIVERED`, `LOST`). It is used by baggage workflow code, but entity columns such as `Baggage.baggageStatus` and `BaggageStatusHistory.status` are `String`, with no `@Enumerated` mapping. Therefore no SQL enum type or enum column was introduced. Booking, payment, ticket and other statuses are also strings.

## 4. New features and what existed originally

| Area | Already present in original backend | Introduced in the integrated/current application |
|---|---|---|
| Authentication | No auth entity, JWT filter, password encoder or role rules in the baseline. | Registration/login, BCrypt password hashing, JWT issuance/validation, `CUSTOMER`/`ADMIN` roles, account-to-passenger link, owned bookings/payments/check-in/baggage and role restrictions. Logout is client-side token removal; there is no server logout endpoint. |
| Flight discovery | Airport/flight/aircraft/seat entities and public-style CRUD data existed; no seat availability workflow. | Angular flight browsing/filter UI and `GET /api/flights/{flightId}/seats`; `base_fare` and booking validations were added to support the flow. Search filtering is primarily in the frontend; there is no separate backend full-text/search endpoint. |
| Booking | Booking, passenger, booking-passenger and ticket tables/entities plus generic CRUD existed. | Transactional confirmation, seat locking/availability, PNR and ticket-number generation, multiple passengers, account ownership, lookup/list, cancellation and seat release. Existing tables support this; only `owner_user_id` and `seat_number_snapshot` were added to the schema projection. |
| Payment/refund | Payment and cancellation/refund tables/entities plus generic CRUD existed. | Simulated success/failure payment attempts, transaction references, ownership checks, history endpoints, payment state rules and an 85% refund workflow on cancellation. `transaction_reference` is now unique. No external payment gateway was introduced. |
| Check-in/boarding | `check_in` table/entity and generic CRUD existed. | Customer-owned online check-in, paid/confirmed/window validation, passenger-level duplicate prevention and boarding pass issuance. Boarding-pass QR content is generated/displayed by Angular from the pass identifier; a real airport credential/QR validation service is not present. New `boarding_pass` table. Admin gate editing and manifests are also new. |
| Baggage | `baggage`, `baggage_item` tables/entities and CRUD existed. | Customer baggage registration/quote, cabin/checked allowances, excess fees, tag generation, status transitions/history, customer tracking and admin search/summary. New fields on `baggage`; new `baggage_status_history` table and status enum. |
| Admin analytics/reports | No analytics/report controller or service in baseline. | Booking, revenue, flight, passenger and baggage analytics; date windows; CSV booking/payment/manifest/baggage/check-in reports. Admin-only APIs. |
| Notifications | Notification entity/table and generic CRUD existed. | UI access through resource management and seeded/demo content. There is no notification-delivery provider evidenced in source; stored delivery method/status are application data. |
| Demo data | The original SQL file contains a small sample dataset. | Repeatable `demo` Spring profile seeders create development demo records/admin credentials. These seeders populate tables and do not themselves define new schema tables. |

The original tables for cancellation/refund, check-in, baggage items and notifications predate frontend integration. Their **workflow capabilities** expanded, but the table’s mere existence is not a new frontend-era addition.

## 5. REST API comparison

### Original API surface

The original `CrudController` supplied these five methods for each of 13 roots: `/api/aircraft`, `/api/airports`, `/api/baggage`, `/api/bookings`, `/api/cancellations`, `/api/checkins`, `/api/flights`, `/api/notifications`, `/api/passengers`, `/api/payments`, `/api/seats`, `/api/terminals`, and `/api/tickets`:

| Method | Path | Original behavior |
|---|---|---|
| GET | `{root}` | List entity records. |
| GET | `{root}/{id}` | Fetch by simple ID. |
| POST | `{root}` | Save supplied entity. |
| PUT | `{root}/{id}` | Update supplied entity. |
| DELETE | `{root}/{id}` | Delete by simple ID. |

The baseline `BookingPassengerController` additionally exposed `GET/POST /api/booking-passengers`, `GET /api/booking-passengers/{bookingId}/{passengerId}`, and `DELETE` at that composite-key path. `BaggageItemController` exposed `GET/POST /api/baggage-items`, `GET /api/baggage-items/{baggageId}/{sequence}`, and `DELETE` at that composite-key path. These original endpoints had no Spring Security/JWT role requirements in the baseline source.

### New domain endpoints in current source

| Methods and paths | Purpose | Authentication / role |
|---|---|---|
| `POST /api/auth/register`, `POST /api/auth/login` | Register and sign in. | Public. |
| `GET /api/auth/me` | Current account. | Authenticated. |
| `GET /api/flights/{flightId}/seats` | Seat availability for a flight. | Public GET. |
| `POST /api/bookings/confirm`, `GET /api/bookings/lookup?pnr=…`, `GET /api/bookings/mine`, `POST /api/bookings/{bookingId}/cancel` | Confirm, lookup/list and cancel bookings. | Authenticated; customer ownership checked where applicable; `/mine` requires CUSTOMER. |
| `POST /api/payments/initiate`, `GET /api/payments/booking/{bookingId}`, `GET /api/payments/pnr?value=…` | Simulated payment and customer/admin payment details. | Authenticated; customer ownership checked. |
| `GET /api/payments/mine`, `GET /api/payments/history` | Customer and admin payment history. | CUSTOMER and ADMIN respectively. |
| `GET /api/check-in/mine`, `GET /api/check-in/booking/{bookingId}`, `POST /api/check-in/{bookingId}` | Customer check-in list/detail and check-in submission. | Authenticated, booking ownership checked. |
| `GET /api/boarding-passes/mine`, `GET /api/boarding-passes/{boardingPassId}` | Customer boarding passes. | Authenticated, ownership checked. |
| `GET /api/baggage/mine`, `GET /api/baggage/booking/{bookingId}`, `POST /api/baggage/quote`, `POST /api/baggage/register`, `GET /api/baggage/{baggageId}/tracking` | Customer baggage management and tracking. | Authenticated, ticket/booking ownership checked. |
| `GET /api/admin/baggage` (filter params), `GET /api/admin/baggage/summary`, `GET /api/admin/baggage/{baggageId}/tracking`, `PUT /api/admin/baggage/{baggageId}/status` | Admin baggage operations. | ADMIN. |
| `GET /api/admin/check-ins`, `GET /api/admin/check-ins/manifest?flightId=…`, `PUT /api/admin/check-ins/{passId}/gate` | Check-in search, passenger manifest and gate update. | ADMIN. |
| `GET /api/admin/analytics/{overview,bookings,revenue,flights,passengers,baggage}` | Dashboard analytics with period/custom date parameters. | ADMIN. |
| `GET /api/admin/reports/{bookings,payments,flights/manifest,baggage,check-ins}` | CSV downloads. | ADMIN. |

### Existing routes whose behavior/security changed

- Standard CRUD paths remain in source, but the current `SecurityConfig` makes writes/admin data ADMIN-only by default. GETs for `/api/flights/**`, `/api/airports/**`, `/api/terminals/**`, `/api/aircraft/**` and `/api/seats/**` are public. Booking/payment business routes require authentication and apply ownership checks.
- Booking CRUD now operates on admin draft records; customer confirmation uses `/confirm`. Ticket CRUD routes apply booking/ticket validation. Baggage and composite-link deletes use dependency checks in the current working tree.
- `/api/payments` CRUD is restricted: raw create/update routes return errors because payment attempts are immutable and must use `/initiate`.
- The legacy `/api/checkins` route remains separate from the new customer `/api/check-in` route. Its POST is rejected in favor of the eligibility-checked workflow; PUT rejects modification of check-in records; deletion is guarded by dependencies.
- No whole resource root was found to be renamed or removed. Several operations at existing paths have stricter authorization or validation than the original generic CRUD behavior.
- There is no `/api/auth/logout` route: logout is performed by clearing the JWT in Angular.

## 6. Relationship analysis (verified from entity ownership)

- **Passenger ↔ Booking:** many-to-many in the domain, implemented by `BookingPassenger`. The join entity carries passenger sequence, passenger type and special request. Its composite PK is `(booking_id, passenger_id)`.
- **Booking → BookingPassenger:** one-to-many. **Passenger → BookingPassenger:** one-to-many.
- **Booking → Ticket:** one-to-many; each ticket has a required many-to-one booking FK.
- **Booking → Payment:** one-to-many; each payment has a required booking FK.
- **Booking ↔ CancellationRefund:** one-to-one; `CancellationRefund.booking_id` is required and unique.
- **Flight → Aircraft:** many flights can reference one aircraft; each flight requires an aircraft.
- **Flight ↔ Airport:** each flight requires two airport references with separate departure and arrival roles. One airport can serve many flights in either role.
- **Airport → Terminal:** one airport can have multiple terminals; each terminal requires one airport.
- **Aircraft → Seat:** one aircraft has multiple seats; each seat requires an aircraft. Seat number is unique within an aircraft.
- **Ticket → Seat:** many-to-one, but optional in the current mapping. Original SQL required it; current cancellation history can keep a ticket after releasing the seat. `seat_number_snapshot` stores the prior seat label.
- **CheckIn ↔ Ticket:** one-to-one; `check_in.ticket_id` is required and unique.
- **BoardingPass ↔ CheckIn:** one-to-one via required unique `boarding_pass.checkin_id`.
- **BoardingPass ↔ Ticket:** one-to-one via required unique `boarding_pass.ticket_id`.
- **Baggage → Passenger:** no direct relationship. It is reached through `Baggage.ticket → Ticket.passenger`.
- **Baggage → Booking:** no direct relationship. It is reached through `Baggage.ticket → Ticket.booking`.
- **Baggage → BaggageStatusHistory:** one-to-many; each history record requires a baggage FK.
- **BaggageStatusHistory → AuthUser:** optional many-to-one for the user who changed status.
- **AuthUser ↔ Passenger:** optional one-to-one through unique `app_user.passenger_id`; the `Passenger` entity has no inverse user field.
- **AuthUser → Booking:** one-to-many in practice through nullable `booking.owner_user_id`; each booking has zero or one owning user. Null permits legacy/admin/imported bookings.
- **Notification → Passenger:** required many-to-one. **Notification → Booking:** optional many-to-one.

There is no direct user-to-ticket, user-to-payment, user-to-check-in or user-to-baggage FK. Ownership is resolved through the booking/ticket relationships and service checks.

## 7. Frontend-only additions

These are Angular presentation/client features; they do not add database tables by themselves:

- NgModule-based login/registration pages, logout controls, navigation, auth/role guards, and JWT request interceptor. The account/authentication feature itself does have backend storage in `app_user`.
- Flight browsing/search forms, route/date filtering, responsive layout, loading/error/empty states, client-side validation and status badges.
- Booking/seat selection forms, PNR detail panels, payment simulation controls, boarding-pass cards, QR rendering from the server-issued pass number, print actions, baggage tracking displays, and admin tables/charts/date filters.
- Route-driven pages and reusable CRUD/resource forms for airport, flight and other administration data.

QR images are generated in the browser using the `qrcode` package. The generated QR contains a demonstration pass identifier; there is no corresponding QR-image column/table or external airport scanning system.

## 8. Database schema impact summary

| Category | Original | Added | Modified |
|---|---|---|---|
| Database tables | 17 original SQL tables | 3: `app_user`, `boarding_pass`, `baggage_status_history` | 5 existing tables have column/constraint changes: `booking`, `flight`, `ticket`, `baggage`, `payment`; 0 removed or renamed. Current projection: 20 tables. |
| JPA entities | 15 | 3: `AuthUser`, `BoardingPass`, `BaggageStatusHistory` | 5 existing entity mappings changed: `Booking`, `Flight`, `Ticket`, `Baggage`, `Payment`. Current total: 18. |
| Columns | 104 in original SQL | 25 projected (19 in new tables; 6 on existing tables) | No removed columns found. One explicit nullability change: `ticket.seat_id` becomes nullable. Current projection: 129 columns. |
| Relationships | 22 foreign-key clauses in original SQL | 6 owning references: account/passenger, booking/account, boarding-pass/check-in, boarding-pass/ticket, history/baggage and history/user | Ticket-to-seat changes from mandatory to optional. Current mapping projection: 28 owning references. |
| Constraints | Original SQL primary/foreign/unique/check declarations | 7 new unique declarations in current mappings | Payment transaction reference gains uniqueness; ticket seat FK nullability changes. Some original SQL-only constraints are not represented in current entity annotations; live persistence is unverified. |
| Enum types | 0 Java enums in baseline entities | 1 Java enum: `BaggageStatus` | 0 SQL enum columns; persisted statuses remain string columns. |

Counts are repository-source counts, not a live `information_schema` count. `Column` and relationship counts are projections from original SQL and current JPA mappings. The count does not include transient properties such as `Flight.flightDurationMinutes` or `Passenger.age`.

## 9. SQL/schema documentation and limitations

No full current `CREATE TABLE` script is included as verified DDL because the configured MySQL database was not queried. The original SQL is a sample/demo script for a differently named database (`airline_demo_db`), while the application points to `airline_db` and runs Hibernate `update`. The live schema may preserve SQL-only constraints or differ in implicit string lengths, numeric precision, generated names and migration state. Reconstructing full statements as though they were the current live schema would not be justified by the available evidence.

The table inventory above provides the consolidated current table/column projection, primary keys, foreign keys and declared uniqueness. To verify exact live DDL in a MySQL client, run these read-only statements against `airline_db`:

```sql
SHOW TABLES;
SHOW CREATE TABLE app_user;
SHOW CREATE TABLE boarding_pass;
SHOW CREATE TABLE baggage_status_history;
SHOW CREATE TABLE booking;
SHOW CREATE TABLE baggage;
SHOW CREATE TABLE flight;
SHOW CREATE TABLE payment;
SHOW CREATE TABLE ticket;
```

The checked-in `sql-demo/Airline_Management.sql` should not be used as a migration: it drops tables before recreating them. No destructive SQL was executed for this report.

## 10. Sources

- Git baseline commit `93edde6`: original entities, generic/custom CRUD controllers, original `application.properties`, and `sql-demo/Airline_Management.sql`.
- Git history after baseline: `fead931` first frontend/backend integration, `a087b11` authentication/authorization, `eea61d6` expanded feature set, and `2657640` later bug fixes.
- Current entities: `airline-backend/src/main/java/com/airline/entity/`.
- Current schema behavior: `airline-backend/src/main/resources/application.properties` and `airline-backend/src/main/java/com/airline/config/BookingSchemaUpgrade.java`.
- Current authorization and APIs: `SecurityConfig.java` and `airline-backend/src/main/java/com/airline/controller/`.
- Current frontend routes/pages/services: `airline-frontend/src/app/`.

**Limitations:** no external archived backend was found; no live MySQL metadata was queried; exact generated DDL and whether SQL-only original constraints remain in the configured database are unverified. The feature and endpoint comparison is based on current source, including current uncommitted working-tree edits.
