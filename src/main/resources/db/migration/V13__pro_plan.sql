-- Naqsh Pro, sold by hand for now: the customer pays (JazzCash or Easypaisa) and an admin switches Pro on for some months.
-- pro_until: Pro lasts until then (empty or past: the free plan).
-- ai_month: the month (Asia/Karachi, 'YYYY-MM') that ai_used counts, so the AI allowance starts again each month.
ALTER TABLE users ADD COLUMN pro_until timestamptz, ADD COLUMN ai_month text;
-- the old plan names were never sold; everyone starts on the free plan with a fresh allowance
UPDATE users SET plan = 'free', ai_used = 0;

-- each time Pro is given or taken away, and why (e.g. "JazzCash ref 123456"), so payments can be checked later
CREATE TABLE pro_grants (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  months int NOT NULL,            -- 0 when Pro was taken away
  pro_until timestamptz,          -- what it was set to
  note text,
  granted_by uuid REFERENCES users(id) ON DELETE SET NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX pro_grants_user ON pro_grants (user_id, created_at DESC);
