package com.crm.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

@Entity
@Table(name="crm_task")
public class CrmTask {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank private String title;
    private String description;
    private String assignedTo;
    private LocalDate dueDate;
    private String status = "PENDING";
    private String relatedCustomer;

    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public String getTitle(){return title;} public void setTitle(String title){this.title=title;}
    public String getDescription(){return description;} public void setDescription(String description){this.description=description;}
    public String getAssignedTo(){return assignedTo;} public void setAssignedTo(String assignedTo){this.assignedTo=assignedTo;}
    public LocalDate getDueDate(){return dueDate;} public void setDueDate(LocalDate dueDate){this.dueDate=dueDate;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public String getRelatedCustomer(){return relatedCustomer;} public void setRelatedCustomer(String relatedCustomer){this.relatedCustomer=relatedCustomer;}
}
