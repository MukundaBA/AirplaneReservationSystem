# AeroVista frontend

The Angular 22 app remains NgModule-based and uses the Spring Boot API at `http://localhost:8081/api` (configured in `src/environments/environment.ts`).

## Run the application

Start MySQL and the backend in one terminal:

```bash
cd airline-backend
./mvnw spring-boot:run
```

Install frontend dependencies and start Angular in another terminal:

```bash
cd airline-frontend
npm ci
npm start
```

Open `http://localhost:4200`.

## Frontend areas

- Home: search live airport and flight records; select a returned flight to book.
- Booking: select passenger records and aircraft seats, create a booking, booking-passenger links and tickets, and optionally save a payment record marked `Demo only`.
- Traveler and record pages: `/manage/:resource` supports searchable API-backed lists and the CRUD operations the backend exposes.
- Check-in: look up by PNR, create a check-in record for a ticket, and print a boarding-pass-style view of stored ticket/check-in details.
- Admin: `/admin` provides database record counts and links to every backend resource. `/admin/:resource` provides the same CRUD interface. The backend has no authentication, so this area is unrestricted.

Resource keys include `passengers`, `airports`, `terminals`, `aircraft`, `seats`, `flights`, `bookings`, `booking-passengers`, `tickets`, `payments`, `baggage`, `checkins`, `cancellations`, `baggage-items`, and `notifications`.

## Backend limits reflected in the UI

- Flight search filters the records returned by `GET /flights`; there is no search endpoint.
- Flights do not have a fare field. The booking form asks for a user-entered fare amount; it is not a backend quote.
- The backend requires the client to provide a unique PNR and does not provide a booking workflow or transaction spanning the booking, passenger links and tickets. A failed later request can leave earlier records saved; the UI reports partial completion.
- There is no seat-availability endpoint. The booking form filters aircraft seat inventory against existing ticket records and the backend enforces the flight/seat uniqueness constraint when a ticket is saved.
- Payments and refunds are database records only. No external payment or refund is processed. The booking form saves optional demo payments with status `Demo only`.
- Check-in writes a check-in record. The API does not verify travel documents, airport operating windows, gates or live flight status.
- Composite-key resources (`booking-passengers`, `baggage-items`) support list/create/delete only; their edit actions are omitted.

## Checks

```bash
npm test -- --watch=false
npm run build
```
