ALTER TABLE books ADD COLUMN category VARCHAR(40);
CREATE INDEX idx_books_category ON books (category);
