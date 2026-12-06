package com.example.studentfeedback.service;

import com.example.studentfeedback.model.Feedback;
import com.example.studentfeedback.repository.FeedbackRepository;
import com.example.studentfeedback.repository.StudentRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class FeedbackService {
    private final FeedbackRepository feedbackRepository;
    private final StudentRepository studentRepository;
    public FeedbackService(FeedbackRepository feedbackRepository, StudentRepository studentRepository) {
        this.feedbackRepository = feedbackRepository; this.studentRepository = studentRepository;
    }
    public List<Feedback> getAll() { return feedbackRepository.findAll(); }
    public Feedback getById(Long id) {
        return feedbackRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Feedback not found: " + id));
    }
    public Feedback create(Feedback feedback) {
        if (!studentRepository.existsById(feedback.getStudentId()))
            throw new IllegalArgumentException("Student not found: " + feedback.getStudentId());
        return feedbackRepository.save(feedback);
    }
    public List<Feedback> byStudent(Long studentId) { return feedbackRepository.findByStudentId(studentId); }
    public List<Feedback> bySubject(String subject) { return feedbackRepository.findBySubjectIgnoreCase(subject); }
    public void delete(Long id) { feedbackRepository.delete(getById(id)); }
}
