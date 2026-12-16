-- The hospital role from the user's latest token, so admins can only link real staff accounts.
ALTER TABLE app_user ADD COLUMN hospital_role VARCHAR(20)
    CHECK (hospital_role IN ('HOSPITAL_ADMIN', 'HOSPITAL_STAFF'));
