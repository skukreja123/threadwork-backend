-- Sign in with Google: the Google account a user signed in with, and no password needed for those accounts
ALTER TABLE users ADD COLUMN google_sub text UNIQUE;
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;
