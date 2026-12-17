package com.studentfeedback.service;

import com.studentfeedback.dto.*;
import com.studentfeedback.entity.*;
import com.studentfeedback.exception.BadRequestException;
import com.studentfeedback.exception.ConflictException;
import com.studentfeedback.exception.ResourceNotFoundException;
import com.studentfeedback.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AdminService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneOffset.UTC);

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final SubjectRepository subjectRepository;
    private final SubjectAssignmentRepository assignmentRepository;
    private final FeedbackRepository feedbackRepository;
    private final EvaluationCycleRepository evaluationCycleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String defaultCycle;

    public AdminService(
        DepartmentRepository departmentRepository,
        UserRepository userRepository,
        StudentRepository studentRepository,
        TeacherRepository teacherRepository,
        SubjectRepository subjectRepository,
        SubjectAssignmentRepository assignmentRepository,
        FeedbackRepository feedbackRepository,
        EvaluationCycleRepository evaluationCycleRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.evaluation.current-cycle}") String defaultCycle
    ) {
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.subjectRepository = subjectRepository;
        this.assignmentRepository = assignmentRepository;
        this.feedbackRepository = feedbackRepository;
        this.evaluationCycleRepository = evaluationCycleRepository;
        this.passwordEncoder = passwordEncoder;
        this.defaultCycle = defaultCycle;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboard() {
        List<Department> departments = departmentRepository.findAll();
        List<Teacher> teachers = teacherRepository.findAll().stream()
            .filter(t -> t.getUser().getStatus() != AccountStatus.DELETED)
            .toList();
        List<Student> students = studentRepository.findAll().stream()
            .filter(s -> s.getUser().getStatus() != AccountStatus.DELETED)
            .toList();
        List<Subject> subjects = subjectRepository.findAll();
        List<SubjectAssignment> assignments = assignmentRepository.findAll().stream()
            .filter(a -> a.getTeacher().getUser().getStatus() != AccountStatus.DELETED)
            .toList();
        List<Feedback> feedbacks = feedbackRepository.findAll();

        Map<String, Long> dist = new LinkedHashMap<>();
        for (int s = 5; s >= 1; s--) {
            final int star = s;
            dist.put(String.valueOf(s), feedbacks.stream().filter(f -> f.getOverallRating() == star).count());
        }

        List<Map<String, Object>> departmentReports = new ArrayList<>();
        for (Department d : departments) {
            List<Feedback> deptFeedbacks = feedbacks.stream()
                .filter(f -> Objects.equals(f.getSubject().getDepartment().getId(), d.getId()))
                .toList();
            double avg = deptFeedbacks.isEmpty()
                ? 0.0
                : round2(deptFeedbacks.stream().mapToInt(Feedback::getOverallRating).average().orElse(0.0));

            Map<String, Object> rep = new LinkedHashMap<>();
            rep.put("departmentId", d.getId());
            rep.put("departmentCode", d.getCode());
            rep.put("departmentName", d.getName());
            rep.put("studentCount", students.stream().filter(s -> Objects.equals(s.getDepartment().getId(), d.getId())).count());
            rep.put("teacherCount", teachers.stream().filter(t -> Objects.equals(t.getDepartment().getId(), d.getId())).count());
            rep.put("subjectCount", subjectRepository.countByDepartmentId(d.getId()));
            rep.put("feedbackCount", deptFeedbacks.size());
            rep.put("averageRating", avg);
            departmentReports.add(rep);
        }

        List<Map<String, Object>> teacherAnalytics = new ArrayList<>();
        for (Teacher t : teachers) {
            List<Feedback> tf = feedbacks.stream()
                .filter(f -> Objects.equals(f.getTeacher().getId(), t.getId()))
                .toList();
            double avg = tf.isEmpty() ? 0.0 : round2(tf.stream().mapToInt(Feedback::getOverallRating).average().orElse(0.0));
            long sat = tf.stream().filter(f -> f.getOverallRating() >= 4).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("teacherId", t.getId());
            m.put("userId", t.getUser().getUserId());
            m.put("teacherName", t.getUser().getFullName());
            m.put("departmentName", t.getDepartment().getName());
            m.put("feedbackCount", tf.size());
            m.put("averageRating", avg);
            m.put("satisfactionPercentage", tf.isEmpty() ? 0.0 : round2((sat * 100.0) / tf.size()));
            teacherAnalytics.add(m);
        }

        List<Map<String, Object>> subjectAnalytics = new ArrayList<>();
        for (Subject s : subjects) {
            List<Feedback> sf = feedbacks.stream()
                .filter(f -> Objects.equals(f.getSubject().getId(), s.getId()))
                .toList();
            double avg = sf.isEmpty() ? 0.0 : round2(sf.stream().mapToInt(Feedback::getOverallRating).average().orElse(0.0));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("subjectId", s.getId());
            m.put("subjectCode", s.getCode());
            m.put("subjectName", s.getName());
            m.put("departmentName", s.getDepartment().getName());
            m.put("feedbackCount", sf.size());
            m.put("averageRating", avg);
            subjectAnalytics.add(m);
        }

        Map<String, List<Feedback>> byMonth = new TreeMap<>();
        for (Feedback f : feedbacks) {
            byMonth.computeIfAbsent(MONTH_FMT.format(f.getCreatedAt()), k -> new ArrayList<>()).add(f);
        }
        List<Map<String, Object>> monthlyAnalytics = new ArrayList<>();
        for (Map.Entry<String, List<Feedback>> e : byMonth.entrySet()) {
            List<Feedback> list = e.getValue();
            double avg = round2(list.stream().mapToInt(Feedback::getOverallRating).average().orElse(0.0));
            monthlyAnalytics.add(Map.of("month", e.getKey(), "count", list.size(), "averageRating", avg));
        }

        long participatingStudents = feedbacks.stream().map(f -> f.getStudent().getId()).distinct().count();
        double participationPct = students.isEmpty() ? 0.0 : round2((participatingStudents * 100.0) / students.size());
        long satisfiedTotal = feedbacks.stream().filter(f -> f.getOverallRating() >= 4).count();
        double satisfactionPct = feedbacks.isEmpty() ? 0.0 : round2((satisfiedTotal * 100.0) / feedbacks.size());
        double overallAverageRating = feedbacks.isEmpty()
            ? 0.0
            : round2(feedbacks.stream().mapToInt(Feedback::getOverallRating).average().orElse(0.0));

        Map<String, Object> usersManagement = getUsersManagement();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalStudents", students.size());
        res.put("totalTeachers", teachers.size());
        res.put("totalSubjects", subjects.size());
        res.put("totalFeedback", feedbacks.size());
        res.put("pendingApprovalsCount", ((Map<?, ?>) usersManagement.get("summary")).get("pendingCount"));
        res.put("usersManagement", usersManagement);
        res.put("overallAverageRating", overallAverageRating);
        res.put("satisfactionPercentage", satisfactionPct);
        res.put("studentParticipationPercentage", participationPct);
        res.put("participatingStudents", participatingStudents);
        res.put("ratingDistribution", dist);
        res.put("departments", departments.stream().map(this::toDepartmentDto).toList());
        res.put("departmentReports", departmentReports);
        res.put("teacherAnalytics", teacherAnalytics);
        res.put("subjectAnalytics", subjectAnalytics);
        res.put("monthlyAnalytics", monthlyAnalytics);
        res.put("teachers", teachers.stream().map(this::toTeacherDto).toList());
        res.put("students", students.stream().map(this::toStudentDto).toList());
        res.put("subjects", subjects.stream().map(this::toSubjectDto).toList());
        res.put("assignments", assignments.stream().map(this::toAssignmentDto).toList());
        res.put("feedbacks", feedbacks.stream()
            .sorted(Comparator.comparing(Feedback::getCreatedAt).reversed())
            .map(this::toAdminFeedbackDto)
            .toList());
        return res;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listTeachers() {
        return teacherRepository.findAll().stream()
            .filter(t -> t.getUser().getStatus() != AccountStatus.DELETED)
            .map(this::toTeacherDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getTeacher(Long id) {
        Teacher t = teacherRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Teacher not found."));
        if (t.getUser().getStatus() == AccountStatus.DELETED) {
            throw new ResourceNotFoundException("Teacher not found.");
        }
        return toTeacherDto(t);
    }

    @Transactional
    public Map<String, Object> createTeacher(TeacherUpsertRequest req) {
        if (req.password() == null || req.password().trim().length() < 6) {
            throw new BadRequestException("Password of at least 6 characters is required for new teacher.");
        }
        String uid = req.userId().trim().toUpperCase();
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByUserIdIgnoreCase(uid)) {
            throw new ConflictException("User ID already exists: " + uid);
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already exists: " + email);
        }
        Department dept = findDepartment(req.departmentId());

        User user = new User();
        user.setUserId(uid);
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password().trim()));
        user.setRole(Role.TEACHER);
        user.setActive(true);
        user.setStatus(AccountStatus.APPROVED);
        user = userRepository.save(user);

        Teacher t = new Teacher();
        t.setUser(user);
        t.setDepartment(dept);
        t.setDesignation(req.designation().trim());
        t.setSpecialization(req.specialization() != null ? req.specialization().trim() : "");
        t.setPhoneNumber(req.phoneNumber() != null ? req.phoneNumber().trim() : "");
        return toTeacherDto(teacherRepository.save(t));
    }

    @Transactional
    public Map<String, Object> updateTeacher(Long id, TeacherUpsertRequest req) {
        Teacher t = teacherRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Teacher not found."));
        User u = t.getUser();
        if (u.getStatus() == AccountStatus.DELETED) {
            throw new ResourceNotFoundException("Teacher not found.");
        }
        Department dept = findDepartment(req.departmentId());
        String newEmail = req.email().trim().toLowerCase();
        if (!u.getEmail().equalsIgnoreCase(newEmail) && userRepository.existsByEmailIgnoreCase(newEmail)) {
            throw new ConflictException("Email already exists: " + newEmail);
        }
        u.setFullName(req.fullName().trim());
        u.setEmail(newEmail);
        if (req.password() != null && !req.password().isBlank()) {
            if (req.password().trim().length() < 6) {
                throw new BadRequestException("Password must be at least 6 characters.");
            }
            u.setPasswordHash(passwordEncoder.encode(req.password().trim()));
        }
        userRepository.save(u);

        t.setDepartment(dept);
        t.setDesignation(req.designation().trim());
        t.setSpecialization(req.specialization() != null ? req.specialization().trim() : "");
        if (req.phoneNumber() != null) {
            t.setPhoneNumber(req.phoneNumber().trim());
        }
        return toTeacherDto(teacherRepository.save(t));
    }

    @Transactional
    public void deleteTeacher(Long id) {
        Teacher t = teacherRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Teacher not found."));
        User u = t.getUser();
        if (u.getStatus() == AccountStatus.DELETED) {
            throw new ResourceNotFoundException("Teacher not found.");
        }
        // Remove upcoming subject assignments while preserving all historical feedback records intact
        assignmentRepository.findByTeacherId(t.getId()).forEach(assignmentRepository::delete);
        u.setStatus(AccountStatus.DELETED);
        u.setActive(false);
        userRepository.save(u);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listStudents() {
        return studentRepository.findAll().stream()
            .filter(s -> s.getUser().getStatus() != AccountStatus.DELETED)
            .map(this::toStudentDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getStudent(Long id) {
        Student s = studentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        if (s.getUser().getStatus() == AccountStatus.DELETED) {
            throw new ResourceNotFoundException("Student not found.");
        }
        return toStudentDto(s);
    }

    @Transactional
    public Map<String, Object> createStudent(StudentUpsertRequest req) {
        if (req.password() == null || req.password().trim().length() < 6) {
            throw new BadRequestException("Password of at least 6 characters is required for new student.");
        }
        String uid = req.userId().trim().toUpperCase();
        String email = req.email().trim().toLowerCase();
        String roll = req.rollNumber().trim().toUpperCase();
        if (userRepository.existsByUserIdIgnoreCase(uid)) {
            throw new ConflictException("User ID already exists: " + uid);
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already exists: " + email);
        }
        if (studentRepository.existsByRollNumberIgnoreCase(roll)) {
            throw new ConflictException("Roll number already exists: " + roll);
        }
        Department dept = findDepartment(req.departmentId());

        User user = new User();
        user.setUserId(uid);
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password().trim()));
        user.setRole(Role.STUDENT);
        user.setActive(true);
        user.setStatus(AccountStatus.APPROVED);
        user = userRepository.save(user);

        Student s = new Student();
        s.setUser(user);
        s.setDepartment(dept);
        s.setSemester(req.semester());
        s.setRollNumber(roll);
        s.setPhoneNumber(req.phoneNumber() != null ? req.phoneNumber().trim() : "");
        return toStudentDto(studentRepository.save(s));
    }

    @Transactional
    public Map<String, Object> updateStudent(Long id, StudentUpsertRequest req) {
        Student s = studentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        User u = s.getUser();
        if (u.getStatus() == AccountStatus.DELETED) {
            throw new ResourceNotFoundException("Student not found.");
        }
        Department dept = findDepartment(req.departmentId());
        String newEmail = req.email().trim().toLowerCase();
        if (!u.getEmail().equalsIgnoreCase(newEmail) && userRepository.existsByEmailIgnoreCase(newEmail)) {
            throw new ConflictException("Email already exists: " + newEmail);
        }
        String newRoll = req.rollNumber().trim().toUpperCase();
        if (!s.getRollNumber().equalsIgnoreCase(newRoll) && studentRepository.existsByRollNumberIgnoreCase(newRoll)) {
            throw new ConflictException("Roll number already exists: " + newRoll);
        }
        u.setFullName(req.fullName().trim());
        u.setEmail(newEmail);
        if (req.password() != null && !req.password().isBlank()) {
            if (req.password().trim().length() < 6) {
                throw new BadRequestException("Password must be at least 6 characters.");
            }
            u.setPasswordHash(passwordEncoder.encode(req.password().trim()));
        }
        userRepository.save(u);

        s.setDepartment(dept);
        s.setSemester(req.semester());
        s.setRollNumber(newRoll);
        if (req.phoneNumber() != null) {
            s.setPhoneNumber(req.phoneNumber().trim());
        }
        return toStudentDto(studentRepository.save(s));
    }

    @Transactional
    public void deleteStudent(Long id) {
        Student s = studentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        User u = s.getUser();
        if (u.getStatus() == AccountStatus.DELETED) {
            throw new ResourceNotFoundException("Student not found.");
        }
        // Soft-delete account so login is permanently blocked while historical feedback remains intact
        u.setStatus(AccountStatus.DELETED);
        u.setActive(false);
        userRepository.save(u);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listSubjects() {
        return subjectRepository.findAll().stream().map(this::toSubjectDto).toList();
    }

    @Transactional
    public Map<String, Object> createSubject(SubjectUpsertRequest req) {
        String code = req.code().trim().toUpperCase();
        if (subjectRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Subject code already exists: " + code);
        }
        Department dept = findDepartment(req.departmentId());
        Subject sub = new Subject();
        sub.setCode(code);
        sub.setName(req.name().trim());
        sub.setDepartment(dept);
        sub.setSemester(req.semester());
        sub.setCredits(req.credits());
        return toSubjectDto(subjectRepository.save(sub));
    }

    @Transactional
    public Map<String, Object> updateSubject(Long id, SubjectUpsertRequest req) {
        Subject sub = subjectRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        Department dept = findDepartment(req.departmentId());
        sub.setCode(req.code().trim().toUpperCase());
        sub.setName(req.name().trim());
        sub.setDepartment(dept);
        sub.setSemester(req.semester());
        sub.setCredits(req.credits());
        return toSubjectDto(subjectRepository.save(sub));
    }

    @Transactional
    public void deleteSubject(Long id) {
        Subject sub = subjectRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        feedbackRepository.deleteBySubjectId(sub.getId());
        assignmentRepository.findAll().stream()
            .filter(a -> Objects.equals(a.getSubject().getId(), sub.getId()))
            .forEach(assignmentRepository::delete);
        subjectRepository.delete(sub);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listAssignments() {
        return assignmentRepository.findAll().stream().map(this::toAssignmentDto).toList();
    }

    @Transactional
    public Map<String, Object> createAssignment(AssignmentRequest req) {
        Teacher t = teacherRepository.findById(req.teacherId())
            .orElseThrow(() -> new ResourceNotFoundException("Teacher not found."));
        Subject s = subjectRepository.findById(req.subjectId())
            .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        String cycle = (req.evaluationCycle() != null && !req.evaluationCycle().isBlank())
            ? req.evaluationCycle().trim().toUpperCase()
            : defaultCycle;

        if (assignmentRepository.existsByTeacherIdAndSubjectIdAndEvaluationCycle(t.getId(), s.getId(), cycle)) {
            throw new ConflictException("This teacher is already assigned to this subject for " + cycle + ".");
        }
        SubjectAssignment a = new SubjectAssignment();
        a.setTeacher(t);
        a.setSubject(s);
        a.setCycle(evaluationCycleRepository.findByCycleCodeIgnoreCase(cycle).orElse(null));
        a.setEvaluationCycle(cycle);
        return toAssignmentDto(assignmentRepository.save(a));
    }

    @Transactional
    public void deleteAssignment(Long id) {
        if (!assignmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Assignment not found.");
        }
        assignmentRepository.deleteById(id);
    }

    @Transactional
    public void deleteFeedback(Long id) {
        if (!feedbackRepository.existsById(id)) {
            throw new ResourceNotFoundException("Feedback record not found.");
        }
        feedbackRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listDepartments() {
        return departmentRepository.findAll().stream().map(this::toDepartmentDto).toList();
    }

    @Transactional
    public Map<String, Object> createDepartment(DepartmentUpsertRequest req) {
        String code = req.code().trim().toUpperCase();
        if (departmentRepository.findByCode(code).isPresent()) {
            throw new ConflictException("Department code already exists: " + code);
        }
        Department d = departmentRepository.save(new Department(code, req.name().trim()));
        return toDepartmentDto(d);
    }

    @Transactional
    public Map<String, Object> updateDepartment(Long id, DepartmentUpsertRequest req) {
        Department d = findDepartment(id);
        String code = req.code().trim().toUpperCase();
        departmentRepository.findByCode(code).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), id)) {
                throw new ConflictException("Department code already exists: " + code);
            }
        });
        d.setCode(code);
        d.setName(req.name().trim());
        return toDepartmentDto(departmentRepository.save(d));
    }

    @Transactional
    public void deleteDepartment(Long id) {
        Department d = findDepartment(id);
        long deps = studentRepository.countByDepartmentId(id)
            + teacherRepository.countByDepartmentId(id)
            + subjectRepository.countByDepartmentId(id);
        if (deps > 0) {
            throw new ConflictException("Cannot delete department while students, teachers, or subjects belong to it.");
        }
        departmentRepository.delete(d);
    }

    @Transactional
    public Map<String, String> changePassword(String userId, ChangePasswordRequest req) {
        User u = userRepository.findByUserIdIgnoreCase(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (!passwordEncoder.matches(req.currentPassword(), u.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        u.setPasswordHash(passwordEncoder.encode(req.newPassword().trim()));
        userRepository.save(u);
        return Map.of("message", "Password updated successfully.");
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getUsersManagement() {
        List<Student> students = studentRepository.findAll().stream()
            .filter(s -> s.getUser().getStatus() != AccountStatus.DELETED)
            .toList();
        List<Teacher> teachers = teacherRepository.findAll().stream()
            .filter(t -> t.getUser().getStatus() != AccountStatus.DELETED)
            .toList();

        List<Map<String, Object>> users = new ArrayList<>();
        for (Student s : students) {
            users.add(toManagedStudentUserDto(s));
        }
        for (Teacher t : teachers) {
            users.add(toManagedTeacherUserDto(t));
        }
        users.sort(Comparator.comparing((Map<String, Object> m) -> String.valueOf(m.get("registeredAt"))).reversed());

        long pendingCount = users.stream().filter(u -> "PENDING".equals(u.get("status"))).count();
        long approvedCount = users.stream().filter(u -> "APPROVED".equals(u.get("status"))).count();
        long rejectedCount = users.stream().filter(u -> "REJECTED".equals(u.get("status"))).count();
        long deactivatedCount = users.stream().filter(u -> "DEACTIVATED".equals(u.get("status"))).count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("studentCount", students.size());
        summary.put("teacherCount", teachers.size());
        summary.put("pendingCount", pendingCount);
        summary.put("approvedCount", approvedCount);
        summary.put("rejectedCount", rejectedCount);
        summary.put("deactivatedCount", deactivatedCount);
        summary.put("totalCount", users.size());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("users", users);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getUserDetails(Long userPk) {
        User u = userRepository.findById(userPk)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        if (u.getStatus() == AccountStatus.DELETED) {
            throw new ResourceNotFoundException("User account not found.");
        }
        if (u.getRole() == Role.STUDENT) {
            Student s = studentRepository.findByUserUserIdIgnoreCase(u.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
            return toManagedStudentUserDto(s);
        }
        if (u.getRole() == Role.TEACHER) {
            Teacher t = teacherRepository.findByUserUserIdIgnoreCase(u.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Teacher profile not found."));
            return toManagedTeacherUserDto(t);
        }
        throw new BadRequestException("Administrator accounts are managed in Settings.");
    }

    @Transactional
    public Map<String, Object> updateUserStatus(Long userPk, AccountStatus targetStatus) {
        User u = userRepository.findById(userPk)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        if (u.getRole() == Role.ADMIN) {
            throw new BadRequestException("Administrator account status cannot be modified via User Management.");
        }
        if (u.getStatus() == AccountStatus.DELETED) {
            throw new ResourceNotFoundException("Deleted user account cannot be modified.");
        }
        u.setStatus(targetStatus);
        u.setActive(targetStatus == AccountStatus.APPROVED);
        userRepository.save(u);
        return getUserDetails(u.getId());
    }

    private Map<String, Object> toManagedStudentUserDto(Student s) {
        User u = s.getUser();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("profileId", s.getId());
        m.put("userId", u.getUserId());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("role", u.getRole().name());
        m.put("status", u.getStatus().name());
        m.put("active", u.isActive());
        m.put("departmentId", s.getDepartment().getId());
        m.put("departmentName", s.getDepartment().getName());
        m.put("semester", s.getSemester());
        m.put("rollNumber", s.getRollNumber());
        m.put("phoneNumber", s.getPhoneNumber());
        m.put("designation", null);
        m.put("registeredAt", u.getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> toManagedTeacherUserDto(Teacher t) {
        User u = t.getUser();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("profileId", t.getId());
        m.put("userId", u.getUserId());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("role", u.getRole().name());
        m.put("status", u.getStatus().name());
        m.put("active", u.isActive());
        m.put("departmentId", t.getDepartment().getId());
        m.put("departmentName", t.getDepartment().getName());
        m.put("semester", null);
        m.put("rollNumber", null);
        m.put("phoneNumber", t.getPhoneNumber());
        m.put("designation", t.getDesignation());
        m.put("registeredAt", u.getCreatedAt().toString());
        return m;
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private Department findDepartment(Long id) {
        return departmentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
    }

    private Map<String, Object> toDepartmentDto(Department d) {
        return Map.of("id", d.getId(), "code", d.getCode(), "name", d.getName());
    }

    private Map<String, Object> toTeacherDto(Teacher t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("userPk", t.getUser().getId());
        m.put("userId", t.getUser().getUserId());
        m.put("fullName", t.getUser().getFullName());
        m.put("email", t.getUser().getEmail());
        m.put("departmentId", t.getDepartment().getId());
        m.put("departmentName", t.getDepartment().getName());
        m.put("designation", t.getDesignation());
        m.put("specialization", t.getSpecialization());
        m.put("phoneNumber", t.getPhoneNumber());
        m.put("status", t.getUser().getStatus().name());
        m.put("active", t.getUser().isActive());
        m.put("registeredAt", t.getUser().getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> toStudentDto(Student s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("userPk", s.getUser().getId());
        m.put("userId", s.getUser().getUserId());
        m.put("fullName", s.getUser().getFullName());
        m.put("email", s.getUser().getEmail());
        m.put("departmentId", s.getDepartment().getId());
        m.put("departmentName", s.getDepartment().getName());
        m.put("semester", s.getSemester());
        m.put("rollNumber", s.getRollNumber());
        m.put("phoneNumber", s.getPhoneNumber());
        m.put("status", s.getUser().getStatus().name());
        m.put("active", s.getUser().isActive());
        m.put("registeredAt", s.getUser().getCreatedAt().toString());
        return m;
    }

    private Map<String, Object> toSubjectDto(Subject sub) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", sub.getId());
        m.put("code", sub.getCode());
        m.put("name", sub.getName());
        m.put("departmentId", sub.getDepartment().getId());
        m.put("departmentName", sub.getDepartment().getName());
        m.put("semester", sub.getSemester());
        m.put("credits", sub.getCredits());
        return m;
    }

    private Map<String, Object> toAssignmentDto(SubjectAssignment a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("teacherId", a.getTeacher().getId());
        m.put("teacherName", a.getTeacher().getUser().getFullName());
        m.put("subjectId", a.getSubject().getId());
        m.put("subjectCode", a.getSubject().getCode());
        m.put("subjectName", a.getSubject().getName());
        m.put("semester", a.getSubject().getSemester());
        m.put("departmentName", a.getSubject().getDepartment().getName());
        m.put("evaluationCycle", a.getEvaluationCycle());
        return m;
    }

    public Map<String, Object> toAdminFeedbackDto(Feedback f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("evaluationCycle", f.getEvaluationCycle());
        if (f.isAnonymous()) {
            m.put("studentUserId", "ANONYMOUS");
            m.put("studentName", "Anonymous Student");
        } else {
            m.put("studentUserId", f.getStudent().getUser().getUserId());
            m.put("studentName", f.getStudent().getUser().getFullName());
        }
        m.put("teacherId", f.getTeacher().getId());
        m.put("teacherName", f.getTeacher().getUser().getFullName());
        m.put("subjectId", f.getSubject().getId());
        m.put("subjectCode", f.getSubject().getCode());
        m.put("subjectName", f.getSubject().getName());
        m.put("departmentName", f.getSubject().getDepartment().getName());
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
}
