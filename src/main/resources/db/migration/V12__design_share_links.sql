-- A design its owner chose to share by link ("Share a link" in the studio): anyone with the link may open it,
-- and the website's link preview shows its picture. The id in the link is a random UUID, so it can't be guessed.
ALTER TABLE designs ADD COLUMN shared boolean NOT NULL DEFAULT false;
