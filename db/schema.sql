-- Web-Based Security Dashboard (rkhunter) - normalized relational schema
-- Target dialect: PostgreSQL 12+ (easy to adapt to MySQL/MariaDB).
--
-- Design notes (BCNF intent):
-- - One scan = one execution of rkhunter.
-- - A scan has many warning instances. Warnings are normalized into a catalog table.
-- - Each warning occurrence is represented by scan_warning (M:N) plus optional details.

BEGIN;

-- Overall status for a scan.
DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'scan_status') THEN
    CREATE TYPE scan_status AS ENUM ('CLEAN', 'WARNINGS', 'FOUND', 'ERROR');
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS scan (
  scan_id           BIGSERIAL PRIMARY KEY,
  started_at        TIMESTAMPTZ NOT NULL,
  finished_at       TIMESTAMPTZ,
  duration_ms       BIGINT,
  status            scan_status NOT NULL,

  -- Derived/parsed metrics
  total_files_checked INTEGER,

  -- Operational metadata
  exit_code         INTEGER,
  command           TEXT NOT NULL DEFAULT 'sudo rkhunter --check --report-warnings-only',
  host_name         TEXT,

  -- For debugging / auditing (optional; can be removed if you don't want to store it)
  stdout            TEXT,
  stderr            TEXT,

  CONSTRAINT scan_duration_nonneg CHECK (duration_ms IS NULL OR duration_ms >= 0),
  CONSTRAINT scan_files_nonneg CHECK (total_files_checked IS NULL OR total_files_checked >= 0),
  CONSTRAINT scan_finished_after_started CHECK (finished_at IS NULL OR finished_at >= started_at)
);

-- Normalized warning catalog (unique warning signature).
CREATE TABLE IF NOT EXISTS warning_type (
  warning_type_id   BIGSERIAL PRIMARY KEY,
  code              TEXT NOT NULL,          -- e.g., 'SSH_ROOT_LOGIN', 'SUSPICIOUS_FILE'
  title             TEXT NOT NULL,          -- short human label
  severity          SMALLINT NOT NULL,      -- 1..5
  CONSTRAINT warning_type_code_uniq UNIQUE (code),
  CONSTRAINT warning_type_sev_range CHECK (severity BETWEEN 1 AND 5)
);

-- Join table for warning occurrences per scan (M:N).
CREATE TABLE IF NOT EXISTS scan_warning (
  scan_id           BIGINT NOT NULL REFERENCES scan(scan_id) ON DELETE CASCADE,
  warning_type_id   BIGINT NOT NULL REFERENCES warning_type(warning_type_id),
  occurrences       INTEGER NOT NULL DEFAULT 1,
  sample_line       TEXT,                   -- representative log/output line
  PRIMARY KEY (scan_id, warning_type_id),
  CONSTRAINT scan_warning_occ_nonneg CHECK (occurrences >= 1)
);

-- Optional: store raw log lines for a scan (useful for UI drill-down).
-- Keeping as separate table prevents repeating data in scan_warning.
CREATE TABLE IF NOT EXISTS scan_log_line (
  scan_log_line_id  BIGSERIAL PRIMARY KEY,
  scan_id           BIGINT NOT NULL REFERENCES scan(scan_id) ON DELETE CASCADE,
  line_no           INTEGER NOT NULL,
  level             TEXT,                   -- e.g., 'INFO','WARNING','FOUND','ERROR' (parser-defined)
  message           TEXT NOT NULL,
  CONSTRAINT scan_log_line_scan_line_uniq UNIQUE (scan_id, line_no)
);

-- Helpful indexes for common queries.
CREATE INDEX IF NOT EXISTS idx_scan_started_at ON scan(started_at DESC);
CREATE INDEX IF NOT EXISTS idx_scan_status ON scan(status);
CREATE INDEX IF NOT EXISTS idx_scan_warning_type ON scan_warning(warning_type_id);

-- Schedule configuration (singleton row).
CREATE TABLE IF NOT EXISTS schedule_config (
  config_id     SERIAL PRIMARY KEY,
  enabled       BOOLEAN NOT NULL DEFAULT TRUE,
  cron_expr     TEXT NOT NULL DEFAULT '0 59 11 * * *',
  timezone      TEXT NOT NULL DEFAULT 'Asia/Kolkata',
  email_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  email_to      TEXT,
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO schedule_config (enabled, cron_expr, timezone, email_enabled)
SELECT TRUE, '0 59 11 * * *', 'Asia/Kolkata', FALSE
WHERE NOT EXISTS (SELECT 1 FROM schedule_config);

COMMIT;

-- Example queries:
--
-- Insert a new scan (typically done by backend) and return scan_id:
--   INSERT INTO scan(started_at, status, host_name)
--   VALUES (NOW(), 'ERROR', 'server-1')
--   RETURNING scan_id;
--
-- Retrieve last N scans for dashboard table:
--   SELECT scan_id, started_at, duration_ms, total_files_checked, status
--   FROM scan
--   ORDER BY started_at DESC
--   LIMIT 50;
--
-- Retrieve warnings for a scan:
--   SELECT wt.code, wt.title, wt.severity, sw.occurrences, sw.sample_line
--   FROM scan_warning sw
--   JOIN warning_type wt ON wt.warning_type_id = sw.warning_type_id
--   WHERE sw.scan_id = $1
--   ORDER BY wt.severity DESC, wt.code ASC;
