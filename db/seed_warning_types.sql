-- Optional seed data for common rkhunter warning categories.
-- You can extend this list as your parser improves.

INSERT INTO warning_type(code, title, severity) VALUES
  ('RKHTR_GENERAL_WARNING', 'General rkhunter warning', 3),
  ('RKHTR_FOUND', 'Potential rootkit found', 5),
  ('SSH_CONFIG_WARNING', 'SSH configuration warning', 3),
  ('FILE_PROPERTIES', 'File properties changed', 4),
  ('SUSPICIOUS_FILES', 'Suspicious files detected', 4),
  ('HIDDEN_FILES', 'Hidden files detected', 4),
  ('NETWORK_TOOLS', 'Suspicious network tool output', 3)
ON CONFLICT (code) DO NOTHING;

