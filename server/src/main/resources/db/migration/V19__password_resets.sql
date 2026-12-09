-- Forgot password: a one-time link emailed to the account's address.
-- Only a SHA-256 hash of the link's token is stored. Like users and sessions, this table is used
-- before anyone is signed in, so it has no row level security; the service checks everything.
CREATE TABLE password_resets (
  id          uuid PRIMARY KEY,
  user_id     uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  token_hash  varchar(64) NOT NULL UNIQUE,
  created_at  timestamptz(6) NOT NULL DEFAULT NOW(),
  expires_at  timestamptz(6) NOT NULL,
  used_at     timestamptz(6)
);

CREATE INDEX idx_password_resets_user ON password_resets (user_id);
