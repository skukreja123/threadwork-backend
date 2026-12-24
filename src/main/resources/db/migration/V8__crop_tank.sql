-- the ribbed crop tank: a new garment shape, made sleeveless only
ALTER TABLE products DROP CONSTRAINT IF EXISTS products_base_check;
ALTER TABLE products ADD CONSTRAINT products_base_check
  CHECK (base IN ('tee','polo','drop','hoodie','wtop','crop'));

-- added hidden, so the price and photos can be set in the admin portal before customers see it
INSERT INTO products (name, section, base, price, color, sleeves, active)
SELECT 'Ribbed Crop Tank', 'Women', 'crop', 1200, '#1b1b1f', false, false
WHERE NOT EXISTS (SELECT 1 FROM products WHERE base = 'crop');
