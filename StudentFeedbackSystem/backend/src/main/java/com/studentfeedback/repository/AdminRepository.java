package com.studentfeedback.repository;

import com.studentfeedback.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AdminRepository extends JpaRepository<Admin, Long> {
    Optional<Admin> findByAdminCodeIgnoreCase(String adminCode);
}
