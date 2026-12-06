package com.crm.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

@Entity
public class Lead {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank private String name;
    @Email private String email;
    private String phone;
    private String company;
    private String source;
    private String status = "NEW";
    private String priority = "MEDIUM";
    private LocalDate createdDate = LocalDate.now();

    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public String getName(){return name;} public void setName(String name){this.name=name;}
    public String getEmail(){return email;} public void setEmail(String email){this.email=email;}
    public String getPhone(){return phone;} public void setPhone(String phone){this.phone=phone;}
    public String getCompany(){return company;} public void setCompany(String company){this.company=company;}
    public String getSource(){return source;} public void setSource(String source){this.source=source;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public String getPriority(){return priority;} public void setPriority(String priority){this.priority=priority;}
    public LocalDate getCreatedDate(){return createdDate;} public void setCreatedDate(LocalDate createdDate){this.createdDate=createdDate;}
}
