-- The Choreo IAM username, shown next to the name so people can tell accounts apart.
ALTER TABLE app_user ADD COLUMN username VARCHAR(255);
