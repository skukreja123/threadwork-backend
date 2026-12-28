-- AI pictures drawn each day, for the admin's usage bar. Days are UTC days, because Cloudflare's free allowance
-- (10,000 neurons a day) resets at 00:00 UTC.
CREATE TABLE ai_usage (
  day date PRIMARY KEY,
  pictures integer NOT NULL DEFAULT 0
);
