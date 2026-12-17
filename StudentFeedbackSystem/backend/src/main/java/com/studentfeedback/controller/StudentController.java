package com.studentfeedback.controller;

import com.studentfeedback.dto.FeedbackRequest;
import com.studentfeedback.dto.StudentUpsertRequest;
import com.studentfeedback.service.AdminService;
import com.studentfeedback.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class StudentController {

    private final StudentService studentService;
    private final AdminService adminService;

    public StudentController(StudentService studentService, AdminService adminService) {
        this.studentService = studentService;
        this.adminService = adminService;
    }

    @GetMapping("/api/student/dashboard")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Map<String, Object>> getDashboard(Authentication authentication) {
        return ResponseEntity.ok(studentService.getDashboard(authentication.getName()));
    }

    @PostMapping("/api/student/feedback")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Map<String, Object>> submitFeedback(
        Authentication authentication,
        @Valid @RequestBody FeedbackRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(studentService.submitFeedback(authentication.getName(), request));
    }

    @GetMapping("/api/students")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> listStudents() {
        return ResponseEntity.ok(adminService.listStudents());
    }

    @GetMapping("/api/students/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','STUDENT')")
    public ResponseEntity<Map<String, Object>> getStudent(@PathVariable Long id, Authentication authentication) {
        Map<String, Object> student = adminService.getStudent(id);
        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!isAdmin && !String.valueOf(student.get("userId")).equalsIgnoreCase(authentication.getName())) {
            throw new AccessDeniedException("Students can only view their own profile.");
        }
        return ResponseEntity.ok(student);
    }

    @PostMapping("/api/students")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createStudent(@Valid @RequestBody StudentUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createStudent(req));
    }

    @PutMapping("/api/students/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> updateStudent(
        @PathVariable Long id,
        @Valid @RequestBody StudentUpsertRequest req
    ) {
        return ResponseEntity.ok(adminService.updateStudent(id, req));
    }

    @DeleteMapping("/api/students/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
        adminService.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }
}
