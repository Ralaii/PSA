-- Settings > Masterlist > Branches counts, per branch, the employees and job postings
-- using it (one lookup per row), and a branch can't be deleted while either does.
CREATE INDEX idx_employees_branch ON employees (branch_id);
CREATE INDEX idx_job_postings_branch ON job_postings (branch_id);
