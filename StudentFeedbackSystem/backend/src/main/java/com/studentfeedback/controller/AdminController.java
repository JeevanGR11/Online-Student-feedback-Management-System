package com.studentfeedback.controller;

import com.studentfeedback.dto.*;
import com.studentfeedback.entity.AccountStatus;
import com.studentfeedback.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        return ResponseEntity.ok(adminService.getDashboard());
    }

    @PostMapping("/teachers")
    public ResponseEntity<Map<String, Object>> createTeacher(@Valid @RequestBody TeacherUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createTeacher(req));
    }

    @PutMapping("/teachers/{id}")
    public ResponseEntity<Map<String, Object>> updateTeacher(@PathVariable Long id, @Valid @RequestBody TeacherUpsertRequest req) {
        return ResponseEntity.ok(adminService.updateTeacher(id, req));
    }

    @DeleteMapping("/teachers/{id}")
    public ResponseEntity<Void> deleteTeacher(@PathVariable Long id) {
        adminService.deleteTeacher(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/students")
    public ResponseEntity<Map<String, Object>> createStudent(@Valid @RequestBody StudentUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createStudent(req));
    }

    @PutMapping("/students/{id}")
    public ResponseEntity<Map<String, Object>> updateStudent(@PathVariable Long id, @Valid @RequestBody StudentUpsertRequest req) {
        return ResponseEntity.ok(adminService.updateStudent(id, req));
    }

    @DeleteMapping("/students/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
        adminService.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/subjects")
    public ResponseEntity<Map<String, Object>> createSubject(@Valid @RequestBody SubjectUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createSubject(req));
    }

    @PutMapping("/subjects/{id}")
    public ResponseEntity<Map<String, Object>> updateSubject(@PathVariable Long id, @Valid @RequestBody SubjectUpsertRequest req) {
        return ResponseEntity.ok(adminService.updateSubject(id, req));
    }

    @DeleteMapping("/subjects/{id}")
    public ResponseEntity<Void> deleteSubject(@PathVariable Long id) {
        adminService.deleteSubject(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/assignments")
    public ResponseEntity<Map<String, Object>> createAssignment(@Valid @RequestBody AssignmentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createAssignment(req));
    }

    @DeleteMapping("/assignments/{id}")
    public ResponseEntity<Void> deleteAssignment(@PathVariable Long id) {
        adminService.deleteAssignment(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/feedback/{id}")
    public ResponseEntity<Void> deleteFeedback(@PathVariable Long id) {
        adminService.deleteFeedback(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/departments")
    public ResponseEntity<Map<String, Object>> createDepartment(@Valid @RequestBody DepartmentUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createDepartment(req));
    }

    @PutMapping("/departments/{id}")
    public ResponseEntity<Map<String, Object>> updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentUpsertRequest req) {
        return ResponseEntity.ok(adminService.updateDepartment(id, req));
    }

    @DeleteMapping("/departments/{id}")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id) {
        adminService.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> listManagedUsers() {
        return ResponseEntity.ok(adminService.getUsersManagement());
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<Map<String, Object>> getUserDetails(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.getUserDetails(id));
    }

    @PutMapping("/users/{id}/approve")
    public ResponseEntity<Map<String, Object>> approveUser(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.updateUserStatus(id, AccountStatus.APPROVED));
    }

    @PutMapping("/users/{id}/reject")
    public ResponseEntity<Map<String, Object>> rejectUser(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.updateUserStatus(id, AccountStatus.REJECTED));
    }

    @PutMapping("/users/{id}/activate")
    public ResponseEntity<Map<String, Object>> activateUser(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.updateUserStatus(id, AccountStatus.APPROVED));
    }

    @PutMapping("/users/{id}/deactivate")
    public ResponseEntity<Map<String, Object>> deactivateUser(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.updateUserStatus(id, AccountStatus.DEACTIVATED));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
        Authentication authentication,
        @Valid @RequestBody ChangePasswordRequest req
    ) {
        return ResponseEntity.ok(adminService.changePassword(authentication.getName(), req));
    }
}
