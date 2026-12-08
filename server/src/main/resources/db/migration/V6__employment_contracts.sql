ALTER TABLE documents
  ADD COLUMN size_bytes bigint,
  ADD COLUMN expires_at date,
  ADD COLUMN deleted_at timestamptz(6),
  ADD COLUMN deleted_by uuid REFERENCES users(id) ON DELETE SET NULL;

ALTER TABLE documents DROP CONSTRAINT documents_type_check;
ALTER TABLE documents ADD CONSTRAINT documents_type_check
  CHECK (type IN ('RESUME', 'CONTRACT', 'CERTIFICATE', 'GOVERNMENT_ID', 'CLEARANCE', 'MEDICAL', 'OTHER'));

CREATE INDEX idx_documents_active ON documents (people_id) WHERE deleted_at IS NULL;

CREATE TABLE employment_contracts (
  id uuid PRIMARY KEY,
  employee_id uuid NOT NULL REFERENCES employees(id),
  position_id uuid NOT NULL REFERENCES positions(id),
  employment_category varchar(255) NOT NULL CHECK (employment_category IN ('PROBATIONARY', 'REGULAR', 'CONTRACTUAL', 'INTERN')),
  start_date date NOT NULL,
  end_date date,
  document_id uuid REFERENCES documents(id) ON DELETE SET NULL,
  remarks text,
  created_by uuid REFERENCES users(id) ON DELETE SET NULL,
  created_at timestamptz(6) NOT NULL DEFAULT NOW(),
  CONSTRAINT employment_contracts_dates_check
                                  CHECK (end_date IS NULL OR end_date >= start_date)
);

CREATE INDEX idx_contracts_employee ON employment_contracts (employee_id, start_date DESC);

ALTER TABLE employees
  ADD COLUMN separation_date date,
  ADD COLUMN separation_reason varchar(255),
  ADD COLUMN rehire_eligibility varchar(50)
    CHECK (rehire_eligibility IN ('ELIGIBLE', 'CONDITIONAL', 'NOT_ELIGIBLE')),
  ADD COLUMN rehire_remarks text;

CREATE TABLE audit_logs (
  id uuid PRIMARY KEY,
  actor_user_id uuid REFERENCES users(id) ON DELETE SET NULL,
  actor_username varchar(255),
  action varchar(50) NOT NULL,
  entity_type varchar(100) NOT NULL,
  entity_id uuid,
  changes jsonb,
  ip_address varchar(45),
  created_at timestamptz(6) NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_entity ON audit_logs (entity_type, entity_id, created_at DESC);
CREATE INDEX idx_audit_actor ON audit_logs (actor_user_id, created_at DESC);