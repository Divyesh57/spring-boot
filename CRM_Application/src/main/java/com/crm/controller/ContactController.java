package com.crm.controller;

import com.crm.model.Contact;
import com.crm.repository.ContactRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/contacts")
public class ContactController {
    private final ContactRepository repository;
    public ContactController(ContactRepository repository){this.repository=repository;}
    @GetMapping public String list(Model model){model.addAttribute("contacts",repository.findAll());model.addAttribute("page","contacts");return "contacts";}
    @GetMapping("/new") public String create(Model model){model.addAttribute("contact",new Contact());model.addAttribute("page","contacts");return "contact-form";}
    @GetMapping("/{id}/edit") public String edit(@PathVariable Long id,Model model){model.addAttribute("contact",repository.findById(id).orElseThrow());model.addAttribute("page","contacts");return "contact-form";}
    @PostMapping("/save") public String save(@Valid @ModelAttribute Contact contact,BindingResult result,Model model){
        if(result.hasErrors()){model.addAttribute("page","contacts");return "contact-form";}
        repository.save(contact);return "redirect:/contacts";
    }
    @PostMapping("/{id}/delete") public String delete(@PathVariable Long id){repository.deleteById(id);return "redirect:/contacts";}
}
