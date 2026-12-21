CREATE TABLE IF NOT EXISTS scan_rate_limits (
  ip_hash TEXT PRIMARY KEY,
  window_start INTEGER NOT NULL,
  requests INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_scan_rate_limits_window
  ON scan_rate_limits(window_start);
