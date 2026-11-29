package com.example.studentfeedback.controller;

import com.example.studentfeedback.entity.Feedback;
import com.example.studentfeedback.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @GetMapping("/feedback")
    public String listFeedback(@RequestParam(required = false) String keyword,
                               @RequestParam(required = false) String courseCode,
                               Model model) {
        List<Feedback> feedbackList = feedbackService.search(keyword, courseCode);
        model.addAttribute("feedbackList", feedbackList);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("courseCode", courseCode == null ? "" : courseCode);
        return "feedback-list";
    }

    @GetMapping("/feedback/new")
    public String showCreateForm(Model model) {
        prepareForm(model, new Feedback(), "/feedback", "Submit feedback", false);
        return "feedback-form";
    }

    @PostMapping("/feedback")
    public String createFeedback(@Valid @ModelAttribute("feedback") Feedback feedback,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            prepareForm(model, feedback, "/feedback", "Submit feedback", false);
            return "feedback-form";
        }

        feedbackService.save(feedback);
        redirectAttributes.addFlashAttribute("successMessage", "Thank you! Your feedback was submitted.");
        return "redirect:/";
    }

    @GetMapping("/feedback/{id}")
    public String viewFeedback(@PathVariable Long id, Model model) {
        model.addAttribute("feedback", feedbackService.findById(id));
        return "feedback-detail";
    }

    @GetMapping("/feedback/{id}/edit")
    public String showEditForm(@PathVariable Long id, Model model) {
        prepareForm(model, feedbackService.findById(id), "/feedback/" + id,
                "Edit feedback", true);
        return "feedback-form";
    }

    @PostMapping("/feedback/{id}")
    public String updateFeedback(@PathVariable Long id,
                                 @Valid @ModelAttribute("feedback") Feedback feedback,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            prepareForm(model, feedback, "/feedback/" + id, "Edit feedback", true);
            return "feedback-form";
        }

        feedbackService.update(id, feedback);
        redirectAttributes.addFlashAttribute("successMessage", "Feedback was updated.");
        return "redirect:/feedback/" + id;
    }

    @PostMapping("/feedback/{id}/delete")
    public String deleteFeedback(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        feedbackService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Feedback record was deleted.");
        return "redirect:/feedback";
    }

    private void prepareForm(Model model, Feedback feedback, String formAction,
                             String pageTitle, boolean editing) {
        model.addAttribute("feedback", feedback);
        model.addAttribute("formAction", formAction);
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("editing", editing);
        model.addAttribute("ratings", List.of(1, 2, 3, 4, 5));
    }
}
