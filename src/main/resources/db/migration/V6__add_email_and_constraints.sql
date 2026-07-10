ALTER TABLE users ADD CONSTRAINT check_email_format
    CHECK (email ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$');

ALTER TABLE students ADD CONSTRAINT check_student_phone
    CHECK (phone_number ~* '^\+?[0-9]{10,15}$');

ALTER TABLE teachers ADD CONSTRAINT check_teacher_phone
    CHECK (phone_number ~* '^\+?[0-9]{10,15}$');
