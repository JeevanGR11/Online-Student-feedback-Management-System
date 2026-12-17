package com.studentfeedback.repository;

import com.studentfeedback.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<Feedback> findByTeacherIdOrderByCreatedAtDesc(Long teacherId);
    List<Feedback> findBySubjectIdOrderByCreatedAtDesc(Long subjectId);
    boolean existsByStudentIdAndTeacherIdAndSubjectIdAndEvaluationCycle(
            Long studentId, Long teacherId, Long subjectId, String evaluationCycle);
    void deleteByTeacherId(Long teacherId);
    void deleteByStudentId(Long studentId);
    void deleteBySubjectId(Long subjectId);
}
