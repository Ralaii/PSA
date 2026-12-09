-- Runs after every Flyway migrate (it's a callback, not a versioned migration), so the app's
-- database login always has rights on every table, including ones added later.
--
-- The app login (default psa_app, set with DB_APP_ROLE) is created once by whoever runs the
-- database; see the deployment notes. If it doesn't exist this does nothing.
DO $$
DECLARE app text := '${appRole}';
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = app) THEN
    RETURN;
  END IF;
  EXECUTE format('GRANT USAGE ON SCHEMA public TO %I', app);
  EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO %I', app);
  EXECUTE format('GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO %I', app);
  -- append-only audit log, and the app never touches Flyway's own table
  EXECUTE format('REVOKE UPDATE, DELETE, TRUNCATE ON audit_logs FROM %I', app);
  EXECUTE format('REVOKE ALL ON flyway_schema_history FROM %I', app);
END $$;
