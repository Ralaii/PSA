-- Settings > Accounts > Invite: an admin invites someone by email to become HR or Admin.
-- Only a SHA-256 hash of the link's token is stored; the link itself is shown once.
CREATE TABLE invitations (
  id               uuid PRIMARY KEY,
  email            varchar(255) NOT NULL,
  role             varchar(20)  NOT NULL CHECK (role IN ('HR', 'ADMIN')),
  token_hash       varchar(64)  NOT NULL UNIQUE,
  invited_by       uuid REFERENCES users(id) ON DELETE SET NULL,
  created_at       timestamptz(6) NOT NULL DEFAULT NOW(),
  expires_at       timestamptz(6) NOT NULL,
  accepted_at      timestamptz(6),
  accepted_user_id uuid REFERENCES users(id) ON DELETE SET NULL,
  revoked_at       timestamptz(6)
);

-- "is there already an open invite for this email?"
CREATE INDEX idx_invitations_open_email ON invitations (lower(email))
  WHERE accepted_at IS NULL AND revoked_at IS NULL;
