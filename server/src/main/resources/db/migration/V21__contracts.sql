-- Contracts become the record of a person's service: one row per contract, extensions point to
-- the contract they extend, and each contract lists the survey(s) (projects) it covers.

ALTER TABLE employment_contracts
  ADD COLUMN parent_contract_id uuid REFERENCES employment_contracts(id),
  ADD COLUMN title varchar(255),
  ADD COLUMN training_start date,
  ADD COLUMN training_end date,
  ADD COLUMN training_hours integer CHECK (training_hours IS NULL OR training_hours >= 0),
  ADD COLUMN updated_at timestamptz(6),
  ADD CONSTRAINT employment_contracts_training_check
    CHECK (training_end IS NULL OR training_start IS NULL OR training_end >= training_start);

CREATE INDEX idx_contracts_parent ON employment_contracts (parent_contract_id)
  WHERE parent_contract_id IS NOT NULL;
CREATE INDEX idx_contracts_end ON employment_contracts (end_date);

CREATE TABLE contract_projects (
  contract_id uuid NOT NULL REFERENCES employment_contracts(id) ON DELETE CASCADE,
  project_id uuid NOT NULL REFERENCES project(id),
  PRIMARY KEY (contract_id, project_id)
);
CREATE INDEX idx_contract_projects_project ON contract_projects (project_id);

ALTER TABLE contract_projects ENABLE ROW LEVEL SECURITY;
CREATE POLICY staff_all ON contract_projects
  USING ((SELECT app_is_staff())) WITH CHECK ((SELECT app_is_staff()));

-- employees created before contracts were tracked: one contract from the dates on their record
INSERT INTO employment_contracts (id, employee_id, position_id, employment_category, start_date, end_date, created_at)
SELECT gen_random_uuid(), e.id, e.position_id, e.employment_category,
       COALESCE(e.contract_start_date, e.hire_date),
       CASE WHEN e.contract_end_date >= COALESCE(e.contract_start_date, e.hire_date)
            THEN e.contract_end_date END,
       now()
FROM employees e
WHERE e.position_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM employment_contracts c WHERE c.employee_id = e.id);
