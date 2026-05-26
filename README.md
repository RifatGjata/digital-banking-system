# Digital Banking System

A full-stack digital banking platform built with Spring Boot and vanilla JS. Features JWT authentication, role-based access control, money transfers, transaction history, and an automated fraud detection engine.

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Framework | Spring Boot 3.2.5 |
| Language | Java 21 |
| Database | PostgreSQL |
| ORM | Spring Data JPA / Hibernate |
| Auth | Spring Security + JWT (jjwt 0.12.3) |
| Validation | Jakarta Validation |
| Build | Maven |
| Frontend | Bootstrap 5 + vanilla JS |
| Containerization | Docker / Docker Compose |

---

## Features

- **JWT Auth** — Register, login, refresh token (access + refresh token strategy)
- **Role System** — `ADMIN` and `USER` roles with method-level security (`@PreAuthorize`)
- **Accounts** — Create CHECKING or SAVINGS accounts per user
- **Money Transfers** — Transfer between accounts with optimistic locking (`@Version`) to prevent race conditions
- **Deposits & Withdrawals** — Full ledger operations with BigDecimal precision
- **Transaction History** — Paginated history per account or system-wide (admin)
- **Fraud Detection** — Automated rule-based engine:
  - Large transaction threshold (default $10,000)
  - Rapid transactions (5+ in 60 minutes)
  - Repeated recipient (3+ transfers to same account in 24 hours)
- **Admin Dashboard** — Stats, user management, fraud alert resolution
- **Structured Logging** — SLF4J + Logback to file and console
- **Input Validation** — `@Valid` on all request bodies with field-level error messages
- **Error Handling** — Global `@RestControllerAdvice` with consistent JSON error format

---

## Project Structure

```
src/main/java/com/banking/
├── config/          # SecurityConfig, ApplicationConfig, DataInitializer
├── controller/      # AuthController, AccountController, TransactionController,
│                    #   UserController, AdminController
├── dto/
│   ├── request/     # RegisterRequest, LoginRequest, TransferRequest, ...
│   └── response/    # ApiResponse, AuthResponse, PageResponse, ...
├── entity/          # User, Account, Transaction, FraudAlert
├── enums/           # Role, AccountType, TransactionType, TransactionStatus, AlertType
├── exception/       # GlobalExceptionHandler + custom exceptions
├── repository/      # JPA repositories with custom JPQL queries
├── security/        # JwtService, JwtAuthFilter, UserDetailsServiceImpl
└── service/         # AuthService, AccountService, TransactionService,
                     #   TransactionService, FraudDetectionService, UserService
```

---

## Quick Start

### 1. Prerequisites

- Java 21+
- Docker & Docker Compose (or a running PostgreSQL instance)

### 2. Run with Docker Compose

```bash
git clone https://github.com/YOUR_USERNAME/digital-banking-system.git
cd digital-banking-system
docker-compose up -d
```

This starts PostgreSQL and the Spring Boot app on `http://localhost:8080`.

### 3. Run locally (PostgreSQL required)

```bash
# Start PostgreSQL
docker run -d -p 5432:5432 -e POSTGRES_DB=banking_db -e POSTGRES_PASSWORD=postgres postgres:15

# Run the app
./mvnw spring-boot:run
```

### Default Admin Account

On first start, a default admin is created automatically:

| Field | Value |
|-------|-------|
| Email | `admin@banking.com` |
| Password | `Admin@123` |

---

## API Reference

Base URL: `http://localhost:8080`

All protected endpoints require: `Authorization: Bearer <access_token>`

### Auth — `/v1/auth`

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/register` | No | Register a new user |
| POST | `/login` | No | Login, get JWT tokens |
| POST | `/refresh-token` | No | Refresh access token |

**Register body:**
```json
{
  "firstName": "Jane",
  "lastName": "Doe",
  "email": "jane@example.com",
  "password": "Password@1",
  "phoneNumber": "+1234567890"
}
```

**Login response:**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "eyJ...",
    "tokenType": "Bearer",
    "user": { "id": "...", "email": "jane@example.com", "role": "USER" }
  }
}
```

### Accounts — `/v1/accounts`

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/` | Create a new account |
| GET | `/` | Get all my accounts |
| GET | `/{accountNumber}` | Get specific account |
| PATCH | `/{accountNumber}/deactivate` | Deactivate account |

### Transactions — `/v1/transactions`

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/transfer` | Transfer between accounts |
| POST | `/deposit` | Deposit funds |
| POST | `/withdraw` | Withdraw funds |
| GET | `/account/{accountNumber}` | Paginated transaction history |
| GET | `/{reference}` | Get transaction by reference |

**Transfer body:**
```json
{
  "fromAccountNumber": "ACC0000000001",
  "toAccountNumber": "ACC0000000002",
  "amount": 250.00,
  "description": "Rent payment"
}
```

### User — `/v1/users`

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/me` | Get current user profile |
| PUT | `/me` | Update profile |

### Admin — `/v1/admin` (ADMIN role required)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/stats` | Platform statistics |
| GET | `/users` | All users (paginated) |
| GET | `/users/{id}` | Get user by ID |
| PATCH | `/users/{id}/enable` | Enable user |
| PATCH | `/users/{id}/disable` | Disable user |
| GET | `/transactions` | All transactions (paginated) |
| GET | `/fraud-alerts` | All fraud alerts |
| PATCH | `/fraud-alerts/{id}/resolve` | Resolve a fraud alert |
| PATCH | `/accounts/{accountNumber}/deactivate` | Force-deactivate account |

---

## Fraud Detection

The `FraudDetectionService` runs asynchronously after every transaction and evaluates three rules:

| Rule | Default Threshold | Alert Type |
|------|-------------------|------------|
| Large transaction | >= $10,000 | `LARGE_TRANSACTION` |
| Rapid transactions | 5+ in 60 min | `RAPID_TRANSACTIONS` |
| Repeated recipient | 3+ in 24 hours | `REPEATED_RECIPIENT` |

All thresholds are configurable via `application.yml`:

```yaml
fraud:
  detection:
    large-transaction-threshold: 10000.00
    rapid-transaction-count: 5
    rapid-transaction-window-minutes: 60
```

---

## Error Response Format

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Insufficient funds. Balance: $50.00, Required: $200.00",
  "path": "/api/v1/transactions/transfer",
  "timestamp": "2026-01-15T10:30:00"
}
```

Validation errors include per-field details:
```json
{
  "status": 400,
  "error": "Validation Failed",
  "message": "Input validation failed",
  "fieldErrors": {
    "email": "Invalid email format",
    "password": "Password must contain uppercase, lowercase, digit, and special character"
  }
}
```

---

## Security Design

- Stateless JWT — no session state on the server
- Passwords hashed with BCrypt (cost factor 12)
- `@Version` optimistic locking on `Account` prevents concurrent balance corruption
- `@PreAuthorize("hasRole('ADMIN')")` on all admin endpoints
- CORS configured via `CorsConfigurationSource` bean

---

## Running Tests

```bash
./mvnw test
```

---

## Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `postgres` | Database password |
| `JWT_SECRET` | (see yml) | Base64 HMAC-SHA256 key (min 256-bit) |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/banking_db` | JDBC URL |

---

## License

MIT
