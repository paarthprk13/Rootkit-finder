# rkhunter-dashboard (backend)

## What it is
- Spring Boot REST API that triggers `rkhunter` and stores scan history in SQL.

## Endpoints
- `POST /api/scans/run` triggers `sudo rkhunter --check --report-warnings-only`
- `GET /api/scans` returns last 50 scans
- `GET /api/scans/{id}` returns scan + grouped warnings

## Security / sudo note (important)
The backend must be able to run `rkhunter` **without** an interactive sudo password prompt.

Recommended approach:
- Run the backend under a dedicated Linux user (e.g., `securitydash`)
- Add a sudoers rule allowing *only* rkhunter, non-interactively, e.g.:

```text
securitydash ALL=(root) NOPASSWD: /usr/bin/rkhunter
Defaults:securitydash !requiretty
```

Then keep the configured command as `sudo rkhunter --check --report-warnings-only`.

## Database
Create the tables from `../db/schema.sql` (and optionally `../db/seed_warning_types.sql`),
then configure `spring.datasource.*` in `src/main/resources/application.yml`.

## Run (dev)
```bash
mvn spring-boot:run
```

