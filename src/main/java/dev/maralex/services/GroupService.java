package dev.maralex.services;

import dev.maralex.dto.GroupDto;
import dev.maralex.entities.GroupEntity;
import dev.maralex.repositories.GroupRepository;
import dev.maralex.repositories.StudentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final StudentRepository studentRepository;

    public GroupService(GroupRepository groupRepository, StudentRepository studentRepository) {
        this.groupRepository = groupRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<GroupDto> getAllGroups() {
        return ((List<GroupEntity>) groupRepository.findAll()).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public GroupDto getGroupById(Long id) {
        return groupRepository.findById(id)
                .map(this::toDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
    }

    @Transactional
    public GroupDto createGroup(GroupDto dto) {
        String name = normalizeName(dto.getName());
        if (groupRepository.findByName(name).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Group with this name already exists");
        }

        GroupEntity group = new GroupEntity();
        group.setName(name);
        return toDto(groupRepository.save(group));
    }

    @Transactional
    public GroupDto updateGroup(Long id, GroupDto dto) {
        GroupEntity group = groupRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));
        String name = normalizeName(dto.getName());

        groupRepository.findByName(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Group with this name already exists");
                });

        group.setName(name);
        return toDto(groupRepository.save(group));
    }

    @Transactional
    public void deleteGroup(Long id) {
        if (!groupRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found");
        }
        if (studentRepository.existsByGroupId(id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot delete group with students");
        }

        try {
            groupRepository.deleteById(id);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot delete group while it is used");
        }
    }

    private GroupDto toDto(GroupEntity group) {
        return new GroupDto(group.getId(), group.getName());
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Group name cannot be empty");
        }
        return name.trim();
    }
}
