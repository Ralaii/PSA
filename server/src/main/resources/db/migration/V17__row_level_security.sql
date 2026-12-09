-- Row Level Security, phase 1: a second line of defence behind the Java checks.
--
-- It only applies when the app connects as a login that neither owns the tables nor is a
-- superuser (psa_app; see afterMigrate__app_role_grants.sql). Connected as the owner/postgres,
-- the policies are skipped, exactly as before.
--
-- The app tells Postgres who is asking on every connection checkout (RlsDataSource):
--   app.user_id  the signed-in user's id, empty when nobody is signed in
--   app.system   'on' for work done by the app itself (nightly jobs, sign-in, sign-up, invites)
--
-- Not covered yet: users and sessions (read before anyone is signed in; still enforced in Java).

-- ---- who is asking ----
-- SECURITY DEFINER: they read users as the owner, so they keep working if users gets RLS later.

CREATE OR REPLACE FUNCTION app_user_id() RETURNS uuid
  LANGUAGE sql STABLE AS
$$ SELECT nullif(current_setting('app.user_id', true), '')::uuid $$;

CREATE OR REPLACE FUNCTION app_is_system() RETURNS boolean
  LANGUAGE sql STABLE AS
$$ SELECT coalesce(current_setting('app.system', true), '') = 'on' $$;

CREATE OR REPLACE FUNCTION app_is_staff() RETURNS boolean
  LANGUAGE sql STABLE SECURITY DEFINER SET search_path = public AS
$$ SELECT app_is_system() OR EXISTS (
     SELECT 1 FROM users u
     WHERE u.id = app_user_id() AND u.role IN ('ADMIN', 'HR') AND u.status = 'ACTIVE') $$;

CREATE OR REPLACE FUNCTION app_people_id() RETURNS uuid
  LANGUAGE sql STABLE SECURITY DEFINER SET search_path = public AS
$$ SELECT u.people_id FROM users u WHERE u.id = app_user_id() $$;

-- In policies these are written as (SELECT fn()) so Postgres runs them once per query, not per row.

-- ---- staff only: HR and Admin (and the app itself) ----
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'employee_evaluations', 'employment_contracts', 'project', 'project_assignment',
    'coe_settings', 'coe_footer_logos', 'messages', 'message_recipients', 'invitations'
  ] LOOP
    EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
    EXECUTE format('CREATE POLICY staff_all ON %I USING ((SELECT app_is_staff())) WITH CHECK ((SELECT app_is_staff()))', t);
  END LOOP;
END $$;

-- ---- anyone signed in may read; staff write ----
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['positions', 'branches', 'job_postings'] LOOP
    EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
    EXECUTE format('CREATE POLICY staff_all ON %I USING ((SELECT app_is_staff())) WITH CHECK ((SELECT app_is_staff()))', t);
    EXECUTE format('CREATE POLICY signed_in_read ON %I FOR SELECT USING ((SELECT app_user_id()) IS NOT NULL)', t);
  END LOOP;
END $$;

-- ---- a person's own rows, or staff ----
DO $$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY[
    'people_address', 'people_education', 'people_work_history', 'documents', 'applications'
  ] LOOP
    EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
    EXECUTE format('CREATE POLICY own_or_staff ON %I '
                   'USING ((SELECT app_is_staff()) OR people_id = (SELECT app_people_id())) '
                   'WITH CHECK ((SELECT app_is_staff()) OR people_id = (SELECT app_people_id()))', t);
  END LOOP;
END $$;

ALTER TABLE people ENABLE ROW LEVEL SECURITY;
CREATE POLICY own_or_staff ON people
  USING ((SELECT app_is_staff()) OR id = (SELECT app_people_id()))
  WITH CHECK ((SELECT app_is_staff()) OR id = (SELECT app_people_id()));

-- employees: staff manage them; an employee with an account may read their own record (their name on /me)
ALTER TABLE employees ENABLE ROW LEVEL SECURITY;
CREATE POLICY staff_all ON employees
  USING ((SELECT app_is_staff())) WITH CHECK ((SELECT app_is_staff()));
CREATE POLICY own_read ON employees FOR SELECT
  USING (people_id = (SELECT app_people_id()));

-- ---- audit log: everyone's actions are written, only staff read it ----
-- (UPDATE and DELETE are also not granted to the app at all: the log is append-only.)
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;
CREATE POLICY staff_read ON audit_logs FOR SELECT
  USING ((SELECT app_is_staff()));
CREATE POLICY write_own_actions ON audit_logs FOR INSERT
  WITH CHECK ((SELECT app_is_system()) OR (SELECT app_user_id()) IS NOT NULL);
