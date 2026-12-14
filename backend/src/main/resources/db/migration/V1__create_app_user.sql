-- Everyone who has signed in at least once. Roles are not stored: they come from each token.
CREATE TABLE app_user (
    id          UUID         PRIMARY KEY,
    iam_subject VARCHAR(255) NOT NULL UNIQUE,
    email       VARCHAR(320),
    given_name  VARCHAR(255),
    family_name VARCHAR(255),
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL
);
