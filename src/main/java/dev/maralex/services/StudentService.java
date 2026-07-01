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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class StudentService {

    @Autowired
    private StudentRepository studentRepository;
    @Autowired
    private TeacherRepository teacherRepository;
    @Autowired
    private GroupRepository groupRepository;
    @Autowired
    private StudentMapper studentMapper;

    public List<StudentDto> getStudentsForCurrentUser(Role currentUserRole, String username) {

        if (currentUserRole == Role.ADMIN) {
            return studentMapper.toDtoList((List<StudentEntity>) studentRepository.findAll());
        }

        if (currentUserRole == Role.TEACHER) {
            TeacherEntity teacher = teacherRepository.findByUserUsername(username)
                    .orElseThrow(() -> new RuntimeException("Преподаватель не найден для пользователя: " + username));

            List<Long> teacherGroupIds = teacher.getGroups().stream()
                    .map(GroupEntity::getId)
                    .collect(Collectors.toList());

            return studentMapper.toDtoList(studentRepository.findAllByGroupIdIn(teacherGroupIds));
        }

        if (currentUserRole == Role.STUDENT) {
            StudentEntity student = studentRepository.findByUserUsername(username)
                    .orElseThrow(() -> new RuntimeException("Студент не найден для пользователя: " + username));

            return studentMapper.toDtoList(studentRepository.findAllByGroupId(student.getGroup().getId()));
        }

        throw new RuntimeException("Неизвестная роль");
    }

    @Transactional
    public StudentDto updateStudent(StudentDto dto, Role currentUserRole, String username) {
        StudentEntity entityToUpdate;

        if (dto.getId() == 0 || dto.getId() == null) {
            if (currentUserRole != Role.STUDENT) {
                throw new RuntimeException("Только студент может настраивать свой собственный профиль по умолчанию!");
            }
            entityToUpdate = studentRepository.findByUserUsername(username)
                    .orElseThrow(() -> new RuntimeException("Профиль студента для текущего пользователя не найден"));

            dto.setId(entityToUpdate.getId());
        } else {
            if (currentUserRole == Role.STUDENT) {
                StudentEntity currentStudent = studentRepository.findByUserUsername(username)
                        .orElseThrow(() -> new RuntimeException("Студент не найден"));

                if (!dto.getId().equals(currentStudent.getId())) {
                    throw new RuntimeException("Студент может редактировать только информацию о себе!");
                }
            }

            if (currentUserRole == Role.TEACHER) {
                TeacherEntity teacher = teacherRepository.findByUserUsername(username)
                        .orElseThrow(() -> new RuntimeException("Преподаватель не найден"));

                StudentEntity targetStudent = studentRepository.findById(dto.getId())
                        .orElseThrow(() -> new RuntimeException("Редактируемый студент не найден"));

                boolean belongsToTeacher = teacher.getGroups().contains(targetStudent.getGroup());
                if (!belongsToTeacher) {
                    throw new RuntimeException("Преподаватель может редактировать только студентов из своих групп!");
                }
            }

            entityToUpdate = studentRepository.findById(dto.getId())
                    .orElseThrow(() -> new RuntimeException("Студент не найден"));
        }

        entityToUpdate.setFio(dto.getFio());
        entityToUpdate.setPhoneNumber(dto.getPhoneNumber());

        if (currentUserRole != Role.STUDENT && dto.getGroupName() != null) {
            GroupEntity group = groupRepository.findByName(dto.getGroupName())
                    .orElseThrow(() -> new RuntimeException("Указанная группа не существует"));
            entityToUpdate.setGroup(group);
        }

        return studentMapper.toDto(studentRepository.save(entityToUpdate));
    }
}