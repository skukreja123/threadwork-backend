-- Free accounts get their first few saved or shared images without the Naqsh mark (FREE_CLEAN_IMAGES, 4 to start);
-- after that their images carry the mark until they get Pro. This counts the clean ones each account has used.
ALTER TABLE users ADD COLUMN clean_images int NOT NULL DEFAULT 0;
