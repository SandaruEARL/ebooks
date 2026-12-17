CREATE TABLE books (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title       TEXT NOT NULL,
    author      TEXT NOT NULL,
    language    VARCHAR(10) NOT NULL,
    description TEXT
);

INSERT INTO books (title, author, language, description) VALUES
 ('Pride and Prejudice', 'Jane Austen', 'en', 'A novel of manners.'),
 ('Frankenstein', 'Mary Shelley', 'en', 'A scientist creates a living being.'),
 ('Dracula', 'Bram Stoker', 'en', 'A gothic horror novel.');
