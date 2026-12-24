# Banking Transaction API

A secure RESTful banking backend built with **Java 21, Spring Boot 4, PostgreSQL, Spring Security, and JWT**.

This project demonstrates practical backend engineering through secure authentication, account management, financial transactions, transaction history, database migrations, concurrency control, and automated testing.

## Features

### Authentication & Security
- User registration and login
- JWT-based authentication
- Password hashing with BCrypt
- Protected API endpoints
- User-specific account ownership and access control
- Request validation

### Banking Operations
- Create bank accounts
- Retrieve accounts with pagination
- Retrieve individual accounts
- Deposit money
- Withdraw money
- Transfer money between accounts
- Prevent overdrafts
- Validate transaction amounts and account ownership

### Transaction History
- Persistent transaction records
- Deposit, withdrawal, and transfer tracking
- Paginated transaction history
- Source and target account references
- Chronological transaction retrieval
- Transaction persistence within database transactions

### Reliability & Data Integrity
- Transaction management with `@Transactional`
- Optimistic locking using JPA `@Version`
- Pessimistic locking for safe account transfers
- Consistent account locking order
- Database constraints for transaction integrity
- Centralized exception handling

### Database & Infrastructure
- PostgreSQL persistence
- Flyway database migrations
- Hibernate / Spring Data JPA
- Docker and Docker Compose
- Environment-based configuration
- Multi-stage Docker build

### API Documentation
- Swagger UI
- OpenAPI 3 documentation

## Tech Stack

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot 4 | Backend framework |
| Spring Security | Authentication and authorization |
| JWT | Stateless authentication |
| Spring Data JPA | Data access |
| Hibernate | ORM |
| PostgreSQL | Relational database |
| Flyway | Database migrations |
| Maven | Build and dependency management |
| JUnit 5 | Automated testing |
| Mockito | Unit testing and mocking |
| Testcontainers | PostgreSQL integration testing |
| Docker | Containerization |
| Docker Compose | Container orchestration |
| Swagger / OpenAPI | API documentation |

## Architecture

The application follows a layered architecture:

```text
                 Client
                   |
                   v
           Controller Layer
                   |
                   v
             Service Layer
                   |
                   v
           Repository Layer
                   |
                   v
              PostgreSQL
```

### Project Structure

```text
src/
├── main/
│   ├── java/com/otman/bankingtransactionapi/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/
│   │   ├── entity/
│   │   ├── enums/
│   │   ├── exception/
│   │   ├── repository/
│   │   ├── service/
│   │   └── BankingTransactionApiApplication.java
│   │
│   └── resources/
│       ├── application.properties
│       └── db/migration/
│           ├── V1__create_users_and_accounts.sql
│           ├── V2__add_account_version.sql
│           └── V3__create_transactions.sql
│
└── test/
    └── java/com/otman/bankingtransactionapi/
        ├── controller/
        ├── service/
        └── ...
```
## 📸 API Documentation – Swagger UI

### API Overview
![Swagger API Overview](screenshots/swagger-transactions.png)

### Transaction History
![Swagger Transaction History](screenshots/swagger-transactions-2.png)

## Getting Started

### Requirements

- Java 21
- Docker Desktop
- Docker Compose
- Git

### 1. Clone the repository

```bash
git clone https://github.com/otmanedd/banking-transaction-api.git
cd banking-transaction-api
```

### 2. Configure environment variables

Create a `.env` file in the project root:

```properties
PGPASSWORD=your_database_password
JWT_SECRET=your_generated_jwt_secret
```

Generate a JWT secret:

```bash
openssl rand -base64 32
```

Never commit your `.env` file or expose your secrets.

### 3. Start with Docker Compose

```bash
docker compose up --build -d
```

Check the containers:

```bash
docker compose ps
```

### 4. Access the application

**Application:**

```text
http://localhost:8081
```

**Swagger UI:**

```text
http://localhost:8081/swagger-ui.html
```

**OpenAPI specification:**

```text
http://localhost:8081/v3/api-docs
```

### 5. Stop the application

```bash
docker compose down
```

The PostgreSQL data is stored in a persistent Docker volume.

## Run Locally Without Docker Compose

You need a running PostgreSQL instance.

### 1. Configure the database

Create a database named:

```sql
CREATE DATABASE banking_db;
```

### 2. Configure environment variables

Set the following variables in your environment or `.env` file:

```properties
PGHOST=localhost
PGPORT=5432
PGDATABASE=banking_db
PGUSER=dbtuser
PGPASSWORD=your_database_password
JWT_SECRET=your_generated_jwt_secret
```

### 3. Load environment variables (macOS / Linux)

```bash
set -a
source .env
set +a
```

### 4. Build and test

```bash
./mvnw clean verify
```

### 5. Start the application

```bash
./mvnw spring-boot:run
```

The application runs at:

```text
http://localhost:8080
```

Flyway automatically validates and applies pending database migrations during startup.

## API Endpoints

All account endpoints require JWT authentication.

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/auth/register` | Register a new user |
| POST | `/auth/login` | Authenticate and receive a JWT |

### Accounts

| Method | Endpoint | Description |
|---|---|---|
| POST | `/accounts` | Create a bank account |
| GET | `/accounts?page=0&size=10` | Retrieve accounts with pagination |
| GET | `/accounts/{id}` | Retrieve an account |
| POST | `/accounts/deposit` | Deposit money |
| POST | `/accounts/withdraw` | Withdraw money |
| POST | `/accounts/transfer` | Transfer money |

### Transaction History

| Method | Endpoint | Description |
|---|---|---|
| GET | `/accounts/{id}/transactions?page=0&size=10` | Retrieve paginated transaction history |

### Example: Register

`POST /auth/register`

```json
{
  "username": "testuser",
  "password": "password123"
}
```

### Example: Login

`POST /auth/login`

```json
{
  "username": "testuser",
  "password": "password123"
}
```

The response contains a JWT token.

Use the token in subsequent requests:

```http
Authorization: Bearer YOUR_JWT_TOKEN
```

### Example: Deposit

`POST /accounts/deposit`

```json
{
  "accountId": 1,
  "amount": 100.00
}
```

### Example: Transfer

`POST /accounts/transfer`

```json
{
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 50.00
}
```

### Example: Retrieve Transaction History

`GET /accounts/1/transactions?page=0&size=10`

Example response structure:

```json
{
  "content": [
    {
      "id": 1,
      "transactionType": "DEPOSIT",
      "amount": 100.00,
      "sourceAccountId": null,
      "targetAccountId": 1,
      "createdAt": "2026-12-24T10:30:00"
    }
  ],
  "totalElements": 1,
  "totalPages": 1,
  "size": 10,
  "number": 0
}
```

## Database Migrations

Flyway manages the database schema through versioned SQL migrations.

| Migration | Description |
|---|---|
| V1 | Creates users and accounts tables |
| V2 | Adds optimistic locking version to accounts |
| V3 | Creates the transaction history table |

Hibernate uses schema validation rather than automatically modifying the database schema.

## Testing

Run the complete test suite:

```bash
./mvnw clean verify
```

The project currently passes **56 automated tests**.

Testing includes:

- Unit tests with JUnit 5 and Mockito
- Service-layer tests
- Controller tests
- Authentication and security tests
- PostgreSQL integration tests with Testcontainers
- Account ownership validation
- Concurrent withdrawal scenarios
- Prevention of account overdrafts
- Transaction history persistence

## Security Considerations

Implemented security mechanisms include:

- BCrypt password hashing
- JWT signature validation
- Protected account endpoints
- User-specific account access
- Input validation
- Externalized secrets
- Database transaction management

This is an educational portfolio project, not a production-ready banking system. A real financial application would require additional security controls, compliance measures, monitoring, audit logging, and operational safeguards.

## Key Engineering Concepts Demonstrated

- REST API design
- Layered backend architecture
- Secure authentication and authorization
- Relational database modeling
- Database migrations
- ACID transaction management
- Optimistic and pessimistic locking
- Concurrent request handling
- Automated unit and integration testing
- Containerization and environment configuration


## 📸 API Documentation – Swagger UI

### API Overview

![Swagger API Overview](screenshots/swagger-transactions.png)

### Transaction History

![Swagger Transaction History](screenshots/swagger-transactions-2.png)

## Author

**Otmane Dyaf**

- GitHub: https://github.com/otmanedd
- LinkedIn: https://www.linkedin.com/in/otmane-dyaf-a1968b15b/
