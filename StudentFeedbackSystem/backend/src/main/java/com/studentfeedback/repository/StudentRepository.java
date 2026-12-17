package com.studentfeedback.repository;

import com.studentfeedback.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserUserIdIgnoreCase(String userId);
    boolean existsByRollNumberIgnoreCase(String rollNumber);
    long countByDepartmentId(Long departmentId);
}
