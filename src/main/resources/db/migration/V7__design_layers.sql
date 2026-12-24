-- a side can carry several pictures: remember their order, bottom to top
ALTER TABLE order_designs ADD COLUMN position int NOT NULL DEFAULT 0;
