package dev.maralex.services;

import dev.maralex.dto.StudentDto;
import dev.maralex.entities.GroupEntity;
import dev.maralex.entities.Role;
import dev.maralex.entities.StudentEntity;
import dev.maralex.entities.TeacherEntity;
import dev.maralex.mappers.StudentMapper;
import dev.maralex.repositories.GroupRepository;
import dev.maralex.repositories.StudentRepository;
import dev.maralex.repositories.TeacherRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final GroupRepository groupRepository;
    private final StudentMapper studentMapper;

    public StudentService(StudentRepository studentRepository,
                          TeacherRepository teacherRepository,
                          GroupRepository groupRepository,
                          StudentMapper studentMapper) {
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.groupRepository = groupRepository;
        this.studentMapper = studentMapper;
    }

    /**
     * Returns the students visible to the authenticated user:
     * ADMIN -> all students;
     * TEACHER -> students from the teacher's assigned groups;
     * STUDENT -> students from the student's own group.
     */
    @Transactional(readOnly = true)
    public List<StudentDto> getStudentsForCurrentUser(Role currentUserRole, String username) {
        List<StudentEntity> students;

        switch (currentUserRole) {
            case ADMIN -> students = (List<StudentEntity>) studentRepository.findAll();
            case TEACHER -> {
                TeacherEntity teacher = teacherRepository.findByUserUsername(username)
                        .orElseThrow(() -> new RuntimeException("Преподаватель не найден для пользователя: " + username));

                List<Long> teacherGroupIds = teacher.getGroups() == null
                        ? Collections.emptyList()
                        : teacher.getGroups().stream().map(GroupEntity::getId).collect(Collectors.toList());

                students = teacherGroupIds.isEmpty()
                        ? Collections.emptyList()
                        : studentRepository.findAllByGroupIdIn(teacherGroupIds);
            }
            case STUDENT -> {
                StudentEntity student = studentRepository.findByUserUsername(username)
                        .orElseThrow(() -> new RuntimeException("Студент не найден для пользователя: " + username));

                students = student.getGroup() == null
                        ? List.of(student)
                        : studentRepository.findAllByGroupId(student.getGroup().getId());
            }
            default -> throw new RuntimeException("Неизвестная роль");
        }

        return students.stream()
                .map(student -> toDto(student, username))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public StudentDto getStudentById(Long id, Role currentUserRole, String username) {
        return getStudentsForCurrentUser(currentUserRole, username).stream()
                .filter(student -> student.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
    }

    @Transactional
    public StudentDto createStudent(StudentDto dto) {
        StudentEntity student = new StudentEntity();
        student.setFio(dto.getFio());
        student.setPhoneNumber(dto.getPhoneNumber());

        if (dto.getGroupName() != null && !dto.getGroupName().isBlank()) {
            GroupEntity group = groupRepository.findByName(dto.getGroupName().trim())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
            student.setGroup(group);
        }

        return studentMapper.toDto(studentRepository.save(student));
    }

    @Transactional
    public StudentDto updateStudent(StudentDto dto, Role currentUserRole, String username) {
        StudentEntity entityToUpdate;

        if (dto.getId() == null || dto.getId() == 0) {
            if (currentUserRole != Role.STUDENT) {
                throw new RuntimeException("Этот способ заполнения профиля доступен только студенту");
            }
            entityToUpdate = studentRepository.findByUserUsername(username)
                    .orElseThrow(() -> new RuntimeException("Профиль студента для текущего пользователя не найден"));
        } else {
            entityToUpdate = studentRepository.findById(dto.getId())
                    .orElseThrow(() -> new RuntimeException("Студент не найден"));

            if (currentUserRole == Role.STUDENT) {
                StudentEntity currentStudent = studentRepository.findByUserUsername(username)
                        .orElseThrow(() -> new RuntimeException("Студент не найден"));
                if (!entityToUpdate.getId().equals(currentStudent.getId())) {
                    throw new RuntimeException("Студент может редактировать только информацию о себе");
                }
            }

            if (currentUserRole == Role.TEACHER) {
                TeacherEntity teacher = teacherRepository.findByUserUsername(username)
                        .orElseThrow(() -> new RuntimeException("Преподаватель не найден"));
                boolean belongsToTeacher = teacher.getGroups() != null
                        && entityToUpdate.getGroup() != null
                        && teacher.getGroups().stream()
                        .map(GroupEntity::getId)
                        .anyMatch(groupId -> groupId.equals(entityToUpdate.getGroup().getId()));

                if (!belongsToTeacher) {
                    throw new RuntimeException("Преподаватель может редактировать только студентов из своих групп");
                }
            }
        }

        entityToUpdate.setFio(dto.getFio());
        entityToUpdate.setPhoneNumber(dto.getPhoneNumber());

        // Перевод между группами является административной операцией.
        if (currentUserRole == Role.ADMIN && dto.getGroupName() != null && !dto.getGroupName().isBlank()) {
            GroupEntity group = groupRepository.findByName(dto.getGroupName().trim())
                    .orElseThrow(() -> new RuntimeException("Указанная группа не существует"));
            entityToUpdate.setGroup(group);
        }

        return toDto(studentRepository.save(entityToUpdate), username);
    }

    @Transactional
    public void deleteStudent(Long id) {
        if (!studentRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found");
        }
        studentRepository.deleteById(id);
    }

    private StudentDto toDto(StudentEntity entity, String username) {
        StudentDto dto = studentMapper.toDto(entity);
        dto.setCurrentUser(entity.getUser() != null && username.equals(entity.getUser().getUsername()));
        return dto;
    }
}
