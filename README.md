# HausDialog

A web app for the tenants, the property management and the craftsmen of a large residential complex ("Wohnanlage Lindenhof": 20+ buildings, underground garage, outdoor parking, an on-site Kita).

Capstone project of a full-stack Weiterbildung.

## What it solves

- **Damage reports with a status.** A tenant reports a broken window in the app and sees when it is assigned, who comes (e.g. the glazier) and in which time window. No more phone calls and e-mails without an answer.
- **Transparent rent account.** Tenants see per month whether their rent is booked as paid, partial or open, and can send a question directly from there.
- **Board for the whole complex.** Dates such as the garage cleaning or a Kita event are published once and visible to everyone, not only on a few doors.
- **Neighborhood posts.** "Who saw something?" or "lost & found" notices reach all neighbors.

## Roles

| Role | Can do |
| --- | --- |
| Tenant (Mieter) | report damage, follow own tickets, read the board, write neighborhood posts, see own rent account |
| Manager (Hausverwaltung) | see and filter all tickets, assign craftsmen, publish announcements, create rent charges, book payments |
| Craftsman (Handwerker) | see only the tickets assigned to them, set an appointment, comment, mark as done |

## Tech stack

| Area | Technology |
| --- | --- |
| Backend | Java 25, Spring Boot 4 (Web MVC, Data JPA, Validation), Maven, Lombok |
| Database | PostgreSQL (Docker Compose locally, Testcontainers in tests) |
| Frontend | React, TypeScript, Vite, React Router, Axios, react-i18next (German / English) |
| Tests | JUnit 5, Mockito, MockMvc, Testcontainers, JaCoCo + SonarQube (goal: ≥ 80 % backend coverage) |
| DevOps | GitHub Actions, Docker (one image: React build served by Spring Boot) |

## Repository layout

```
haus-dialog/
├── backend/     Spring Boot app (Maven, with Maven Wrapper)
├── frontend/    Vite + React + TypeScript
└── docs/
    ├── database-schema.excalidraw   database diagram, editable (open at excalidraw.com)
    ├── database-schema.svg          the same diagram as an image
    └── design/                      HTML mockups: tenant (DE/EN), manager, craftsman
```

## Database

![Database schema](docs/database-schema.svg)

The editable version is [`docs/database-schema.excalidraw`](docs/database-schema.excalidraw); open it at [excalidraw.com](https://excalidraw.com) via *Open*.

## Run locally

### Prerequisites

- Java 25 (JDK)
- Node.js 24 and npm
- Git

Maven does not need to be installed; the project uses the Maven Wrapper (`./mvnw`).

### Backend

```bash
cd backend
./mvnw spring-boot:run
```

The API runs on http://localhost:8080. For now the backend uses an in-memory H2 database, so it starts without any setup; all data is lost on restart.

### Frontend

```bash
cd frontend
npm install
npm run dev
```

The app runs on http://localhost:5173.

### Tests

```bash
cd backend
./mvnw verify
```

```bash
cd frontend
npm run lint
```

## Environment variables

None are required yet. The following variables are introduced together with the PostgreSQL setup:

| Variable | Purpose |
| --- | --- |
| `DB_URL` | JDBC URL of the PostgreSQL database |
| `DB_USER` | database user |
| `DB_PASSWORD` | database password |

Secrets are never committed. Put local values in a `.env` file (ignored by Git) or in your IntelliJ run configuration.

## Project status

Work is planned in five weekly sprints:

1. Setup and ticket MVP
2. Login and roles
3. Ticket workflow with craftsmen
4. Board and rent account
5. Neighborhood posts, dashboards, finish
