-- A branch is known by its name; the location is optional extra detail.
-- (Groundwork for the admin-only Settings > Branches masterlist.)

-- Rows saved with only a location take it as their name, so none are left without one.
UPDATE branches
SET name = location
WHERE name IS NULL OR btrim(name) = '';

ALTER TABLE branches
  ALTER COLUMN name SET NOT NULL,
  ALTER COLUMN location DROP NOT NULL;
