-- Testcontainers init: the app's own login, like production with Row Level Security.
-- The container's "test" superuser owns the tables (Flyway); the app connects as psa_app.
CREATE ROLE psa_app LOGIN PASSWORD 'psa_app';
