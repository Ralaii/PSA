-- COE request log: keep the exact PDF that was issued, and delete entries softly (they can be restored).

-- The PDF as it was when the request was logged. Kept in the database (like coe_footer_logos), so it is in
-- every backup and covered by Row Level Security. Separate table, so listing the log never loads the bytes.
CREATE TABLE coe_request_pdfs (
  coe_request_id uuid PRIMARY KEY REFERENCES coe_requests(id) ON DELETE CASCADE,
  data bytea NOT NULL
);

ALTER TABLE coe_request_pdfs ENABLE ROW LEVEL SECURITY;
CREATE POLICY staff_all ON coe_request_pdfs
  USING ((SELECT app_is_staff())) WITH CHECK ((SELECT app_is_staff()));

-- Soft delete: a deleted entry is hidden but kept, with its PDF.
ALTER TABLE coe_requests
  ADD COLUMN deleted_at timestamptz(6),
  ADD COLUMN deleted_by uuid REFERENCES users(id) ON DELETE SET NULL;

-- A COE no. must be unique among entries still in use; a deleted one frees its number.
DROP INDEX uq_coe_requests_coe_number;
CREATE UNIQUE INDEX uq_coe_requests_coe_number ON coe_requests (lower(coe_number)) WHERE deleted_at IS NULL;
