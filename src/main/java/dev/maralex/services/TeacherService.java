package dev.maralex.services;

import dev.maralex.dto.TeacherDto;
import dev.maralex.entities.GroupEntity;
import dev.maralex.entities.Role;
import dev.maralex.entities.TeacherEntity;
import dev.maralex.repositories.GroupRepository;
import dev.maralex.repositories.TeacherRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TeacherService {

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private GroupRepository groupRepository;

    public List<TeacherDto> getTeachersForCurrentUser(Role currentUserRole, Long currentUserId) {
        List<TeacherEntity> teachers = new ArrayList<>();

        if (currentUserRole == Role.ADMIN) {
            teacherRepository.findAll().forEach(teachers::add);
        } else if (currentUserRole == Role.TEACHER) {
            teacherRepository.findById(currentUserId).ifPresent(teachers::add);
        }

        return teachers.stream().map(this::toDto).collect(Collectors.toList());
    }

    public TeacherDto updateTeacher(TeacherDto dto, Role currentUserRole, Long currentUserId) {
        if (currentUserRole != Role.ADMIN && !dto.getId().equals(currentUserId)) {
            throw new RuntimeException("У вас нет прав на редактирование этого преподавателя!");
        }

        TeacherEntity entityToUpdate = teacherRepository.findById(dto.getId())
                .orElseThrow(() -> new RuntimeException("Преподаватель не найден"));

        entityToUpdate.setFio(dto.getFio());
        entityToUpdate.setPhoneNumber(dto.getPhoneNumber());

        if (currentUserRole == Role.ADMIN && dto.getGroupNames() != null) {
            List<GroupEntity> groups = dto.getGroupNames().stream()
                    .map(name -> groupRepository.findByName(name.trim())
                            .orElseThrow(() -> new RuntimeException("Группа " + name + " не существует")))
                    .collect(Collectors.toList());
            entityToUpdate.setGroups(groups);
        }

        return toDto(teacherRepository.save(entityToUpdate));
    }

    private TeacherDto toDto(TeacherEntity entity) {
        TeacherDto dto = new TeacherDto();
        dto.setId(entity.getId());
        dto.setFio(entity.getFio());
        dto.setPhoneNumber(entity.getPhoneNumber());
        if (entity.getGroups() != null) {
            dto.setGroupNames(entity.getGroups().stream().map(GroupEntity::getName).collect(Collectors.toList()));
        }
        return dto;
    }
}