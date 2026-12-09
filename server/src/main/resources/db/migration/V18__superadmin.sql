-- One Super Admin: can do everything an Admin can, plus manage Admins. Admins can't touch it.
-- Who it is comes from SUPERADMIN_USERNAME (applied at startup while there is none).

ALTER TABLE users DROP CONSTRAINT users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check
  CHECK (role IN ('APPLICANT', 'USER', 'ADMIN', 'HR', 'SUPERADMIN'));

-- never more than one
CREATE UNIQUE INDEX uq_users_single_superadmin ON users (role) WHERE role = 'SUPERADMIN';

-- Row Level Security: the Super Admin is staff too
CREATE OR REPLACE FUNCTION app_is_staff() RETURNS boolean
  LANGUAGE sql STABLE SECURITY DEFINER SET search_path = public AS
$$ SELECT app_is_system() OR EXISTS (
     SELECT 1 FROM users u
     WHERE u.id = app_user_id() AND u.role IN ('SUPERADMIN', 'ADMIN', 'HR') AND u.status = 'ACTIVE') $$;
