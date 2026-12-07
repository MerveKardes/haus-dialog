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
├── compose.yaml local PostgreSQL for development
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
- Docker Desktop (running)
- Git

Maven does not need to be installed; the project uses the Maven Wrapper (`./mvnw`).

### Database

```bash
docker compose up -d
```

Starts PostgreSQL 18 on `localhost:5432` (database, user and password: `hausdialog`, for local use only). Data is kept in the Docker volume `pgdata`. `docker compose stop` stops it; `docker compose down -v` also deletes the data.

### Backend

```bash
cd backend
./mvnw spring-boot:run
```

The API runs on http://localhost:8080. Without further settings the `dev` profile is active and connects to the Compose database; Hibernate creates the tables from the entities.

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

The backend tests need a running Docker: Testcontainers starts a temporary PostgreSQL for them. The Compose database does not have to be running.

```bash
cd frontend
npm run lint
```

## Profiles and environment variables

| Profile | When | Database settings |
| --- | --- | --- |
| `dev` | default, local development | env variables below, with defaults for the Compose database |
| `prod` | deployment (`SPRING_PROFILES_ACTIVE=prod`) | env variables below, **required**; the app does not start without them |

| Variable | Purpose | `dev` default |
| --- | --- | --- |
| `DB_URL` | JDBC URL of the PostgreSQL database | `jdbc:postgresql://localhost:5432/hausdialog` |
| `DB_USER` | database user | `hausdialog` |
| `DB_PASSWORD` | database password | `hausdialog` |

Real credentials are never committed. Set them as environment variables on the hosting platform or in your IntelliJ run configuration.

## Project status

All tickets (user stories and tasks, e.g. `SCRUM-18`) are tracked in Jira: [HausDialog board](https://mmervekardess.atlassian.net/browse/SCRUM). Commit messages start with the ticket key, so every change can be traced back to its ticket.

Work is planned in five weekly sprints:

1. Setup and ticket MVP
2. Login and roles
3. Ticket workflow with craftsmen
4. Board and rent account
5. Neighborhood posts, dashboards, finish
