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
├── Dockerfile   one image: React build + Spring Boot (see Docker)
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

### Demo data

On the first start in the `dev` profile, the app fills the empty database with the demo complex "Wohnanlage Lindenhof": 22 buildings (Haus 1–22) with 12 apartments each, about 240 tenants (every tenth apartment is empty), 2 managers and 5 craftsmen. It only runs while there are no users, so restarting adds nothing; `docker compose down -v` starts over with an empty database. In `prod` it is off unless `SEED_DEMO_DATA=true` is set (see below).

Demo accounts (locally all with the password `lindenhof`; on the live app with the `DEMO_PASSWORD` set there):

| Role | E-mail | Details |
| --- | --- | --- |
| Tenant | `ayse.demir@lindenhof.example` | Haus 7, Whg. 3B |
| Tenant | `jonas.becker@lindenhof.example` | Haus 12, Whg. 2A |
| Manager | `sabine.weber@lindenhof.example` | Hausverwaltung |
| Manager | `thomas.krueger@lindenhof.example` | Hausverwaltung |
| Craftsman | `max.schmidt@glaserei-schmidt.example` | Glaserei Schmidt (glazier) |
| Craftsman | `emre.yilmaz@sanitaer-yilmaz.example` | Sanitär Yılmaz (plumber) |
| Craftsman | `lena.wagner@elektro-wagner.example` | Elektro Wagner (electrician) |
| Craftsman | `pavel.novak@heizung-novak.example` | Heizungsbau Novák (heating) |
| Craftsman | `juergen.berger@hausmeister-berger.example` | Hausmeisterservice Berger (caretaker) |

The other tenants follow the pattern `mieter.h<house>.<apartment>@lindenhof.example`, e.g. `mieter.h1.1a@lindenhof.example`. Passwords are stored as BCrypt hashes; the demo password can be changed with the `DEMO_PASSWORD` environment variable.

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

## Security

Login is session-based (Spring Security): the React app and the API run on the same origin, so the browser's session cookie is the simplest safe choice; no token has to be stored in JavaScript.

| Endpoint | Purpose |
| --- | --- |
| `POST /api/auth/login` | JSON `{ "email", "password" }`; returns the current user and starts the session (`JSESSIONID` cookie). Wrong e-mail or password → 401 `INVALID_CREDENTIALS` (the same answer for both, so nobody can find out which e-mails exist). |
| `POST /api/auth/logout` | ends the session → 204 |
| `GET /api/auth/me` | the logged-in user: id, name, role and apartment/building (tenant) or company/trade (craftsman) |
| `GET /api/auth/csrf` | only sets a fresh `XSRF-TOKEN` cookie (→ 204); the login page calls it first, because a logout deletes the cookie |

- Every other `/api/**` request needs a login: without one the answer is 401 with an `ErrorResponse` (code `UNAUTHORIZED`), never a redirect to a login page. The frontend files are public.
- Passwords are stored as BCrypt hashes. After login the session id changes (protection against session fixation).

### CSRF

Because the session lives in a cookie, the browser would also send it with a request that a foreign website triggers (cross-site request forgery). CSRF protection therefore stays **on**, as a cookie token for the single-page app (`csrf.spa()`):

1. The backend sends a random token in the `XSRF-TOKEN` cookie (readable by JavaScript).
2. For every `POST`, `PUT`, `PATCH` and `DELETE` the frontend sends the same value in the `X-XSRF-TOKEN` header. Axios does this automatically for same-origin requests.
3. A foreign website can make the browser send the cookie, but it cannot read it, so it cannot set the header → 403.

`GET` requests need no token. Disabling CSRF would only be safe without cookie-based login (e.g. a token in the `Authorization` header).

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
| `PORT` | HTTP port (set by Render) | `8080` |
| `SEED_DEMO_DATA` | `prod` only: `true` fills an empty database with the demo data | always on in `dev` |
| `DEMO_PASSWORD` | password of all demo accounts; in `prod` required when `SEED_DEMO_DATA=true` | `lindenhof` |

Real credentials are never committed. Set them as environment variables on the hosting platform or in your IntelliJ run configuration.

`DB_URL` must be a **JDBC** URL. Hosting providers often show a URL like `postgresql://user:password@host/db`; rewrite it as `jdbc:postgresql://host/db?sslmode=require` and put the user and password into `DB_USER` and `DB_PASSWORD`.

## Docker

The `Dockerfile` in the root builds one image: it builds the React app, copies it into Spring Boot's `static/` folder, builds the jar and runs it on a slim Java runtime with the `prod` profile. Spring Boot serves the frontend; every path that is not a file and not `/api` returns `index.html`, so React routes like `/meldungen/5` also work on reload.

```bash
docker build -t hausdialog .
docker run --rm -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/hausdialog \
  -e DB_USER=hausdialog -e DB_PASSWORD=hausdialog \
  hausdialog
```

This runs the image against the local Compose database; the app is then on http://localhost:8080. The tests are not run inside the image build (they need Docker for Testcontainers); GitHub Actions runs them.

## Deployment (Render)

Live app: https://haus-dialog-latest.onrender.com (database: Neon PostgreSQL, Frankfurt)

Every push to `main` (also a merged pull request) runs the workflow [`.github/workflows/deploy.yml`](.github/workflows/deploy.yml):

1. **Run backend tests:** `./mvnw verify`; if a test fails, nothing is deployed.
2. **Build and push Docker image:** builds the image from the `Dockerfile` and pushes it to Docker Hub as `<user>/haus-dialog:latest` and `<user>/haus-dialog:<commit>`.
3. **Deploy on Render:** calls the Render deploy hook; Render pulls the new `latest` image and restarts the app.

### One-time setup

1. **Docker Hub:** create an account and an access token (*Account settings → Personal access tokens*, permission *Read & Write*).
2. **GitHub secrets** (*Settings → Secrets and variables → Actions*): `DOCKER_HUB_USERNAME`, `DOCKER_HUB_TOKEN`. After the next push to `main` the image is on Docker Hub.
3. **Database:** create a hosted PostgreSQL database and note host, database name, user and password.
4. **Render:** *New → Web Service → Existing Image*, image `<user>/haus-dialog:latest`, region Frankfurt, plan Free. Add the environment variables `DB_URL`, `DB_USER` and `DB_PASSWORD` (see above); Render sets `PORT` itself. For the demo accounts also add `SEED_DEMO_DATA=true` and `DEMO_PASSWORD` (a password of its own, not the local `lindenhof`, because the live app is public).
5. **Deploy hook:** copy the URL from *Render → Settings → Deploy Hook* into the GitHub secret `RENDER_DEPLOY_HOOK`. Until this secret exists, the workflow only pushes the image and skips the deployment.

On the free plan the service sleeps after some idle time, so the first request can take up to a minute.

## Project status

All tickets (user stories and tasks, e.g. `SCRUM-18`) are tracked in Jira: [HausDialog board](https://mmervekardess.atlassian.net/browse/SCRUM). Commit messages start with the ticket key, so every change can be traced back to its ticket.

Work is planned in five weekly sprints:

1. Setup and ticket MVP
2. Login and roles
3. Ticket workflow with craftsmen
4. Board and rent account
5. Neighborhood posts, dashboards, finish
