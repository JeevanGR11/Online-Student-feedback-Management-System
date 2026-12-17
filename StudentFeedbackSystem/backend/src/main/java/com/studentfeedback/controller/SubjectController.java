package com.studentfeedback.controller;

import com.studentfeedback.dto.SubjectUpsertRequest;
import com.studentfeedback.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final AdminService adminService;

    public SubjectController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listSubjects() {
        return ResponseEntity.ok(adminService.listSubjects());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createSubject(@Valid @RequestBody SubjectUpsertRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createSubject(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> updateSubject(
        @PathVariable Long id,
        @Valid @RequestBody SubjectUpsertRequest req
    ) {
        return ResponseEntity.ok(adminService.updateSubject(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteSubject(@PathVariable Long id) {
        adminService.deleteSubject(id);
        return ResponseEntity.noContent().build();
    }
}
