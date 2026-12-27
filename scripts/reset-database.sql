-- Creates or resets the local AutoCare database.
--
-- Run it from the project root, as the PostgreSQL superuser:
--     psql -U postgres -f scripts\reset-database.sql
-- psql asks for the postgres password; it is not stored anywhere.
--
-- What it does:
--   1. drops the "autocare" database, closing any open connections to it
--      (for example a running backend), so it also works while the app runs;
--   2. creates the "autocare" login role if it doesn't exist yet, or resets
--      its password to the one the backend uses (application-dev.properties);
--   3. creates an empty "autocare" database owned by that role. It sorts by the
--      Macedonian alphabet, whatever the language of Windows is. The order can't
--      be changed in an existing database, only by running this script again.
-- The backend creates the tables and the starting data the next time it starts.

\set ON_ERROR_STOP on

DROP DATABASE IF EXISTS autocare WITH (FORCE);

DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'autocare') THEN
        CREATE ROLE autocare LOGIN PASSWORD 'autocare';
    ELSE
        ALTER ROLE autocare LOGIN PASSWORD 'autocare';
    END IF;
END
$$;

CREATE DATABASE autocare
    OWNER autocare
    ENCODING 'UTF8'
    LOCALE_PROVIDER icu
    ICU_LOCALE 'mk'
    TEMPLATE template0;

\echo 'The autocare database is ready. Start the backend to create the tables and data.'
