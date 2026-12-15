-- Hospitals are added by the platform admin. Deactivated ones are kept, not deleted.
CREATE TABLE hospital (
    id         UUID         PRIMARY KEY,
    name       VARCHAR(200) NOT NULL,
    district   VARCHAR(20)  NOT NULL CHECK (district IN (
                   'AMPARA', 'ANURADHAPURA', 'BADULLA', 'BATTICALOA', 'COLOMBO', 'GALLE', 'GAMPAHA',
                   'HAMBANTOTA', 'JAFFNA', 'KALUTARA', 'KANDY', 'KEGALLE', 'KILINOCHCHI', 'KURUNEGALA',
                   'MANNAR', 'MATALE', 'MATARA', 'MONARAGALA', 'MULLAITIVU', 'NUWARA_ELIYA',
                   'POLONNARUWA', 'PUTTALAM', 'RATNAPURA', 'TRINCOMALEE', 'VAVUNIYA')),
    active     BOOLEAN      NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL
);

-- Two hospitals can't share a name, whatever its capitalisation.
CREATE UNIQUE INDEX hospital_name_unique ON hospital (LOWER(name));

-- Hospital admins and staff are linked to one hospital; donors and platform admins have none.
ALTER TABLE app_user ADD COLUMN hospital_id UUID REFERENCES hospital (id);

CREATE INDEX app_user_hospital_id_idx ON app_user (hospital_id);
