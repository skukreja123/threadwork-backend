-- Saved designs: a customer's own (private), and ready designs in the public gallery (published).
-- A customer can ask for theirs to be published (pending); an admin approves or rejects it.
CREATE TABLE designs (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  product_id uuid NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  name text NOT NULL,
  category text,
  color text NOT NULL,
  sleeve text NOT NULL CHECK (sleeve IN ('none','short','full')),
  data text NOT NULL,                 -- the pictures on each side, as JSON; pictures are files in uploads
  preview_url text,
  status text NOT NULL DEFAULT 'private' CHECK (status IN ('private','pending','published','rejected')),
  official boolean NOT NULL DEFAULT false,   -- made by the shop (staff or admin)
  uses int NOT NULL DEFAULT 0,               -- orders placed from it
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now());
CREATE INDEX designs_user ON designs(user_id, updated_at DESC);
CREATE INDEX designs_gallery ON designs(status, uses DESC);
ALTER TABLE orders ADD COLUMN design_id uuid REFERENCES designs(id) ON DELETE SET NULL;
