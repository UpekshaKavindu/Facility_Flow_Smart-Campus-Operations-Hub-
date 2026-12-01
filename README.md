# Facility Flow: Smart Campus Operations Hub

A full-stack web platform for managing day-to-day campus operations in one place. Facility Flow gives students, staff and administrators a single system to manage campus facilities and the requests and workflows around them.

> **Note:** Items marked `TODO` depend on your actual code. Replace or delete them before publishing.

---

## Table of Contents

1. [Overview](#overview)
2. [Key Features](#key-features)
3. [Tech Stack](#tech-stack)
4. [System Architecture](#system-architecture)
5. [Project Structure](#project-structure)
6. [Getting Started](#getting-started)
7. [Configuration](#configuration)
8. [API Overview](#api-overview)
9. [Security](#security)
10. [Documentation](#documentation)
11. [Testing](#testing)
12. [Contributing](#contributing)
13. [License](#license)

---

## Overview

Campus operations such as facility management, maintenance and resource usage are often handled through scattered, manual processes. **Facility Flow** brings them into one smart hub, so requests are tracked, responsibilities are clear and campus staff can work more efficiently.

The system consists of a **backend REST API** (`facilityflow`) and a **web frontend** (`smart-campus-frontend`).

## Key Features

> Confirm each item against your implementation and remove anything not built.

- User accounts with secure authentication
- Role-based access (e.g. Student, Staff, Technician, Admin)
- `TODO:` Facility and resource management
- `TODO:` Booking / reservation of campus facilities
- `TODO:` Maintenance and incident request tracking
- `TODO:` Notifications and status updates
- `TODO:` Admin dashboard and reports

## Tech Stack

| Layer | Technology |
|-------|------------|
| Backend | `TODO` (e.g. Java, Spring Boot, Spring Security) |
| Frontend | `TODO` (e.g. React, Vite, Tailwind CSS) |
| Database | `TODO` (e.g. MySQL / PostgreSQL / MongoDB) |
| Authentication | `TODO` (e.g. JWT / OAuth 2.0) |
| Tools | Git, GitHub, `TODO` (Postman, Maven/Gradle, npm) |

## System Architecture

```
┌──────────────────────┐   HTTPS / JSON   ┌────────────────────┐        ┌──────────┐
│ smart-campus-frontend│ ───────────────► │   facilityflow     │ ─────► │ Database │
│   (web client)       │ ◄─────────────── │   (REST API)       │ ◄───── │          │
└──────────────────────┘                  └────────────────────┘        └──────────┘
```

1. The user interacts with the web frontend.
2. The frontend calls the backend REST API.
3. The backend authenticates the request, applies business rules and reads or writes the database.
4. The result is returned to the frontend as JSON.

See `System Architecture.docx` for the full design.

## Project Structure

```
.
├── facilityflow/                 # Backend REST API
├── smart-campus-frontend/        # Frontend web application
├── srs.docx                      # Software Requirements Specification
├── System Architecture.docx
├── Database Design.docx
├── REST API Design.docx
├── Security Design.docx
├── Deployment & Installation Guide.docx
├── Smart Campus Operations Hub.docx
├── Conclusion.docx
└── README.md
```

## Getting Started

### Prerequisites

- `TODO` Backend runtime (e.g. JDK 17+ and Maven/Gradle)
- `TODO` Node.js 18+ and npm
- `TODO` Database server installed and running
- Git

### 1. Clone the repository

```bash
git clone https://github.com/UpekshaKavindu/Facility_Flow_Smart-Campus-Operations-Hub-.git
cd Facility_Flow_Smart-Campus-Operations-Hub-
```

### 2. Set up the database

`TODO:` Create the database and run the schema or migrations (see `Database Design.docx`).

### 3. Run the backend

```bash
cd facilityflow
# TODO: replace with your real command, for example:
# ./mvnw spring-boot:run
```

The API runs at `http://localhost:TODO_PORT`.

### 4. Run the frontend

```bash
cd smart-campus-frontend
# TODO: replace with your real commands, for example:
# npm install
# npm run dev
```

The app runs at `http://localhost:TODO_PORT`.

For production deployment steps, see `Deployment & Installation Guide.docx`.

## Configuration

Never commit real credentials. Use environment variables or an untracked config file.

| Variable | Description |
|----------|-------------|
| `DB_URL` | Database connection string |
| `DB_USERNAME` | Database user |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | Secret used to sign tokens (`TODO`: confirm) |
| `API_BASE_URL` | Backend URL used by the frontend |

## API Overview

> Replace with your real endpoints. Full design is in `REST API Design.docx`.

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/login` | Log in |
| POST | `/api/auth/register` | Register a user |
| GET | `/api/facilities` | List facilities |
| POST | `/api/bookings` | Create a booking |
| GET | `/api/requests` | List maintenance requests |

## Security

- Authentication and role-based authorization on protected endpoints
- Passwords stored as salted hashes
- Input validation and protection against injection attacks
- Restricted CORS configuration

Details are in `Security Design.docx`.

## Documentation

| Document | Purpose |
|----------|---------|
| `srs.docx` | Software requirements |
| `System Architecture.docx` | Overall system design |
| `Database Design.docx` | Database schema and relationships |
| `REST API Design.docx` | API endpoints and contracts |
| `Security Design.docx` | Security approach |
| `Deployment & Installation Guide.docx` | Setup and deployment |
| `Smart Campus Operations Hub.docx` | Project overview |
| `Conclusion.docx` | Project conclusion |



## Contributing

1. Fork the repository
2. Create a branch: `git checkout -b feature/your-feature`
3. Commit your changes: `git commit -m "Add your feature"`
4. Push the branch: `git push origin feature/your-feature`
5. Open a Pull Request



## Author

**Upeksha Kavindu**
