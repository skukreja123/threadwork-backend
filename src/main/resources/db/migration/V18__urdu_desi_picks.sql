-- Two new topics in Popular picks, shown first in the studio: Urdu (single words in Nastaliq) and Desi
-- (the lines every family says, a truck-art flower, an ajrak star). Navy pictures for light fabric, gold for dark.
-- (V17 is the Founding 100 waitlist.)
ALTER TABLE picks DROP CONSTRAINT IF EXISTS picks_topic_check;
ALTER TABLE picks ADD CONSTRAINT picks_topic_check
  CHECK (topic IN ('Urdu','Desi','Smileys','Cute','Flowers','Sporty','Outdoors','Words','Other'));
INSERT INTO picks (name, topic, kind, image_url, dark_image_url, position) VALUES
  ('Sukoon (peace)', 'Urdu', 'print', '/picks/ur-sukoon.png', '/picks/ur-sukoon-dark.png', -200),
  ('Ishq (love)', 'Urdu', 'print', '/picks/ur-ishq.png', '/picks/ur-ishq-dark.png', -190),
  ('Khwab (dreams)', 'Urdu', 'print', '/picks/ur-khwab.png', '/picks/ur-khwab-dark.png', -180),
  ('Umeed (hope)', 'Urdu', 'print', '/picks/ur-umeed.png', '/picks/ur-umeed-dark.png', -170),
  ('Yaari (friendship)', 'Urdu', 'print', '/picks/ur-yaari.png', '/picks/ur-yaari-dark.png', -160),
  ('Azaadi (freedom)', 'Urdu', 'print', '/picks/ur-azaadi.png', '/picks/ur-azaadi-dark.png', -150),
  ('Maa (mother)', 'Urdu', 'print', '/picks/ur-maa.png', '/picks/ur-maa-dark.png', -140),
  ('Jaan', 'Urdu', 'print', '/picks/ur-jaan.png', '/picks/ur-jaan-dark.png', -130),
  ('Log kya kahenge', 'Desi', 'print', '/picks/desi-log-kya-kahenge.png', '/picks/desi-log-kya-kahenge-dark.png', -120),
  ('Bas 5 minute', 'Desi', 'print', '/picks/desi-bas-5-minute.png', '/picks/desi-bas-5-minute-dark.png', -110),
  ('Pehle chai', 'Desi', 'print', '/picks/desi-pehle-chai.png', '/picks/desi-pehle-chai-dark.png', -100),
  ('Khana kha lo', 'Desi', 'print', '/picks/desi-khana-kha-lo.png', '/picks/desi-khana-kha-lo-dark.png', -90),
  ('Main theek hoon', 'Desi', 'print', '/picks/desi-main-theek-hoon.png', '/picks/desi-main-theek-hoon-dark.png', -80),
  ('Shaadi kab?', 'Desi', 'print', '/picks/desi-shaadi-kab.png', '/picks/desi-shaadi-kab-dark.png', -70),
  ('Truck art flower', 'Desi', 'print', '/picks/desi-truck-flower.svg', NULL, -60),
  ('Ajrak star', 'Desi', 'embroidery', '/picks/desi-ajrak-star.svg', NULL, -50);
