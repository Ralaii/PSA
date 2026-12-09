-- COE request log: staff record each COE someone actually asked for (walk-in or email).
-- Previews are not logged here; they stay in the audit log only.
CREATE TABLE coe_requests (
  id uuid PRIMARY KEY,
  employee_id uuid NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
  channel varchar(10) NOT NULL CHECK (channel IN ('WALK_IN', 'EMAIL')),
  purpose varchar(200),
  requested_on date NOT NULL,
  reference_number varchar(50) NOT NULL,
  coe_number varchar(50) NOT NULL,
  logged_by uuid REFERENCES users(id) ON DELETE SET NULL,
  created_at timestamptz(6) NOT NULL DEFAULT now()
);

CREATE INDEX idx_coe_requests_employee ON coe_requests (employee_id, requested_on DESC, created_at DESC);
CREATE UNIQUE INDEX uq_coe_requests_coe_number ON coe_requests (lower(coe_number));

ALTER TABLE coe_requests ENABLE ROW LEVEL SECURITY;
CREATE POLICY staff_all ON coe_requests
  USING ((SELECT app_is_staff())) WITH CHECK ((SELECT app_is_staff()));
