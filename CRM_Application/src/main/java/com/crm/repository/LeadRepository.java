package com.crm.repository;
import com.crm.model.Lead;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
public interface LeadRepository extends JpaRepository<Lead,Long> {
 @Query("select l from Lead l where lower(l.name) like lower(concat('%',:q,'%')) or lower(coalesce(l.email,'')) like lower(concat('%',:q,'%')) or lower(coalesce(l.company,'')) like lower(concat('%',:q,'%'))")
 List<Lead> search(@Param("q") String q);
 long countByStatus(String status);
}
