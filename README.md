# Cash Flow Manager

Cash Flow Manager is a Java backend project for account authentication and personal cash-flow tracking. It is organized as two independently buildable Spring Boot services in one repository: `Auth` and `Finances`.

## Services

| Service | Responsibility | Interface | Compose address |
| --- | --- | --- | --- |
| `Auth` | User registration and login, Google OAuth2 login, JWT issuance/refresh, user information, and balance updates from movement events. | REST over HTTP | `http://localhost:8080` |
| `Finances` | Financial movement creation and monthly queries, including movement validation and persistence. | gRPC | `localhost:9090` |

Both services use Java 17. `Auth` and `Finances` have separate Maven projects and Dockerfiles; there is no root Maven aggregator.

## Architecture and communication

Each service separates its `domain`, `application`, and `infrastructure` code. Application use cases depend on ports, while REST/gRPC, persistence, security, and messaging integrations are implemented in infrastructure adapters.

The main movement flow is:

1. A user registers or logs in through `Auth` and receives an access token and a refresh token.
2. The client calls `Finances` with the access token in gRPC `authorization` metadata as `Bearer <token>`. `Finances` validates the JWT and uses its subject as the movement's user ID.
3. `Finances` saves the movement and a movement-confirmation outbox record in the same transaction.
4. The outbox processor checks for pending records every five seconds by default, publishes up to 100 records per poll to Kafka, and marks successful publications.
5. `Auth` consumes the event and updates the user's balance. It records processed movement IDs so a repeated event does not apply the balance change twice.

The producer and consumer use the Kafka topic `movement.confirmation`. The event JSON contract contains `movementType`, `amount`, and `userId`; the Kafka key is the movement ID.

## Repository layout

```text
Auth/       Authentication and user service (REST)
Finances/   Financial movement service (gRPC)
postman/    Postman collections and environment for both services
docker-compose.yml
```

The two service directories can be built and tested separately. The shared Docker Compose setup runs MySQL, Kafka, Redis, and both services for local development.

## Requirements

- Docker Engine with the Docker Compose plugin
- Java 17 and Maven if running a service outside Docker (the service Maven wrappers are included)
- RSA JWT key pair and Google OAuth client credentials for the related authentication features

## Configuration

Docker Compose reads a `.env` file from the repository root. Create it locally; it is ignored by Git and must not be committed. Set the following variables:

| Variable | Purpose |
| --- | --- |
| `MYSQL_ROOT_PASSWORD` | MySQL root password |
| `MYSQL_DATABASE` | Database created by the MySQL container; set this to `cash_flow`, which is the database name in both services' Compose JDBC URLs |
| `MYSQL_USER` | Application database user |
| `MYSQL_PASSWORD` | Application database password |
| `JWT_SECRET_PUBLIC` | Base64-encoded RSA public key in X.509 format; used by both services to validate JWTs |
| `JWT_SECRET_PRIVATE` | Base64-encoded RSA private key in PKCS#8 format; used by `Auth` to sign JWTs |
| `KAFKA_SERVER` | Kafka bootstrap address for the containers; use `kafka:9092` on the Compose network |
| `GOOGLE_CLIENT_ID` | Google OAuth client ID for `Auth` |
| `GOOGLE_CLIENT_SECRET` | Google OAuth client secret for `Auth` |

`JWT_SECRET_PUBLIC` and `JWT_SECRET_PRIVATE` must be a matching key pair. Configure real local credentials before starting the services. The Google credentials are needed when using Google login.

## Run the full stack

From the repository root:

```bash
docker compose up --build
```

Compose starts:

| Component | Host port | Notes |
| --- | ---: | --- |
| Auth REST API | `8080` | HTTP |
| Finances gRPC API | `9090` | gRPC |
| MySQL | `3307` | Container port `3306`; database `cash_flow` |
| Kafka | `9092` | Services in Compose connect to `kafka:9092` |
| Redis | `6379` | Used by the Finances service for caching |

MySQL data is stored in the `mysql-data` named volume. Stop the stack with:

```bash
docker compose down
```

## Auth REST API

The API base URL in the Compose setup is `http://localhost:8080`.

| Method | Path | Purpose | Authentication |
| --- | --- | --- | --- |
| `POST` | `/auth/register` | Register a user; accepts `username`, `email`, and `password`. | None |
| `POST` | `/auth/login` | Log in with `email` or `username` and `password`. | None |
| `POST` | `/auth/refresh` | Exchange a refresh token for a new token pair; accepts `refreshToken`. | None |
| `GET` | `/auth/google` | Start the Google OAuth2 login redirect. | None |
| `GET` | `/user/me` | Return the authenticated user's `username`, `email`, and `balance`. | Bearer access token |

Registration and login return a `token` and `refreshToken`. Access tokens last five minutes and refresh tokens last seven days.

Example registration request:

```json
{
  "username": "sample-user",
  "email": "user@example.com",
  "password": "replace-with-a-secure-password"
}
```

## Finances gRPC API

The gRPC service is defined in [`Finances/src/main/proto/com/krev/finances/movement.proto`](Finances/src/main/proto/com/krev/finances/movement.proto). Use the gRPC address `localhost:9090` from the host and include a valid Auth access token in the `authorization` metadata.

| RPC | Request | Purpose |
| --- | --- | --- |
| `movement.MovementService.Create` | `type`, `amount`, `description` | Create an income or expense movement for the authenticated user. |
| `movement.MovementService.GetMovementsByMonth` | `month`, optional `year` | Retrieve that user's movements for a month. |

`type` is `INCOME` or `EXPENSE`; `amount` is a positive integer (`int64`). Movement records also include an ID, date, description, and user ID.

## Postman

The `postman/collections` directory contains REST requests for Auth and gRPC requests for Finances. The environment is in `postman/environments/cash-flow-manager.environment.yaml` and defines `auth_base_url`, `finances_grpc_url`, and `token`. Set `token` to an access token before calling the authenticated user or gRPC requests.

## Build and test services

Run each service's Maven wrapper from that service's directory.

Windows:

```powershell
cd Auth
.\mvnw.cmd test

cd ..\Finances
.\mvnw.cmd test
```

macOS/Linux:

```bash
cd Auth
sh ./mvnw test

cd ../Finances
sh ./mvnw test
```

The `Finances` Spring context test requires a JDBC URL to be configured; without one, Hibernate cannot determine the database dialect. Configure a test database (such as H2 or MySQL) before running the full test suite.

## Security notes

- Keep `.env`, OAuth credentials, and JWT private-key material out of version control.
- `Auth` hashes passwords with BCrypt and signs JWTs with the configured RSA private key.
- Both services validate JWTs using the configured public key; the gRPC service rejects calls without a valid bearer token.
- The Compose ports and credentials are intended for local development. Review them before deploying to a shared or production environment.

This repository contains the backend services and local infrastructure; it does not include a frontend application.
