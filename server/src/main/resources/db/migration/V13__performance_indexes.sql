-- Indexes for the lookups the app runs often. Postgres does not index foreign keys
-- on its own; columns already covered by a UNIQUE constraint or an earlier index are skipped.

-- Sessions: "is this session still valid" is the PK, but revoking every session of a user (AccountService) and the nightly cleanup (SessionService) scan the whole table.
CREATE INDEX idx_sessions_user_active ON sessions (user_id) WHERE revoked_at IS NULL;
CREATE INDEX idx_sessions_expires ON sessions (expires_at);

-- An employee's projects, newest first: the COE project table (HrRepository).
-- (project_id lookups are already covered by UNIQUE (project_id, project_employee_num).)
CREATE INDEX idx_project_assignment_employee ON project_assignment (employee_id, start_date DESC);

-- A person's addresses and education, loaded on every employee/applicant detail page.
CREATE INDEX idx_people_address_people ON people_address (people_id);
CREATE INDEX idx_people_education_people ON people_education (people_id);

-- Positions masterlist counts, per position, how many employees, contracts and
-- postings use it (PositionRepository): one lookup per row of the list.
CREATE INDEX idx_employees_position ON employees (position_id);
CREATE INDEX idx_contracts_position ON employment_contracts (position_id);
CREATE INDEX idx_job_postings_position ON job_postings (position_id);

-- Dashboard "contracts ending soon": contract_end_date <= :until, soonest first.
CREATE INDEX idx_employees_contract_end ON employees (contract_end_date)
  WHERE contract_end_date IS NOT NULL;

-- Files page lists active files newest first; the Trash lists deleted files newest
-- first, and the purge job finds the ones deleted before the cutoff.
CREATE INDEX idx_documents_active_uploaded ON documents (uploaded_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX idx_documents_trash ON documents (deleted_at DESC) WHERE deleted_at IS NOT NULL;

-- Audit trail filtered by type and action, newest first; also the dashboard's
-- "COEs issued this month" count (entity_type = 'COE', action = 'GENERATE', date range).
CREATE INDEX idx_audit_type_action ON audit_logs (entity_type, action, created_at DESC);
