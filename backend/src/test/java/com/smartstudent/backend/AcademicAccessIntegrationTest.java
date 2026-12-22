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
class AcademicAccessIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TestDatabaseCleaner cleaner;
    @Autowired private AppUserRepository appUserRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        cleaner.cleanAll();

        Role adminRole = roleRepository.save(Role.builder().name("ADMIN").build());
        roleRepository.save(Role.builder().name("FACULTY").build());
        roleRepository.save(Role.builder().name("STUDENT").build());

        appUserRepository.save(AppUser.builder()
                .username("sysadmin")
                .email("sysadmin@smartstudent.edu")
                .passwordHash(passwordEncoder.encode("AdminPass123!"))
                .fullName("Sys Admin")
                .active(true)
                .roles(Set.of(adminRole))
                .build());

        adminToken = loginAndGetToken("sysadmin", "AdminPass123!");
    }

    @Test
    void departmentStudentFacultyCrudAndRbacEnforcement() throws Exception {
        // 1. Admin creates Department
        MvcResult deptResult = mockMvc.perform(post("/api/departments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "CS",
                                "name", "Computer Science",
                                "headName", "Dr. Alan Turing"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value("CS"))
                .andReturn();
        long deptId = objectMapper.readTree(deptResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // 2. Admin creates Student 1 & Student 2
        MvcResult s1Res = mockMvc.perform(post("/api/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("username", "student1"),
                                Map.entry("email", "student1@smartstudent.edu"),
                                Map.entry("password", "StudentPass123!"),
                                Map.entry("fullName", "Alice Student"),
                                Map.entry("departmentId", deptId),
                                Map.entry("studentCode", "CS2026001"),
                                Map.entry("academicYear", 2),
                                Map.entry("semester", 3),
                                Map.entry("enrollmentDate", "2025-08-01")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long student1Id = objectMapper.readTree(s1Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult s2Res = mockMvc.perform(post("/api/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("username", "student2"),
                                Map.entry("email", "student2@smartstudent.edu"),
                                Map.entry("password", "StudentPass123!"),
                                Map.entry("fullName", "Bob Student"),
                                Map.entry("departmentId", deptId),
                                Map.entry("studentCode", "CS2026002"),
                                Map.entry("academicYear", 2),
                                Map.entry("semester", 3),
                                Map.entry("enrollmentDate", "2025-08-01")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long student2Id = objectMapper.readTree(s2Res.getResponse().getContentAsString()).path("data").path("id").asLong();

        // 3. Cannot delete department with assigned students (409)
        mockMvc.perform(delete("/api/departments/" + deptId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // 4. Student 1 can view own profile, CANNOT view student list or Student 2's profile
        String student1Token = loginAndGetToken("student1", "StudentPass123!");

        mockMvc.perform(get("/api/students/" + student1Id)
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentCode").value("CS2026001"));

        mockMvc.perform(get("/api/students/" + student2Id)
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/students")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());
    }

    private String loginAndGetToken(String username, String password) throws Exception {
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
