-- Who signs the COE. One row only (id = 1), edited from Settings > COE signatory,
-- so a new branch head is a settings change instead of a template change.
CREATE TABLE coe_settings (
  id smallint PRIMARY KEY DEFAULT 1 CHECK (id = 1),
  signatory_name varchar(150),
  signatory_position varchar(150),
  signatory_designation varchar(150),
  office_name varchar(255) NOT NULL,
  issue_place varchar(100) NOT NULL,
  updated_at timestamptz(6),
  updated_by varchar(255)
);

-- The values the template used to hard-code. The name stays empty until it is set in Settings.
INSERT INTO coe_settings (id, signatory_designation, office_name, issue_place)
VALUES (1, 'Officer-in-Charge', 'NCR Provincial Statistical Office III', 'Makati City');

-- Settings > Audit trail lists newest first.
CREATE INDEX idx_audit_created ON audit_logs (created_at DESC);
