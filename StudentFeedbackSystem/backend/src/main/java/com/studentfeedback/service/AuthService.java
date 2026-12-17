package com.studentfeedback.service;

import com.studentfeedback.config.JwtService;
import com.studentfeedback.dto.LoginRequest;
import com.studentfeedback.dto.LoginResponse;
import com.studentfeedback.dto.RegisterRequest;
import com.studentfeedback.dto.RegistrationResponse;
import com.studentfeedback.dto.TeacherRegisterRequest;
import com.studentfeedback.entity.*;
import com.studentfeedback.exception.BadRequestException;
import com.studentfeedback.exception.ConflictException;
import com.studentfeedback.exception.ResourceNotFoundException;
import com.studentfeedback.repository.DepartmentRepository;
import com.studentfeedback.repository.StudentRepository;
import com.studentfeedback.repository.TeacherRepository;
import com.studentfeedback.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
        UserRepository userRepository,
        StudentRepository studentRepository,
        TeacherRepository teacherRepository,
        DepartmentRepository departmentRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUserIdIgnoreCase(request.userId().trim())
            .orElseThrow(() -> new BadCredentialsException("Invalid User ID or Password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid User ID or Password.");
        }

        if (request.role() != null && !request.role().isBlank()) {
            if (!user.getRole().name().equalsIgnoreCase(request.role().trim())) {
                throw new BadCredentialsException(
                    "This account belongs to the " + user.getRole().name() + " portal, not " + request.role().toUpperCase() + "."
                );
            }
        }

        if (user.getStatus() == AccountStatus.DELETED) {
            throw new AccessDeniedException(
                "Your account has been deleted. Please contact the administrator."
            );
        }
        if (user.getStatus() == AccountStatus.PENDING) {
            throw new AccessDeniedException(
                "Your account is pending administrator approval. Please wait for Admin approval before logging in."
            );
        }
        if (user.getStatus() == AccountStatus.REJECTED) {
            throw new AccessDeniedException(
                "Your registration request was rejected by the administrator."
            );
        }
        if (user.getStatus() == AccountStatus.DEACTIVATED || !user.isActive()) {
            throw new AccessDeniedException(
                "Your account has been deactivated. Please contact the administrator."
            );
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
    public RegistrationResponse registerStudent(RegisterRequest request) {
        validateRegistrationGuard(request.role(), Role.STUDENT, request.password(), request.confirmPassword());

        String uid = sanitize(request.userId()).toUpperCase();
        String email = sanitize(request.email()).toLowerCase();
        String roll = (request.rollNumber() != null && !request.rollNumber().isBlank())
            ? sanitize(request.rollNumber()).toUpperCase()
            : uid;

        if (userRepository.existsByUserIdIgnoreCase(uid) || studentRepository.existsByRollNumberIgnoreCase(roll)) {
            throw new ConflictException("An account with this USN / Student ID already exists: " + uid);
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered: " + email);
        }

        Department dept = departmentRepository.findById(request.departmentId())
            .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        User user = createPendingUser(uid, sanitize(request.fullName()), email, request.password(), Role.STUDENT);

        Student student = new Student();
        student.setUser(user);
        student.setDepartment(dept);
        student.setSemester(request.semester());
        student.setRollNumber(roll);
        student.setPhoneNumber(sanitize(request.phoneNumber()));
        studentRepository.save(student);

        return buildPendingResponse(user, "Student registration submitted successfully. Your account is pending administrator approval.");
    }

    @Transactional
    public RegistrationResponse registerTeacher(TeacherRegisterRequest request) {
        validateRegistrationGuard(request.role(), Role.TEACHER, request.password(), request.confirmPassword());

        String uid = sanitize(request.userId()).toUpperCase();
        String email = sanitize(request.email()).toLowerCase();

        if (userRepository.existsByUserIdIgnoreCase(uid)) {
            throw new ConflictException("An account with this Employee ID already exists: " + uid);
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered: " + email);
        }

        Department dept = departmentRepository.findById(request.departmentId())
            .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        User user = createPendingUser(uid, sanitize(request.fullName()), email, request.password(), Role.TEACHER);

        Teacher teacher = new Teacher();
        teacher.setUser(user);
        teacher.setDepartment(dept);
        teacher.setDesignation("Faculty");
        teacher.setSpecialization("");
        teacher.setPhoneNumber(sanitize(request.phoneNumber()));
        teacherRepository.save(teacher);

        return buildPendingResponse(user, "Teacher registration submitted successfully. Your account is pending administrator approval.");
    }

    private void validateRegistrationGuard(String requestedRole, Role expectedRole, String password, String confirmPassword) {
        if (requestedRole != null && !requestedRole.isBlank()) {
            String normalized = requestedRole.trim().toUpperCase();
            if ("ADMIN".equals(normalized) || !expectedRole.name().equals(normalized)) {
                throw new AccessDeniedException("Invalid registration role. Users cannot self-register as ADMIN.");
            }
        }
        if (password == null || confirmPassword == null || !password.equals(confirmPassword)) {
            throw new BadRequestException("Password and Confirm Password do not match.");
        }
    }

    private User createPendingUser(String uid, String fullName, String email, String rawPassword, Role role) {
        User user = new User();
        user.setUserId(uid);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setStatus(AccountStatus.PENDING);
        user.setActive(false);
        return userRepository.save(user);
    }

    private RegistrationResponse buildPendingResponse(User user, String message) {
        var summary = new RegistrationResponse.RegisteredUserSummary(
            user.getUserId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole().name(),
            user.getStatus().name(),
            user.getCreatedAt().toString()
        );
        return new RegistrationResponse(user.getStatus().name(), message, summary);
    }

    private String sanitize(String input) {
        if (input == null) {
            return "";
        }
        return input.replaceAll("[<>]", "").trim();
    }
}
