package com.studentfeedback;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentfeedback.config.DataInitializer;
import com.studentfeedback.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudentFeedbackIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DataInitializer dataInitializer;

    @Autowired
    private EvaluationCycleRepository evaluationCycleRepository;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private SubjectAssignmentRepository assignmentRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    private String loginAndGetToken(String userId, String password, String role) throws Exception {
        String body = objectMapper.writeValueAsString(
            Map.of("userId", userId, "password", password, "role", role)
        );
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.user.userId").value(userId))
            .andExpect(jsonPath("$.user.role").value(role))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void healthAndDepartmentsEndpointsShouldBeAccessible() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/departments"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].code").isNotEmpty());
    }

    @Test
    void demoLoginsAndStudentRegistrationShouldWorkAndProtectPasswords() throws Exception {
        loginAndGetToken("STU001", "Student@123", "STUDENT");
        loginAndGetToken("TCH001", "Teacher@123", "TEACHER");
        loginAndGetToken("ADM001", "Admin@123", "ADMIN");

        // Wrong role rejected
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("userId", "STU001", "password", "Student@123", "role", "ADMIN"))))
            .andExpect(status().isUnauthorized());

        // Student registration -> defaults to PENDING, blocks login until Admin approves
        MvcResult deptRes = mockMvc.perform(get("/api/departments")).andExpect(status().isOk()).andReturn();
        long deptId = objectMapper.readTree(deptRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        String studentRegPayload = objectMapper.writeValueAsString(Map.of(
            "userId", "STU099",
            "fullName", "New Registered Student",
            "email", "stu099@university.edu",
            "password", "Pass@123",
            "confirmPassword", "Pass@123",
            "departmentId", deptId,
            "semester", 5,
            "rollNumber", "CS2024-099",
            "phoneNumber", "+1 (555) 999-0001"
        ));

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(studentRegPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.user.userId").value("STU099"))
            .andExpect(jsonPath("$.user.role").value("STUDENT"))
            .andExpect(jsonPath("$.token").doesNotExist())
            .andReturn();

        assertThat(regRes.getResponse().getContentAsString()).doesNotContain("Pass@123");
        assertThat(regRes.getResponse().getContentAsString()).doesNotContain("passwordHash");

        // Duplicate USN/Student ID and duplicate email rejected with 409 Conflict
        mockMvc.perform(post("/api/auth/register/student")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "STU099",
                    "fullName", "Dup Student",
                    "email", "other_stu099@university.edu",
                    "password", "Pass@123",
                    "confirmPassword", "Pass@123",
                    "departmentId", deptId,
                    "semester", 5,
                    "phoneNumber", "+1 555 999 0002"
                ))))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/auth/register/student")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "STU098",
                    "fullName", "Dup Email Student",
                    "email", "stu099@university.edu",
                    "password", "Pass@123",
                    "confirmPassword", "Pass@123",
                    "departmentId", deptId,
                    "semester", 5,
                    "phoneNumber", "+1 555 999 0003"
                ))))
            .andExpect(status().isConflict());

        // Self-registering as ADMIN must never be permitted
        mockMvc.perform(post("/api/auth/register/student")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "ADM999",
                    "fullName", "Attempted Admin",
                    "email", "adm999@university.edu",
                    "password", "Pass@123",
                    "confirmPassword", "Pass@123",
                    "departmentId", deptId,
                    "semester", 5,
                    "phoneNumber", "+1 555 999 0004",
                    "role", "ADMIN"
                ))))
            .andExpect(status().isForbidden());

        // PENDING student cannot log in
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("userId", "STU099", "password", "Pass@123", "role", "STUDENT"))))
            .andExpect(status().isForbidden());

        // Teacher registration -> PENDING, duplicate Employee ID / email blocked, login blocked until approved
        mockMvc.perform(post("/api/auth/register/teacher")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "TCH099",
                    "fullName", "New Registered Teacher",
                    "email", "tch099@university.edu",
                    "password", "Teach@123",
                    "confirmPassword", "Teach@123",
                    "departmentId", deptId,
                    "phoneNumber", "+1 555 888 0001"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.user.userId").value("TCH099"))
            .andExpect(jsonPath("$.user.role").value("TEACHER"));

        mockMvc.perform(post("/api/auth/register/teacher")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "TCH099",
                    "fullName", "Dup Teacher",
                    "email", "other_tch099@university.edu",
                    "password", "Teach@123",
                    "confirmPassword", "Teach@123",
                    "departmentId", deptId,
                    "phoneNumber", "+1 555 888 0002"
                ))))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("userId", "TCH099", "password", "Teach@123", "role", "TEACHER"))))
            .andExpect(status().isForbidden());

        // Admin views User Management, inspects details, approves both, then deactivates/reactivates
        String adminToken = loginAndGetToken("ADM001", "Admin@123", "ADMIN");
        MvcResult usersRes = mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.summary.pendingCount").value(2))
            .andReturn();
        JsonNode usersJson = objectMapper.readTree(usersRes.getResponse().getContentAsString()).get("users");
        long stu099Pk = -1;
        long tch099Pk = -1;
        for (JsonNode u : usersJson) {
            if ("STU099".equals(u.get("userId").asText())) stu099Pk = u.get("id").asLong();
            if ("TCH099".equals(u.get("userId").asText())) tch099Pk = u.get("id").asLong();
        }
        assertThat(stu099Pk).isPositive();
        assertThat(tch099Pk).isPositive();

        mockMvc.perform(get("/api/admin/users/" + stu099Pk).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.rollNumber").value("CS2024-099"));

        // Approve both users
        mockMvc.perform(put("/api/admin/users/" + stu099Pk + "/approve").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"));
        mockMvc.perform(put("/api/admin/users/" + tch099Pk + "/approve").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"));

        // Now both approved users can log in and access their dashboards
        String stu099Token = loginAndGetToken("STU099", "Pass@123", "STUDENT");
        String tch099Token = loginAndGetToken("TCH099", "Teach@123", "TEACHER");
        mockMvc.perform(get("/api/student/dashboard").header("Authorization", "Bearer " + stu099Token)).andExpect(status().isOk());
        mockMvc.perform(get("/api/teacher/dashboard").header("Authorization", "Bearer " + tch099Token)).andExpect(status().isOk());

        // Deactivate STU099 -> login & existing JWT access blocked
        mockMvc.perform(put("/api/admin/users/" + stu099Pk + "/deactivate").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DEACTIVATED"));
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("userId", "STU099", "password", "Pass@123", "role", "STUDENT"))))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/dashboard").header("Authorization", "Bearer " + stu099Token))
            .andExpect(status().isUnauthorized());

        // Reactivate STU099 -> login restored; Reject TCH099 -> login blocked
        mockMvc.perform(put("/api/admin/users/" + stu099Pk + "/activate").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"));
        loginAndGetToken("STU099", "Pass@123", "STUDENT");

        mockMvc.perform(put("/api/admin/users/" + tch099Pk + "/reject").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REJECTED"));
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("userId", "TCH099", "password", "Teach@123", "role", "TEACHER"))))
            .andExpect(status().isForbidden());
    }

    @Test
    void roleBasedAccessControlShouldEnforceBoundaries() throws Exception {
        mockMvc.perform(get("/api/student/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/feedback")).andExpect(status().isUnauthorized());

        String studentToken = loginAndGetToken("STU001", "Student@123", "STUDENT");
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/teacher/dashboard").header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/feedback").header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/feedback/analytics").header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isForbidden());
    }

    @Test
    void synchronizedFeedbackWorkflowAndPhase6FeedbackEndpointsShouldWork() throws Exception {
        String studentToken = loginAndGetToken("STU001", "Student@123", "STUDENT");
        String teacherToken = loginAndGetToken("TCH001", "Teacher@123", "TEACHER");
        String adminToken = loginAndGetToken("ADM001", "Admin@123", "ADMIN");

        JsonNode teacherBefore = objectMapper.readTree(
            mockMvc.perform(get("/api/teacher/dashboard").header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()
        );
        int initialTeacherTotal = teacherBefore.get("totalFeedback").asInt();
        long tch1Id = teacherBefore.get("profile").get("id").asLong();

        JsonNode adminBefore = objectMapper.readTree(
            mockMvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()
        );
        int initialAdminTotal = adminBefore.get("totalFeedback").asInt();

        MvcResult dashRes = mockMvc.perform(get("/api/student/dashboard")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.profile.phoneNumber").isNotEmpty())
            .andExpect(jsonPath("$.averageSubmittedRating").isNumber())
            .andReturn();

        JsonNode dash = objectMapper.readTree(dashRes.getResponse().getContentAsString());
        long stu1Id = dash.get("profile").get("id").asLong();
        int initialHistoryCount = dash.get("history").size();

        JsonNode pending = null;
        for (JsonNode a : dash.get("assignments")) {
            if (!a.get("submitted").asBoolean() && "CS303".equals(a.get("subjectCode").asText())) {
                pending = a;
                break;
            }
        }
        assertThat(pending).isNotNull();
        long subjectId = pending.get("subjectId").asLong();

        String uniqueComment = "Synchronized Phase 6 REST API verification comment.";
        String feedbackJson = objectMapper.writeValueAsString(Map.of(
            "subjectId", subjectId,
            "teacherId", pending.get("teacherId").asLong(),
            "teachingQualityRating", 5,
            "communicationRating", 4,
            "subjectKnowledgeRating", 5,
            "interactionRating", 5,
            "overallRating", 5,
            "comments", uniqueComment,
            "anonymous", true
        ));

        // Submit via /api/feedback
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(feedbackJson))
            .andExpect(status().isCreated());

        // Duplicate submission blocked with 409 Conflict
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(feedbackJson))
            .andExpect(status().isConflict());

        // Rating outside 1..5 rejected by @Min/@Max validation
        String invalidRating = objectMapper.writeValueAsString(Map.of(
            "subjectId", subjectId,
            "teacherId", pending.get("teacherId").asLong(),
            "teachingQualityRating", 6,
            "communicationRating", 4,
            "subjectKnowledgeRating", 5,
            "interactionRating", 5,
            "overallRating", 5,
            "comments", "Invalid rating test.",
            "anonymous", true
        ));
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + studentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRating))
            .andExpect(status().isBadRequest());

        // Student history & /api/feedback/student/{studentId}
        MvcResult afterRes = mockMvc.perform(get("/api/student/dashboard")
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk()).andReturn();
        JsonNode afterDash = objectMapper.readTree(afterRes.getResponse().getContentAsString());
        assertThat(afterDash.get("history").size()).isEqualTo(initialHistoryCount + 1);
        assertThat(afterDash.get("history").get(0).get("comments").asText()).isEqualTo(uniqueComment);

        mockMvc.perform(get("/api/feedback/student/" + stu1Id)
                .header("Authorization", "Bearer " + studentToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].comments").value(uniqueComment));

        // Teacher dashboard, /api/feedback/teacher/{teacherId}, /api/feedback/subject/{subjectId}, /api/feedback/analytics
        MvcResult teacherRes = mockMvc.perform(get("/api/teacher/dashboard")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalFeedback").value(initialTeacherTotal + 1))
            .andReturn();
        assertThat(teacherRes.getResponse().getContentAsString()).doesNotContain("STU001").doesNotContain("Ananya Sharma");

        MvcResult tchFeedRes = mockMvc.perform(get("/api/feedback/teacher/" + tch1Id)
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andReturn();
        assertThat(tchFeedRes.getResponse().getContentAsString())
            .contains(uniqueComment)
            .doesNotContain("STU001")
            .doesNotContain("Ananya Sharma");

        // Teacher cannot query another teacher's feedback
        long tch2Id = adminBefore.get("teachers").get(1).get("id").asLong();
        mockMvc.perform(get("/api/feedback/teacher/" + tch2Id)
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/feedback/subject/" + subjectId)
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/feedback/analytics")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.overallRating").isNumber());

        // Admin /api/feedback and /api/feedback/analytics reflect updates & mask anonymous student identity
        MvcResult allFeedRes = mockMvc.perform(get("/api/feedback")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode allFeed = objectMapper.readTree(allFeedRes.getResponse().getContentAsString());
        assertThat(allFeed.size()).isEqualTo(initialAdminTotal + 1);
        assertThat(allFeed.get(0).get("studentUserId").asText()).isEqualTo("ANONYMOUS");

        mockMvc.perform(get("/api/feedback/analytics")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalFeedback").value(initialAdminTotal + 1));
    }

    @Test
    void adminCrudViaRestEndpointsShouldWork() throws Exception {
        String adminToken = loginAndGetToken("ADM001", "Admin@123", "ADMIN");

        MvcResult deptListRes = mockMvc.perform(get("/api/departments").header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk()).andReturn();
        long deptId = objectMapper.readTree(deptListRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        // Create & delete student via /api/students
        MvcResult stuCreate = mockMvc.perform(post("/api/students")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "STU777",
                    "fullName", "Test Student",
                    "email", "stu777@university.edu",
                    "password", "Student@123",
                    "departmentId", deptId,
                    "semester", 5,
                    "rollNumber", "CS2024-777",
                    "phoneNumber", "+1-555-7770"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.userId").value("STU777"))
            .andReturn();
        long stuId = objectMapper.readTree(stuCreate.getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(get("/api/students/" + stuId).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk());
        mockMvc.perform(delete("/api/students/" + stuId).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNoContent());

        // Create & delete teacher via /api/teachers
        MvcResult tchCreate = mockMvc.perform(post("/api/teachers")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "TCH777",
                    "fullName", "Test Teacher",
                    "email", "tch777@university.edu",
                    "password", "Teacher@123",
                    "departmentId", deptId,
                    "designation", "Lecturer",
                    "specialization", "Testing",
                    "phoneNumber", "+1-555-7771"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.userId").value("TCH777"))
            .andReturn();
        long tchId = objectMapper.readTree(tchCreate.getResponse().getContentAsString()).get("id").asLong();

        // Create subject & assign teacher via /api/subjects and /api/assignments
        MvcResult subCreate = mockMvc.perform(post("/api/subjects")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "code", "CS777",
                    "name", "Software Testing",
                    "departmentId", deptId,
                    "semester", 5,
                    "credits", 3
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long subId = objectMapper.readTree(subCreate.getResponse().getContentAsString()).get("id").asLong();

        MvcResult assignCreate = mockMvc.perform(post("/api/assignments")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "teacherId", tchId,
                    "subjectId", subId,
                    "evaluationCycle", "FALL-2026"
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long assignId = objectMapper.readTree(assignCreate.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/assignments/" + assignId).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/teachers/" + tchId).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNoContent());

        // Soft-deleted accounts cannot log in or be retrieved as active
        mockMvc.perform(get("/api/students/" + stuId).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/teachers/" + tchId).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("userId", "STU777", "password", "Student@123", "role", "STUDENT"))))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("userId", "TCH777", "password", "Teacher@123", "role", "TEACHER"))))
            .andExpect(status().isForbidden());

        // Soft deletion preserves submitted feedback and updates active counts accurately
        MvcResult stu778 = mockMvc.perform(post("/api/students")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "STU778",
                    "fullName", "Preserve Feedback Student",
                    "email", "stu778@university.edu",
                    "password", "Student@123",
                    "departmentId", deptId,
                    "semester", 5,
                    "rollNumber", "CS2024-778",
                    "phoneNumber", "+1-555-7780"
                ))))
            .andExpect(status().isCreated()).andReturn();
        long stu778Id = objectMapper.readTree(stu778.getResponse().getContentAsString()).get("id").asLong();

        MvcResult tch778 = mockMvc.perform(post("/api/teachers")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "TCH778",
                    "fullName", "Preserve Feedback Teacher",
                    "email", "tch778@university.edu",
                    "password", "Teacher@123",
                    "departmentId", deptId,
                    "designation", "Assistant Professor",
                    "specialization", "DevOps",
                    "phoneNumber", "+1-555-7781"
                ))))
            .andExpect(status().isCreated()).andReturn();
        long tch778Id = objectMapper.readTree(tch778.getResponse().getContentAsString()).get("id").asLong();

        // Admin edits STU778 & TCH778
        mockMvc.perform(put("/api/students/" + stu778Id)
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "userId", "STU778",
                    "fullName", "Edited Feedback Student",
                    "email", "stu778@university.edu",
                    "departmentId", deptId,
                    "semester", 5,
                    "rollNumber", "CS2024-778",
                    "phoneNumber", "+1-555-7789"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fullName").value("Edited Feedback Student"));

        mockMvc.perform(post("/api/assignments")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "teacherId", tch778Id,
                    "subjectId", subId,
                    "evaluationCycle", "FALL-2026"
                ))))
            .andExpect(status().isCreated());

        String stu778Token = loginAndGetToken("STU778", "Student@123", "STUDENT");
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + stu778Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "subjectId", subId,
                    "teacherId", tch778Id,
                    "teachingQualityRating", 5,
                    "communicationRating", 5,
                    "subjectKnowledgeRating", 5,
                    "interactionRating", 4,
                    "overallRating", 5,
                    "comments", "Historical feedback preserved across soft deletion.",
                    "anonymous", true
                ))))
            .andExpect(status().isCreated());

        long feedbackBeforeSoftDel = feedbackRepository.count();

        // Delete STU778 & TCH778 via Admin endpoints -> feedback MUST stay intact!
        mockMvc.perform(delete("/api/students/" + stu778Id).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/teachers/" + tch778Id).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNoContent());

        assertThat(feedbackRepository.count()).isEqualTo(feedbackBeforeSoftDel);
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("userId", "STU778", "password", "Student@123", "role", "STUDENT"))))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/dashboard").header("Authorization", "Bearer " + stu778Token))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/subjects/" + subId).header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isNoContent());
    }

    @Test
    void dataInitializerShouldBeRepeatableAndLinkAllEightTables() {
        long cyclesBefore = evaluationCycleRepository.count();
        long deptsBefore = departmentRepository.count();
        long adminsBefore = adminRepository.count();
        long studentsBefore = studentRepository.count();
        long teachersBefore = teacherRepository.count();
        long subjectsBefore = subjectRepository.count();
        long assignsBefore = assignmentRepository.count();
        long feedbacksBefore = feedbackRepository.count();

        assertThat(cyclesBefore).isGreaterThanOrEqualTo(1);
        assertThat(deptsBefore).isGreaterThanOrEqualTo(2);
        assertThat(adminsBefore).isGreaterThanOrEqualTo(1);
        assertThat(studentsBefore).isGreaterThanOrEqualTo(5);
        assertThat(teachersBefore).isGreaterThanOrEqualTo(3);
        assertThat(subjectsBefore).isGreaterThanOrEqualTo(5);
        assertThat(assignsBefore).isGreaterThanOrEqualTo(5);

        // Re-run initializer to verify zero duplicates
        dataInitializer.run();

        assertThat(evaluationCycleRepository.count()).isEqualTo(cyclesBefore);
        assertThat(departmentRepository.count()).isEqualTo(deptsBefore);
        assertThat(adminRepository.count()).isEqualTo(adminsBefore);
        assertThat(studentRepository.count()).isEqualTo(studentsBefore);
        assertThat(teacherRepository.count()).isEqualTo(teachersBefore);
        assertThat(subjectRepository.count()).isEqualTo(subjectsBefore);
        assertThat(assignmentRepository.count()).isEqualTo(assignsBefore);
        assertThat(feedbackRepository.count()).isEqualTo(feedbacksBefore);

        // Verify anonymous feedback retains original student FK and evaluation cycle relationship + timestamps
        feedbackRepository.findAll().forEach(f -> {
            assertThat(f.getStudent()).isNotNull();
            assertThat(f.getTeacher()).isNotNull();
            assertThat(f.getSubject()).isNotNull();
            assertThat(f.getCycle()).isNotNull();
            assertThat(f.getCreatedAt()).isNotNull();
            assertThat(f.getUpdatedAt()).isNotNull();
        });
    }
}
