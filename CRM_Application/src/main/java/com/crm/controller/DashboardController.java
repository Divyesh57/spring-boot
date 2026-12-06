package com.crm.controller;

import com.crm.repository.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final LeadRepository leads;
    private final ContactRepository contacts;
    private final CrmTaskRepository tasks;
    public DashboardController(LeadRepository leads, ContactRepository contacts, CrmTaskRepository tasks) {
        this.leads=leads; this.contacts=contacts; this.tasks=tasks;
    }
    @GetMapping({"/","/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("leadCount", leads.count());
        model.addAttribute("newLeads", leads.countByStatus("NEW"));
        model.addAttribute("contactCount", contacts.count());
        model.addAttribute("taskCount", tasks.count());
        model.addAttribute("pendingTasks", tasks.countByStatus("PENDING"));
        model.addAttribute("recentLeads", leads.findAll().stream().limit(5).toList());
        model.addAttribute("page","dashboard");
        return "dashboard";
    }
}
