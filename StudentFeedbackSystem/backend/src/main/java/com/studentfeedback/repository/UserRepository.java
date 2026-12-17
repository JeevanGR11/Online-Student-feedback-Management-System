package com.studentfeedback.repository;

import com.studentfeedback.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUserIdIgnoreCase(String userId);
    boolean existsByUserIdIgnoreCase(String userId);
    boolean existsByEmailIgnoreCase(String email);
}
