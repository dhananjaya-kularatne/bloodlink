-- The name a donor gives on their profile, shown to a hospital only when their account has no name.
ALTER TABLE donor_profile ADD COLUMN full_name VARCHAR(255);
