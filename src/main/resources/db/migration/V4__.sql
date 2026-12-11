-- Re-assert the dev admin seed password (plaintext admin123, see team vault).
-- V1 seeds admin@example.com with a stale hash and V3's ON CONFLICT (email)
-- DO NOTHING lets that stale row win on fresh databases, so the documented
-- admin123 credential never lands. This mirrors the manual repair that used
-- to be run by hand after a fresh stack:
--   UPDATE users SET password='<hash>' WHERE email='admin@example.com'
-- Additive on purpose: V1..V3 are merged and their Flyway checksums must not
-- change. Runbook repair hash transcription note: the correct hash is the
-- 60-char V3 one below (the 55-char variant missing 'RF9' is invalid).
UPDATE users
SET password   = '$2a$10$bjrtHncdmJmk1h8IvMFbaeoeccKLB6MbRF9MbT1OSen3mm6B.tp26',
    updated_at = CURRENT_TIMESTAMP
WHERE email = 'admin@example.com';
