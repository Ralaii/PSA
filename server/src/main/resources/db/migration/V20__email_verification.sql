-- Email verification. An account's email counts as verified while people.email still equals
-- users.verified_email, so changing the email makes it unverified again without extra work.
ALTER TABLE users
  ADD COLUMN verified_email    varchar(255),
  ADD COLUMN email_verified_at timestamptz(6);

-- Accounts made from an invitation proved their address by opening the emailed link.
UPDATE users u
SET verified_email = p.email,
    email_verified_at = i.accepted_at
FROM invitations i, people p
WHERE i.accepted_user_id = u.id
  AND p.id = u.people_id
  AND lower(p.email) = lower(i.email);

-- One-time "confirm your email" links. Only a SHA-256 hash of the token is stored.
-- Used before sign-in (sign-ups awaiting approval can't sign in), so no row level security.
CREATE TABLE email_verifications (
  id          uuid PRIMARY KEY,
  user_id     uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  email       varchar(255) NOT NULL,
  token_hash  varchar(64)  NOT NULL UNIQUE,
  created_at  timestamptz(6) NOT NULL DEFAULT NOW(),
  expires_at  timestamptz(6) NOT NULL,
  used_at     timestamptz(6)
);

CREATE INDEX idx_email_verifications_user ON email_verifications (user_id);
