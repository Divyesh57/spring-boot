package com.example.studentfeedback.controller;

import com.example.studentfeedback.model.Student;
import com.example.studentfeedback.service.StudentService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "*")
public class StudentController {
    private final StudentService service;
    public StudentController(StudentService service) { this.service = service; }
    @GetMapping public List<Student> all() { return service.getAll(); }
    @GetMapping("/{id}") public Student one(@PathVariable Long id) { return service.getById(id); }
    @PostMapping public Student create(@RequestBody Student student) { return service.create(student); }
    @PutMapping("/{id}") public Student update(@PathVariable Long id, @RequestBody Student student) { return service.update(id, student); }
    @DeleteMapping("/{id}") public void delete(@PathVariable Long id) { service.delete(id); }
}
