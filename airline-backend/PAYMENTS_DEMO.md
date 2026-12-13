# Demo payments and refunds

All payment outcomes are simulated. Never submit card numbers, CVV, UPI PINs, or bank credentials.

## Endpoints

- `POST /api/payments/initiate` — JSON `{ "bookingId": 1, "paymentMethod": "UPI", "simulatedOutcome": "SUCCESS" }`. Accepted methods: `Credit Card`, `Debit Card`, `UPI`, `Net Banking`; outcomes: `SUCCESS`, `FAILED`. The server reads the amount from the confirmed booking.
- `GET /api/payments/booking/{bookingId}` — attempts and refund fields for a booking.
- `GET /api/payments/mine` — payment and refund history belonging to the authenticated customer.
- `GET /api/payments/pnr?value={PNR}` — attempts for the booking found by PNR.
- `GET /api/payments/history` — admin demonstration history.
- `GET /api/payments` — existing generic payment rows.

Payment rows are immutable through generic CRUD. A second successful attempt is rejected; failed attempts remain in history and may be retried.

When a confirmed booking with a successful payment is cancelled, the system refunds 85% of that payment and retains 15% as a demonstration cancellation fee. The payment becomes `REFUNDED`; the cancellation row records the amount and `Completed` status. The derived display reference is `AVRF-{payment reference}`. If there is no successful payment, cancellation retains its reason with a null refund amount and `No successful payment` status.

The application requires authentication for customer payment operations and ADMIN authorization for system-wide history. It uses no real payment provider. Customer access is limited to bookings owned by their account.
