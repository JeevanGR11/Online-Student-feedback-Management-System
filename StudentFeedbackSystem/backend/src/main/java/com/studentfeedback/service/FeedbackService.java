package com.studentfeedback.service;

import com.studentfeedback.entity.Feedback;
import com.studentfeedback.entity.Role;
import com.studentfeedback.entity.Student;
import com.studentfeedback.entity.Teacher;
import com.studentfeedback.entity.User;
import com.studentfeedback.exception.ResourceNotFoundException;
import com.studentfeedback.repository.FeedbackRepository;
import com.studentfeedback.repository.StudentRepository;
import com.studentfeedback.repository.TeacherRepository;
import com.studentfeedback.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final AdminService adminService;
    private final TeacherService teacherService;

    public FeedbackService(
        FeedbackRepository feedbackRepository,
        UserRepository userRepository,
        StudentRepository studentRepository,
        TeacherRepository teacherRepository,
        AdminService adminService,
        TeacherService teacherService
    ) {
        this.feedbackRepository = feedbackRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.adminService = adminService;
        this.teacherService = teacherService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllFeedbackForAdmin() {
        return feedbackRepository.findAll().stream()
            .sorted(Comparator.comparing(Feedback::getCreatedAt).reversed())
            .map(adminService::toAdminFeedbackDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getFeedbackById(Long id, String callerUserId) {
        Feedback f = feedbackRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Feedback not found."));
        User caller = findUser(callerUserId);

        if (caller.getRole() == Role.ADMIN) {
            return adminService.toAdminFeedbackDto(f);
        }
        if (caller.getRole() == Role.STUDENT && f.getStudent().getUser().getUserId().equalsIgnoreCase(callerUserId)) {
            return toStudentOwnDto(f);
        }
        if (caller.getRole() == Role.TEACHER && f.getTeacher().getUser().getUserId().equalsIgnoreCase(callerUserId)) {
            return toTeacherSafeDto(f);
        }
        throw new AccessDeniedException("You do not have permission to view this feedback.");
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getFeedbackByStudent(Long studentId, String callerUserId) {
        User caller = findUser(callerUserId);
        Student target = studentRepository.findById(studentId)
            .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        if (caller.getRole() == Role.STUDENT && !target.getUser().getUserId().equalsIgnoreCase(callerUserId)) {
            throw new AccessDeniedException("Students can only view their own feedback.");
        }
        if (caller.getRole() == Role.TEACHER) {
            throw new AccessDeniedException("Teachers cannot query feedback by student ID.");
        }
        return feedbackRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
            .map(caller.getRole() == Role.ADMIN ? adminService::toAdminFeedbackDto : this::toStudentOwnDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getFeedbackByTeacher(Long teacherId, String callerUserId) {
        User caller = findUser(callerUserId);
        Teacher target = teacherRepository.findById(teacherId)
            .orElseThrow(() -> new ResourceNotFoundException("Teacher not found."));
        if (caller.getRole() == Role.STUDENT) {
            throw new AccessDeniedException("Students cannot view teacher feedback lists.");
        }
        if (caller.getRole() == Role.TEACHER && !target.getUser().getUserId().equalsIgnoreCase(callerUserId)) {
            throw new AccessDeniedException("Teachers can only view feedback for their own courses.");
        }
        return feedbackRepository.findByTeacherIdOrderByCreatedAtDesc(teacherId).stream()
            .map(caller.getRole() == Role.ADMIN ? adminService::toAdminFeedbackDto : this::toTeacherSafeDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getFeedbackBySubject(Long subjectId, String callerUserId) {
        User caller = findUser(callerUserId);
        if (caller.getRole() == Role.STUDENT) {
            throw new AccessDeniedException("Students cannot view aggregated subject feedback.");
        }
        List<Feedback> list = feedbackRepository.findBySubjectIdOrderByCreatedAtDesc(subjectId);
        if (caller.getRole() == Role.TEACHER) {
            return list.stream()
                .filter(f -> f.getTeacher().getUser().getUserId().equalsIgnoreCase(callerUserId))
                .map(this::toTeacherSafeDto)
                .toList();
        }
        return list.stream().map(adminService::toAdminFeedbackDto).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAnalytics(String callerUserId) {
        User caller = findUser(callerUserId);
        if (caller.getRole() == Role.ADMIN) {
            return adminService.getDashboard();
        }
        if (caller.getRole() == Role.TEACHER) {
            return teacherService.getDashboard(callerUserId);
        }
        throw new AccessDeniedException("Only Admin or Teacher roles can access feedback analytics.");
    }

    private User findUser(String userId) {
        return userRepository.findByUserIdIgnoreCase(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    private Map<String, Object> toStudentOwnDto(Feedback f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("subjectId", f.getSubject().getId());
        m.put("subjectCode", f.getSubject().getCode());
        m.put("subjectName", f.getSubject().getName());
        m.put("teacherId", f.getTeacher().getId());
        m.put("teacherName", f.getTeacher().getUser().getFullName());
        m.put("evaluationCycle", f.getEvaluationCycle());
        m.put("teachingQualityRating", f.getTeachingQualityRating());
        m.put("communicationRating", f.getCommunicationRating());
        m.put("subjectKnowledgeRating", f.getSubjectKnowledgeRating());
        m.put("interactionRating", f.getInteractionRating());
        m.put("overallRating", f.getOverallRating());
        m.put("comments", f.getComments());
        m.put("anonymous", f.isAnonymous());
        m.put("createdAt", f.getCreatedAt().toString());
        return m;
    }

    // Teacher-facing DTO strictly strips student identity
    private Map<String, Object> toTeacherSafeDto(Feedback f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("subjectId", f.getSubject().getId());
        m.put("subjectCode", f.getSubject().getCode());
        m.put("subjectName", f.getSubject().getName());
        m.put("evaluationCycle", f.getEvaluationCycle());
        m.put("teachingQualityRating", f.getTeachingQualityRating());
        m.put("communicationRating", f.getCommunicationRating());
        m.put("subjectKnowledgeRating", f.getSubjectKnowledgeRating());
        m.put("interactionRating", f.getInteractionRating());
        m.put("overallRating", f.getOverallRating());
        m.put("comments", f.getComments());
        m.put("anonymous", true);
        m.put("createdAt", f.getCreatedAt().toString());
        return m;
    }
}
