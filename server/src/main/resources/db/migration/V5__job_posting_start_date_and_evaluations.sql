ALTER TABLE job_postings ADD COLUMN starts_at date;

ALTER TABLE job_postings
  ADD CONSTRAINT job_postings_dates_check
    CHECK (starts_at IS NULL OR closes_at IS NULL OR closes_at >= starts_at);

CREATE TABLE employee_evaluations (
  id                     uuid PRIMARY KEY,
  employee_id            uuid NOT NULL REFERENCES employees(id),
  project_assignment_id  uuid REFERENCES project_assignment(id),
  evaluated_by           uuid NOT NULL REFERENCES users(id),
  period_start           date NOT NULL,
  period_end             date NOT NULL,
  rating                 smallint NOT NULL CHECK (rating BETWEEN 1 AND 5),
  rehire_recommendation  varchar(30) NOT NULL
    CONSTRAINT employee_evaluations_rehire_check
      CHECK (rehire_recommendation IN ('RECOMMENDED', 'WITH_RESERVATIONS', 'NOT_RECOMMENDED')),
  comments               text,
  created_at             timestamptz NOT NULL DEFAULT now(),
  CONSTRAINT evaluation_period_check CHECK (period_end >= period_start),
  CONSTRAINT evaluation_once_per_period
    UNIQUE (employee_id, evaluated_by, period_start, period_end)
);

CREATE INDEX employee_evaluations_employee_idx ON employee_evaluations (employee_id);