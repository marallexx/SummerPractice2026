package dev.maralex.controllers;

import dev.maralex.dto.Student;
import dev.maralex.repositories.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/api/base")
public class BaseController {

    @Autowired
    private StudentRepository studentRepository;

    @PostMapping(value = "students", produces = MediaType.APPLICATION_JSON_VALUE)
    public Student createStudent(@RequestBody Student student) {
        return studentRepository.save(student);
    }

    @PutMapping(value = "students", produces = MediaType.APPLICATION_JSON_VALUE)
    public Student updateStudent(@RequestBody Student student) {

        if (student.getId() == null) {
            throw new RuntimeException("ID cannot be null");
        }

        return studentRepository.save(student);
    }

    @DeleteMapping(value = "students/{id}")
    public Long deleteStudent(@PathVariable Long id) {
        studentRepository.deleteById(id);
        return id;
    }

    @GetMapping("students")
    public List<Student> getStudents() {
        return (List<Student>) studentRepository.findAll();
    }

    @GetMapping("students/{id}")
    public Student getStudentById(@PathVariable Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Student with id " + id + " not found"));
    }

    @GetMapping("students/filter")
    public Student getStudentByGroup(@RequestParam String group) {
        for (Student s : studentRepository.findAll()) {
            if (group.equals(s.getGroup())) {
                return s;
            }
        }
        return null;
    }

    @GetMapping("check")
    public String greet() {
        return "Hello World! Today is " + new Date();
    }
}