-- A donor found for a request. It starts PENDING until the donor answers.
CREATE TABLE request_match (
    id           UUID        PRIMARY KEY,
    request_id   UUID        NOT NULL REFERENCES blood_request (id),
    donor_id     UUID        NOT NULL REFERENCES donor_profile (id),
    status       VARCHAR(8)  NOT NULL CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'DONATED')),
    responded_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL,
    -- A donor is matched to a request at most once; this also indexes request_id.
    CONSTRAINT request_match_request_donor_unique UNIQUE (request_id, donor_id)
);

CREATE INDEX request_match_donor_idx ON request_match (donor_id);
