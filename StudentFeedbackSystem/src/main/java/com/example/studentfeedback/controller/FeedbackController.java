package com.example.studentfeedback.controller;

import com.example.studentfeedback.model.Feedback;
import com.example.studentfeedback.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/feedback")
@CrossOrigin(origins = "*")
public class FeedbackController {
    private final FeedbackService service;
    public FeedbackController(FeedbackService service) { this.service = service; }
    @GetMapping public List<Feedback> all() { return service.getAll(); }
    @GetMapping("/{id}") public Feedback one(@PathVariable Long id) { return service.getById(id); }
    @GetMapping("/student/{studentId}") public List<Feedback> byStudent(@PathVariable Long studentId) { return service.byStudent(studentId); }
    @GetMapping("/subject/{subject}") public List<Feedback> bySubject(@PathVariable String subject) { return service.bySubject(subject); }
    @PostMapping public Feedback create(@Valid @RequestBody Feedback feedback) { return service.create(feedback); }
    @DeleteMapping("/{id}") public void delete(@PathVariable Long id) { service.delete(id); }
}
