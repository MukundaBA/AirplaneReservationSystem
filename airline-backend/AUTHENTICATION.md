# Authentication setup

The backend uses stateless JWT bearer tokens. It requires `JWT_SECRET_BASE64`, a base64-encoded random key of at least 32 bytes, outside source control. Generate one for local development with `openssl rand -base64 48`. Optional `JWT_TTL_MS` defaults to one hour. Do not reuse a development key in production.

For the `demo` Spring profile only, set `DEMO_ADMIN_EMAIL` and `DEMO_ADMIN_PASSWORD`; `DEMO_ADMIN_NAME` is optional. If either credential is missing, no administrator is created. The seeder creates it once, stores a BCrypt hash, and never overwrites an existing account. Customer registration always assigns `CUSTOMER`.

Authentication endpoints:

- `POST /api/auth/register` — fullName, email, phoneNumber, password, passwordConfirmation.
- `POST /api/auth/login` — email and password.
- `GET /api/auth/me` — authenticated account details.
- `GET /api/bookings/mine` and `GET /api/payments/mine` — authenticated customer-owned booking/ticket summaries and payment/refund history.

Send `Authorization: Bearer <accessToken>` for protected requests. Flight/airport/network reads and authentication endpoints are public. Booking lookup, confirmation, cancellation, and payment actions require authentication and enforce booking ownership. System CRUD and payment history require ADMIN. Logout is client-side because tokens are stateless; clearing local storage removes this browser's token, and other copies expire at the JWT expiry.

The Angular demo stores the bearer token and public account summary in `localStorage` for persistence. A successful XSS attack can read that storage; use secure, HttpOnly cookies with CSRF protection for a production deployment.

Schema additions are applied by Hibernate `ddl-auto=update`: the `app_user` table and nullable `booking.owner_user_id` relationship. Existing bookings remain unowned and are not disclosed to customer accounts. No existing passenger, booking, ticket, payment, or refund records are removed.

## Start

```sh
export JWT_SECRET_BASE64="$(openssl rand -base64 48)"
export DEMO_ADMIN_EMAIL="admin@example.test"
export DEMO_ADMIN_PASSWORD="choose-a-local-demo-password"
cd airline-backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

Then, in a second terminal:

```sh
cd airline-frontend
npm start
```
