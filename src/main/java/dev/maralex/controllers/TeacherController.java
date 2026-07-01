package dev.maralex.controllers;

import dev.maralex.dto.TeacherDto;
import dev.maralex.entities.Role;
import dev.maralex.services.TeacherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teachers")
@CrossOrigin(origins = "*")
public class TeacherController {

    @Autowired
    private TeacherService teacherService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public List<TeacherDto> getAllTeachers(@AuthenticationPrincipal UserDetails userDetails) {
        Role role = extractRole(userDetails);
        return teacherService.getTeachersForCurrentUser(role, userDetails.getUsername());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public TeacherDto updateTeacher(
            @PathVariable Long id,
            @Valid @RequestBody TeacherDto teacherDto,
            @AuthenticationPrincipal UserDetails userDetails) {

        teacherDto.setId(id);
        Role role = extractRole(userDetails);
        return teacherService.updateTeacher(teacherDto, role, userDetails.getUsername());
    }

    private Role extractRole(UserDetails userDetails) {
        String authority = userDetails.getAuthorities().iterator().next().getAuthority();
        return Role.valueOf(authority.replace("ROLE_", ""));
    }
}