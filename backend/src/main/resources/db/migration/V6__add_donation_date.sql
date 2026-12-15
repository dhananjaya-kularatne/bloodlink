-- The day the hospital confirmed the donation; set exactly when a match is DONATED.
ALTER TABLE request_match ADD COLUMN donated_on DATE;
ALTER TABLE request_match ADD CONSTRAINT request_match_donated_on_check
    CHECK ((status = 'DONATED') = (donated_on IS NOT NULL));
