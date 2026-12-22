-- Whether Choreo IAM has confirmed the user owns their email; hospital roles need it.
ALTER TABLE app_user ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;
