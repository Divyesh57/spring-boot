package com.crm.repository;
import com.crm.model.CrmTask;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CrmTaskRepository extends JpaRepository<CrmTask,Long> {
 long countByStatus(String status);
}
