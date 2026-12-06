package com.crm.controller;

import com.crm.model.Lead;
import com.crm.repository.LeadRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/leads")
public class LeadController {
    private final LeadRepository repository;
    public LeadController(LeadRepository repository){this.repository=repository;}
    @GetMapping public String list(@RequestParam(required=false) String q, Model model){
        model.addAttribute("leads", q==null||q.isBlank()?repository.findAll():repository.search(q));
        model.addAttribute("q",q); model.addAttribute("page","leads"); return "leads";
    }
    @GetMapping("/new") public String create(Model model){model.addAttribute("lead",new Lead());model.addAttribute("page","leads");return "lead-form";}
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id,Model model){model.addAttribute("lead",repository.findById(id).orElseThrow());model.addAttribute("page","leads");return "lead-form";}
    @PostMapping("/save") public String save(@Valid @ModelAttribute Lead lead, BindingResult result, Model model){
        if(result.hasErrors()){model.addAttribute("page","leads");return "lead-form";}
        if(lead.getStatus()==null||lead.getStatus().isBlank())lead.setStatus("NEW");
        if(lead.getPriority()==null||lead.getPriority().isBlank())lead.setPriority("MEDIUM");
        repository.save(lead); return "redirect:/leads";
    }
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id){repository.deleteById(id);return "redirect:/leads";}
}
