CREATE TABLE mfa_challenges (
    id UUID PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    purpose VARCHAR(20) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    consumed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_mfa_challenges_token_hash
        UNIQUE (token_hash),

    CONSTRAINT ck_mfa_challenges_token_hash
        CHECK (token_hash ~ '^[0-9a-f]{64}$'),

    CONSTRAINT ck_mfa_challenges_purpose
        CHECK (purpose IN ('LOGIN', 'SETUP')),

    CONSTRAINT ck_mfa_challenges_attempts_non_negative
        CHECK (attempts >= 0),

    CONSTRAINT ck_mfa_challenges_expiration
        CHECK (expires_at > created_at),

    CONSTRAINT ck_mfa_challenges_consumption
        CHECK (
            consumed_at IS NULL
            OR (consumed_at >= created_at AND consumed_at < expires_at)
        )
);

CREATE INDEX ix_mfa_challenges_user
    ON mfa_challenges(user_id);

CREATE INDEX ix_mfa_challenges_expires_at
    ON mfa_challenges(expires_at);
