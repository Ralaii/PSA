-- Supervisor remarks and the Unsatisfactory tag, per contract. A tag always needs its reason;
-- adding a new contract for a tagged person shows that reason as a rehire warning.
ALTER TABLE employment_contracts
  ADD COLUMN unsatisfactory boolean NOT NULL DEFAULT false,
  ADD COLUMN unsatisfactory_reason text,
  ADD COLUMN evaluated_by uuid REFERENCES users(id) ON DELETE SET NULL,
  ADD COLUMN evaluated_at timestamptz(6),
  ADD CONSTRAINT employment_contracts_unsatisfactory_reason_check
    CHECK (NOT unsatisfactory OR length(btrim(coalesce(unsatisfactory_reason, ''))) > 0);

CREATE INDEX idx_contracts_unsatisfactory ON employment_contracts (employee_id) WHERE unsatisfactory;
