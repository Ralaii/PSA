-- Who created the employee record and when. Rows created before this migration stay NULL.
ALTER TABLE employees
  ADD COLUMN created_at timestamptz(6),
  ADD COLUMN created_by varchar(255);
