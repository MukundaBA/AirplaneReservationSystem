import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export type SqlParameterKind = 'airport' | 'passenger' | 'flight' | 'threshold' | 'aircraftModel' | 'pnr';

export interface SqlParameterDefinition {
  key: string;
  label: string;
  kind: SqlParameterKind;
  defaultValue: string;
}

export interface SqlSampleQuery {
  id: number;
  title: string;
  description: string;
  concepts: string;
  sql: string;
  parameters: SqlParameterDefinition[];
}

export interface SqlWorkspaceOptions {
  airports: { airportId: number; airportCode: string; city: string }[];
  passengers: { passengerId: number; displayName: string }[];
  flights: { flightId: number; flightNumber: string; route: string; departureDatetime: string }[];
  aircraftModels: string[];
}

export interface SqlExecutionResult {
  columns: string[];
  rows: unknown[][];
  rowCount: number;
  durationMs: number;
  truncated: boolean;
}

export const SQL_SAMPLE_QUERIES: SqlSampleQuery[] = [
  {
    id: 1,
    title: 'Flight Schedule Lookup',
    description: 'Lists scheduled flights departing from a selected airport, with departure and arrival airport codes and times.',
    concepts: 'WHERE · INNER JOIN · ORDER BY',
    sql: `SELECT
    f.flight_number,
    da.airport_code AS departure_airport,
    aa.airport_code AS arrival_airport,
    f.departure_datetime,
    f.arrival_datetime,
    f.flight_status
FROM flight f
JOIN airport da ON f.departure_airport_id = da.airport_id
JOIN airport aa ON f.arrival_airport_id = aa.airport_id
WHERE da.airport_code = ?
  AND UPPER(f.flight_status) = 'SCHEDULED'
ORDER BY f.departure_datetime ASC;`,
    parameters: [{ key: 'airportCode', label: 'Departure airport', kind: 'airport', defaultValue: 'BLR' }],
  },
  {
    id: 2,
    title: 'Passenger Booking History',
    description: 'Displays bookings associated with one passenger, including PNR, flight details and an assigned seat when a ticket exists.',
    concepts: 'MULTIPLE JOINs · LEFT JOIN · COALESCE · ORDER BY',
    sql: `SELECT
    p.passenger_id,
    p.first_name,
    p.last_name,
    b.booking_id,
    b.pnr_code,
    f.flight_number,
    f.departure_datetime,
    COALESCE(s.seat_number, t.seat_number_snapshot) AS seat_number,
    b.booking_status
FROM passenger p
JOIN booking_passenger bp ON p.passenger_id = bp.passenger_id
JOIN booking b ON bp.booking_id = b.booking_id
LEFT JOIN ticket t ON t.booking_id = b.booking_id AND t.passenger_id = p.passenger_id
LEFT JOIN flight f ON t.flight_id = f.flight_id
LEFT JOIN seat s ON t.seat_id = s.seat_id
WHERE p.passenger_id = ?
ORDER BY b.booking_date DESC;`,
    parameters: [{ key: 'passengerId', label: 'Passenger', kind: 'passenger', defaultValue: '1' }],
  },
  {
    id: 3,
    title: 'Flight Passenger Manifest',
    description: 'Lists passengers and seat details for a selected flight using non-cancelled tickets. A seat snapshot is available if a seat row is no longer linked.',
    concepts: 'MULTIPLE JOINs · LEFT JOIN · ORDER BY',
    sql: `SELECT
    f.flight_number,
    COALESCE(s.seat_number, t.seat_number_snapshot) AS seat_number,
    s.seat_class,
    p.first_name,
    p.last_name,
    p.passport_number
FROM ticket t
JOIN flight f ON t.flight_id = f.flight_id
JOIN passenger p ON t.passenger_id = p.passenger_id
LEFT JOIN seat s ON t.seat_id = s.seat_id
WHERE f.flight_number = ?
  AND (t.ticket_status IS NULL OR UPPER(t.ticket_status) <> 'CANCELLED')
ORDER BY seat_number ASC;`,
    parameters: [{ key: 'flightNumber', label: 'Flight', kind: 'flight', defaultValue: '' }],
  },
  {
    id: 4,
    title: 'Available Seats on a Flight',
    description: 'Finds seats on the aircraft assigned to a flight that are not linked to a non-cancelled ticket.',
    concepts: 'LEFT JOIN · IS NULL · JOIN CONDITIONS',
    sql: `SELECT
    s.seat_id,
    s.seat_number,
    s.seat_class,
    s.seat_type
FROM flight f
JOIN seat s ON f.aircraft_id = s.aircraft_id
LEFT JOIN ticket t ON t.flight_id = f.flight_id
  AND t.seat_id = s.seat_id
  AND (t.ticket_status IS NULL OR UPPER(t.ticket_status) <> 'CANCELLED')
WHERE f.flight_number = ?
  AND t.ticket_id IS NULL
ORDER BY s.seat_number ASC;`,
    parameters: [{ key: 'flightNumber', label: 'Flight', kind: 'flight', defaultValue: '' }],
  },
  {
    id: 5,
    title: 'Ticket Fare Value per Flight',
    description: 'Calculates the count and Non-cancelled Ticket Fare Value for each flight. This is ticket fare value, not necessarily cash collected.',
    concepts: 'COUNT · SUM · GROUP BY · ORDER BY',
    sql: `SELECT
    f.flight_number,
    COUNT(t.ticket_id) AS total_tickets,
    SUM(t.fare_amount) AS non_cancelled_ticket_fare_value
FROM flight f
JOIN ticket t ON f.flight_id = t.flight_id
WHERE t.ticket_status IS NULL OR UPPER(t.ticket_status) <> 'CANCELLED'
GROUP BY f.flight_id, f.flight_number
ORDER BY non_cancelled_ticket_fare_value DESC;`,
    parameters: [],
  },
  {
    id: 6,
    title: 'High-Value Flights',
    description: 'Shows flights whose Non-cancelled Ticket Fare Value is greater than the selected threshold. This is not cash revenue.',
    concepts: 'GROUP BY · HAVING · SUM · COUNT',
    sql: `SELECT
    f.flight_number,
    COUNT(t.ticket_id) AS non_cancelled_tickets,
    SUM(t.fare_amount) AS non_cancelled_ticket_fare_value
FROM flight f
JOIN ticket t ON f.flight_id = t.flight_id
WHERE t.ticket_status IS NULL OR UPPER(t.ticket_status) <> 'CANCELLED'
GROUP BY f.flight_id, f.flight_number
HAVING SUM(t.fare_amount) > ?
ORDER BY non_cancelled_ticket_fare_value DESC;`,
    parameters: [{ key: 'threshold', label: 'Fare value threshold (₹)', kind: 'threshold', defaultValue: '25000' }],
  },
  {
    id: 7,
    title: 'Payment Breakdown by Method and Status',
    description: 'Groups payment attempts by method and their actual stored status values, without assuming a fixed set of statuses.',
    concepts: 'COUNT · SUM · GROUP BY · ORDER BY',
    sql: `SELECT
    payment_method,
    payment_status,
    COUNT(payment_id) AS transaction_count,
    SUM(payment_amount) AS total_recorded_amount
FROM payment
GROUP BY payment_method, payment_status
ORDER BY total_recorded_amount DESC;`,
    parameters: [],
  },
  {
    id: 8,
    title: 'Passengers Without Bookings',
    description: 'Finds passenger records not associated with any booking through booking_passenger.',
    concepts: 'NOT EXISTS · SUBQUERY',
    sql: `SELECT
    p.passenger_id,
    p.first_name,
    p.last_name
FROM passenger p
WHERE NOT EXISTS (
    SELECT 1
    FROM booking_passenger bp
    WHERE bp.passenger_id = p.passenger_id
)
ORDER BY p.passenger_id ASC;`,
    parameters: [],
  },
  {
    id: 9,
    title: 'Flights by Aircraft Model',
    description: 'Lists flights operated by aircraft matching a selected model from the current fleet.',
    concepts: 'IN · SUBQUERY · ORDER BY',
    sql: `SELECT
    f.flight_number,
    f.departure_datetime,
    f.arrival_datetime,
    f.flight_status
FROM flight f
WHERE f.aircraft_id IN (
    SELECT a.aircraft_id
    FROM aircraft a
    WHERE a.aircraft_model = ?
)
ORDER BY f.departure_datetime ASC;`,
    parameters: [{ key: 'aircraftModel', label: 'Aircraft model', kind: 'aircraftModel', defaultValue: 'A320neo' }],
  },
  {
    id: 10,
    title: 'Booking and Payment Details',
    description: 'Retrieves a booking using its PNR and lists any associated payment attempts, including method, status and transaction reference.',
    concepts: 'LEFT JOIN · WHERE · ORDER BY',
    sql: `SELECT
    b.booking_id,
    b.pnr_code,
    b.booking_date,
    b.booking_status,
    b.total_amount,
    p.payment_id,
    p.payment_method,
    p.payment_status,
    p.payment_amount,
    p.payment_date,
    p.transaction_reference
FROM booking b
LEFT JOIN payment p ON p.booking_id = b.booking_id
WHERE b.pnr_code = ?
ORDER BY p.payment_date DESC;`,
    parameters: [{ key: 'pnr', label: 'Booking PNR', kind: 'pnr', defaultValue: '' }],
  },
];

@Injectable({ providedIn: 'root' })
export class AdminSqlService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  options(): Observable<SqlWorkspaceOptions> {
    return this.http.get<SqlWorkspaceOptions>(`${this.base}/admin/sql/options`);
  }

  execute(sql: string, parameters: unknown[]): Observable<SqlExecutionResult> {
    return this.http.post<SqlExecutionResult>(`${this.base}/admin/sql/execute`, { sql, parameters });
  }
}
