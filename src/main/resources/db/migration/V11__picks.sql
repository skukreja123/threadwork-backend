-- Popular picks: ready-made pictures in the studio, by topic, made for print or embroidery. The admin manages them.
-- image_url is the picture; dark_image_url (optional) is shown instead on dark fabric, for example with white outlines.
-- The first picks are served by the API from /picks (src/main/resources/static/picks); new ones are uploads.
CREATE TABLE picks (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  name text NOT NULL,
  topic text NOT NULL CHECK (topic IN ('Smileys','Cute','Flowers','Sporty','Outdoors','Words','Other')),
  kind text NOT NULL CHECK (kind IN ('print','embroidery')),
  image_url text NOT NULL,
  dark_image_url text,
  position int NOT NULL DEFAULT 0,
  active boolean NOT NULL DEFAULT true,
  created_at timestamptz NOT NULL DEFAULT now());
CREATE INDEX picks_order ON picks(active, position);
INSERT INTO picks (name, topic, kind, image_url, dark_image_url, position) VALUES
  ('Line smile', 'Smileys', 'embroidery', '/picks/both-line-smile.svg', '/picks/both-line-smile-dark.svg', 0),
  ('Wink', 'Smileys', 'embroidery', '/picks/both-wink.svg', '/picks/both-wink-dark.svg', 10),
  ('Heart eyes', 'Smileys', 'embroidery', '/picks/both-heart-eyes.svg', '/picks/both-heart-eyes-dark.svg', 20),
  ('Sunglasses', 'Smileys', 'embroidery', '/picks/both-cool.svg', '/picks/both-cool-dark.svg', 30),
  ('Doodle smile', 'Smileys', 'embroidery', '/picks/both-doodle.svg', '/picks/both-doodle-dark.svg', 40),
  ('Laughing', 'Smileys', 'embroidery', '/picks/both-laugh.svg', '/picks/both-laugh-dark.svg', 50),
  ('Drippy smile', 'Smileys', 'print', '/picks/both-drip.svg', '/picks/both-drip-dark.svg', 60),
  ('Blush', 'Cute', 'embroidery', '/picks/both-kawaii.svg', '/picks/both-kawaii-dark.svg', 70),
  ('Daisy smile', 'Cute', 'embroidery', '/picks/her-daisy-smile.svg', '/picks/her-daisy-smile-dark.svg', 80),
  ('Strawberry', 'Cute', 'embroidery', '/picks/her-strawberry.svg', '/picks/her-strawberry-dark.svg', 90),
  ('Butterfly', 'Cute', 'embroidery', '/picks/her-butterfly.svg', '/picks/her-butterfly-dark.svg', 100),
  ('Moon and stars', 'Cute', 'embroidery', '/picks/her-moon.svg', '/picks/her-moon-dark.svg', 110),
  ('Daisies', 'Flowers', 'embroidery', '/picks/her-daisies.svg', '/picks/her-daisies-dark.svg', 120),
  ('Cherry blossom', 'Flowers', 'print', '/picks/her-blossom.svg', '/picks/her-blossom-dark.svg', 130),
  ('Tulips', 'Flowers', 'print', '/picks/her-tulips.svg', '/picks/her-tulips-dark.svg', 140),
  ('Cricket', 'Sporty', 'embroidery', '/picks/him-cricket.svg', '/picks/him-cricket-dark.svg', 150),
  ('Lightning patch', 'Sporty', 'embroidery', '/picks/him-bolt.svg', '/picks/him-bolt-dark.svg', 160),
  ('Headphones smile', 'Sporty', 'embroidery', '/picks/him-headphones.svg', '/picks/him-headphones-dark.svg', 170),
  ('Mountain badge', 'Outdoors', 'embroidery', '/picks/him-mountain.svg', '/picks/him-mountain-dark.svg', 180),
  ('Compass', 'Outdoors', 'embroidery', '/picks/him-compass.svg', '/picks/him-compass-dark.svg', 190),
  ('Planet', 'Outdoors', 'print', '/picks/him-planet.svg', '/picks/him-planet-dark.svg', 200),
  ('Retro sunset', 'Outdoors', 'print', '/picks/him-sunset.svg', '/picks/him-sunset-dark.svg', 210);
