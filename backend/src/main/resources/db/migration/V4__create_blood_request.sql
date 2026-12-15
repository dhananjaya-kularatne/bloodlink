-- A hospital's request for blood, posted by its admin or staff.
CREATE TABLE blood_request (
    id           UUID         PRIMARY KEY,
    hospital_id  UUID         NOT NULL REFERENCES hospital (id),
    blood_group  VARCHAR(6)   NOT NULL CHECK (blood_group IN (
                     'O_NEG', 'O_POS', 'A_NEG', 'A_POS', 'B_NEG', 'B_POS', 'AB_NEG', 'AB_POS')),
    units_needed INTEGER      NOT NULL CHECK (units_needed BETWEEN 1 AND 20),
    urgency      VARCHAR(6)   NOT NULL CHECK (urgency IN ('NORMAL', 'URGENT')),
    needed_by    DATE         NOT NULL,
    notes        VARCHAR(500),
    status       VARCHAR(9)   NOT NULL CHECK (status IN ('OPEN', 'FULFILLED', 'CANCELLED', 'EXPIRED')),
    created_by   UUID         NOT NULL REFERENCES app_user (id),
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL
);

-- Hospitals list their own requests, newest first.
CREATE INDEX blood_request_hospital_idx ON blood_request (hospital_id, created_at DESC);
CREATE INDEX blood_request_created_by_idx ON blood_request (created_by);
