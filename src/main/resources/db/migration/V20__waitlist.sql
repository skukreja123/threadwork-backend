-- The Founding 100: people who sign up before launch. The first 100 get their first month of Pro free.
-- contact is an email (lower case) or a WhatsApp number (+92…), stored the same way each time so one person
-- signing up twice keeps their place.
CREATE TABLE waitlist (
  id bigserial PRIMARY KEY,
  name varchar(80) NOT NULL,
  contact varchar(120) NOT NULL UNIQUE,
  wants varchar(20) NOT NULL,
  society varchar(120),
  created_at timestamptz NOT NULL DEFAULT now()
);
