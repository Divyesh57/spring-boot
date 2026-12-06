package com.example.studentfeedback.service;

import com.example.studentfeedback.model.Student;
import com.example.studentfeedback.repository.StudentRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class StudentService {
    private final StudentRepository repository;
    public StudentService(StudentRepository repository) { this.repository = repository; }
    public List<Student> getAll() { return repository.findAll(); }
    public Student getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Student not found: " + id));
    }
    public Student create(Student student) {
        if (repository.existsByEmail(student.getEmail())) throw new IllegalArgumentException("Email already exists");
        return repository.save(student);
    }
    public Student update(Long id, Student input) {
        Student current = getById(id);
        current.setName(input.getName()); current.setEmail(input.getEmail());
        current.setDepartment(input.getDepartment()); current.setSection(input.getSection());
        return repository.save(current);
    }
    public void delete(Long id) { repository.delete(getById(id)); }
}
