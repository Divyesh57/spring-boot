package com.crm.controller;

import com.crm.model.CrmTask;
import com.crm.repository.CrmTaskRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/tasks")
public class TaskController {
    private final CrmTaskRepository repository;
    public TaskController(CrmTaskRepository repository){this.repository=repository;}
    @GetMapping public String list(Model model){model.addAttribute("tasks",repository.findAll());model.addAttribute("page","tasks");return "tasks";}
    @GetMapping("/new") public String create(Model model){model.addAttribute("task",new CrmTask());model.addAttribute("page","tasks");return "task-form";}
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id,Model model){model.addAttribute("task",repository.findById(id).orElseThrow());model.addAttribute("page","tasks");return "task-form";}
    @PostMapping("/save") public String save(@ModelAttribute CrmTask task){if(task.getStatus()==null||task.getStatus().isBlank())task.setStatus("PENDING");repository.save(task);return "redirect:/tasks";}
    @PostMapping("/{id}/complete") public String complete(@PathVariable Long id){CrmTask task=repository.findById(id).orElseThrow();task.setStatus("COMPLETED");repository.save(task);return "redirect:/tasks";}
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id){repository.deleteById(id);return "redirect:/tasks";}
}
