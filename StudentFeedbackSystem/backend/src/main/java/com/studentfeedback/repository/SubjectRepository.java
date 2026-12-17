package com.studentfeedback.repository;

import com.studentfeedback.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectRepository extends JpaRepository<Subject, Long> {
    boolean existsByCodeIgnoreCase(String code);
    long countByDepartmentId(Long departmentId);
}
