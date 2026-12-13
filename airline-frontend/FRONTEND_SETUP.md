# AeroVista – Angular frontend setup

This is the first frontend implementation stage for the Airline Reservation Management System.

## Requirements
- Node.js compatible with the Angular 22 project dependencies
- MySQL running with `airline_db` available
- Spring Boot backend running on `http://localhost:8081`

## Start the frontend
From the `airline-frontend` directory:

```bash
npm install
ng serve
```

Open `http://localhost:4200`.

## API configuration
The API base URL is defined in:

`src/environments/environment.ts`

```ts
apiUrl: 'http://localhost:8081/api'
```

The current home page uses:
- `GET /api/airports`
- `GET /api/flights`

The uploaded backend controllers allow CORS from `http://localhost:4200`.

## Current implementation
- NgModule-based Angular application (not standalone components)
- Home page with responsive navigation and flight-search form
- Airport dropdowns are populated by the backend
- Flight results are filtered in the browser by origin, destination and departure date
- Admin workspace placeholder route at `/admin`
- Typed `Airport` and `Flight` interfaces and corresponding HTTP services

## Important backend behavior
- Flight search is currently implemented in the browser by retrieving `GET /api/flights` and filtering the returned records. The backend does not expose a dedicated search endpoint.
- The backend's `Flight` model has nested `departureAirport` and `arrivalAirport` objects, and a `flightDurationMinutes` derived property.
- The `Flight` entity does not contain a fare/price property, so the current results page does not invent or display ticket prices.
- Seat availability, booking creation, payments and ticket issuance are not yet wired into the UI.

## Project files added
- `src/environments/environment.ts`
- `src/app/models/airport.model.ts`
- `src/app/models/flight.model.ts`
- `src/app/services/airport.service.ts`
- `src/app/services/flight.service.ts`
- `src/app/components/navbar/*`
- `src/app/components/footer/*`
- `src/app/pages/home/*`
- `src/app/pages/admin/*`

## Next development stage
1. Verify airport and flight search against the running backend.
2. Add a flight details/selection step.
3. Load seats for the selected aircraft and determine booked seats from tickets.
4. Add passenger form and booking creation.
5. Add booking-passenger associations, tickets and payment records.
6. Build admin CRUD pages using reusable list/form patterns.
