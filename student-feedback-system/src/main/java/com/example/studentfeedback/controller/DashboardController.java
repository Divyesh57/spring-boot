package com.example.studentfeedback.controller;

import com.example.studentfeedback.entity.Feedback;
import com.example.studentfeedback.service.FeedbackService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class DashboardController {

    private final FeedbackService feedbackService;

    public DashboardController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        List<Feedback> feedbacks = feedbackService.findAll();
        double averageRating = feedbacks.stream()
                .map(Feedback::getOverallRating)
                .filter(rating -> rating != null)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0.0);

        model.addAttribute("totalFeedback", feedbacks.size());
        model.addAttribute("averageRating", averageRating);
        model.addAttribute("recentFeedback", feedbacks.stream().limit(5).toList());
        return "index";
    }
}
