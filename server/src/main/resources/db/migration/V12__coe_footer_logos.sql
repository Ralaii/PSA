-- Masterlist of logos HR can pick for the left side of the COE footer
-- (the right side is always the PSA QR logo). Managed in Settings > COE signatory.
CREATE TABLE coe_footer_logos (
  id uuid PRIMARY KEY,
  name varchar(100) NOT NULL,
  mime_type varchar(50) NOT NULL,
  data bytea NOT NULL,
  is_default boolean NOT NULL DEFAULT false,
  created_at timestamptz(6),
  created_by varchar(255)
);

CREATE UNIQUE INDEX uq_coe_footer_logos_name ON coe_footer_logos (lower(name));
-- At most one default: the logo the COE form picks until HR chooses another.
CREATE UNIQUE INDEX uq_coe_footer_logos_default ON coe_footer_logos (is_default) WHERE is_default;
