package com.smartstudent.backend;

import com.smartstudent.backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class TestDatabaseCleaner {

    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private PasswordResetTokenRepository passwordResetTokenRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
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
    @Autowired private AppUserRepository appUserRepository;
    @Autowired private RoleRepository roleRepository;

    public void cleanAll() {
        notificationRepository.deleteAll();
        auditLogRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        refreshTokenRepository.deleteAll();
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
        appUserRepository.deleteAll();
        roleRepository.deleteAll();
    }
}
