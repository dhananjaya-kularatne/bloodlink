-- Platform admins can't join a hospital, and a role given in BloodLink outranks tokens issued before it.
ALTER TABLE app_user ADD COLUMN platform_admin BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE app_user ADD COLUMN role_assigned_at TIMESTAMPTZ;
