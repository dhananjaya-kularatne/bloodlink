-- One profile per donor, created and edited only by that donor.
CREATE TABLE donor_profile (
    id                 UUID        PRIMARY KEY,
    user_id            UUID        NOT NULL UNIQUE REFERENCES app_user (id),
    blood_group        VARCHAR(6)  NOT NULL CHECK (blood_group IN (
                           'O_NEG', 'O_POS', 'A_NEG', 'A_POS', 'B_NEG', 'B_POS', 'AB_NEG', 'AB_POS')),
    district           VARCHAR(20) NOT NULL CHECK (district IN (
                           'AMPARA', 'ANURADHAPURA', 'BADULLA', 'BATTICALOA', 'COLOMBO', 'GALLE', 'GAMPAHA',
                           'HAMBANTOTA', 'JAFFNA', 'KALUTARA', 'KANDY', 'KEGALLE', 'KILINOCHCHI', 'KURUNEGALA',
                           'MANNAR', 'MATALE', 'MATARA', 'MONARAGALA', 'MULLAITIVU', 'NUWARA_ELIYA',
                           'POLONNARUWA', 'PUTTALAM', 'RATNAPURA', 'TRINCOMALEE', 'VAVUNIYA')),
    -- Stored as +947XXXXXXXX; shared with a hospital only after the donor accepts a request.
    phone              VARCHAR(12) NOT NULL,
    date_of_birth      DATE        NOT NULL,
    last_donation_date DATE        CHECK (last_donation_date >= date_of_birth),
    available          BOOLEAN     NOT NULL,
    created_at         TIMESTAMPTZ NOT NULL,
    updated_at         TIMESTAMPTZ NOT NULL
);

-- Matching looks donors up by blood group and district.
CREATE INDEX donor_profile_group_district_idx ON donor_profile (blood_group, district);
