DROP TABLE IF EXISTS project_assignment, documents, employee_education,
    employee_address, employees CASCADE;

CREATE TABLE people
(
  id                uuid PRIMARY KEY,
  first_name        varchar(255) NOT NULL,
  last_name         varchar(255) NOT NULL,
  middle_name       varchar(255),
  birth_date        date,
  gender            varchar(255),
  civil_status      varchar(255) CHECK (civil_status IN
                                        ('SINGLE', 'MARRIED', 'WIDOWED', 'SEPARATED', 'OTHERS')),
  pagibig_number    varchar(255),
  philhealth_number varchar(255),
  philsys_number    varchar(255),
  tin_number        varchar(255),
  telephone_number varchar(255),
  phone_number varchar(255),
  email varchar(255) NOT NULL UNIQUE,
  updated_at timestamptz(6),
  updated_by varchar(255)
);

ALTER TABLE users ADD COLUMN people_id uuid;
INSERT INTO people(id, first_name, last_name, email)
SELECT id, username, '-', username || '@placeholder.holder' FROM users;

UPDATE users SET people_id = id;
ALTER TABLE users
  ALTER COLUMN people_id SET NOT NULL,
  ADD CONSTRAINT uq_users_people UNIQUE (people_id),
  ADD CONSTRAINT fk_users_people FOREIGN KEY (people_id) REFERENCES people(id);

CREATE TABLE employees (
  id uuid PRIMARY KEY,
  people_id uuid NOT NULL UNIQUE REFERENCES people(id),
  employee_number varchar(255) NOT NULL UNIQUE,
  position_id uuid REFERENCES positions(id),
  department varchar(255),
  branch_id uuid REFERENCES branches(id),
  hire_date date NOT NULL,
  status varchar(255) NOT NULL CHECK (status IN ('EMPLOYED', 'ON_LEAVE', 'SUSPENDED', 'TERMINATED', 'END_OF_CONTRACT', 'RETIRED', 'RESIGNED')),
  employment_category varchar(255) NOT NULL CHECK (employment_category IN ('PROBATIONARY', 'REGULAR', 'CONTRACTUAL', 'INTERN')),
  contract_start_date date,
  contract_end_date date,
  updated_at timestamptz(6),
  updated_by varchar(255)
);

CREATE TABLE people_address (
  id uuid PRIMARY KEY,
  people_id uuid NOT NULL REFERENCES people(id),
  address_type varchar(255) CHECK (address_type IN ('PRESENT', 'RESIDENTIAL', 'PERMANENT')),
  house_num varchar(255),
  street varchar(255),
  subdivision varchar(255),
  barangay varchar(255),
  city_municipality varchar(255),
  province varchar(255),
  postal_code varchar(255)
);

CREATE TABLE people_education (
  id uuid PRIMARY KEY,
  people_id uuid NOT NULL REFERENCES people(id),
  education_level varchar(255) NOT NULL CHECK (education_level IN ('ELEMENTARY', 'SECONDARY', 'VOCATIONAL', 'COLLEGE', 'GRADUATE')),
  school_name varchar(255) NOT NULL,
  course varchar(255),
  highest_level varchar(255),
  honors varchar(255),
  year_from integer NOT NULL,
  year_to integer
);

CREATE TABLE documents (
  id uuid PRIMARY KEY,
  people_id uuid NOT NULL REFERENCES people(id),
  type varchar(255) NOT NULL CHECK (type IN ('RESUME', 'CONTRACT', 'CERTIFICATE')),
  file_name varchar(255),
  content_type varchar(255),
  storage_path varchar(255),
  uploaded_at date
);

CREATE TABLE project_assignment (
  id uuid PRIMARY KEY,
  employee_id uuid NOT NULL REFERENCES employees(id),
  project_id UUID NOT NULL REFERENCES project(id),
  project_employee_num varchar(255),
  project_position varchar(255),
  start_date date NOT NULL,
  end_date date,
  UNIQUE (project_id, project_employee_num)
);

CREATE TABLE messages (
  id uuid PRIMARY KEY,
  sender_id uuid REFERENCES users(id) ON DELETE SET NULL,
  type varchar(100) NOT NULL DEFAULT 'GENERAL' CHECK (type IN ('GENERAL', 'SYSTEM', 'INTERVIEW', 'APPLICATION_UPDATE')),
  subject varchar(255) NOT NULL,
  body text NOT NULL,
  created_at timestamptz(6) NOT NULL DEFAULT NOW()
);

CREATE TABLE message_recipients (
  id uuid PRIMARY KEY,
  message_id uuid NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
  recipient_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  read_at timestamptz(6),
  UNIQUE (message_id, recipient_id)
);

CREATE INDEX idx_message_recipients_inbox
  ON message_recipients (recipient_id);
CREATE INDEX idx_messages_sender
  ON messages (sender_id);
CREATE INDEX idx_messages_recipients_unread
  ON message_recipients (recipient_id) WHERE read_at IS NULL;