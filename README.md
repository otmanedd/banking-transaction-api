# Banking Transaction API 💳

A RESTful banking backend built with **Java 17, Spring Boot, PostgreSQL, Spring Security, and JWT**.

This project provides secure user authentication and banking operations such as account management, deposits, withdrawals, and money transfers.

It demonstrates backend development concepts including layered architecture, REST API design, database persistence, input validation, exception handling, automated testing, and containerization.

## 🚀 Features

### 🔐 Authentication & Security
- User registration and login
- JWT-based authentication
- Protected API endpoints
- Password hashing with BCrypt
- Spring Security integration
- User-specific account access

### 💰 Banking Operations
- Create bank accounts
- Retrieve accounts with pagination
- Retrieve individual accounts
- Deposit money
- Withdraw money
- Transfer money between accounts
- Prevent unauthorized access to other users' accounts
- Validate transaction amounts and account balances

### ⚙️ Backend Features
- RESTful API design
- Layered architecture
- DTO pattern
- Input validation
- Global exception handling
- Transaction management with `@Transactional`
- Spring Data JPA and Hibernate
- Logging with SLF4J
- Unit and integration testing

### 🐳 Docker
- Multi-stage Docker build
- Docker Compose
- PostgreSQL container
- Persistent database volume
- Environment-based configuration

### 📖 API Documentation
- Swagger UI
- OpenAPI documentation

## 🛠️ Technologies

| Technology | Purpose |
|---|---|
| Java 17 | Programming language |
| Spring Boot | Backend framework |
| Spring Security | Authentication and authorization |
| JWT | Token-based authentication |
| Spring Data JPA | Database access |
| Hibernate | ORM |
| PostgreSQL | Relational database |
| Maven | Build and dependency management |
| JUnit 5 | Unit and integration testing |
| Mockito | Mocking |
| Testcontainers | PostgreSQL integration testing |
| Docker | Containerization |
| Docker Compose | Container orchestration |
| Swagger / OpenAPI | API documentation |

## 🏗️ Architecture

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
          PostgreSQL DB
```

### Project Structure

```text
src/main/java/com/otman/bankingtransactionapi/

├── config/
│   ├── SecurityConfig.java
│   ├── JwtAuthenticationFilter.java
│   └── OpenApiConfig.java
│
├── controller/
│   ├── AccountController.java
│   └── AuthController.java
│
├── service/
│   ├── AccountService.java
│   ├── AuthService.java
│   └── JwtService.java
│
├── repository/
│   ├── AccountRepository.java
│   └── UserRepository.java
│
├── entity/
│   ├── Account.java
│   └── User.java
│
├── dto/
│
├── exception/
│
└── BankingTransactionApiApplication.java
```

## ⚙️ Requirements

For local development without Docker:

- Java 17 or newer
- PostgreSQL
- Maven (optional, because the project includes Maven Wrapper)

For Docker:

- Docker Desktop
- Docker Compose

## ▶️ Run with Docker Compose

The easiest way to start the application is with Docker Compose.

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

Generate a JWT secret with:

```bash
openssl rand -base64 32
```

**Important:** Never commit your `.env` file or expose your JWT secret.

### 3. Build and start the containers

```bash
docker compose up --build -d
```

This starts:

- Spring Boot API
- PostgreSQL database

### 4. Check container status

```bash
docker compose ps
```

### 5. Open the API

Application:

```text
http://localhost:8081
```

Swagger UI:

```text
http://localhost:8081/swagger-ui.html
```

### 6. Stop the containers

```bash
docker compose down
```

The PostgreSQL data is stored in a persistent Docker volume.

## 🔧 Run Locally Without Docker

### 1. Configure PostgreSQL

Create a database:

```sql
CREATE DATABASE banking_db;
```

### 2. Set environment variables

Configure the following variables:

```text
PGHOST=localhost
PGPORT=5432
PGDATABASE=banking_db
PGUSER=postgres
PGPASSWORD=your_database_password
JWT_SECRET=your_generated_jwt_secret
```

### 3. Build the project

macOS / Linux:

```bash
./mvnw clean package
```

Windows:

```bash
mvnw.cmd clean package
```

### 4. Start the application

```bash
./mvnw spring-boot:run
```

By default, the application starts on:

```text
http://localhost:8080
```

## 🔐 Authentication API

### Register a user

`POST /auth/register`

Example request:

```json
{
  "username": "otmane",
  "password": "password123"
}
```

### Login

`POST /auth/login`

Example request:

```json
{
  "username": "otmane",
  "password": "password123"
}
```

The response contains a JWT token.

### Access protected endpoints

Include the token in the HTTP Authorization header:

```text
Authorization: Bearer YOUR_JWT_TOKEN
```

## 💳 API Endpoints

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/auth/register` | Register a user |
| POST | `/auth/login` | Authenticate a user |

### Accounts

| Method | Endpoint | Description |
|---|---|---|
| POST | `/accounts` | Create an account |
| GET | `/accounts?page=0&size=10` | Get accounts with pagination |
| GET | `/accounts/{id}` | Get an account by ID |
| POST | `/accounts/deposit` | Deposit money |
| POST | `/accounts/withdraw` | Withdraw money |
| POST | `/accounts/transfer` | Transfer money |

Account endpoints require JWT authentication.

## 🧪 Testing

Run all tests:

```bash
./mvnw clean test
```

The project includes:

- Unit tests using JUnit 5 and Mockito
- Integration tests using Spring Boot and Testcontainers
- PostgreSQL integration testing
- Security tests for authentication and user-specific account access

## 🔒 Security Considerations

The application includes:

- BCrypt password hashing
- JWT signature validation
- Protected account endpoints
- User-specific account access
- Request validation
- Externalized JWT secrets

For a production banking system, additional measures would be required, such as refresh-token management, rate limiting, audit logging, monitoring, and further security hardening.

## 📚 Learning Outcomes

This project demonstrates practical experience with:

- Building REST APIs using Spring Boot
- Implementing JWT authentication with Spring Security
- Working with relational databases and JPA
- Designing layered backend architectures
- Implementing banking transaction logic
- Writing unit and integration tests
- Using Docker and Docker Compose
- Documenting APIs with Swagger / OpenAPI

## 👨‍💻 Author

**Otmane Dyaf**

- GitHub: https://github.com/otmanedd
- LinkedIn: https://www.linkedin.com/in/otmane-dyaf-a1968b15b/