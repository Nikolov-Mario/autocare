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

   **A database created before 27 December 2026 needs this reset once**, even if it works: the lists now go by the Macedonian alphabet (Г, Д, Ѓ, Е), and the order of an existing database can't be changed. Until then, headings such as Г can appear twice.

2. Start the backend. Tables, the fixed data and the demo data are created at startup. (`-f backend` tells Maven where the backend's `pom.xml` is, so the command works from the project folder.)

   ```powershell
   backend\mvnw.cmd -f backend spring-boot:run
   ```

3. Start the frontend. Run `npm install` the first time, and again after `frontend\package.json` changes.

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

   Then open http://localhost:3000.

Every review starts from a fresh database: stop the backend, reset the database, start the backend again.

On an empty database the backend also adds demo data: 45 customers, 55 vehicles, and 111 bookings and work orders, from the last year to about three weeks ahead. Their dates count from the day of that first start, so the data grows old: as the days pass, the bookings nobody has marked pile up on the dashboard, and no job is completed today. A reset makes it new again.

## Demo accounts

These are created when the backend starts on an empty database with the `dev` profile (the default).

| Username | Password | Role | Name | State |
|---|---|---|---|---|
| `admin` | `admin1234` | Администратор | Никола Трајковски | active, with no security questions: the first login after every reset asks for two |
| `marko` | `marko1234` | Механичар | Марко Петровски | active |
| `stefan` | `stefan1234` | Механичар | Стефан Илиевски | active |
| `dejan` | `dejan1234` | Механичар | Дејан Николовски | active |
| `goran` | `goran1234` | Механичар | Горан Ристовски | deactivated, so the login is refused |

To be logged in as two users at once, use a normal browser window for one and a private window (Ctrl+Shift+N) for the other.

New passwords need at least 8 characters, with at least one letter (Latin or Cyrillic) and one digit. A username has 3 to 30 Latin letters, digits, dots, underscores or dashes, without spaces; it's saved in lower case, and the login ignores case (`Marko` logs in as `marko`).

## If the admin is locked out

The admin can recover a forgotten password on the login page ("Заборавена лозинка?") by answering the two security questions. Mechanics ask the admin to set a new password for them.

If the admin has also forgotten the answers, or recovery is locked after too many wrong tries, whoever runs the system can reset the admin from the project folder:

```powershell
backend\mvnw.cmd -f backend spring-boot:run "-Dspring-boot.run.arguments=--reset-admin"
```

It works while AutoCare is running: it starts without the web server, changes the database, prints the admin's username and a random temporary password once, and exits. It also unlocks recovery and removes the security questions, so at the next login the admin picks new questions and can then change the password in Мој профил.

## Checks

```powershell
backend\mvnw.cmd -f backend verify
```

runs the backend tests on an in-memory database; PostgreSQL isn't needed for them.

```powershell
cd frontend
npm run build
```

builds the frontend into `frontend\dist`.

To see the phone layout, press F12 in the browser, then Ctrl+Shift+M, and pick a phone or tablet size.
