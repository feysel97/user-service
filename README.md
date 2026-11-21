# Spring Boot User Profile Microservice

A production-ready, stateless User Profile Management microservice built to operate within a distributed, event-driven backend architecture. 

This service demonstrates advanced microservice patterns, acting as a protected Resource Server that trusts an external Authentication Service via shared-secret JSON Web Tokens (JWT). It leverages RabbitMQ for asynchronous data synchronization, features modern Java 21 data structures, comprehensive search pagination, and database isolation.

## 🚀 Key Features

* **Event-Driven Consumer (RabbitMQ):** Asynchronously listens to the `user-registration-queue` to automatically bootstrap user profiles upon account creation in the Auth Service, preventing cross-service HTTP blocking and publishes `ACCOUNT_DEACTIVATED` events to synchronize lockouts across `auth-service` and `notification-service`.
* **Custom Entity Lifecycle Management:** Implements `org.springframework.data.domain.Persistable<Long>` to handle manually assigned primary keys (received via RabbitMQ) without triggering redundant Hibernate `SELECT` checks before an `INSERT`.
* **Stateless JWT Validation:** Custom security filter that parses and verifies incoming JWTs using JJWT 0.12.x without querying an authentication database.
* **Database-per-Service Architecture:** Completely isolated MySQL database running inside Docker, adhering to strict microservice decoupling rules.
* **Role-Based Access Control (RBAC):** Method-level security (`@PreAuthorize`) enforcing administrative privileges extracted directly from token claims.
* **Java 21 Records:** Immutable, boilerplate-free Data Transfer Objects (DTOs) for clean API request/response contracts.
* **Soft Deletion / Account Deactivation:** Profiles are deactivated via status flags (`ACTIVE`, `INACTIVE`, `DELETED`) rather than hard-deleted from the database.
* **Dynamic Search & Pagination:** Optimized Spring Data JPA queries to search users by keyword across multiple fields, returning paginated data to prevent memory overflow.
* **Centralized Exception Handling:** Intercepts `AccessDeniedException`, `UserNotFoundException`, and validation errors to return unified JSON error payloads.

## 🛠️ Tech Stack

* **Runtime:** Java 21 (LTS)
* **Framework:** Spring Boot 3.4.2
* **Security:** Spring Security 6, JJWT (0.12.5)
* **Messaging:** RabbitMQ (Spring AMQP)
* **Database:** MySQL 8 (Dockerized) & Spring Data JPA (Hibernate)
* **Build Tool:** Gradle 8.5+

## 🛤️ API Endpoints

| Method | Endpoint | Access | Request Body | Description |
|---|---|---|---|---|
| `GET` | `/api/v1/users/me` | Protected | None | Retrieves the profile of the authenticated user based on the JWT subject. |
| `PUT` | `/api/v1/users/me` | Protected | `UserUpdateRequest` | Updates the authenticated user's profile details. |
| `DELETE` | `/api/v1/users/me` | Protected | None | Deactivates the authenticated user's account. |
| `GET` | `/api/v1/users/search` | Admin Only | None (`?keyword=&page=&size=`) | Searches all user profiles by keyword with full pagination. |

## 🏗️ Architecture Overview

This service does **not** handle user registration or password verification. It operates downstream from the Identity Provider (Auth Service) using two distinct communication channels:

**1. Asynchronous Data Synchronization (RabbitMQ)**
1. The Auth Service publishes a NotificationEvent with a USER_REGISTERED type containing the generated userId, username, and email in the payload metadata.
2. The User Service consumes this event via @RabbitListener, extracting the ID to bootstrap the local profile."
3. Outgoing Events: When a user deletes their account (DELETE /api/v1/users/me), the service publishes an ACCOUNT_DEACTIVATED event to the RabbitMQ exchange for the Notification Service to consume.

**2. Synchronous API Requests (JWT)**
1. Client authenticates with the Auth Service and receives an Access Token.
2. Client sends a request to the User Service with `Authorization: Bearer <token>`.
3. The User Service validates the cryptographic signature using the shared secret.
4. The service extracts the `username` and `roles` from the payload, building a stateless `SecurityContext`.
5. The REST Controller processes the business logic using the verified identity.

## 🧠 Lessons Learned

During development I implemented:
* Event-driven data synchronization using RabbitMQ message queues.
* Advanced Hibernate lifecycle hooks using `Persistable<Long>` and `@Transient` state flags.
* Stateless resource server configuration using Spring Security 6.
* JWT claim extraction and method-level authorization mapping.
* Complex JPA pagination and dynamic search queries.

## ⚙️ Getting Started

1. **Clone the repository:**
   ```bash
   git clone <your-repo-url> and Copy `application.yaml.example` to `application.yaml` and match your `jwt.secret` with `auth-service`.
2. Start Infrastructure Services: Ensure both MySQL and RabbitMQ are running (via Docker or locally).

   ```bash
   docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
3. Configure Environment: Update application.properties with your MySQL database credentials and RabbitMQ connection details. Ensure the jwt.secret matches the one used in Auth-Service.

4. Run the Application:

   ```bash
   ./gradlew bootRun
5. Testing: This service expects a valid JWT. Generate a token via the Auth-Service and pass it as a Bearer token in the Authorization header when accessing /api/v1/users/me