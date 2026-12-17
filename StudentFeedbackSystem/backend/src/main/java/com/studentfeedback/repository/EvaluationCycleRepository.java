package com.studentfeedback.repository;

import com.studentfeedback.entity.EvaluationCycle;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface EvaluationCycleRepository extends JpaRepository<EvaluationCycle, Long> {
    Optional<EvaluationCycle> findByCycleCodeIgnoreCase(String cycleCode);
}
