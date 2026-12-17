package com.studentfeedback.controller;

import com.studentfeedback.dto.TeacherUpsertRequest;
import com.studentfeedback.service.AdminService;
import com.studentfeedback.service.TeacherService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class TeacherController {

    private final TeacherService teacherService;
    private final AdminService adminService;

    public TeacherController(TeacherService teacherService, AdminService adminService) {
        this.teacherService = teacherService;
        this.adminService = adminService;
    }

    @GetMapping("/api/teacher/dashboard")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Map<String, Object>> getDashboard(Authentication authentication) {
        return ResponseEntity.ok(teacherService.getDashboard(authentication.getName()));
    }

    @GetMapping("/api/teachers")
    public ResponseEntity<List<Map<String, Object>>> listTeachers() {
        return ResponseEntity.ok(adminService.listTeachers());
    }

    @GetMapping("/api/teachers/{id}")
    public ResponseEntity<Map<String, Object>> getTeacher(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.getTeacher(id));
    }

    @PostMapping("/api/teachers")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createTeacher(@Valid @RequestBody TeacherUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createTeacher(req));
    }

    @PutMapping("/api/teachers/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> updateTeacher(
        @PathVariable Long id,
        @Valid @RequestBody TeacherUpsertRequest req
    ) {
        return ResponseEntity.ok(adminService.updateTeacher(id, req));
    }

    @DeleteMapping("/api/teachers/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteTeacher(@PathVariable Long id) {
        adminService.deleteTeacher(id);
        return ResponseEntity.noContent().build();
    }
}
