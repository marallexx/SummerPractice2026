package dev.maralex.controllers;

import dev.maralex.dto.StudentDto;
import dev.maralex.entities.Role;
import dev.maralex.services.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/v1/students")
@CrossOrigin(origins = "*")
public class StudentController {

    @Autowired
    private StudentService studentService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public List<StudentDto> getAllStudents(@AuthenticationPrincipal UserDetails userDetails) {
        Role role = extractRole(userDetails);
        return studentService.getStudentsForCurrentUser(role, userDetails.getUsername());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public StudentDto updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentDto studentDto,
            @AuthenticationPrincipal UserDetails userDetails) {

        studentDto.setId(id);
        Role role = extractRole(userDetails);
        return studentService.updateStudent(studentDto, role, userDetails.getUsername());
    }

    private Role extractRole(UserDetails userDetails) {
        String authority = userDetails.getAuthorities().iterator().next().getAuthority();
        return Role.valueOf(authority.replace("ROLE_", ""));
    }
}