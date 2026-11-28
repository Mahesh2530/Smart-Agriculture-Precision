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

## Configuration

Create the PostgreSQL database `smart_agriculture`. Configure environment variables in your terminal or each STS Run Configuration:

```text
AGRI_DB_URL=jdbc:postgresql://localhost:5432/smart_agriculture
AGRI_DB_USERNAME=postgres
AGRI_DB_PASSWORD=<your PostgreSQL password>
EUREKA_URL=http://localhost:8761/eureka/
JWT_SECRET=<random secret of at least 32 bytes>
GROUNDWATER_API_URL=https://nwdp.nwic.gov.in/api/3/action/datastore_search
GROUNDWATER_RESOURCE_ID=6eccf59d-0600-43db-a47f-e624bc103e9c
```

`AGRI_DB_PASSWORD` must be the same password that works for your local PostgreSQL user. Do not commit real passwords or JWT secrets. The project has local-development fallbacks in existing service properties; set the environment variables for your machine rather than relying on those fallbacks in deployment.

## Run backend services

Import the root `pom.xml` into STS as an existing Maven project. Start services in this order:

1. `EurekaServerApplication` (8761)
2. `AuthenticationServiceApplication` (8080)
3. `ApiGatewayApplication` (8000)
4. The other services (Farm, Sensor, Weather, Crop, Irrigation, Analytics, Telemetry, Groundwater)

The new Groundwater service is registered in Eureka as `GROUNDWATER-SERVICE` on port 8088. It proxies the National Water Data Portal CKAN datastore search API. Test it through the gateway after login:

```http
GET http://localhost:8000/api/groundwater/readings?state=Andhra%20Pradesh&district=ANANTAPUR&limit=100
Authorization: Bearer <JWT>
```

The user-provided dataset screenshot showed the resource ID `6eccf59d-0600-43db-a47f-e624bc103e9c` and the filters `State` and `District`. Verify the resource ID, actual field names and geographic coverage with the live data publisher; the service reports a 502 if the upstream endpoint is unavailable or returns an unsuccessful response. It does not fabricate groundwater measurements.

## JWT authentication and roles

- `POST /api/auth/register` creates a FARMER account. Public registration intentionally cannot assign ADMIN.
- `POST /api/auth/login` returns `{ "token": "..." }`. The signed JWT includes `sub` (username) and `role` (`ADMIN` or `FARMER`).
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

## Run frontend

```bash
cd frontend
npm install
```

Copy `.env.example` to `.env` if you need a different API base URL. Then:

```bash
npm run dev
```

Open `http://localhost:5173`. Register a farmer or sign in. The UI includes role-aware session display and a groundwater explorer that calls the gateway. The frontend is an initial working shell; farm CRUD, sensor charts, irrigation controls, and full admin management screens remain to be connected to the corresponding service APIs.

## Actuator endpoints

Examples: `http://localhost:8080/actuator/health`, `http://localhost:8088/actuator/info`. An empty `/actuator/info` response means no info metadata has been configured for that service; it is not itself a health failure.

## Important limitations

- Groundwater API integration is a live proxy, not a locally cached historical database. Availability, resource schema and data coverage depend on the government API.
- Groundwater depth by itself is not enough to recommend a crop. A reliable recommendation needs crop water demand, soil, rainfall, season, irrigation availability and local agronomic guidance. Treat output as decision support, not a guaranteed recommendation.
- This ZIP is a source-code integration package. Run it in your own environment and validate all services, credentials, API fields and authorization before deployment. It has not been certified as production-ready.
- Microservices Architecture: Built with Java 17 / Spring Boot using Eureka Server (8761) for discovery and API Gateway (8000) as a central router.
- Security & Roles: JWT authentication (8080) handles user access; default registrations assign the FARMER role, while ADMIN requires explicit database updates.
- Groundwater Proxy: GROUNDWATER-SERVICE (8088) proxies live data from the National Water Data Portal CKAN API without storing synthetic fallback data.
- Database & Config: Uses PostgreSQL (smart_agriculture) and requires explicit configuration for database credentials and a 32-byte JWT_SECRET.
- Frontend State: Built with React + Vite (5173), currently functioning as an initial dashboard shell while API integrations for full CRUD operations are being completed.
