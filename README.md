# Rootkit Finder (`rkhunter-dashboard`)

A web-based security dashboard for running, scheduling, and monitoring **Rootkit Hunter (`rkhunter`)** scans on Linux systems, with PostgreSQL scan history storage and optional email reporting.

## Features

- **On-Demand Scans**: Trigger `rkhunter` checks directly from the dashboard (`Scan Now`) and view scan duration, files checked, and status (`CLEAN`, `WARNINGS`, `FOUND`, `ERROR`).
- **Scan History & Warning Drill-Down**: View the last 50 scans and inspect grouped warnings categorized by code and severity.
- **Scheduled Scans**: Enable or disable recurring scans using a cron expression and configurable timezone (defaults to `Asia/Kolkata`).
- **Email Reports**: Optionally send scan summaries to a configured email address using the system `mail` command (`mailutils`).

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.5.0 (Web, Data JPA, Validation, Actuator), Maven
- **Frontend**: React 19, Vite 7
- **Database**: PostgreSQL 12+
- **System Dependencies (Linux / WSL)**: `rkhunter`, `sudo`, and `mailutils` (for email alerts)

## Project Structure

```text
OS_PROJECT/
├── backend/                # Spring Boot REST API (port 8080)
├── frontend/               # React + Vite dashboard (port 5173)
├── db/
│   ├── schema.sql          # PostgreSQL tables, enum, indexes, and default schedule
│   └── seed_warning_types.sql
└── os_project_doc.txt      # Rootkit Hunter overview and reference notes
```

## Setup & Running Locally

### 1. System Prerequisites (Linux / WSL)

Install `rkhunter` (and `mailutils` if you want email reports):

```bash
sudo apt update
sudo apt install rkhunter mailutils -y
sudo rkhunter --update
sudo rkhunter --propupd
```

The backend executes `sudo rkhunter --check --report-warnings-only` non-interactively. Configure `/etc/sudoers` (using `visudo`) so the user running the backend can run `rkhunter` without a password prompt:

```text
<your-user> ALL=(root) NOPASSWD: /usr/bin/rkhunter
Defaults:<your-user> !requiretty
```

### 2. Database Setup (PostgreSQL)

Create a PostgreSQL database (default configured name: `security_dashboard`), then apply the schema and optional seed data:

```bash
psql -U postgres -d security_dashboard -f db/schema.sql
psql -U postgres -d security_dashboard -f db/seed_warning_types.sql
```

Update `spring.datasource.*` in `backend/src/main/resources/application.yml` if your PostgreSQL host, database name, username, or password differ from the defaults.

### 3. Run the Backend

```bash
cd backend
mvn spring-boot:run
```

The API starts on `http://localhost:8080` (with health/info exposed via `/actuator/health` and `/actuator/info`).

### 4. Run the Frontend

```bash
cd frontend
npm install
npm run dev
```

Open the Vite dev server URL (by default `http://localhost:5173`).

## API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/scans/run` | Triggers an immediate `rkhunter` scan (`202 Accepted`) |
| `GET` | `/api/scans` | Returns the most recent 50 scans |
| `GET` | `/api/scans/{scanId}` | Returns scan details and grouped warnings |
| `GET` | `/api/schedule` | Returns the current scan schedule & email configuration |
| `PUT` | `/api/schedule` | Updates schedule/email settings and reschedules the job |
