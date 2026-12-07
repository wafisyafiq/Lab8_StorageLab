CREATE TABLE IF NOT EXISTS courses (
    code TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    credit INTEGER
);
INSERT INTO courses (code, title, credit) VALUES ('MOB101', 'Mobile Programming', 3);
INSERT INTO courses (code, title, credit) VALUES ('WEB101', 'Web Programming', 3);
INSERT INTO courses (code, title, credit) VALUES ('PRJ401', 'Final Year Project', 6);