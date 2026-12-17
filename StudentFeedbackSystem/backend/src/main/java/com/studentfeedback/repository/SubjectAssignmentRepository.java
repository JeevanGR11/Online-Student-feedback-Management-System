package com.studentfeedback.repository;

import com.studentfeedback.entity.SubjectAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SubjectAssignmentRepository extends JpaRepository<SubjectAssignment, Long> {
    List<SubjectAssignment> findBySubjectDepartmentIdAndSubjectSemesterAndEvaluationCycle(
            Long departmentId, int semester, String evaluationCycle);
    List<SubjectAssignment> findByTeacherId(Long teacherId);
    boolean existsByTeacherIdAndSubjectIdAndEvaluationCycle(Long teacherId, Long subjectId, String evaluationCycle);
}
