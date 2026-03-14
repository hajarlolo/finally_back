# Subscription Management Backend

Spring Boot backend for managing clients, technologies, subscription plans, subscriptions, users/roles/permissions, and audit history.

## 1. Project Summary

This backend provides:

- JWT authentication and stateless security
- Role and permission based authorization (`@PreAuthorize`)
- Full CRUD for users, clients, technologies, plans, and subscriptions
- User self-service endpoints (profile, password, current subscription, subscription history)
- Audit logging with PDF/Excel export
- Client export (PDF/Excel)
- Automated background monitoring of expiring offers/subscriptions
- Asynchronous API notifications to technology providers when subscriptions are created
- Swagger/OpenAPI documentation

## 2. Main Features

### 2.1 Authentication and Security

- `POST /api/auth/register` for registration
- `POST /api/auth/login` for authentication and JWT retrieval
- Stateless Spring Security with JWT filter
- BCrypt password encoding
- CORS configured through `urls` property
- Method-level authorization with granular authorities, such as:
	- `user:read`, `user:create`, `user:edit`, `user:delete`
	- `client:read`, `client:create`, `client:edit`, `client:delete`
	- `technology:read`, `technology:create`, `technology:edit`, `technology:delete`
	- `subscription:read`, `subscription:create`, `subscription:edit`, `subscription:delete`
	- `offer:read`, `offer:create`, `offer:edit`, `offer:delete`
	- `profile:read`, `profile:edit`, `dashboard:read`, `audit:read`, `history:read`

### 2.2 User and Role Management

- User profile endpoints:
	- `GET /api/users/profile`
	- `PUT /api/users/profile`
	- `POST /api/users/updatepass`
- Admin user management:
	- `GET /api/users`
	- `GET /api/users/{id}`
	- `POST /api/users`
	- `PUT /api/users/{id}`
	- `DELETE /api/users/{id}`
- Role administration (Admin):
	- `GET /api/roles`
	- `GET /api/roles/permissions`
	- `POST /api/roles`
	- `PUT /api/roles/{id}`
	- `DELETE /api/roles/{id}`

### 2.3 Client Management

- CRUD clients:
	- `GET /api/clients`
	- `GET /api/clients/{id}`
	- `POST /api/clients`
	- `PUT /api/clients/{id}`
	- `DELETE /api/clients/{id}`
- Active clients endpoint for subscription workflows:
	- `GET /api/clients/active`
- Export clients:
	- `GET /api/clients/export/pdf`
	- `GET /api/clients/export/excel`
<!-- 	- `GET /api/clients/export?format=pdf|excel`
 -->
### 2.4 Technology Management

- CRUD technologies:
	- `GET /api/technologies`
	- `GET /api/technologies/{id}`
	- `POST /api/technologies`
	- `PUT /api/technologies/{id}`
	- `DELETE /api/technologies/{id}`
- Availability toggle:
	- `PATCH /api/technologies/{id}/status?disponible=true|false`

### 2.5 Subscription and Plan Management

- Plan (offer) endpoints:
	- `GET /api/subscriptions/plans`
	- `GET /api/subscriptions/plans/{id}`
	- `POST /api/subscriptions/plans`
	- `PUT /api/subscriptions/plans/{id}`
	- `PATCH /api/subscriptions/plans/{id}/status?active=true|false`
	- `DELETE /api/subscriptions/plans/{id}`
- User subscription endpoints:
	- `GET /api/subscriptions/current`
	- `GET /api/subscriptions/history`
	- `POST /api/subscriptions/subscribe`
	- `PUT /api/subscriptions/{id}/renew`
	- `PUT /api/subscriptions/{id}/cancel`
- Admin subscription endpoints:
	- `GET /api/subscriptions`
	- `GET /api/subscriptions/{id}`
	- `POST /api/subscriptions`
	- `PUT /api/subscriptions/{id}`
	- `DELETE /api/subscriptions/{id}`
	- `GET /api/subscriptions/stats`

### 2.6 Audit and Compliance

- Centralized audit logging for insert/update/delete operations
- Audit metadata includes actor, role, action, and entity snapshots/diff
- Audit endpoints (Admin):
	- `GET /api/audit`
	- `GET /api/audit/{type}/{id}`
	- `GET /api/audit/export/pdf`
	- `GET /api/audit/export/excel`

### 2.7 Automated Monitoring and Notifications

- Dedicated background thread (`SubscriptionMonitorThread`) started on application boot
- Monitors expiring offers/subscriptions on a scheduled cycle
- Exports expiring subscriptions summary JSON for operational tracking
- Sends notifications to technology APIs for expiring offers via service methods
- Additional async notification flow when creating subscriptions:
	- `TechnologyNotificationService` builds notification payloads
	- `TechnologyNotificationThread` sends HTTP POST requests per technology API
	- Uses thread pool (`Executors.newFixedThreadPool(5)`) and non-blocking behavior

## 3. Important Points 

- Security is not only role-based; it is permission-based at endpoint level.
- Auditability is built in: data change logs and export capabilities are included.
- Operational automation is included: background monitoring and notification flows are implemented.
- Integration-ready design: each technology can expose an API URL to receive client/subscription payloads.
- Exports are available for business reporting (clients and audit logs in PDF/Excel).

## 4. Technology Stack

- Java 17
- Spring Boot 3.5.10
- Spring Web, Spring Data JPA, Spring Security, Validation
- JWT (`jjwt`)
- MySQL
- Swagger/OpenAPI (`springdoc-openapi`)
- Lombok
- OpenPDF and Apache POI (exports)
- Maven

## 5. Default Bootstrap Data

On startup, initializer logic creates (if missing):

- System permissions
- `ADMIN` role with broad permissions
- Default admin user:
	- Email: `admin@test.com`
	- Password: `admin123`
- Initial technologies and plans when tables are empty

## 6. API Documentation

- Swagger UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`

Important:

- Swagger is enabled only in `dev` profile.
- In non-dev profiles (and by default), Swagger/OpenAPI endpoints are disabled.

## 7. Run Instructions

### 7.1 Local Run

```bash
./mvnw spring-boot:run
```

### 7.2 Build Artifact

```bash
./mvnw clean package
```

WAR packaging is enabled in `pom.xml`.

### 7.3 Docker

```bash
docker build -t subscription-backend .
docker run -p 8085:8085 subscription-backend
```

## 8. Configuration Notes

- Main config file: `src/main/resources/application.properties`
- Key settings:
	- `server.port`
	- `spring.datasource.*`
	- `jwt.secret`, `jwt.expiration`
	- `urls` (allowed CORS origins)
	- `springdoc.*`

Production recommendation:

- Move secrets (DB/JWT/mail) to environment variables or a secure secret manager.

## 9. Project Structure (High Level)

- `src/main/java/.../controller` -> REST API endpoints
- `src/main/java/.../service` -> business logic
- `src/main/java/.../repository` -> persistence layer
- `src/main/java/.../model` -> entities, DTOs, enums
- `src/main/java/.../config` -> security, CORS, initialization
- `src/main/java/.../thread` -> monitoring and async notification threads
- `src/main/java/.../scheduler` -> scheduled job definitions

## 10. Current Scope and Strength

This backend already covers core enterprise needs for subscription operations:

- secure authentication and authorization
- complete administration modules
- traceable changes with audit exports
- automation for expiring subscriptions/offers
- readiness for third-party technology API integration
