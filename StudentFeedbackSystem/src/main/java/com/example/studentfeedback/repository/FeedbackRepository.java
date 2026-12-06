package com.example.studentfeedback.repository;

import com.example.studentfeedback.model.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findByStudentId(Long studentId);
    List<Feedback> findBySubjectIgnoreCase(String subject);
}
