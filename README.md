# AutoCare

AutoCare is a web app for running a small auto-repair shop: customers and their vehicles, appointments, work orders and service history. The interface is in Macedonian.

- `backend/`: Spring Boot REST API (Java 25), port 9091
- `frontend/`: React app (Vite), port 3000; it forwards `/api` to the backend
- `scripts/reset-database.sql`: creates or resets the local database

## What you need

- Java 25 (for example Temurin). Maven isn't needed: the backend comes with the Maven wrapper (`mvnw.cmd`).
- Node.js 24 with npm
- PostgreSQL 18 running on `localhost:5432`, with its `psql` tool on the PATH (it lives in `C:\Program Files\PostgreSQL\18\bin`)

## Run it

Run these in the project folder. Each start command keeps running, so give each its own terminal.

1. Set up or reset the database. This deletes all AutoCare data and creates an empty `autocare` database with its own `autocare` login. `psql` asks for your `postgres` password; AutoCare never stores it.

   ```powershell
   psql -U postgres -f scripts\reset-database.sql
   ```

   It's safe to run while the backend is running; stop and start the backend afterwards.

2. Start the backend. Tables and demo data are created at startup.

   ```powershell
   backend\mvnw.cmd spring-boot:run
   ```

3. Start the frontend. Run `npm install` once the first time.

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

   Then open http://localhost:3000.

Every review starts from a fresh database: stop the backend, reset the database, start the backend again.

## Demo accounts

These are created when the backend starts on an empty database with the `dev` profile (the default).

| Username | Password | Role | Name | State |
|---|---|---|---|---|
| `admin` | `admin1234` | Администратор | Никола Трајковски | active |
| `marko` | `marko1234` | Механичар | Марко Петровски | active |
| `stefan` | `stefan1234` | Механичар | Стефан Илиевски | active |
| `dejan` | `dejan1234` | Механичар | Дејан Николовски | active |
| `goran` | `goran1234` | Механичар | Горан Ристовски | deactivated, so the login is refused |

To be logged in as two users at once, use a normal browser window for one and a private window (Ctrl+Shift+N) for the other.

## Checks

```powershell
backend\mvnw.cmd verify
```

runs the backend tests on an in-memory database; PostgreSQL isn't needed for them.

```powershell
cd frontend
npm run build
```

builds the frontend into `frontend\dist`.

To see the phone layout, press F12 in the browser, then Ctrl+Shift+M, and pick a phone or tablet size.
