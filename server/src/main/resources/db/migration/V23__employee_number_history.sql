-- Earlier employee numbers: each change keeps the old number with the year hired, when it
-- changed and who changed it.
CREATE TABLE employee_number_history (
  id uuid PRIMARY KEY,
  employee_id uuid NOT NULL REFERENCES employees(id),
  old_number varchar(255) NOT NULL,
  new_number varchar(255) NOT NULL,
  year_hired integer,
  changed_by uuid REFERENCES users(id) ON DELETE SET NULL,
  changed_at timestamptz(6) NOT NULL DEFAULT now()
);

CREATE INDEX idx_employee_number_history_employee ON employee_number_history (employee_id, changed_at DESC);

ALTER TABLE employee_number_history ENABLE ROW LEVEL SECURITY;
CREATE POLICY staff_all ON employee_number_history
  USING ((SELECT app_is_staff())) WITH CHECK ((SELECT app_is_staff()));
