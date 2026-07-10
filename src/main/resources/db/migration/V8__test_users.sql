-- Пароль для всех (кроме admin): Password123
-- Хэш: $2y$10$NsywNuTJ7tO40Hq1Wpz7KOG8biMvjUqPc0sHSLNwbOY5h4j7viq.W

INSERT INTO users (username, email, password, role, enabled)
VALUES
('petrov_ai', 'petrov@soap.com', '$2y$10$NsywNuTJ7tO40Hq1Wpz7KOG8biMvjUqPc0sHSLNwbOY5h4j7viq.W', 'TEACHER', true),
('ivanova_cv', 'ivanova@soap.com', '$2y$10$NsywNuTJ7tO40Hq1Wpz7KOG8biMvjUqPc0sHSLNwbOY5h4j7viq.W', 'TEACHER', true),
('smirnov_da', 'smirnov@ssoap.com', '$2y$10$NsywNuTJ7tO40Hq1Wpz7KOG8biMvjUqPc0sHSLNwbOY5h4j7viq.W', 'STUDENT', true),
('kuznecov_ma', 'kuznecov@soap.com', '$2y$10$NsywNuTJ7tO40Hq1Wpz7KOG8biMvjUqPc0sHSLNwbOY5h4j7viq.W', 'STUDENT', true),
('popova_ea', 'popova@soap.com', '$2y$10$NsywNuTJ7tO40Hq1Wpz7KOG8biMvjUqPc0sHSLNwbOY5h4j7viq.W', 'STUDENT', true)
ON CONFLICT (username) DO NOTHING;

INSERT INTO groups (name)
VALUES
('ИФСТ-31'),
('ПИНЖ-31'),
('ИСП-911')
ON CONFLICT (name) DO NOTHING;

INSERT INTO teachers (user_id, fio, phone_number)
SELECT id, 'Петров Александр Игоревич', '+79051112233' FROM users WHERE username = 'petrov_ai'
AND NOT EXISTS (SELECT 1 FROM teachers WHERE user_id = (SELECT id FROM users WHERE username = 'petrov_ai'));

INSERT INTO teachers (user_id, fio, phone_number)
SELECT id, 'Иванова Светлана Владимировна', '+79064445566' FROM users WHERE username = 'ivanova_cv'
AND NOT EXISTS (SELECT 1 FROM teachers WHERE user_id = (SELECT id FROM users WHERE username = 'ivanova_cv'));

INSERT INTO students (user_id, group_id, fio, phone_number)
SELECT u.id, g.id, 'Смирнов Дмитрий Алексеевич', '+79177778899'
FROM users u, groups g WHERE u.username = 'smirnov_da' AND g.name = 'ПИНЖ-31'
AND NOT EXISTS (SELECT 1 FROM students WHERE user_id = (SELECT id FROM users WHERE username = 'smirnov_da'));

INSERT INTO students (user_id, group_id, fio, phone_number)
SELECT u.id, g.id, 'Кузнецов Михаил Андреевич', '+79273332211'
FROM users u, groups g WHERE u.username = 'kuznecov_ma' AND g.name = 'ПИНЖ-31'
AND NOT EXISTS (SELECT 1 FROM students WHERE user_id = (SELECT id FROM users WHERE username = 'kuznecov_ma'));

INSERT INTO students (user_id, group_id, fio, phone_number)
SELECT u.id, g.id, 'Попова Елена Александровна', '+79375554433'
FROM users u, groups g WHERE u.username = 'popova_ea' AND g.name = 'ИФСТ-31'
AND NOT EXISTS (SELECT 1 FROM students WHERE user_id = (SELECT id FROM users WHERE username = 'popova_ea'));

INSERT INTO teachers_groups (teacher_id, group_id)
SELECT t.id, g.id FROM teachers t, groups g, users u
WHERE t.user_id = u.id AND u.username = 'petrov_ai' AND g.name IN ('ИФСТ-31', 'ПИНЖ-31')
ON CONFLICT DO NOTHING;

INSERT INTO teachers_groups (teacher_id, group_id)
SELECT t.id, g.id FROM teachers t, groups g, users u
WHERE t.user_id = u.id AND u.username = 'ivanova_cv' AND g.name = 'ПИНЖ-31'
ON CONFLICT DO NOTHING;