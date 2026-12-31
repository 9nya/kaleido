-- Kaleido license server schema (Cloudflare D1 database "mod-licenses").
-- Apply with: npx wrangler d1 execute mod-licenses --file=schema.sql --remote

CREATE TABLE IF NOT EXISTS licenses (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  key_hash TEXT NOT NULL UNIQUE,     -- SHA-256 hex of the canonical key; the key itself is never stored
  key_hint TEXT NOT NULL,            -- last 4 characters, shown in admin list
  created_at INTEGER NOT NULL,       -- unix seconds
  expires_at INTEGER NOT NULL,       -- unix seconds
  revoked INTEGER NOT NULL DEFAULT 0,
  revoked_at INTEGER,
  note TEXT
);

CREATE TABLE IF NOT EXISTS devices (
  license_id INTEGER NOT NULL,
  install_id TEXT NOT NULL,
  first_seen INTEGER NOT NULL,
  last_seen INTEGER NOT NULL,
  PRIMARY KEY (license_id, install_id),
  FOREIGN KEY (license_id) REFERENCES licenses(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rate_limits (
  bucket TEXT PRIMARY KEY,
  window_start INTEGER NOT NULL,
  count INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_devices_license ON devices(license_id);
