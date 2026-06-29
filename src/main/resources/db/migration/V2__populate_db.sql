INSERT INTO groups (name)
VALUES ('VM-21'), ('VM-22')
ON CONFLICT (name) DO NOTHING;

-- 2. Добавляем преподавателя
INSERT INTO teachers (fio, phone_number, role)
VALUES ('Петров Пётр Петрович', '+79991112233', 'TEACHER');

INSERT INTO teachers_groups (teacher_id, group_id)
SELECT t.id, g.id
FROM teachers t, groups g
WHERE t.fio = 'Петров Пётр Петрович' AND g.name IN ('VM-21', 'VM-22');

INSERT INTO students (fio, phone_number, role, group_id)
VALUES
('Ivan Petrov', '+79001111111', 'STUDENT', (SELECT id FROM groups WHERE name = 'VM-21')),
('Stanislav Smirnov', '+79002222222', 'STUDENT', (SELECT id FROM groups WHERE name = 'VM-22'));