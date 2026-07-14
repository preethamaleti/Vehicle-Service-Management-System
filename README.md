# Vehicle Service Management System

A secure RESTful backend system built with Java, Spring Boot, and PostgreSQL that enables customers to register vehicles, book service appointments, track service history, and allows mechanics and administrators to manage vehicle servicing with Role-Based Access Control (RBAC).

---

## Technical Stack

- **Backend Framework**: Java 17 / 21, Spring Boot 3.3.1
- **Database**: PostgreSQL (Production/Dev), H2 Database (Testing)
- **Security**: Spring Security, JWT (JSON Web Token), BCrypt Password Hashing
- **Object-Relational Mapping (ORM)**: Spring Data JPA, Hibernate
- **API Documentation**: OpenAPI 3 / Swagger UI (`springdoc-openapi`)
- **Containerization**: Docker, Docker Compose
- **Build Tool**: Maven

---

## Directory Structure

```text
com.system.vehicle
├── VehicleServiceApplication.java
├── config
│   ├── OpenApiConfig.java          # Swagger OpenAPI documentation setup
│   └── SecurityConfig.java         # Spring Security and CORS filters
├── controller
│   ├── AuthController.java          # Login, Register, Token Refresh
│   ├── CustomerController.java      # Customer profile management
│   ├── DashboardController.java     # Admin statistics dashboard
│   ├── MechanicController.java      # Mechanic profile controls
│   ├── ServiceBookingController.java# Slot booking & transitions
│   ├── ServiceHistoryController.java# Finished job lists & invoices
│   ├── ServiceCenterController.java # Garage service locations
│   └── ServiceTypeController.java   # Maintenance packages
├── dto
│   └── (Request and Response DTO structures with Bean Validations)
├── entity
│   ├── BookingStatus.java           # PENDING, CONFIRMED, IN_PROGRESS, COMPLETED, CANCELLED
│   ├── Customer.java
│   ├── Mechanic.java
│   ├── Role.java                    # ADMIN, CUSTOMER, MECHANIC
│   ├── ServiceBooking.java
│   ├── ServiceCenter.java
│   ├── ServiceHistory.java
│   ├── ServiceType.java
│   └── User.java
├── exception
│   └── GlobalExceptionHandler.java  # Catch-all advice mapping standard JSON errors
├── mapper
│   └── EntityMapper.java            # Unified Entity-DTO conversions
├── repository
│   └── (JPA Repositories mapped for all schemas)
└── security
    ├── JwtAuthenticationEntryPoint.java  # Custom 401 response format
    ├── JwtAccessDeniedHandler.java       # Custom 403 response format
    ├── JwtAuthenticationFilter.java      # Header JWT extraction filter
    ├── JwtTokenProvider.java             # Token issuance and validation
    └── UserDetailsServiceImpl.java       # Authenticate email from database
```

---

## Database Design & ER Diagram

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

    USERS ||--o| CUSTOMER : "is a"
    USERS ||--o| MECHANIC : "is a"
    CUSTOMER ||--o{ VEHICLE : "owns"
    CUSTOMER ||--o{ SERVICE_BOOKING : "books"
    VEHICLE ||--o{ SERVICE_BOOKING : "undergoes"
    MECHANIC ||--o{ SERVICE_BOOKING : "services"
    SERVICE_TYPE ||--o{ SERVICE_BOOKING : "type of"
    SERVICE_BOOKING ||--o| SERVICE_HISTORY : "results in"
```

---

## REST Endpoints Overview

| HTTP Method | Route | Access Level | Description |
|---|---|---|---|
| **POST** | `/auth/register` | Public | Register a new Customer profile |
| **POST** | `/auth/login` | Public | Authenticate email and password, return JWT |
| **POST** | `/auth/refresh` | Public | Refresh token generation |
| **GET** | `/customers` | `ADMIN` | Get paginated customer records |
| **GET** | `/customers/{id}` | `ADMIN`, Owner `CUSTOMER` | Retrieve customer profile |
| **PUT** | `/customers/{id}` | `ADMIN`, Owner `CUSTOMER` | Update customer phone & address |
| **DELETE**| `/customers/{id}` | `ADMIN` | Deletes customer profile |
| **POST** | `/vehicles` | `CUSTOMER` | Register a new vehicle to account |
| **GET** | `/vehicles` | `ADMIN`, `MECHANIC`, `CUSTOMER` (Own) | List vehicles (Paginated) |
| **GET** | `/vehicles/{id}` | `ADMIN`, `MECHANIC`, Owner `CUSTOMER` | Retrieve vehicle detail |
| **PUT** | `/vehicles/{id}` | `ADMIN`, Owner `CUSTOMER` | Update vehicle detail |
| **DELETE**| `/vehicles/{id}` | `ADMIN`, Owner `CUSTOMER` | Deletes vehicle registry |
| **POST** | `/services/book` | `CUSTOMER` | Schedule a service booking slot |
| **GET** | `/services` | `ADMIN`, `MECHANIC` (Assigned), `CUSTOMER` (Own) | List bookings (Paginated) |
| **PUT** | `/services/{id}` | `ADMIN`, `CUSTOMER` (Cancel), `MECHANIC` (Progress) | Assign mechanics / change status |
| **DELETE**| `/services/{id}` | `ADMIN`, Owner `CUSTOMER` | Cancel booking slot |
| **POST** | `/services/{id}/complete`| `ADMIN`, Assigned `MECHANIC` | Finish job, issue remarks & cost invoice |
| **POST** | `/mechanics` | `ADMIN` | Register a new mechanic account |
| **GET** | `/mechanics` | Authenticated | List all active mechanics |
| **GET** | `/history` | `ADMIN`, `MECHANIC` (Assigned), `CUSTOMER` (Own) | View completed service history |
| **GET** | `/history/{vehicleId}`| `ADMIN`, `MECHANIC`, Owner `CUSTOMER` | View service history for a vehicle |
| **GET** | `/dashboard` | `ADMIN` | Retrieve dashboard KPI metrics |
| **POST** | `/service-types` | `ADMIN` | Configure a service package |
| **GET** | `/service-types` | Authenticated | View configured service packages |
| **POST** | `/service-centers`| `ADMIN` | Add physical garage location |
| **GET** | `/service-centers`| Authenticated | View garage locations |

---

## Security and Authorization Flow

1. **Authentication**: Users submit their `email` and `password` to `/auth/login` to obtain an `accessToken` (Access token validity: 24 Hours) and a `refreshToken` (Refresh token validity: 7 Days).
2. **Access token usage**: Provide the returned token inside the `Authorization: Bearer <accessToken>` header for all protected API calls.
3. **Role-Based Access Control (RBAC)**: Exposes endpoints based on authorities defined on method security rules:
   - `ROLE_CUSTOMER`: Access to book services, view/update their own vehicles, view their own history, and edit their own profiles.
   - `ROLE_MECHANIC`: Access to view assigned bookings, update booking status to `IN_PROGRESS`, add service remarks, and complete services.
   - `ROLE_ADMIN`: Full administrative power including mechanic creations, database package setups, and dashboard stat lookups.

---

## Run & Deploy Instructions

### Prerequisites
- Docker & Docker Compose
- Maven (Optional, for local builds)
- Java 17+ (Optional, for local runs)

### 1. Launch with Docker Compose (Recommended)
This compiles, packages, and spins up the Spring Boot backend and the PostgreSQL database:
```bash
docker compose up --build
```
The app will bind on `http://localhost:8085`.

### 2. Run Locally (Development)
Ensure you have a local PostgreSQL instance running and modify variables inside `src/main/resources/application.yml` or export them:
```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=vehicleservice
export DB_USER=postgres
export DB_PASSWORD=password
```
Package and run:
```bash
mvn clean package
java -jar target/vehicle-service-management-0.0.1-SNAPSHOT.jar
```

### 3. Run Test Suites
To run unit and integration tests locally under the `test` profile (uses an H2 database):
```bash
mvn clean test
```

---

## Documentation and Deliverables

- **Swagger API Docs**: Access interactive OpenAPI documentation at [http://localhost:8085/swagger-ui.html](http://localhost:8085/swagger-ui.html) when the server is running.
- **Postman Collection**: Located at [postman/collection.json](file:///Users/preetham_aleti/Desktop/Projects/Vehicle-Service-Management-System/postman/collection.json) to quickly load and run requests locally.
