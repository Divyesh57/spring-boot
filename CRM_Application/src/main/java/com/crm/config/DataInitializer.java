package com.crm.config;

import com.crm.model.*;
import com.crm.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.LocalDate;

@Configuration
public class DataInitializer {
 @Bean CommandLineRunner seed(LeadRepository leads, ContactRepository contacts, CrmTaskRepository tasks) {
  return args -> {
   if(leads.count()==0){
    Lead a=new Lead();a.setName("Aarav Sharma");a.setEmail("aarav@example.com");a.setPhone("+91 98765 43210");a.setCompany("Northstar Labs");a.setSource("Website");a.setStatus("NEW");a.setPriority("HIGH");leads.save(a);
    Lead b=new Lead();b.setName("Meera Iyer");b.setEmail("meera@example.com");b.setPhone("+91 98765 12345");b.setCompany("BluePeak Studio");b.setSource("Referral");b.setStatus("CONTACTED");b.setPriority("MEDIUM");leads.save(b);
    Lead c=new Lead();c.setName("Rahul Nair");c.setEmail("rahul@example.com");c.setCompany("Nexa Retail");c.setSource("LinkedIn");c.setStatus("QUALIFIED");c.setPriority("LOW");leads.save(c);
   }
   if(contacts.count()==0){
    Contact c=new Contact();c.setName("Ananya Rao");c.setEmail("ananya@northstar.example");c.setPhone("+91 90000 11122");c.setCompany("Northstar Labs");c.setJobTitle("Operations Manager");c.setCity("Chennai");contacts.save(c);
    Contact d=new Contact();d.setName("Karthik Menon");d.setEmail("karthik@bluepeak.example");d.setPhone("+91 90000 33344");d.setCompany("BluePeak Studio");d.setJobTitle("Founder");d.setCity("Coimbatore");contacts.save(d);
   }
   if(tasks.count()==0){
    CrmTask t=new CrmTask();t.setTitle("Follow up with Aarav");t.setDescription("Discuss product requirements and arrange a demo.");t.setAssignedTo("Sales Team");t.setDueDate(LocalDate.now().plusDays(2));t.setStatus("PENDING");t.setRelatedCustomer("Aarav Sharma");tasks.save(t);
    CrmTask u=new CrmTask();u.setTitle("Send proposal to Meera");u.setDescription("Share the revised pricing proposal.");u.setAssignedTo("Sales Team");u.setDueDate(LocalDate.now().plusDays(1));u.setStatus("PENDING");u.setRelatedCustomer("Meera Iyer");tasks.save(u);
   }
  };
 }
}
