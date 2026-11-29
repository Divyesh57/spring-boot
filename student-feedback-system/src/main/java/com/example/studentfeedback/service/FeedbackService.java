package com.example.studentfeedback.service;

import com.example.studentfeedback.entity.Feedback;
import com.example.studentfeedback.repository.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Locale;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;

    public FeedbackService(FeedbackRepository feedbackRepository) {
        this.feedbackRepository = feedbackRepository;
    }

    public List<Feedback> findAll() {
        return feedbackRepository.findAllByOrderBySubmittedAtDesc();
    }

    public List<Feedback> search(String keyword, String courseCode) {
        String searchText = StringUtils.hasText(keyword)
                ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        String selectedCourse = StringUtils.hasText(courseCode)
                ? courseCode.trim().toLowerCase(Locale.ROOT) : null;

        return findAll().stream()
                .filter(feedback -> selectedCourse == null
                        || feedback.getCourseCode().toLowerCase(Locale.ROOT).equals(selectedCourse))
                .filter(feedback -> searchText == null
                        || contains(feedback.getStudentName(), searchText)
                        || contains(feedback.getStudentEmail(), searchText)
                        || contains(feedback.getFacultyName(), searchText)
                        || contains(feedback.getCourseName(), searchText)
                        || contains(feedback.getCourseCode(), searchText))
                .toList();
    }

    public Feedback findById(Long id) {
        return feedbackRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Feedback record was not found"));
    }

    public Feedback save(Feedback feedback) {
        return feedbackRepository.save(feedback);
    }

    public Feedback update(Long id, Feedback submittedFeedback) {
        Feedback existing = findById(id);
        existing.setStudentName(submittedFeedback.getStudentName());
        existing.setStudentEmail(submittedFeedback.getStudentEmail());
        existing.setDepartment(submittedFeedback.getDepartment());
        existing.setCourseCode(submittedFeedback.getCourseCode());
        existing.setCourseName(submittedFeedback.getCourseName());
        existing.setFacultyName(submittedFeedback.getFacultyName());
        existing.setSemester(submittedFeedback.getSemester());
        existing.setTeachingQuality(submittedFeedback.getTeachingQuality());
        existing.setCourseContent(submittedFeedback.getCourseContent());
        existing.setCommunication(submittedFeedback.getCommunication());
        existing.setOverallRating(submittedFeedback.getOverallRating());
        existing.setComments(submittedFeedback.getComments());
        return feedbackRepository.save(existing);
    }

    public void delete(Long id) {
        Feedback existing = findById(id);
        feedbackRepository.delete(existing);
    }

    private boolean contains(String value, String searchText) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(searchText);
    }
}
