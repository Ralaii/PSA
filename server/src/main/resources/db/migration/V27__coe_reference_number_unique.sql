-- The reference no. on a COE must be unique, like the COE no.: among entries still in use, case ignored.
-- A deleted entry frees its number.

-- Stop with a clear message instead of a bare index error if the log already has duplicates.
DO $$
DECLARE dupes text;
BEGIN
  SELECT string_agg(ref, ', ') INTO dupes FROM (
    SELECT min(reference_number) AS ref
    FROM coe_requests
    WHERE deleted_at IS NULL
    GROUP BY lower(reference_number)
    HAVING count(*) > 1
  ) d;
  IF dupes IS NOT NULL THEN
    RAISE EXCEPTION 'COE requests share these reference numbers: %. Change or delete the extra entries, then start the app again.', dupes;
  END IF;
END $$;

CREATE UNIQUE INDEX uq_coe_requests_reference_number
  ON coe_requests (lower(reference_number)) WHERE deleted_at IS NULL;
