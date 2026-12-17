package com.studentfeedback.controller;

import com.studentfeedback.dto.FeedbackRequest;
import com.studentfeedback.service.FeedbackService;
import com.studentfeedback.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;
    private final StudentService studentService;

    public FeedbackController(FeedbackService feedbackService, StudentService studentService) {
        this.feedbackService = feedbackService;
        this.studentService = studentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Map<String, Object>> submitFeedback(
        Authentication authentication,
        @Valid @RequestBody FeedbackRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(studentService.submitFeedback(authentication.getName(), request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getAllFeedback() {
        return ResponseEntity.ok(feedbackService.getAllFeedbackForAdmin());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getFeedbackById(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(feedbackService.getFeedbackById(id, authentication.getName()));
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<Map<String, Object>>> getByStudent(
        @PathVariable Long studentId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(feedbackService.getFeedbackByStudent(studentId, authentication.getName()));
    }

    @GetMapping("/teacher/{teacherId}")
    public ResponseEntity<List<Map<String, Object>>> getByTeacher(
        @PathVariable Long teacherId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(feedbackService.getFeedbackByTeacher(teacherId, authentication.getName()));
    }

    @GetMapping("/subject/{subjectId}")
    public ResponseEntity<List<Map<String, Object>>> getBySubject(
        @PathVariable Long subjectId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(feedbackService.getFeedbackBySubject(subjectId, authentication.getName()));
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> getAnalytics(Authentication authentication) {
        return ResponseEntity.ok(feedbackService.getAnalytics(authentication.getName()));
    }
}
