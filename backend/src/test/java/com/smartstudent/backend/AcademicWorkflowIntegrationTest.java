package com.smartstudent.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartstudent.backend.entity.AppUser;
import com.smartstudent.backend.entity.Role;
import com.smartstudent.backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcademicWorkflowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private MarkRepository markRepository;
    @Autowired private AssessmentRepository assessmentRepository;
    @Autowired private AttendanceRecordRepository attendanceRecordRepository;
    @Autowired private AttendanceSessionRepository attendanceSessionRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private CourseOfferingRepository courseOfferingRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private FacultyRepository facultyRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private AppUserRepository appUserRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        notificationRepository.deleteAll();
        markRepository.deleteAll();
        assessmentRepository.deleteAll();
        attendanceRecordRepository.deleteAll();
        attendanceSessionRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseOfferingRepository.deleteAll();
        courseRepository.deleteAll();
        studentRepository.deleteAll();
        facultyRepository.deleteAll();
        departmentRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        appUserRepository.deleteAll();
        roleRepository.deleteAll();

        Role adminRole = roleRepository.save(Role.builder().name("ADMIN").build());
        roleRepository.save(Role.builder().name("FACULTY").build());
        roleRepository.save(Role.builder().name("STUDENT").build());

        appUserRepository.save(AppUser.builder()
                .username("admin_wf")
                .email("admin_wf@smartstudent.edu")
                .passwordHash(passwordEncoder.encode("AdminPass123!"))
                .fullName("Workflow Admin")
                .active(true)
                .roles(Set.of(adminRole))
                .build());

        adminToken = login("admin_wf", "AdminPass123!");
    }

    @Test
    void fullAcademicWorkflowCoursesAttendanceMarksNotifications() throws Exception {
        // Department
        long deptId = extractId(mockMvc.perform(post("/api/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", "CS2", "name", "Computing"))))
                .andExpect(status().isCreated()).andReturn());

        // Faculty
        long facultyId = extractId(mockMvc.perform(post("/api/faculty")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("username", "prof1"),
                                Map.entry("email", "prof1@smartstudent.edu"),
                                Map.entry("password", "ProfPass123!"),
                                Map.entry("fullName", "Dr. Grace Hopper"),
                                Map.entry("departmentId", deptId),
                                Map.entry("facultyCode", "FAC001"),
                                Map.entry("designation", "Professor"),
                                Map.entry("hireDate", "2020-01-15")
                        ))))
                .andExpect(status().isCreated()).andReturn());

        // Student
        long studentId = extractId(mockMvc.perform(post("/api/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("username", "stud_wf"),
                                Map.entry("email", "stud_wf@smartstudent.edu"),
                                Map.entry("password", "StudPass123!"),
                                Map.entry("fullName", "Ada Lovelace"),
                                Map.entry("departmentId", deptId),
                                Map.entry("studentCode", "STU001"),
                                Map.entry("academicYear", 1),
                                Map.entry("enrollmentDate", "2026-08-01")
                        ))))
                .andExpect(status().isCreated()).andReturn());

        // Course & Offering & Enrollment
        long courseId = extractId(mockMvc.perform(post("/api/courses")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "departmentId", deptId,
                                "courseCode", "CS101",
                                "title", "Algorithms",
                                "credits", 4
                        ))))
                .andExpect(status().isCreated()).andReturn());

        long offeringId = extractId(mockMvc.perform(post("/api/courses/offerings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseId", courseId,
                                "facultyId", facultyId,
                                "academicTerm", "Fall 2026",
                                "section", "A"
                        ))))
                .andExpect(status().isCreated()).andReturn());

        mockMvc.perform(post("/api/courses/enrollments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("studentId", studentId, "courseOfferingId", offeringId))))
                .andExpect(status().isCreated());

        // Duplicate enrollment -> 409
        mockMvc.perform(post("/api/courses/enrollments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("studentId", studentId, "courseOfferingId", offeringId))))
                .andExpect(status().isConflict());

        // Faculty logs in and creates Attendance Session + marks Attendance
        String facultyToken = login("prof1", "ProfPass123!");
        MvcResult sessionRes = mockMvc.perform(post("/api/attendance/sessions")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseOfferingId", offeringId,
                                "sessionDate", "2026-09-01",
                                "topic", "Asymptotic Analysis"
                        ))))
                .andExpect(status().isCreated()).andReturn();
        long sessionId = objectMapper.readTree(sessionRes.getResponse().getContentAsString())
                .path("data").path("sessionId").asLong();

        mockMvc.perform(post("/api/attendance/records")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sessionId", sessionId,
                                "studentId", studentId,
                                "status", "PRESENT"
                        ))))
                .andExpect(status().isCreated());

        // Duplicate attendance record -> 409
        mockMvc.perform(post("/api/attendance/records")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sessionId", sessionId,
                                "studentId", studentId,
                                "status", "ABSENT"
                        ))))
                .andExpect(status().isConflict());

        // Student attendance summary -> 100.0%
        String studentToken = login("stud_wf", "StudPass123!");
        mockMvc.perform(get("/api/attendance/student/" + studentId + "/summary")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attendancePercentage").value(100.0));

        // Faculty creates Assessment & enters Marks
        long assessmentId = extractId(mockMvc.perform(post("/api/assessments")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "courseOfferingId", offeringId,
                                "title", "Midterm Exam",
                                "assessmentType", "MIDTERM",
                                "maxMarks", 50,
                                "published", false
                        ))))
                .andExpect(status().isCreated()).andReturn());

        // Exceeding maxMarks -> 400
        mockMvc.perform(post("/api/marks")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "assessmentId", assessmentId,
                                "studentId", studentId,
                                "marksObtained", 55
                        ))))
                .andExpect(status().isBadRequest());

        // Valid marks -> 201
        mockMvc.perform(post("/api/marks")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "assessmentId", assessmentId,
                                "studentId", studentId,
                                "marksObtained", 45
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.percentage").value(90.0));

        // Notifications
        long notifId = extractId(mockMvc.perform(post("/api/notifications")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "targetRole", "STUDENT",
                                "title", "Welcome",
                                "message", "Fall 2026 semester started",
                                "notificationType", "ACADEMIC"
                        ))))
                .andExpect(status().isCreated()).andReturn());

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(1));

        mockMvc.perform(put("/api/notifications/" + notifId + "/read")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.read").value(true));
    }

    private long extractId(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("id").asLong();
    }

    private String login(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "usernameOrEmail", username,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }
}
