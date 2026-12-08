ALTER TABLE people
  ADD COLUMN name_ext varchar(50),
  ADD COLUMN alt_email varchar(255),
  ADD COLUMN online_references text;

ALTER TABLE applications
  ALTER COLUMN job_posting_id DROP NOT NULL;

ALTER TABLE applications
  ADD CONSTRAINT applications_posting_required_check
    CHECK (status = 'DRAFT' OR job_posting_id IS NOT NULL);

CREATE UNIQUE INDEX uq_applications_one_draft
  ON applications (people_id) WHERE status = 'DRAFT';