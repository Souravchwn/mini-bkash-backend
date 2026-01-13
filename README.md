# Mini bKash Backend

A secure, scalable fintech backend system built with Spring Boot and Java, implementing ledger-first architecture for wallet management and money transfers.

## Features

- **Secure Authentication**: JWT-based authentication with RS256 asymmetric signing
- **Wallet Management**: Digital wallets with immutable currency settings
- **Ledger System**: Double-entry bookkeeping with append-only transaction records
- **Money Operations**: Top-up and wallet-to-wallet transfers with atomicity guarantees
- **API Documentation**: OpenAPI 3.0 specification with Swagger UI
- **Security**: Rate limiting, input validation, and PII encryption
- **Observability**: Structured logging, audit trails, and health monitoring

## Technology Stack

- **Framework**: Spring Boot 3.2.1
- **Database**: PostgreSQL with Flyway migrations
- **Security**: Spring Security with JWT
- **Documentation**: SpringDoc OpenAPI
- **Testing**: JUnit 5, QuickTheories (Property-based testing)
- **Build Tool**: Gradle

## Getting Started

### Prerequisites

- Java 17 or higher
- PostgreSQL 12 or higher
- Redis (for rate limiting)

### Setup

1. Clone the repository
2. Configure database connection in `application.yml`
3. Run database migrations: `./gradlew flywayMigrate`
4. Start the application: `./gradlew bootRun`

### API Documentation

When running in development mode, access Swagger UI at:
`http://localhost:8080/api/v1/swagger-ui.html`

## Architecture

The system follows a layered architecture with clear separation of concerns:

- **Controllers**: REST API endpoints
- **Services**: Business logic and transaction management
- **Repositories**: Data access layer
- **Entities**: JPA domain models
- **Security**: JWT authentication and authorization

## Database Schema

- **users**: User accounts with encrypted PII
- **wallets**: Digital wallets (one per user)
- **ledger_entries**: Immutable transaction records
- **audit_logs**: System audit trail

## Security Features

- RS256 JWT tokens with short expiration
- Account lockout after failed login attempts
- Rate limiting per user and IP
- AES-256 encryption for sensitive data
- TLS 1.3 enforcement
- Comprehensive input validation

## Testing

The project includes both unit tests and property-based tests:

```bash
# Run all tests
./gradlew test

# Run specific test class
./gradlew test --tests "com.minibkash.service.WalletServiceTest"
```

## Configuration

Key configuration properties:

- `spring.security.jwt.*`: JWT signing configuration
- `rate-limiting.*`: Rate limiting settings
- `encryption.aes.key`: AES encryption key
- Database and Redis connection settings

## Development

The project uses:
- Lombok for reducing boilerplate code
- Flyway for database migrations
- TestContainers for integration testing
- QuickTheories for property-based testing

## License

This project is licensed under the MIT License.