package dev.maralex.services;

import dev.maralex.dto.TeacherDto;
import dev.maralex.entities.GroupEntity;
import dev.maralex.entities.Role;
import dev.maralex.entities.StudentEntity;
import dev.maralex.entities.TeacherEntity;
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
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final GroupRepository groupRepository;

    public TeacherService(TeacherRepository teacherRepository,
                          StudentRepository studentRepository,
                          GroupRepository groupRepository) {
        this.teacherRepository = teacherRepository;
        this.studentRepository = studentRepository;
        this.groupRepository = groupRepository;
    }

    /**
     * Returns the teachers visible to the authenticated user:
     * ADMIN -> all teachers;
     * TEACHER -> only the current teacher;
     * STUDENT -> teachers assigned to the student's own group.
     */
    @Transactional(readOnly = true)
    public List<TeacherDto> getTeachersForCurrentUser(Role currentUserRole, String username) {
        List<TeacherEntity> teachers;

        switch (currentUserRole) {
            case ADMIN -> {
                teachers = (List<TeacherEntity>) teacherRepository.findAll();
            }
            case TEACHER -> {
                teachers = teacherRepository.findByUserUsername(username)
                        .map(List::of)
                        .orElseThrow(() -> new RuntimeException("Преподаватель не найден для пользователя: " + username));
            }
            case STUDENT -> {
                StudentEntity student = studentRepository.findByUserUsername(username)
                        .orElseThrow(() -> new RuntimeException("Студент не найден для пользователя: " + username));
                teachers = student.getGroup() == null
                        ? Collections.emptyList()
                        : teacherRepository.findDistinctByGroupsId(student.getGroup().getId());
            }
            default -> throw new RuntimeException("Неизвестная роль");
        }

        return teachers.stream().map(teacher -> toDto(teacher, username)).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TeacherDto getTeacherById(Long id, Role currentUserRole, String username) {
        return getTeachersForCurrentUser(currentUserRole, username).stream()
                .filter(teacher -> teacher.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Teacher not found"));
    }

    @Transactional
    public TeacherDto createTeacher(TeacherDto dto) {
        TeacherEntity teacher = new TeacherEntity();
        teacher.setFio(dto.getFio());
        teacher.setPhoneNumber(dto.getPhoneNumber());

        if (dto.getGroupNames() != null) {
            List<GroupEntity> groups = dto.getGroupNames().stream()
                    .map(String::trim)
                    .filter(name -> !name.isBlank())
                    .distinct()
                    .map(name -> groupRepository.findByName(name)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found: " + name)))
                    .collect(Collectors.toList());
            teacher.setGroups(groups);
        }

        return toDto(teacherRepository.save(teacher), null);
    }

    @Transactional
    public TeacherDto updateTeacher(TeacherDto dto, Role currentUserRole, String username) {
        TeacherEntity entityToUpdate;

        if (dto.getId() == null || dto.getId() == 0) {
            if (currentUserRole != Role.TEACHER) {
                throw new RuntimeException("Этот способ заполнения профиля доступен только преподавателю");
            }
            entityToUpdate = teacherRepository.findByUserUsername(username)
                    .orElseThrow(() -> new RuntimeException("Профиль преподавателя для текущего пользователя не найден"));
        } else {
            entityToUpdate = teacherRepository.findById(dto.getId())
                    .orElseThrow(() -> new RuntimeException("Преподаватель не найден"));

            if (currentUserRole == Role.TEACHER) {
                TeacherEntity currentTeacher = teacherRepository.findByUserUsername(username)
                        .orElseThrow(() -> new RuntimeException("Преподаватель не найден"));
                if (!entityToUpdate.getId().equals(currentTeacher.getId())) {
                    throw new RuntimeException("Преподаватель может редактировать только информацию о себе");
                }
            }
        }

        entityToUpdate.setFio(dto.getFio());
        entityToUpdate.setPhoneNumber(dto.getPhoneNumber());

        // Назначение преподавателя на группы доступно только администратору.
        if (currentUserRole == Role.ADMIN && dto.getGroupNames() != null) {
            List<GroupEntity> groups = dto.getGroupNames().stream()
                    .map(String::trim)
                    .filter(name -> !name.isBlank())
                    .distinct()
                    .map(name -> groupRepository.findByName(name)
                            .orElseThrow(() -> new RuntimeException("Группа " + name + " не существует")))
                    .collect(Collectors.toList());
            entityToUpdate.setGroups(groups);
        }

        return toDto(teacherRepository.save(entityToUpdate), username);
    }

    @Transactional
    public void deleteTeacher(Long id) {
        if (!teacherRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Teacher not found");
        }
        teacherRepository.deleteById(id);
    }

    private TeacherDto toDto(TeacherEntity entity, String username) {
        TeacherDto dto = new TeacherDto();
        dto.setId(entity.getId());
        dto.setFio(entity.getFio());
        dto.setPhoneNumber(entity.getPhoneNumber());
        dto.setGroupNames(entity.getGroups() == null
                ? List.of()
                : entity.getGroups().stream().map(GroupEntity::getName).collect(Collectors.toList()));
        dto.setCurrentUser(entity.getUser() != null && username != null && username.equals(entity.getUser().getUsername()));
        return dto;
    }
}
