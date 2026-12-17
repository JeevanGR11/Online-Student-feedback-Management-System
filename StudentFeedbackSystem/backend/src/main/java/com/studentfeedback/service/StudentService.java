package com.studentfeedback.service;

import com.studentfeedback.dto.FeedbackRequest;
import com.studentfeedback.entity.*;
import com.studentfeedback.exception.BadRequestException;
import com.studentfeedback.exception.ConflictException;
import com.studentfeedback.exception.ResourceNotFoundException;
import com.studentfeedback.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final SubjectAssignmentRepository assignmentRepository;
    private final FeedbackRepository feedbackRepository;
    private final TeacherRepository teacherRepository;
    private final SubjectRepository subjectRepository;
    private final EvaluationCycleRepository evaluationCycleRepository;
    private final String currentCycle;

    public StudentService(
        StudentRepository studentRepository,
        SubjectAssignmentRepository assignmentRepository,
        FeedbackRepository feedbackRepository,
        TeacherRepository teacherRepository,
        SubjectRepository subjectRepository,
        EvaluationCycleRepository evaluationCycleRepository,
        @Value("${app.evaluation.current-cycle}") String currentCycle
    ) {
        this.studentRepository = studentRepository;
        this.assignmentRepository = assignmentRepository;
        this.feedbackRepository = feedbackRepository;
        this.teacherRepository = teacherRepository;
        this.subjectRepository = subjectRepository;
        this.evaluationCycleRepository = evaluationCycleRepository;
        this.currentCycle = currentCycle;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboard(String userId) {
        Student student = findStudent(userId);
        List<SubjectAssignment> assignments = assignmentRepository
            .findBySubjectDepartmentIdAndSubjectSemesterAndEvaluationCycle(
                student.getDepartment().getId(),
                student.getSemester(),
                currentCycle
            );

        List<Feedback> myFeedbacks = feedbackRepository.findByStudentIdOrderByCreatedAtDesc(student.getId());
        Set<String> submittedPairs = new HashSet<>();
        for (Feedback f : myFeedbacks) {
            if (currentCycle.equals(f.getEvaluationCycle())) {
                submittedPairs.add(f.getSubject().getId() + ":" + f.getTeacher().getId());
            }
        }

        List<Map<String, Object>> assignmentDtos = new ArrayList<>();
        for (SubjectAssignment a : assignments) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("assignmentId", a.getId());
            item.put("subjectId", a.getSubject().getId());
            item.put("subjectCode", a.getSubject().getCode());
            item.put("subjectName", a.getSubject().getName());
            item.put("credits", a.getSubject().getCredits());
            item.put("departmentName", a.getSubject().getDepartment().getName());
            item.put("teacherId", a.getTeacher().getId());
            item.put("teacherName", a.getTeacher().getUser().getFullName());
            item.put("teacherEmail", a.getTeacher().getUser().getEmail());
            item.put("teacherDesignation", a.getTeacher().getDesignation());
            item.put("evaluationCycle", a.getEvaluationCycle());
            item.put("submitted", submittedPairs.contains(a.getSubject().getId() + ":" + a.getTeacher().getId()));
            assignmentDtos.add(item);
        }

        List<Map<String, Object>> historyDtos = new ArrayList<>();
        for (Feedback f : myFeedbacks) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", f.getId());
            item.put("subjectCode", f.getSubject().getCode());
            item.put("subjectName", f.getSubject().getName());
            item.put("teacherName", f.getTeacher().getUser().getFullName());
            item.put("evaluationCycle", f.getEvaluationCycle());
            item.put("teachingQualityRating", f.getTeachingQualityRating());
            item.put("communicationRating", f.getCommunicationRating());
            item.put("subjectKnowledgeRating", f.getSubjectKnowledgeRating());
            item.put("interactionRating", f.getInteractionRating());
            item.put("overallRating", f.getOverallRating());
            item.put("comments", f.getComments());
            item.put("anonymous", f.isAnonymous());
            item.put("createdAt", f.getCreatedAt().toString());
            historyDtos.add(item);
        }

        double averageSubmittedRating = myFeedbacks.isEmpty()
            ? 0.0
            : Math.round(myFeedbacks.stream().mapToInt(Feedback::getOverallRating).average().orElse(0.0) * 100.0) / 100.0;

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", student.getId());
        profile.put("userId", student.getUser().getUserId());
        profile.put("fullName", student.getUser().getFullName());
        profile.put("email", student.getUser().getEmail());
        profile.put("departmentName", student.getDepartment().getName());
        profile.put("semester", student.getSemester());
        profile.put("rollNumber", student.getRollNumber());
        profile.put("phoneNumber", student.getPhoneNumber() != null ? student.getPhoneNumber() : "+1 (555) 234-8910");

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("profile", profile);
        response.put("currentCycle", currentCycle);
        response.put("averageSubmittedRating", averageSubmittedRating);
        response.put("assignments", assignmentDtos);
        response.put("history", historyDtos);
        return response;
    }

    @Transactional
    public Map<String, Object> submitFeedback(String userId, FeedbackRequest request) {
        Student student = findStudent(userId);
        Subject subject = subjectRepository.findById(request.subjectId())
            .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        Teacher teacher = teacherRepository.findById(request.teacherId())
            .orElseThrow(() -> new ResourceNotFoundException("Teacher not found."));

        boolean assigned = assignmentRepository.existsByTeacherIdAndSubjectIdAndEvaluationCycle(
            teacher.getId(), subject.getId(), currentCycle
        );
        if (!assigned) {
            throw new BadRequestException("This teacher is not assigned to the selected subject for " + currentCycle + ".");
        }

        if (!Objects.equals(subject.getDepartment().getId(), student.getDepartment().getId())
            || subject.getSemester() != student.getSemester()) {
            throw new BadRequestException("You can only evaluate subjects belonging to your enrolled department and semester.");
        }

        boolean alreadySubmitted = feedbackRepository.existsByStudentIdAndTeacherIdAndSubjectIdAndEvaluationCycle(
            student.getId(), teacher.getId(), subject.getId(), currentCycle
        );
        if (alreadySubmitted) {
            throw new ConflictException("Feedback already submitted for this teacher and subject in cycle " + currentCycle + ".");
        }

        Feedback feedback = new Feedback();
        feedback.setStudent(student);
        feedback.setTeacher(teacher);
        feedback.setSubject(subject);
        feedback.setCycle(evaluationCycleRepository.findByCycleCodeIgnoreCase(currentCycle).orElse(null));
        feedback.setEvaluationCycle(currentCycle);
        feedback.setTeachingQualityRating(request.teachingQualityRating());
        feedback.setCommunicationRating(request.communicationRating());
        feedback.setSubjectKnowledgeRating(request.subjectKnowledgeRating());
        feedback.setInteractionRating(request.interactionRating());
        feedback.setOverallRating(request.overallRating());
        feedback.setComments(request.comments().trim());
        feedback.setAnonymous(request.anonymous());

        Feedback saved = feedbackRepository.save(feedback);
        return Map.of(
            "id", saved.getId(),
            "evaluationCycle", saved.getEvaluationCycle(),
            "message", "Feedback submitted successfully"
        );
    }

    private Student findStudent(String userId) {
        return studentRepository.findByUserUserIdIgnoreCase(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for " + userId));
    }
}
