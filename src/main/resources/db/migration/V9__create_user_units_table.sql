CREATE TABLE user_units (
    user_id UUID NOT NULL REFERENCES users(id),
    unit_id UUID NOT NULL REFERENCES units(id),
    PRIMARY KEY (user_id, unit_id)
);

CREATE INDEX idx_user_units_unit_id
    ON user_units(unit_id);