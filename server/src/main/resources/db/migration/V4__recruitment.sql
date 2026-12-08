-- RECRUITMENT FOR APPLICANTS

ALTER TABLE people
  ALTER COLUMN email DROP NOT NULL,
  ALTER COLUMN first_name DROP NOT NULL,
  ALTER COLUMN last_name DROP NOT NULL;

ALTER TABLE users
  ADD COLUMN must_change_password boolean NOT NULL DEFAULT false;

CREATE TABLE job_postings (
  id uuid PRIMARY KEY,
  position_id uuid NOT NULL REFERENCES positions(id),
  branch_id uuid NOT NULL REFERENCES branches(id),
  title varchar(255) NOT NULL,
  requirements text,
  slots integer NOT NULL DEFAULT 1,
  status varchar(50) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'POSTED', 'CLOSED')),
  posted_by uuid REFERENCES users(id) ON DELETE SET NULL,
  posted_at timestamptz(6),
  closes_at date,
  created_at timestamptz(6) NOT NULL DEFAULT NOW()
);

CREATE TABLE applications (
  id uuid PRIMARY KEY,
  job_posting_id uuid NOT NULL REFERENCES job_postings(id),
  people_id uuid NOT NULL REFERENCES people(id),
  status varchar(50) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'UNDER_REVIEW',
                                                               'INTERVIEW', 'OFFERED', 'HIRED', 'REJECTED',
                                                               'WITHDRAWN')),
  previously_employed boolean NOT NULL DEFAULT false,
  previous_employment_details text,
  cover_letter text,
  submitted_at timestamptz(6),
  reviewed_by uuid REFERENCES users(id) ON DELETE SET NULL,
  updated_at timestamptz(6),
  UNIQUE (job_posting_id, people_id)
);

CREATE TABLE people_work_history (
  id uuid PRIMARY KEY,
  people_id uuid NOT NULL REFERENCES people(id),
  company_name varchar(255) NOT NULL,
  position_title varchar(255) NOT NULL,
  start_date date NOT NULL,
  end_date date,
  description text
);

ALTER TABLE documents
  ADD COLUMN application_id uuid REFERENCES applications(id) ON DELETE SET NULL;
ALTER TABLE messages
  ADD COLUMN application_id uuid REFERENCES applications(id) ON DELETE SET NULL;

CREATE INDEX idx_applications_status ON applications (status);
CREATE INDEX idx_applications_people ON applications (people_id);
CREATE INDEX idx_postings_status ON job_postings (status);
CREATE INDEX idx_work_history_people ON people_work_history (people_id);
