# 🔐 JWT Authentication — Spring Boot Implementation

A complete, production-ready **JWT (JSON Web Token) authentication system** built with **Spring Boot 3**, **Spring Security**, and **H2 in-memory database**. Includes full Postman testing documentation and a visual demo frontend.

---

## 📁 Project Structure

```
jwt-auth-demo/
├── src/
│   └── main/
│       ├── java/com/auth/demo/
│       │   ├── config/
│       │   │   └── SecurityConfig.java          # Spring Security + CORS setup
│       │   ├── controller/
│       │   │   ├── AuthController.java           # Login, Register, Logout endpoints
│       │   │   └── ProtectedController.java      # Protected + Admin routes
│       │   ├── model/
│       │   │   ├── User.java                     # User entity (JPA)
│       │   │   ├── LoginRequest.java             # Login DTO
│       │   │   ├── RegisterRequest.java          # Register DTO
│       │   │   └── JwtResponse.java              # Token response DTO
│       │   ├── repository/
│       │   │   └── UserRepository.java           # Spring Data JPA repository
│       │   ├── security/
│       │   │   ├── AuthTokenFilter.java          # JWT middleware (filter)
│       │   │   ├── AuthEntryPointJwt.java        # 401 Unauthorized handler
│       │   │   └── JwtUtils.java                 # Token generation & validation
│       │   ├── service/
│       │   │   └── UserDetailsServiceImpl.java   # Spring Security user loading
│       │   └── JwtAuthDemoApplication.java       # Main app + seed data
│       └── resources/
│           └── application.properties            # Config: DB, JWT secret, ports
├── docs/
│   └── screenshots/                              # Postman screenshots
├── pom.xml                                       # Maven dependencies
└── README.md                                     # This file
```

---

## 🧩 How JWT Authentication Works

```
CLIENT                          SERVER
  |                               |
  |  POST /api/auth/login         |
  |  { username, password }  ───► |
  |                               |  1. Validate credentials
  |                               |  2. Generate JWT token
  |  ◄───  { token: "eyJ..." }    |  3. Return signed token
  |                               |
  |  GET /api/protected/dashboard |
  |  Authorization: Bearer eyJ... |
  |                          ───► |  4. AuthTokenFilter intercepts
  |                               |  5. Validate JWT signature
  |                               |  6. Load user from token
  |  ◄───  { data: "..." }        |  7. Return protected data
```

**JWT Structure:** `header.payload.signature`
- **Header**: Algorithm (HS256) + type
- **Payload**: Username, roles, issued-at, expiry
- **Signature**: HMAC-SHA256(header + payload + secret)

---

## 🚀 Setup & Running

### Prerequisites
- Java 17+
- Maven 3.6+

### Run the application

```bash
# Clone and navigate
cd jwt-auth-demo

# Run with Maven
mvn spring-boot:run

# Or build and run JAR
mvn clean package
java -jar target/jwt-auth-demo-1.0.0.jar
```

Server starts on: **http://localhost:8080**

### Pre-loaded Test Accounts

| Username | Password    | Role       |
|----------|-------------|------------|
| admin    | admin123    | ROLE_ADMIN |
| user123  | password123 | ROLE_USER  |
| demo     | demo2024    | ROLE_USER  |

---

## 📡 API Endpoints

### Public Endpoints (No token required)

| Method | URL                   | Description           |
|--------|-----------------------|-----------------------|
| POST   | /api/auth/login       | Login & get JWT token |
| POST   | /api/auth/register    | Register new user     |
| GET    | /api/public/health    | Health check          |

### Protected Endpoints (JWT token required)

| Method | URL                          | Role Required | Description              |
|--------|------------------------------|---------------|--------------------------|
| POST   | /api/auth/logout             | Any           | Logout (invalidate token)|
| GET    | /api/auth/validate           | Any           | Validate current token   |
| GET    | /api/protected/dashboard     | Any Auth      | User dashboard           |
| GET    | /api/protected/profile       | Any Auth      | Current user profile     |
| GET    | /api/user/data               | USER/ADMIN    | User specific data       |
| GET    | /api/admin/panel             | ADMIN only    | Admin panel + user list  |

---

## 🔬 Postman Testing Guide

### Step 1: Login Request

**Method:** `POST`  
**URL:** `http://localhost:8080/api/auth/login`  
**Body (raw JSON):**
```json
{
  "username": "user123",
  "password": "password123"
}
```

**Expected Response (200 OK):**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "type": "Bearer",
  "id": 2,
  "username": "user123",
  "email": "user@example.com",
  "roles": ["ROLE_USER"],
  "expiresAt": "2024-01-16T10:00:00.000+00:00"
}
```

📸 *Screenshot 1: Successful login showing JWT token in response*

---

### Step 2: Access Protected Route

**Method:** `GET`  
**URL:** `http://localhost:8080/api/protected/dashboard`  
**Headers:**
```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**Expected Response (200 OK):**
```json
{
  "status": 200,
  "message": "Welcome to the protected dashboard, user123!",
  "authenticated": true,
  "username": "user123",
  "data": { ... }
}
```

📸 *Screenshot 2: Accessing protected route with valid JWT*

---

### Step 3: Access Without Token (Unauthorized)

**Method:** `GET`  
**URL:** `http://localhost:8080/api/protected/dashboard`  
*(No Authorization header)*

**Expected Response (401 Unauthorized):**
```json
{
  "status": 401,
  "error": "Unauthorized",
  "message": "Access denied. Please provide a valid JWT token..."
}
```

📸 *Screenshot 3: 401 error when accessing protected route without token*

---

### Step 4: Logout (Token Invalidation)

**Method:** `POST`  
**URL:** `http://localhost:8080/api/auth/logout`  
**Headers:**
```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

**Expected Response (200 OK):**
```json
{
  "status": 200,
  "message": "Successfully logged out. Token has been invalidated.",
  "tokenStatus": "BLACKLISTED"
}
```

📸 *Screenshot 4: Successful logout — token blacklisted*

---

### Step 5: Admin-Only Route

**Method:** `GET`  
**URL:** `http://localhost:8080/api/admin/panel`  
**Headers (use admin token):**
```
Authorization: Bearer <admin_jwt_token>
```

---

## 🔒 Security Implementation Details

### JWT Token Generation (`JwtUtils.java`)
- Tokens signed with **HMAC-SHA256** using a secret key
- **24-hour expiration** (configurable via `application.properties`)
- Contains: username, issued-at, expiration claims

### JWT Middleware (`AuthTokenFilter.java`)
- Extends `OncePerRequestFilter` — runs once per HTTP request
- Extracts token from `Authorization: Bearer <token>` header
- Validates signature, expiry, and blacklist status
- Sets `SecurityContext` if token is valid

### Token Blacklist (Logout)
- In-memory `HashSet` stores invalidated tokens
- Tokens added on `/api/auth/logout`
- All subsequent requests with blacklisted tokens return 401

### Password Security
- All passwords hashed with **BCrypt** (strength 10)
- Plaintext passwords never stored in database

---

## ⚙️ Configuration (`application.properties`)

```properties
# JWT Settings
jwt.secret=mySecretKeyForJWTAuthentication...
jwt.expiration=86400000   # 24 hours in milliseconds

# H2 Database
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
```

---

## 📚 Dependencies (`pom.xml`)

| Dependency | Purpose |
|------------|---------|
| `spring-boot-starter-web` | REST API controllers |
| `spring-boot-starter-security` | Authentication & authorization |
| `spring-boot-starter-data-jpa` | Database ORM |
| `h2` | In-memory database |
| `jjwt-api/impl/jackson` | JWT generation & validation |
| `lombok` | Boilerplate reduction |
| `spring-boot-starter-validation` | Request validation |

---

## 🎯 Key Learning Outcomes

1. **JWT Lifecycle**: Generation → Distribution → Validation → Invalidation
2. **Stateless Auth**: No server-side sessions; token carries all info
3. **Spring Security Filter Chain**: How middleware intercepts requests
4. **Role-Based Access Control**: `@PreAuthorize("hasRole('ADMIN')")`
5. **Token Blacklisting**: Implementing logout in stateless systems
6. **BCrypt**: Industry-standard password hashing

---

*Built with Spring Boot 3.2, Spring Security 6, JJWT 0.11.5*
