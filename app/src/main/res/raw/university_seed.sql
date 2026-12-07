-- Lecturers table
CREATE TABLE IF NOT EXISTS lecturers (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    department TEXT
);

-- Courses table linked to lecturers
CREATE TABLE IF NOT EXISTS courses (
    code TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    credit INTEGER,
    lecturer_id INTEGER,
    FOREIGN KEY (lecturer_id) REFERENCES lecturers(id)
);

INSERT OR REPLACE INTO lecturers (id, name, department) VALUES (1, 'Dr. Aina', 'Mobile Computing');
INSERT OR REPLACE INTO lecturers (id, name, department) VALUES (2, 'Dr. Hafiz', 'Software Engineering');
INSERT OR REPLACE INTO lecturers (id, name, department) VALUES (3, 'Prof. Lim', 'Data Science');

INSERT OR REPLACE INTO courses (code, title, credit, lecturer_id) VALUES ('CSM3123', 'Native Mobile Programming', 3, 1);
INSERT OR REPLACE INTO courses (code, title, credit, lecturer_id) VALUES ('CSF3253', 'Intelligent Systems', 3, 3);
INSERT OR REPLACE INTO courses (code, title, credit, lecturer_id) VALUES ('CSD3403', 'Software Architecture', 3, 2);