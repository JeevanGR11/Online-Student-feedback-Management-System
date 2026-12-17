package com.studentfeedback.controller;

import com.studentfeedback.dto.LoginRequest;
import com.studentfeedback.dto.LoginResponse;
import com.studentfeedback.dto.RegisterRequest;
import com.studentfeedback.dto.RegistrationResponse;
import com.studentfeedback.dto.TeacherRegisterRequest;
import com.studentfeedback.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping({"/register", "/register/student"})
    public ResponseEntity<RegistrationResponse> registerStudent(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerStudent(request));
    }

    @PostMapping("/register/teacher")
    public ResponseEntity<RegistrationResponse> registerTeacher(@Valid @RequestBody TeacherRegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerTeacher(request));
    }
}
