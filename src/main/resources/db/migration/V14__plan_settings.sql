-- Settings the admin changes in the portal, without a redeploy: the Pro price and where customers send the money.
CREATE TABLE settings (
  key text PRIMARY KEY,
  value text NOT NULL,
  updated_at timestamptz NOT NULL DEFAULT now()
);
INSERT INTO settings (key, value) VALUES ('pro_price', '599');
