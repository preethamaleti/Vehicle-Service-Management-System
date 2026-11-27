# Vehicle Service Management System: Enterprise Spring Boot & PostgreSQL Backend

The Vehicle Service Management System is an enterprise-grade RESTful backend platform engineered with Spring Boot 3.3.1, Java 21, and PostgreSQL. It delivers automated automotive service scheduling, fleet/customer vehicle lifecycle tracking, technician workflow management, and operational analytics governed by Role-Based Access Control (RBAC) and JSON Web Token (JWT) stateless security.

---

## Architectural Overview

The system is organized into a clean layered architecture separating HTTP transport controllers, business service delegates, JPA repository abstractions, and Spring Security filters.

```mermaid
flowchart TD
    Client([Web Client / Mobile App / Postman]) --> SecurityFilter[Spring Security Filter Chain]
    
    subgraph Security Layer
        SecurityFilter --> JwtFilter[JwtAuthenticationFilter]
        JwtFilter --> TokenProvider[JwtTokenProvider]
        JwtFilter --> UserDetailsService[UserDetailsServiceImpl]
        UserDetailsService <--> UserRepo[(User Database Table)]
    end

    subgraph Service & Controller Tier
        SecurityFilter -->|Authorized Request| Controllers[REST Controllers]
        Controllers -->|DTO Mapping| ServiceLayer[Business Service Layer]
        ServiceLayer --> EntityMapper[Entity Mapper]
        ServiceLayer --> Repositories[Spring Data JPA Repositories]
    end

    subgraph Persistence Layer
        Repositories <--> PostgreSQL[(PostgreSQL Database)]
    end

    subgraph Observability & Docs
        Controllers --> Swagger[Springdoc OpenAPI 3 / Swagger UI]
    end
```

---

## Role-Based Access Control (RBAC) Model

The application enforces fine-grained method security using Spring Security authorities:

| Role | Scope of Authority | Permitted Operations |
|---|---|---|
| `ROLE_CUSTOMER` | Vehicle Owners | Register and manage owned vehicles; schedule service booking slots; track active repairs; view historical service invoices. |
| `ROLE_MECHANIC` | Service Technicians | Inspect assigned vehicle service queues; update diagnostic job progress (`IN_PROGRESS`); record repair remarks; finalize work orders and submit cost totals. |
| `ROLE_ADMIN` | Service Center Executives | Full platform governance; manage mechanics; configure service packages; register physical garage centers; inspect executive KPI analytics. |

---

## Domain Model and Entity Relationships

```mermaid
erDiagram
    USERS {
        Long id PK
        String name
        String email UK
        String password
        String role
    }
    CUSTOMER {
        Long id PK
        Long user_id FK
        String phone
        String address
    }
    MECHANIC {
        Long id PK
        Long user_id FK
        String specialization
        Integer experience
    }
    VEHICLE {
        Long id PK
        Long customer_id FK
        String brand
        String model
        Integer year
        String registration_no UK
        String fuel_type
        String vin UK
    }
    SERVICE_TYPE {
        Long id PK
        String name UK
        String description
        Double price
    }
    SERVICE_CENTER {
        Long id PK
        String name
        String address
        String phone
    }
    SERVICE_BOOKING {
        Long id PK
        Long vehicle_id FK
        Long customer_id FK
        Long mechanic_id FK
        Long service_type_id FK
        LocalDateTime booking_date
        String status
    }
    SERVICE_HISTORY {
        Long id PK
        Long booking_id FK
        String remarks
        Double cost
        LocalDate completed_date
    }

    USERS ||--o| CUSTOMER : "maps to"
    USERS ||--o| MECHANIC : "maps to"
    CUSTOMER ||--o{ VEHICLE : "owns"
    CUSTOMER ||--o{ SERVICE_BOOKING : "schedules"
    VEHICLE ||--o{ SERVICE_BOOKING : "undergoes"
    MECHANIC ||--o{ SERVICE_BOOKING : "services"
    SERVICE_TYPE ||--o{ SERVICE_BOOKING : "categorizes"
    SERVICE_BOOKING ||--o| SERVICE_HISTORY : "culminates in"
```

---

## Technology Stack

- **Application Framework**: Spring Boot 3.3.1
- **Language & Runtime**: Java 21 (Eclipse Temurin)
- **Database Engine**: PostgreSQL 15 (Production & Docker), H2 In-Memory (Test Suite)
- **Persistence Layer**: Spring Data JPA, Hibernate 6.x
- **Security & Tokens**: Spring Security 6.x, `jjwt` (Java JWT API, 256-bit HMAC SHA algorithms), BCrypt password hashing
- **Data Validation**: Jakarta Bean Validation (`spring-boot-starter-validation`)
- **API Documentation**: OpenAPI 3 / Swagger UI via `springdoc-openapi-starter-webmvc-ui`
- **Build Automation**: Apache Maven 3.9+
- **Containerization**: Multi-stage Docker build, Docker Compose with health checks

---

## REST API Catalog

All endpoints emit and accept `application/json` payloads unless otherwise specified.

### Authentication Endpoints

| HTTP Method | Route | Access | Description |
|---|---|---|---|
| `POST` | `/auth/register` | Public | Register a new customer profile |
| `POST` | `/auth/login` | Public | Authenticate credentials and receive access + refresh JWTs |
| `POST` | `/auth/refresh` | Public | Generate a new access token using a valid refresh token |

### Customer and Vehicle Management

| HTTP Method | Route | Access | Description |
|---|---|---|---|
| `GET` | `/customers` | `ADMIN` | Retrieve paginated list of customers |
| `GET` | `/customers/{id}` | `ADMIN`, Owner `CUSTOMER` | Retrieve customer profile detail |
| `PUT` | `/customers/{id}` | `ADMIN`, Owner `CUSTOMER` | Update phone and physical address |
| `DELETE` | `/customers/{id}` | `ADMIN` | Remove customer profile |
| `POST` | `/vehicles` | `CUSTOMER` | Register a new vehicle |
| `GET` | `/vehicles` | `ADMIN`, `MECHANIC`, `CUSTOMER` (Own) | Paginated vehicle catalog |
| `GET` | `/vehicles/{id}` | `ADMIN`, `MECHANIC`, Owner `CUSTOMER` | Retrieve vehicle profile |
| `PUT` | `/vehicles/{id}` | `ADMIN`, Owner `CUSTOMER` | Update vehicle attributes |
| `DELETE` | `/vehicles/{id}` | `ADMIN`, Owner `CUSTOMER` | Delete vehicle record |

### Service Workflow and History

| HTTP Method | Route | Access | Description |
|---|---|---|---|
| `POST` | `/services/book` | `CUSTOMER` | Book a service slot |
| `GET` | `/services` | `ADMIN`, Assigned `MECHANIC`, Owner `CUSTOMER` | Retrieve service bookings |
| `PUT` | `/services/{id}` | `ADMIN`, Assigned `MECHANIC`, Owner `CUSTOMER` | Reassign mechanic or modify booking status |
| `DELETE` | `/services/{id}` | `ADMIN`, Owner `CUSTOMER` | Cancel booking slot |
| `POST` | `/services/{id}/complete` | `ADMIN`, Assigned `MECHANIC` | Finalize service, record remarks, and issue invoice |
| `GET` | `/history` | `ADMIN`, Assigned `MECHANIC`, Owner `CUSTOMER` | View completed service archives |
| `GET` | `/history/{vehicleId}` | `ADMIN`, Assigned `MECHANIC`, Owner `CUSTOMER` | View historical service records for a specific vehicle |

### Platform Administration

| HTTP Method | Route | Access | Description |
|---|---|---|---|
| `POST` | `/mechanics` | `ADMIN` | Onboard and register a new mechanic |
| `GET` | `/mechanics` | Authenticated | List all active technicians and specializations |
| `GET` | `/dashboard` | `ADMIN` | Fetch operational KPIs (counts, revenue, statuses) |
| `POST` | `/service-types` | `ADMIN` | Create a new maintenance package |
| `GET` | `/service-types` | Authenticated | List available maintenance packages |
| `POST` | `/service-centers` | `ADMIN` | Register a physical service location |
| `GET` | `/service-centers` | Authenticated | List operational garage locations |

---

## Authentication and Token Life-Cycle

1. **User Authentication**:
   ```http
   POST /auth/login
   Content-Type: application/json

   {
     "email": "customer@domain.com",
     "password": "SecurePassword123"
   }
   ```
   **Response (`200 OK`):**
   ```json
   {
     "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
     "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
     "tokenType": "Bearer",
     "expiresIn": 86400000,
     "role": "ROLE_CUSTOMER"
   }
   ```
2. **Authorizing Subsequent Requests**:
   Provide the issued token inside the standard HTTP Authorization header:
   ```text
   Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
   ```
3. **Token Lifespans**:
   - Access Token: 24 Hours (`86,400,000 ms`)
   - Refresh Token: 7 Days (`604,800,000 ms`)

---

## Error Response Specification

Exceptions are intercepted by `GlobalExceptionHandler` and serialized into standard JSON responses:

```json
{
  "timestamp": "2026-11-27T18:45:00.000+00:00",
  "status": 404,
  "error": "Not Found",
  "message": "Vehicle not found with ID: 42",
  "path": "/vehicles/42"
}
```

Common status codes:
- `400 Bad Request`: Payload validation failures or malformed attributes.
- `401 Unauthorized`: Missing, expired, or invalid JWT signature.
- `403 Forbidden`: Authenticated identity lacks required RBAC authority.
- `404 Not Found`: Target entity identifier does not exist.
- `409 Conflict`: Unique constraint violation (e.g., duplicate email, registration number, or VIN).

---

## Repository Structure

```text
Vehicle-Service-Management-System/
|-- postman/
|   `-- collection.json              # Pre-configured Postman API collection
|-- src/
|   |-- main/
|   |   |-- java/com/system/vehicle/
|   |   |   |-- config/              # OpenApiConfig, SecurityConfig, DataInitializer
|   |   |   |-- controller/          # REST route handlers
|   |   |   |-- dto/                 # Request and Response transfer objects
|   |   |   |-- entity/              # Hibernate JPA entity mappings
|   |   |   |-- exception/           # Custom exceptions and GlobalExceptionHandler
|   |   |   |-- mapper/              # DTO-entity conversion logic
|   |   |   |-- repository/          # Spring Data JPA database interfaces
|   |   |   |-- security/            # JWT provider, filter, and user details services
|   |   |   |-- service/             # Business workflow implementation services
|   |   |   `-- VehicleServiceApplication.java # Spring Boot entry point
|   |   `-- resources/
|   |       `-- application.yml      # Database settings, JWT parameters, Swagger paths
|   `-- test/
|       |-- java/com/system/vehicle/ # Unit and integration test suites
|       `-- resources/               # Test configuration profiles (H2 database)
|-- Dockerfile                       # Multi-stage Eclipse Temurin container build
|-- docker-compose.yml               # PostgreSQL + Application multi-container setup
|-- pom.xml                          # Maven build specification and dependencies
`-- README.md                        # Project documentation
```

---

## Installation and Deployment Guide

### Option 1: Docker Compose (Recommended)

1. Clone the repository:
   ```bash
   git clone https://github.com/preethamaleti/Vehicle-Service-Management-System.git
   cd Vehicle-Service-Management-System
   ```
2. Build and launch services:
   ```bash
   docker compose up --build
   ```
3. Verify connectivity:
   - Application Gateway: `http://localhost:8085`
   - Interactive OpenAPI Docs: `http://localhost:8085/swagger-ui.html`
   - PostgreSQL Port: `5433` (mapped from container `5432`)

---

### Option 2: Local Manual Setup

#### Prerequisites
- Java Development Kit (JDK) 21
- Apache Maven 3.9+
- PostgreSQL 15+ running locally

#### Execution Steps
1. Create a PostgreSQL database named `vehicleservice`:
   ```sql
   CREATE DATABASE vehicleservice;
   ```
2. Configure environment variables (or supply in `src/main/resources/application.yml`):
   ```bash
   export DB_HOST=localhost
   export DB_PORT=5432
   export DB_NAME=vehicleservice
   export DB_USER=postgres
   export DB_PASSWORD=your_postgres_password
   ```
3. Compile and execute:
   ```bash
   mvn clean package -DskipTests
   java -jar target/vehicle-service-management-0.0.1-SNAPSHOT.jar
   ```

---

## Automated Test Execution

The test suite runs against an isolated, in-memory H2 database:

```bash
mvn clean test
```

---

## Postman API Testing

An official API collection is provided at `postman/collection.json`. To use:
1. Open Postman and click **Import**.
2. Select `postman/collection.json`.
3. Configure the environment variable `baseUrl` to `http://localhost:8085` (Docker) or `http://localhost:8080` (Local).
4. Execute the `/auth/login` request; tokens are mapped directly for downstream authenticated requests.

---

## License

This project is licensed under the MIT License.
