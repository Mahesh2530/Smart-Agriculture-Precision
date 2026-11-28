# Smart Agriculture Monitoring System

A Java 17 / Spring Boot microservices project with a separate React + Vite frontend. The supplied source archive was used as the base; the existing service source folders are retained.

## Modules and local ports

| Module | Port |
|---|---:|
| Eureka Server | 8761 |
| API Gateway | 8000 |
| Authentication | 8080 |
| Farm | 8081 |
| Sensor | 8082 |
| Weather | 8083 |
| Crop | 8084 |
| Irrigation | 8085 |
| Analytics | 8086 |
| Telemetry | 8087 |
| Groundwater (new) | 8088 |
| Frontend | 5173 |

## Prerequisites

- JDK 17
- Maven 3.9+
- PostgreSQL 17 (or a compatible PostgreSQL release)
- Node.js 20+ and npm
- Docker Desktop with Docker Compose v2 (recommended for the complete local stack)

## Run the complete local stack with Docker Compose

From the project root, copy the example environment file and start the services:

```powershell
Copy-Item .env.example .env
docker compose up --build -d
docker compose ps
```

The example `.env` values are for local demonstration only. Replace them before exposing the app or using any non-local deployment. Compose starts PostgreSQL, Eureka, the API Gateway, all application services, the React UI, and Mailpit. Only local host ports are published:

- Frontend: `http://localhost:5174`
- API Gateway: `http://localhost:8180`
- Eureka dashboard: `http://localhost:8762`
- Mailpit inbox: `http://localhost:8026` (the Compose stack uses this alternate port so it can coexist with a Mailpit already running on `8025`)

Register a farmer in the UI, then sign in and use Farms, Monitoring, and Groundwater. For password reset, request a code and open the Compose Mailpit inbox at `http://localhost:8026`; enter the received six-digit code in the UI. Compose routes email to Mailpit, so no external SMTP credentials are required for local testing.

Stop the containers with `docker compose down`. The PostgreSQL data volume is preserved; to reset the local database, run `docker compose down -v` and then start the stack again.

## Configuration for running services directly on the host

When running Java services outside Docker, create the PostgreSQL database `smart_agriculture`, start Mailpit (or configure a real SMTP provider), and set these environment variables in your terminal or STS Run Configurations:

```text
AGRI_DB_URL=jdbc:postgresql://localhost:5432/smart_agriculture
AGRI_DB_USERNAME=postgres
AGRI_DB_PASSWORD=<your PostgreSQL password>
EUREKA_URL=http://localhost:8761/eureka/
JWT_SECRET=<random secret of at least 32 bytes>
SMTP_HOST=localhost
SMTP_PORT=1025
SMTP_USERNAME=
SMTP_PASSWORD=
SMTP_AUTH=false
SMTP_STARTTLS=false
AUTH_EMAIL_FROM=no-reply@smart-agriculture.local
PASSWORD_RESET_OTP_MINUTES=10
GROUNDWATER_API_URL=https://nwdp.nwic.gov.in/api/3/action/datastore_search
GROUNDWATER_RESOURCE_ID=b57798f7-9a87-423f-9b99-c7d15eacc902
```

`AGRI_DB_PASSWORD` must match your PostgreSQL user password. With Mailpit running, use host `localhost` and port `1025`; for real email delivery, replace these with valid SMTP provider settings. Do not commit real passwords, SMTP credentials, or JWT secrets. Database passwords and JWT secrets are required configuration; they have no embedded production defaults.

## Run backend services

Import the root `pom.xml` into STS as an existing Maven project. Start services in this order:

1. `EurekaServerApplication` (8761)
2. `AuthenticationServiceApplication` (8080)
3. `ApiGatewayApplication` (8000)
4. The other services (Farm, Sensor, Weather, Crop, Irrigation, Analytics, Telemetry, Groundwater)

The Groundwater service is registered in Eureka as `GROUNDWATER-SERVICE` on port 8088. It proxies the National Water Data Portal CKAN datastore search API and defaults to the Andhra Pradesh Ground Water Department's six-hourly groundwater telemetry resource for 2021–2025. The UI displays station, district, timestamp, and the published groundwater-level measurement fields. [View the source dataset](https://nwdp.nwic.gov.in/dataset/ae3911ad-4c52-4b00-a882-980c7cf17f59). Test it through the gateway after login:

```http
GET http://localhost:8000/api/groundwater/readings?state=Andhra%20Pradesh&district=ANANTAPUR&limit=100
Authorization: Bearer <JWT>
```

The previously supplied resource ID resolved to river-level telemetry rather than groundwater measurements, so the configured resource was corrected to `b57798f7-9a87-423f-9b99-c7d15eacc902`. The service reports a 502 if the upstream endpoint is unavailable or returns an unsuccessful response; it does not fabricate measurements.

## JWT authentication and roles

- `POST /api/auth/register` creates a FARMER account. Public registration intentionally cannot assign ADMIN.
- `POST /api/auth/login` accepts either `{ "username": "...", "password": "..." }` or `{ "email": "...", "password": "..." }` and returns `{ "token": "..." }`. The signed JWT includes `sub` (username) and `role` (`ADMIN` or `FARMER`).
- `POST /api/auth/forgot-password` accepts `{ "email": "..." }` and emails a six-digit OTP when the account exists. The response is intentionally generic to avoid revealing registered addresses.
- `POST /api/auth/reset-password` accepts `{ "email": "...", "otp": "123456", "newPassword": "..." }`. OTPs expire after `PASSWORD_RESET_OTP_MINUTES` (10 minutes by default), are single-use, and allow at most five attempts.
- All API requests other than auth and actuator endpoints require `Authorization: Bearer <token>` at the Gateway.
- `/api/admin/**` requires ADMIN.
- `/api/farmer/**` requires FARMER.
- A valid token with the wrong role receives 403; missing/invalid/expired tokens receive 401.

### Promote a first administrator

Register a normal account, then use the PostgreSQL SQL editor to promote it. The current user table is named `users`:

```sql
UPDATE users SET role = 'ADMIN' WHERE username = 'your_admin_username';
```

Sign in again after promotion to receive a JWT containing the updated role. Do not expose an admin-promotion endpoint to public registration.

**Authorization boundary note:** the Gateway enforces JWT validity and the `/api/admin/**` and `/api/farmer/**` namespaces. Existing domain endpoints such as `/api/farms/**` have not all been converted to ownership-aware authorization. Before production, add service-side authorization and verify every `farmerId` against the authenticated principal; never trust a farmer ID supplied by the browser. Gateway identity headers (`X-Auth-Username`, `X-Auth-Role`) are set only after JWT validation, but services should still be protected from direct external access (private network/firewall) or independently validate tokens.

## Run frontend directly on the host

```bash
cd frontend
npm install
```

Copy `.env.example` to `.env` if you need a different API base URL. Then:

```bash
npm run dev
```

Open `http://localhost:5173`. Register a farmer or sign in with a username or email. The UI includes farm CRUD, sensor and reading entry, crop and weather observations, irrigation advice, telemetry, groundwater lookup, and the password-reset OTP flow.

## Deploy the frontend preview to Netlify

The root `netlify.toml` configures the `frontend` directory, Node.js 22, `npm ci && npm run build`, the `dist` publish directory, and SPA route fallback. In Netlify, import the GitHub repository `Mahesh2530/Smart-Agriculture-Precision` and deploy its `main` branch.

This deployment is frontend-only: Netlify does not run the Java microservices. Without a public API, sign-in and data operations show a clear backend-not-connected message. Once the backend is hosted, add `VITE_API_BASE_URL` to the Netlify site's build environment (the public API Gateway URL, with no trailing slash), redeploy, and configure the Gateway's `FRONTEND_ORIGIN` to the Netlify site origin. Do not put credentials in frontend environment variables; Vite variables are included in browser-visible build output.

## Actuator endpoints

Examples: `http://localhost:8080/actuator/health`, `http://localhost:8088/actuator/info`. An empty `/actuator/info` response means no info metadata has been configured for that service; it is not itself a health failure.

## Important limitations

- Groundwater API integration is a live proxy, not a locally cached database. Availability, resource schema and geographic coverage depend on the government API.
- Groundwater depth by itself is not enough to recommend a crop. A reliable recommendation needs crop water demand, soil, rainfall, season, irrigation availability and local agronomic guidance. Treat output as decision support, not a guaranteed recommendation.
- Domain services are intended to be reached through the Gateway on a private network; ownership-aware authorization is not complete for every domain endpoint. Do not expose service ports or use this stack with real data until service-side authorization and deployment security have been reviewed.
- Docker Compose provides a local demo stack only. No cloud environment or public deployment URL is configured. Validate all services, credentials, API fields and authorization before any deployment; the project has not been certified as production-ready.
