package dev.maralex.controllers;

import dev.maralex.dto.UserDto;
import dev.maralex.entities.Role;
import dev.maralex.repositories.StudentRepository;
import dev.maralex.repositories.TeacherRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@CrossOrigin(origins = "*")
public class UserController {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserDto> getAllUsers() {
        List<UserDto> users = new ArrayList<>();

        users.add(new UserDto(1337L, "Администратор", Role.ADMIN));

        teacherRepository.findAll().forEach(t ->
                users.add(new UserDto(t.getId(), t.getFio() + " (Преподаватель)", Role.TEACHER))
        );

        studentRepository.findAll().forEach(s ->
                users.add(new UserDto(s.getId(), s.getFio() + " (Студент)", Role.STUDENT))
        );

        return users;
    }
}