-- 1. Таблица групп
CREATE TABLE groups (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE
);

-- 2. Таблица преподавателей
CREATE TABLE teachers (
    id BIGSERIAL PRIMARY KEY,
    fio VARCHAR(255),
    phone_number VARCHAR(255),
    role VARCHAR(50) DEFAULT 'TEACHER'
);

-- 3. Таблица студентов
CREATE TABLE students (
    id BIGSERIAL PRIMARY KEY,
    fio VARCHAR(255),
    phone_number VARCHAR(255),
    role VARCHAR(50) DEFAULT 'STUDENT',
    group_id BIGINT,
    CONSTRAINT fk_student_group FOREIGN KEY (group_id) REFERENCES groups(id)
);

-- 4. Промежуточная таблица связи преподавателей и групп
CREATE TABLE teachers_groups (
    teacher_id BIGINT NOT NULL,
    group_id BIGINT NOT NULL,
    PRIMARY KEY (teacher_id, group_id),
    CONSTRAINT fk_tg_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(id) ON DELETE CASCADE,
    CONSTRAINT fk_tg_group FOREIGN KEY (group_id) REFERENCES groups(id) ON DELETE CASCADE
);