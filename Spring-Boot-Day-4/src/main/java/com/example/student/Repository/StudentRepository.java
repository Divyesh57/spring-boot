package com.example.student.Repository;

import com.example.student.Model.Student;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface StudentRepository extends MongoRepository<Student, String> {
    List<Student> findByCourse(String course);
}
