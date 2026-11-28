# Repair notes

## Consolidated and corrected

- Consolidated the working analytics implementation into `analytics-service` and removed the duplicate placeholder/alternate module.
- Consolidated the working irrigation implementation into `irrigation-service` and removed the duplicate placeholder/alternate module.
- Standardized all Spring Boot services on Spring Boot 3.5.16 and Spring Cloud 2025.0.0.
- Assigned unique service ports: analytics 8086 and telemetry 8087; sensor remains 8082.
- Added the telemetry route to the API Gateway.
- Unified local PostgreSQL configuration across data services using `AGRI_DB_URL`, `AGRI_DB_USERNAME`, and `AGRI_DB_PASSWORD`.
- Moved the shared JWT signing secret to `JWT_SECRET`; auth and gateway read the same variable.
- Removed JWT/header/stack-trace logging from the gateway filter.
- Public registration can no longer choose its own role; new public accounts are assigned `FARMER`.
- Added request validation for core farm, crop, sensor, weather, and telemetry payloads.
- Improved not-found and invalid-input responses.
- Irrigation recommendation generation now rejects missing or invalid moisture/rainfall inputs instead of silently treating missing moisture as zero.
- Analytics dashboard/summary now returns per-section availability information when a downstream service fails.
- Added H2 test configuration so JPA context tests do not require a running PostgreSQL server.
- Added a root Maven reactor, root Maven wrapper, `.env.example`, `.gitignore`, and setup instructions.

## Important limitations to resolve before production

- Farm ownership/tenant authorization is not yet enforced across every service endpoint. The current JWT contains username and role, while farm records use a numeric `farmerId`; a verified identity-to-farm ownership design is required before exposing this system to multiple farmers.
- The irrigation water amount remains the original simple heuristic (`moisture deficit * 10`). It is not a validated agronomic water-volume model and must be calibrated against crop, soil, field area, and units before operational use.
- Telemetry still uses `fieldId`, while the sensor/farm services use `farmId`. It is routed through the gateway but is not merged into analytics because silently treating field IDs as farm IDs would risk incorrect data association.
- The project contains no monsoon-onset, rainfall-break, groundwater-level forecasting, or ML crop recommendation model. These were intentionally left out of this repair pass.
- Schema creation still uses Hibernate `ddl-auto=update` for development. Use database migrations before production.

## Verification status

- All Maven POM files were parsed as XML successfully.
- Service ports and application names were checked for duplicates.
- A Maven build/test run could not be completed in the editing environment because Maven was not installed and the Maven Wrapper could not download its distribution (network fetch unavailable). Run `mvnw.cmd clean verify` on Windows or `./mvnw clean verify` on Linux/macOS with network access to resolve dependencies.
