# BookLending Microservice

A RESTful library management system for book lending operations, built with Spring Boot.

## Summary

BookLending is a microservice that provides comprehensive library management capabilities including member registration, book catalog management, loan tracking, penalty system, and renewal management. The system supports role-based access control with API key authentication and provides real-time monitoring through Spring Boot Actuator.

### Key Features

- **Member Management**: Register, update, and manage library members with status tracking
- **Book Catalog**: Maintain book inventory with ISBN tracking and availability status
- **Loan Operations**: Checkout, return, and renew books with automatic due date management
- **Penalty System**: Track late returns and enforce library rules
- **Public API**: Read-only access to book catalog for public users
- **Role-Based Access**: Admin, Staff, and Member roles with appropriate permissions
- **API Documentation**: Interactive Swagger UI for API exploration
- **Monitoring**: Health checks, metrics, and observability endpoints

## Project Dependencies

### Core Frameworks
- **Spring Boot 4.0.3** - Main application framework
- **Spring Data JPA** - Data persistence and ORM
- **Spring Security** - Authentication and authorization
- **Spring Validation** - Request validation

### Database
- **PostgreSQL 15** - Primary database
- **Liquibase** - Database migration management
- **H2 Database** - In-memory database for testing

### API Documentation
- **SpringDoc OpenAPI 2.8.4** - Swagger UI and OpenAPI 3.0 specification

### Observability
- **Spring Boot Actuator** - Application monitoring and management
- **Micrometer OTLP** - Metrics collection and export

### Utilities
- **Jackson Databind** - JSON serialization/deserialization
- **Jackson JSR310** - Java 8 date/time support
- **Apache Commons Text** - String manipulation utilities

### Testing
- **Spring Boot Test** - Integration testing support
- **Mockito** - Mocking framework for unit tests
- **Spring Security Test** - Security testing utilities

## How to Run the Application

### Running Locally via Docker Compose

The easiest way to run the application locally is using Docker Compose, which sets up both PostgreSQL and the application.

#### Prerequisites
- Docker and Docker Compose installed
- Ports 8080 and 5432 available

#### Start the Application

```bash
docker-compose up -d
```

This command:
- Starts PostgreSQL 15 database container
- Builds and starts the Spring Boot application
- Configures database connection automatically
- Maps port 8080 (app) and 5432 (database)

#### Verify the Application

```bash
# Check application health
curl http://localhost:8080/manage/health

# Access Swagger UI
# Open browser at: http://localhost:8080/swagger-ui.html
```

#### Stop the Application

```bash
docker-compose down
```

#### Clean Up (Remove Volumes)

```bash
docker-compose down -v
```

### Configuration

The Docker Compose setup includes:
- **PostgreSQL**: Database name `booklending`, user `booklending`, password `booklending`
- **Application**: Runs on port 8080, connects to PostgreSQL via internal network
- **Persistence**: PostgreSQL data persists in Docker volume `postgres_data`

### Alternative: Maven Local Run

If you prefer to run without Docker:

```bash
# Ensure PostgreSQL is running locally with database 'booklending'
./mvnw spring-boot:run
```

Configure database connection in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/booklending
spring.datasource.username=booklending
spring.datasource.password=booklending
```

## How to Test (Development)

### Run All Tests

```bash
./mvnw test
```

### Run Specific Test Class

```bash
./mvnw test -Dtest=BookControllerTest
```

### Run with Test Profile

```bash
./mvnw test -Dspring.profiles.active=test
```

### Test Types

#### Unit Tests
- Use pure Mockito with `@ExtendWith(MockitoExtension.class)`
- Test business logic in isolation
- Fast execution, no external dependencies

#### Integration Tests
- Use `@SpringBootTest` with Testcontainers PostgreSQL
- Real database operations with automatic rollback
- Test database constraints and transaction behavior
- Slower but provides production-like testing

### Test Database

Integration tests use Testcontainers with PostgreSQL for realistic testing:
- Database schema created automatically by Hibernate
- Test isolation with `@Transactional` for rollback
- No interference between test methods

### Test Coverage

The project includes comprehensive tests for:
- Controllers: REST API endpoints and request/response handling
- Services: Business logic and validation rules
- Repositories: Database operations and queries
- Integration: End-to-end workflows with real database

## API Documentation

### Swagger UI

Interactive API documentation available at:
```
http://localhost:8080/swagger-ui.html
```

### Actuator Endpoints

Application monitoring and management endpoints:

- **Health Check**: `GET /manage/health`
- **Application Info**: `GET /manage/info`
- **Metrics**: `GET /manage/metrics`
- **Prometheus Metrics**: `GET /manage/prometheus`
- **Environment**: `GET /manage/env`
- **Loggers**: `GET /manage/loggers`

### API Base URL

All REST endpoints use the `/api/v1` prefix:
- Books: `/api/v1/books`
- Members: `/api/v1/members`
- Loans: `/api/v1/loans`
- Public Books: `/api/v1/public/books`

## Database Migrations

Liquibase manages database schema changes:

- **Changelog**: `src/main/resources/database/migrations/master.yaml`
- **Migration Scripts**: `src/main/resources/database/migrations/sql/*.sql`
- **Format**: SQL files with Liquibase changeset comments

## Configuration

### Application Properties

Main configuration file: `src/main/resources/application.properties`

Key configuration sections:
- Database connection and HikariCP pool settings
- JPA/Hibernate ORM configuration
- Liquibase migration settings
- Actuator endpoint exposure
- Business rules (loan period, max loans, etc.)
- API key authentication

### Business Rules

Configurable lending rules:
- `app.rules.loan-period-days`: 14 days
- `app.rules.max-loans-per-member`: 5 books
- `app.rules.renewal-period-days`: 7 days
- `app.rules.max-renewals`: 1 renewal

## Future Plans

- [] Rate Limiting for API endpoints
- [] Caching Mechanism for frequently accessed data
- [] Scheduler for overdue notifications

## Development

### Project Structure

```
src/
├── main/
│   ├── java/
│   │   └── com/booklib/booklending/
│   │       ├── BooklendingApplication.java
│   │       ├── builder/          # Data transformation utilities
│   │       ├── config/           # Configuration classes
│   │       ├── controller/       # REST controllers
│   │       ├── entity/           # JPA entities
│   │       ├── exception/        # Custom exceptions
│   │       ├── model/            # DTOs and enums
│   │       ├── repository/       # Data access layer
│   │       └── service/          # Business logic
│   └── resources/
│       ├── application.properties
│       └── database/
│           └── migrations/       # Liquibase scripts
└── test/
    ├── java/
    │   └── com/booklib/booklending/
    │       ├── controller/       # Controller tests
    │       └── service/          # Service tests
    └── resources/
        └── application-test.properties
```

### Java Version

- **Java 25** required
- **Maven Wrapper** included for dependency management

### Build

```bash
# Build without tests
./mvnw clean package -DskipTests

# Build with tests
./mvnw clean package
```

## License

This project is licensed under the terms specified in the project license file.