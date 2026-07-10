package dev.maralex.controllers;

import dev.maralex.dto.TeacherDto;
import dev.maralex.entities.Role;
import dev.maralex.services.TeacherService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teachers")
@CrossOrigin(origins = "*")
public class TeacherController {

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public List<TeacherDto> getTeachers(@AuthenticationPrincipal UserDetails userDetails) {
        return teacherService.getTeachersForCurrentUser(extractRole(userDetails), userDetails.getUsername());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public TeacherDto getTeacher(@PathVariable Long id,
                                 @AuthenticationPrincipal UserDetails userDetails) {
        return teacherService.getTeacherById(id, extractRole(userDetails), userDetails.getUsername());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public TeacherDto createTeacher(@Valid @RequestBody TeacherDto teacherDto) {
        return teacherService.createTeacher(teacherDto);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public TeacherDto updateTeacher(@PathVariable Long id,
                                    @Valid @RequestBody TeacherDto teacherDto,
                                    @AuthenticationPrincipal UserDetails userDetails) {
        teacherDto.setId(id);
        return teacherService.updateTeacher(teacherDto, extractRole(userDetails), userDetails.getUsername());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteTeacher(@PathVariable Long id) {
        teacherService.deleteTeacher(id);
    }

    private Role extractRole(UserDetails userDetails) {
        String authority = userDetails.getAuthorities().iterator().next().getAuthority();
        return Role.valueOf(authority.replace("ROLE_", ""));
    }
}
