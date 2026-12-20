ALTER TABLE refresh_sessions ADD COLUMN mfa_enabled_at TIMESTAMPTZ;

ALTER TABLE mfa_challenges DROP CONSTRAINT ck_mfa_challenges_purpose;
ALTER TABLE mfa_challenges ADD CONSTRAINT ck_mfa_challenges_purpose
    CHECK (purpose IN ('LOGIN', 'SETUP', 'DISABLE'));

CREATE INDEX ix_mfa_challenges_user_created_at ON mfa_challenges(user_id, created_at);
