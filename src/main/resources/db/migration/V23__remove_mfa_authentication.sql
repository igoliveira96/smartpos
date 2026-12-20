DROP TABLE mfa_challenges;
DROP TABLE user_mfa;
ALTER TABLE refresh_sessions DROP COLUMN mfa_enabled_at;
