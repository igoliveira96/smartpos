CREATE TABLE user_mfa (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    mfa_secret_encrypted TEXT,
    mfa_enabled_at TIMESTAMPTZ,
    mfa_last_used_step BIGINT,

    CONSTRAINT ck_user_mfa_enabled
        CHECK (
            NOT mfa_enabled
            OR (mfa_secret_encrypted IS NOT NULL AND mfa_enabled_at IS NOT NULL)
        ),

    CONSTRAINT ck_user_mfa_secret_not_blank
        CHECK (mfa_secret_encrypted IS NULL OR BTRIM(mfa_secret_encrypted) <> ''),

    CONSTRAINT ck_user_mfa_last_used_step_non_negative
        CHECK (mfa_last_used_step IS NULL OR mfa_last_used_step >= 0)
);
