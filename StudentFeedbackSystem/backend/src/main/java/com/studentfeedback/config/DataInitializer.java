package com.studentfeedback.config;

import com.studentfeedback.entity.*;
import com.studentfeedback.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Repeatable idempotent database initializer for non-production environments.
 * Inserts sample departments, evaluation cycle, admin, teachers, students, subjects,
 * subject assignments, and initial feedback without creating duplicates on restarts.
 * Disabled when the "prod" profile is active so demo credentials are never seeded in production.
 */
@Component
@Profile("!prod")
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final EvaluationCycleRepository evaluationCycleRepository;
    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final SubjectRepository subjectRepository;
    private final SubjectAssignmentRepository assignmentRepository;
    private final FeedbackRepository feedbackRepository;
    private final PasswordEncoder passwordEncoder;
    private final String currentCycle;

    public DataInitializer(
        DepartmentRepository departmentRepository,
        EvaluationCycleRepository evaluationCycleRepository,
        UserRepository userRepository,
        AdminRepository adminRepository,
        StudentRepository studentRepository,
        TeacherRepository teacherRepository,
        SubjectRepository subjectRepository,
        SubjectAssignmentRepository assignmentRepository,
        FeedbackRepository feedbackRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.evaluation.current-cycle}") String currentCycle
    ) {
        this.departmentRepository = departmentRepository;
        this.evaluationCycleRepository = evaluationCycleRepository;
        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
        this.subjectRepository = subjectRepository;
        this.assignmentRepository = assignmentRepository;
        this.feedbackRepository = feedbackRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentCycle = currentCycle;
    }

    @Override
    @Transactional
    public void run(String... args) {
        EvaluationCycle cycle = evaluationCycleRepository.findByCycleCodeIgnoreCase(currentCycle)
            .orElseGet(() -> evaluationCycleRepository.save(
                new EvaluationCycle(currentCycle, "Fall Semester 2026", LocalDate.of(2026, 8, 15), LocalDate.of(2026, 12, 31), true)
            ));

        Department cs = ensureDepartment("CS", "Computer Science & Engineering");
        Department it = ensureDepartment("IT", "Information Technology");
        Department ece = ensureDepartment("ECE", "Electronics & Communication");

        ensureAdmin("ADM001", "Dr. Evelyn Carter", "admin@university.edu", "Admin@123");

        Teacher tch1 = ensureTeacher("TCH001", "Prof. Aarav Mehta", "aarav.mehta@university.edu", "Teacher@123", cs, "Associate Professor", "Software Engineering & Cloud", "+1 (555) 310-1001");
        Teacher tch2 = ensureTeacher("TCH002", "Dr. Sophia Lin", "sophia.lin@university.edu", "Teacher@123", cs, "Professor", "Database Systems", "+1 (555) 310-1002");
        Teacher tch3 = ensureTeacher("TCH003", "Prof. Marcus Vance", "marcus.vance@university.edu", "Teacher@123", it, "Assistant Professor", "Web Architecture", "+1 (555) 310-1003");
        Teacher tch4 = ensureTeacher("TCH004", "Dr. Priya Nair", "priya.nair@university.edu", "Teacher@123", ece, "Associate Professor", "Signal Processing", "+1 (555) 310-1004");

        Student stu1 = ensureStudent("STU001", "Ananya Sharma", "ananya.sharma@university.edu", "Student@123", cs, 5, "CS2024-001", "+1 (555) 248-0192");
        Student stu2 = ensureStudent("STU002", "Liam O'Connor", "liam.oconnor@university.edu", "Student@123", cs, 5, "CS2024-002", "+1 (555) 248-0193");
        Student stu3 = ensureStudent("STU003", "Maya Patel", "maya.patel@university.edu", "Student@123", it, 5, "IT2024-001", "+1 (555) 248-0194");
        Student stu4 = ensureStudent("STU004", "Noah Kim", "noah.kim@university.edu", "Student@123", ece, 5, "ECE2024-001", "+1 (555) 248-0195");
        Student stu5 = ensureStudent("STU005", "Rohan Verma", "rohan.verma@university.edu", "Student@123", cs, 5, "CS2024-005", "+1 (555) 248-0196");

        Subject cs301 = ensureSubject("CS301", "Software Engineering", cs, 5, 4);
        Subject cs302 = ensureSubject("CS302", "Database Management Systems", cs, 5, 4);
        Subject cs303 = ensureSubject("CS303", "Cloud & DevOps Practices", cs, 5, 3);
        Subject cs304 = ensureSubject("CS304", "Computer Networks", cs, 5, 4);
        Subject it301 = ensureSubject("IT301", "Enterprise Web Systems", it, 5, 4);
        Subject ec301 = ensureSubject("EC301", "Digital Signal Processing", ece, 5, 4);

        ensureAssignment(tch1, cs301, cycle);
        ensureAssignment(tch2, cs302, cycle);
        ensureAssignment(tch1, cs303, cycle);
        ensureAssignment(tch2, cs304, cycle);
        ensureAssignment(tch3, it301, cycle);
        ensureAssignment(tch4, ec301, cycle);

        // Seed realistic initial feedback only when the feedback table is empty
        if (feedbackRepository.count() == 0) {
            Instant now = Instant.now();
            ensureFeedback(stu1, tch2, cs302, cycle, 5, 5, 5, 4, 5,
                "Crystal clear explanations of indexing and transactions with practical lab SQL examples.", true, now.minus(40, ChronoUnit.DAYS));
            ensureFeedback(stu2, tch1, cs301, cycle, 5, 4, 5, 5, 5,
                "Well-structured architecture case studies and helpful sprint reviews.", true, now.minus(35, ChronoUnit.DAYS));
            ensureFeedback(stu2, tch1, cs303, cycle, 4, 5, 5, 4, 5,
                "Hands-on CI/CD and Docker sessions made complex deployment concepts easy to grasp.", true, now.minus(12, ChronoUnit.DAYS));
            ensureFeedback(stu5, tch1, cs301, cycle, 4, 4, 5, 4, 4,
                "Practical agile design exercises and constructive code review guidelines.", true, now.minus(65, ChronoUnit.DAYS));
            ensureFeedback(stu5, tch1, cs303, cycle, 3, 4, 4, 3, 4,
                "Good cloud fundamentals; would love one extra lab session on Kubernetes YAML.", true, now.minus(2, ChronoUnit.DAYS));
            ensureFeedback(stu2, tch2, cs302, cycle, 4, 4, 5, 4, 4,
                "Strong conceptual depth; would appreciate a few more query tuning walkthroughs.", true, now.minus(8, ChronoUnit.DAYS));
            ensureFeedback(stu3, tch3, it301, cycle, 5, 5, 4, 5, 5,
                "Interactive coding demos and timely feedback on REST API assignments.", true, now.minus(5, ChronoUnit.DAYS));
            ensureFeedback(stu4, tch4, ec301, cycle, 4, 4, 5, 4, 4,
                "Clear derivations and well-organized lecture notes.", true, now.minus(3, ChronoUnit.DAYS));
        }
    }

    private Department ensureDepartment(String code, String name) {
        return departmentRepository.findByCode(code)
            .orElseGet(() -> departmentRepository.save(new Department(code, name)));
    }

    private User ensureUser(String userId, String fullName, String email, String rawPassword, Role role) {
        return userRepository.findByUserIdIgnoreCase(userId)
            .orElseGet(() -> {
                User u = new User();
                u.setUserId(userId);
                u.setFullName(fullName);
                u.setEmail(email);
                u.setPasswordHash(passwordEncoder.encode(rawPassword));
                u.setRole(role);
                u.setActive(true);
                u.setStatus(AccountStatus.APPROVED);
                return userRepository.save(u);
            });
    }

    private Admin ensureAdmin(String userId, String name, String email, String pw) {
        return adminRepository.findByAdminCodeIgnoreCase(userId)
            .orElseGet(() -> {
                User u = ensureUser(userId, name, email, pw, Role.ADMIN);
                Admin a = new Admin();
                a.setUser(u);
                a.setAdminCode(userId);
                return adminRepository.save(a);
            });
    }

    private Teacher ensureTeacher(String userId, String name, String email, String pw, Department dept, String desig, String spec, String phone) {
        return teacherRepository.findByUserUserIdIgnoreCase(userId)
            .orElseGet(() -> {
                User u = ensureUser(userId, name, email, pw, Role.TEACHER);
                Teacher t = new Teacher();
                t.setUser(u);
                t.setDepartment(dept);
                t.setDesignation(desig);
                t.setSpecialization(spec);
                t.setPhoneNumber(phone);
                return teacherRepository.save(t);
            });
    }

    private Student ensureStudent(String userId, String name, String email, String pw, Department dept, int sem, String roll, String phone) {
        return studentRepository.findByUserUserIdIgnoreCase(userId)
            .orElseGet(() -> {
                User u = ensureUser(userId, name, email, pw, Role.STUDENT);
                Student s = new Student();
                s.setUser(u);
                s.setDepartment(dept);
                s.setSemester(sem);
                s.setRollNumber(roll);
                s.setPhoneNumber(phone);
                return studentRepository.save(s);
            });
    }

    private Subject ensureSubject(String code, String name, Department dept, int sem, int credits) {
        return subjectRepository.findAll().stream()
            .filter(s -> code.equalsIgnoreCase(s.getCode()))
            .findFirst()
            .orElseGet(() -> {
                Subject sub = new Subject();
                sub.setCode(code);
                sub.setName(name);
                sub.setDepartment(dept);
                sub.setSemester(sem);
                sub.setCredits(credits);
                return subjectRepository.save(sub);
            });
    }

    private void ensureAssignment(Teacher t, Subject s, EvaluationCycle cycle) {
        if (!assignmentRepository.existsByTeacherIdAndSubjectIdAndEvaluationCycle(t.getId(), s.getId(), cycle.getCycleCode())) {
            SubjectAssignment a = new SubjectAssignment();
            a.setTeacher(t);
            a.setSubject(s);
            a.setCycle(cycle);
            a.setEvaluationCycle(cycle.getCycleCode());
            assignmentRepository.save(a);
        }
    }

    private void ensureFeedback(
        Student stu, Teacher tch, Subject sub, EvaluationCycle cycle,
        int tq, int cm, int sk, int inter, int ov,
        String comments, boolean anon, Instant createdAt
    ) {
        if (!feedbackRepository.existsByStudentIdAndTeacherIdAndSubjectIdAndEvaluationCycle(
                stu.getId(), tch.getId(), sub.getId(), cycle.getCycleCode())) {
            Feedback f = new Feedback();
            f.setStudent(stu);
            f.setTeacher(tch);
            f.setSubject(sub);
            f.setCycle(cycle);
            f.setEvaluationCycle(cycle.getCycleCode());
            f.setTeachingQualityRating(tq);
            f.setCommunicationRating(cm);
            f.setSubjectKnowledgeRating(sk);
            f.setInteractionRating(inter);
            f.setOverallRating(ov);
            f.setComments(comments);
            f.setAnonymous(anon);
            f.setCreatedAt(createdAt);
            feedbackRepository.save(f);
        }
    }
}
