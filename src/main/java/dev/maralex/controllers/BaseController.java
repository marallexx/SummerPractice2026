package dev.maralex.controllers;

import dev.maralex.dto.StudentDto;
import dev.maralex.dto.TeacherDto;
import dev.maralex.entities.Role;
import dev.maralex.services.StudentService;
import dev.maralex.services.TeacherService; // Понадобится этот сервис
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
public class BaseController {

    @Autowired
    private StudentService studentService;

    @Autowired
    private TeacherService teacherService;

    @GetMapping("/students")
    public List<StudentDto> getAllStudents(
            @RequestParam Role Role,
            @RequestParam Long UserId) {
        return studentService.getStudentsForCurrentUser(Role, UserId);
    }

    @PutMapping("/students")
    public StudentDto updateStudent(
            @RequestBody StudentDto studentDto,
            @RequestParam Role mockRole,
            @RequestParam Long mockUserId) {
        return studentService.updateStudent(studentDto, mockRole, mockUserId);
    }

    @GetMapping("/teachers")
    public List<TeacherDto> getAllTeachers(
            @RequestParam Role Role,
            @RequestParam Long UserId) {
        return teacherService.getTeachersForCurrentUser(Role, UserId);
    }

    @PutMapping("/teachers")
    public TeacherDto updateTeacher(
            @RequestBody TeacherDto teacherDto,
            @RequestParam Role mockRole,
            @RequestParam Long mockUserId) {
        return teacherService.updateTeacher(teacherDto, mockRole, mockUserId);
    }
}