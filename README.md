# ZingMe Online Backend (Java Spring Boot)

A modern, modular backend API and real-time messaging server for the **ZingMe Online** social networking platform, built with **Java**, **Spring Boot**, **Gradle**, **Socket.IO**, **RabbitMQ**, and **Elasticsearch**.

This repository serves as the Java Spring Boot implementation designed for clean domain-driven layering, strong type safety, high scalability, and robust security.

**Website**: https://zingme.vn

---

## Key Features

### Authentication & Security
- **JWT Authentication with Dynamic Key Rotation:** Managed via `JwtService` and `JwtKeyService` with persisted `SecretKey` entities.
- **Session Management:** Server-side session tracking and validation (`SessionService`).
- **Bot Protection:** Integrated **Cloudflare Turnstile** verification (`TurnstileService`) and CAPTCHA validation (`CaptchaService`).
- **Firebase Integration:** Configured via `FirebaseConfig` for external auth/services.
- **End-to-End & Client Encryption:** Built-in `EncryptionService`, `MessageEncryptionService`, and `ClientEncryptionService` for securing sensitive payloads and private messages.
- **Role-Based Access Control (RBAC):** Dedicated `roles` module for managing user permissions and access levels.

### Real-Time Communication
- **Socket.IO Server:** Real-time WebSocket communication managed through `SocketIOConfig` and `SocketIOServerLifecycle`.
- **Authenticated WebSockets:** Handshake authentication handled by `WsAuthService` and `WsUserPrincipal`.
- **Live Messaging (`MessagesGateway`):** Supports real-time chat, message deletion events, cursor-based message pagination (`MessageCursor`), rate limiting (`MessageRateLimitService`), and anti-spam filtering (`MessageAntiSpamService`).
- **Real-Time Notifications (`NotificationsGateway`):** Pushes instant alerts to connected clients.

### Social Networking Core
- **Users & Profiles:** User management, device tracking (`UserDevice`), account plans/status, and customizable profiles (`ProfileController`).
- **Friends & Connections:** Friend requests (`FriendRequestController`), friendships (`FriendshipController`), and mutual friend queries.
- **User Blocking:** Dedicated `blocks` module to manage blocked user lists.
- **Groups:** Group creation, membership management (`GroupMemberController`), and join request workflows (`GroupRequestController`).
- **Posts & Feed:** Cursor-based feed pagination (`PostCursorService`), custom JPA repository implementations (`PostsRepositoryImpl`), tags, images, and soft-delete trash support.

### Asynchronous Processing & Search
- **RabbitMQ Messaging:** Asynchronous notification dispatch using `RabbitMQConfig` and `NotificationConsumer`.
- **Elasticsearch Integration:** Full-text search (`SearchService`) and queued post synchronization (`ElasticsearchPostsQueueService`, `ElasticsearchBulkSyncJob`).

---

## Project Architecture

The project follows a **feature-based (domain-driven) modular structure** where each domain encapsulates its own `controller`, `service`, `repository`, `model`, and `dto` layers:

```text
src/main/java/com/zingme/online/
├── auth/                  # Registration, auth endpoints, Turnstile verification
├── blocks/                # User blocking logic
├── category_groups/       # Group categories (Model)
├── category_posts/        # Post categories (Model)
├── comments/              # Post comments (Model)
├── common/                # Shared encryption, converters, global exception handling
├── config/                # Firebase, PasswordEncoder, RestClient, Socket.IO configs
├── conversation/          # Chat conversations and members
├── friends/               # Friend lists, requests, and friendships
├── groups/                # Groups, members, and join requests
├── images/                # Image metadata (Model)
├── messages/              # Message persistence, encryption, anti-spam, rate limiting
├── messages_getway/       # Socket.IO gateway for real-time chat
├── notification_gateways/ # RabbitMQ producer/consumer & Socket.IO push gateway
├── notifications/         # Notification REST API, enums, and JPA converters
├── posts/                 # Posts API, cursor pagination, custom repository
├── profile/               # User profile aggregation
├── reaction/              # Post/comment reactions (Model)
├── reply/                 # Comment replies (Model)
├── roles/                 # Role management
├── search/                # Elasticsearch configuration, search service, sync queues
├── secretkey/             # JWT secret key rotation storage & service
├── security/              # Spring Security config, JWT filter, WS auth
├── session/               # Session management
├── upload_session/        # Chunked upload session tracking (Model)
├── users/                 # Core user entities, devices, and services
├── videos/                # Video metadata & download history (Model)
└── websocket/             # Socket.IO server lifecycle management
```

> **Note:** Modules marked with `(Model)` currently contain their JPA entities and schema definitions and are prepared for full Controller/Service implementation.

---

## Tech Stack

- **Language & Framework:** Java, Spring Boot (Spring Web, Spring Security, Spring Data JPA)
- **Build Tool:** Gradle
- **Real-Time:** Socket.IO (`SocketIOServer`)
- **Message Broker:** RabbitMQ (Spring AMQP)
- **Search Engine:** Elasticsearch
- **External Services:** Firebase Admin SDK, Cloudflare Turnstile
- **Containerization:** Docker Compose (`compose.yaml`)

---

## Getting Started

### Prerequisites
- **JDK 17+** (or the version specified in `build.gradle`)
- **Docker & Docker Compose** (optional, for running supporting infrastructure)
- **Database** (as configured in `src/main/resources/application.properties`)
- **RabbitMQ** & **Elasticsearch** instances

### 1. Clone the Repository
```bash
git clone git@github.com:vndevpro-collab/zingme-api-public.git
cd zingme-api-public
```

### 2. Configure Environment
Update `src/main/resources/application.properties` (or pass equivalent environment variables) with your connection details for:
- Database (`spring.datasource.*`)
- RabbitMQ (`spring.rabbitmq.*`)
- Elasticsearch
- Socket.IO server host/port
- Firebase credentials
- Cloudflare Turnstile secret key

### 3. Start Supporting Services (Optional)
If using the included Docker Compose setup:
```bash
docker compose up -d
```

### 4. Build & Run the Application
Using the Gradle wrapper:

**On Linux / macOS:**
```bash
./gradlew clean build
./gradlew bootRun
```

**On Windows:**
```cmd
gradlew.bat clean build
gradlew.bat bootRun
```

### 5. Run Tests
```bash
./gradlew test
```

---

## API & Real-Time Overview

| Module | Component | Responsibility |
| :--- | :--- | :--- |
| **Auth** | `AuthController` | User registration and authentication |
| **Profile** | `ProfileController` | Fetching user profiles, groups, and subgroups |
| **Friends** | `FriendController`, `FriendRequestController`, `FriendshipController` | Managing friend lists and requests |
| **Groups** | `GroupsController`, `GroupMemberController`, `GroupRequestController` | Group CRUD, member roles, join approvals |
| **Posts** | `PostsController` | Retrieving posts with cursor-based pagination |
| **Notifications** | `NotificationController` | Fetching user notifications |
| **Roles** | `RolesController` | Creating and listing roles |
| **WebSocket** | `MessagesGateway`, `NotificationsGateway` | Real-time messaging and push notifications |

---

## Roadmap / Upcoming Modules
- [ ] Complete Controllers and Services for `comments`, `reply`, and `reaction`
- [ ] Implement full CRUD endpoints for `posts`
- [ ] Implement media upload workflows for `images`, `videos`, and `upload_session`
- [ ] Expand automated unit and integration test coverage beyond `DemoApplicationTests`
