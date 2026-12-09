-- Every save of a contract's remarks / Unsatisfactory tag, kept for staff (HR and Admins).
-- The audit log is for Admins only; this is the history HR can read. Rows are never changed.
CREATE TABLE contract_evaluation_history (
  id uuid PRIMARY KEY,
  contract_id uuid NOT NULL REFERENCES employment_contracts(id),
  remarks text,
  unsatisfactory boolean NOT NULL,
  unsatisfactory_reason text,
  changed_by uuid REFERENCES users(id) ON DELETE SET NULL,
  changed_at timestamptz(6) NOT NULL DEFAULT now()
);

CREATE INDEX idx_contract_evaluation_history_contract
  ON contract_evaluation_history (contract_id, changed_at DESC);

ALTER TABLE contract_evaluation_history ENABLE ROW LEVEL SECURITY;
CREATE POLICY staff_all ON contract_evaluation_history
  USING ((SELECT app_is_staff())) WITH CHECK ((SELECT app_is_staff()));

-- remarks or tags saved before this table existed: their current state as the first entry
INSERT INTO contract_evaluation_history (id, contract_id, remarks, unsatisfactory, unsatisfactory_reason, changed_by, changed_at)
SELECT gen_random_uuid(), c.id, c.remarks, c.unsatisfactory, c.unsatisfactory_reason, c.evaluated_by, c.evaluated_at
FROM employment_contracts c
WHERE c.evaluated_at IS NOT NULL;
