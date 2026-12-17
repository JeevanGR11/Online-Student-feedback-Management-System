package com.studentfeedback.service;

import com.studentfeedback.config.JwtService;
import com.studentfeedback.dto.LoginRequest;
import com.studentfeedback.dto.LoginResponse;
import com.studentfeedback.dto.RegisterRequest;
import com.studentfeedback.entity.Department;
import com.studentfeedback.entity.Role;
import com.studentfeedback.entity.Student;
import com.studentfeedback.entity.User;
import com.studentfeedback.exception.ConflictException;
import com.studentfeedback.exception.ResourceNotFoundException;
import com.studentfeedback.repository.DepartmentRepository;
import com.studentfeedback.repository.StudentRepository;
import com.studentfeedback.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
        UserRepository userRepository,
        StudentRepository studentRepository,
        DepartmentRepository departmentRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUserIdIgnoreCase(request.userId().trim())
            .orElseThrow(() -> new BadCredentialsException("Invalid User ID or Password."));

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid User ID or Password.");
        }

        if (request.role() != null && !request.role().isBlank()) {
            if (!user.getRole().name().equalsIgnoreCase(request.role().trim())) {
                throw new BadCredentialsException(
                    "This account belongs to the " + user.getRole().name() + " portal, not " + request.role().toUpperCase() + "."
                );
            }
        }

        String token = jwtService.generateToken(user.getUserId(), user.getRole());
        var summary = new LoginResponse.UserSummary(
            user.getUserId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole().name()
        );
        return new LoginResponse(token, summary);
    }

    @Transactional
    public LoginResponse registerStudent(RegisterRequest request) {
        String uid = request.userId().trim().toUpperCase();
        String email = request.email().trim().toLowerCase();
        String roll = (request.rollNumber() != null && !request.rollNumber().isBlank())
            ? request.rollNumber().trim().toUpperCase()
            : uid;

        if (userRepository.existsByUserIdIgnoreCase(uid)) {
            throw new ConflictException("Student ID already exists: " + uid);
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already exists: " + email);
        }
        if (studentRepository.existsByRollNumberIgnoreCase(roll)) {
            throw new ConflictException("Roll number already exists: " + roll);
        }

        Department dept = departmentRepository.findById(request.departmentId())
            .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        User user = new User();
        user.setUserId(uid);
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password().trim()));
        user.setRole(Role.STUDENT);
        user.setActive(true);
        user = userRepository.save(user);

        Student student = new Student();
        student.setUser(user);
        student.setDepartment(dept);
        student.setSemester(request.semester());
        student.setRollNumber(roll);
        student.setPhoneNumber(request.phoneNumber() != null ? request.phoneNumber().trim() : "");
        studentRepository.save(student);

        String token = jwtService.generateToken(user.getUserId(), Role.STUDENT);
        var summary = new LoginResponse.UserSummary(
            user.getUserId(),
            user.getFullName(),
            user.getEmail(),
            Role.STUDENT.name()
        );
        return new LoginResponse(token, summary);
    }
}
