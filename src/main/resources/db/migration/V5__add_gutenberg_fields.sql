ALTER TABLE books ADD COLUMN gutenberg_id BIGINT UNIQUE;
ALTER TABLE books ADD COLUMN epub_url TEXT;
ALTER TABLE books ADD COLUMN cover_url TEXT;

-- link the sample books so the import updates them instead of duplicating them
UPDATE books SET gutenberg_id = 1342 WHERE title = 'Pride and Prejudice';
UPDATE books SET gutenberg_id = 84   WHERE title = 'Frankenstein';
UPDATE books SET gutenberg_id = 345  WHERE title = 'Dracula';
