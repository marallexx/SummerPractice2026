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

    public List<StudentDto> getStudentsForCurrentUser(Role currentUserRole, Long currentUserId) {

        if (currentUserRole == Role.ADMIN) {
            return studentMapper.toDtoList((List<StudentEntity>) studentRepository.findAll());
        }

        if (currentUserRole == Role.TEACHER) {
            TeacherEntity teacher = teacherRepository.findById(currentUserId)
                    .orElseThrow(() -> new RuntimeException("Преподаватель не найден"));

            List<Long> teacherGroupIds = teacher.getGroups().stream()
                    .map(GroupEntity::getId)
                    .collect(Collectors.toList());

            return studentMapper.toDtoList(studentRepository.findAllByGroupIdIn(teacherGroupIds));
        }

        if (currentUserRole == Role.STUDENT) {
            StudentEntity student = studentRepository.findById(currentUserId)
                    .orElseThrow(() -> new RuntimeException("Студент не найден"));

            return studentMapper.toDtoList(studentRepository.findAllByGroupId(student.getGroup().getId()));
        }

        throw new RuntimeException("Неизвестная роль");
    }

    public StudentDto updateStudent(StudentDto dto, Role currentUserRole, Long currentUserId) {

        if (currentUserRole == Role.STUDENT && !dto.getId().equals(currentUserId)) {
            throw new RuntimeException("Студент может редактировать только информацию о себе!");
        }

        if (currentUserRole == Role.TEACHER) {
            TeacherEntity teacher = teacherRepository.findById(currentUserId)
                    .orElseThrow(() -> new RuntimeException("Преподаватель не найден"));

            StudentEntity targetStudent = studentRepository.findById(dto.getId())
                    .orElseThrow(() -> new RuntimeException("Редактируемый студент не найден"));

            boolean belongsToTeacher = teacher.getGroups().contains(targetStudent.getGroup());
            if (!belongsToTeacher) {
                throw new RuntimeException("Преподаватель может редактировать только студентов из своих групп!");
            }
        }

        StudentEntity entityToUpdate = studentRepository.findById(dto.getId())
                .orElseThrow(() -> new RuntimeException("Студент не найден"));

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