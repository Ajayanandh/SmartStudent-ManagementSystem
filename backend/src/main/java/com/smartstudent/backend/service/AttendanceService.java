package com.smartstudent.backend.service;

import com.smartstudent.backend.dto.attendance.*;
import com.smartstudent.backend.entity.*;
import com.smartstudent.backend.exception.DuplicateResourceException;
import com.smartstudent.backend.exception.ForbiddenException;
import com.smartstudent.backend.exception.ResourceNotFoundException;
import com.smartstudent.backend.repository.*;
import com.smartstudent.backend.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final CourseOfferingRepository offeringRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public Long createSession(AttendanceSessionRequest request, UserPrincipal principal) {
        CourseOffering offering = offeringRepository.findById(request.getCourseOfferingId())
                .orElseThrow(() -> new ResourceNotFoundException("Course offering not found"));

        Faculty faculty;
        if (principal.getRoleNames().contains("ADMIN")) {
            faculty = offering.getFaculty();
        } else {
            faculty = facultyRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Faculty profile not found"));
            if (!offering.getFaculty().getId().equals(faculty.getId())) {
                throw new ForbiddenException("Faculty can only create attendance sessions for assigned course offerings");
            }
        }

        int sessionNumber = request.getSessionNumber() == null ? 1 : request.getSessionNumber();
        if (sessionRepository.existsByCourseOfferingIdAndSessionDateAndSessionNumber(
                offering.getId(), request.getSessionDate(), sessionNumber)) {
            throw new DuplicateResourceException("Attendance session already exists for this date and slot");
        }

        AttendanceSession session = AttendanceSession.builder()
                .courseOffering(offering)
                .conductedByFaculty(faculty)
                .sessionDate(request.getSessionDate())
                .sessionNumber(sessionNumber)
                .topic(request.getTopic())
                .build();

        AttendanceSession saved = sessionRepository.save(session);
        auditLogService.record(principal.getId(), "ATTENDANCE_SESSION_CREATED", "ATTENDANCE_SESSION",
                String.valueOf(saved.getId()), "Created attendance session", null);
        return saved.getId();
    }

    @Transactional
    public AttendanceRecordDto markAttendance(AttendanceRecordRequest request, UserPrincipal principal) {
        AttendanceSession session = sessionRepository.findById(request.getSessionId())
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found"));
        Student student = studentRepository.findById(request.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        if (!principal.getRoleNames().contains("ADMIN")) {
            Faculty faculty = facultyRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Faculty profile not found"));
            if (!session.getCourseOffering().getFaculty().getId().equals(faculty.getId())) {
                throw new ForbiddenException("Faculty can only mark attendance for assigned course offerings");
            }
        }

        if (recordRepository.existsBySessionIdAndStudentId(session.getId(), student.getId())) {
            throw new DuplicateResourceException("Attendance already marked for this student in this session");
        }

        AttendanceRecord record = AttendanceRecord.builder()
                .session(session)
                .student(student)
                .status(request.getStatus())
                .remarks(request.getRemarks())
                .build();

        return toDto(recordRepository.save(record));
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordDto> filterRecords(Long departmentId, Long studentId, Long courseId, LocalDate sessionDate) {
        return recordRepository.filterRecords(departmentId, studentId, courseId, sessionDate)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordDto> getStudentAttendance(Long studentId, UserPrincipal principal) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        boolean isPrivileged = principal.getRoleNames().contains("ADMIN") || principal.getRoleNames().contains("FACULTY");
        if (!isPrivileged && !student.getUser().getId().equals(principal.getId())) {
            throw new ForbiddenException("Students may only view their own attendance");
        }

        return recordRepository.filterRecords(null, studentId, null, null).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryDto getStudentSummary(Long studentId, UserPrincipal principal) {
        List<AttendanceRecordDto> records = getStudentAttendance(studentId, principal);
        long total = records.size();
        long present = records.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
        long late = records.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
        long excused = records.stream().filter(r -> r.getStatus() == AttendanceStatus.EXCUSED).count();
        long absent = records.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();

        double pct = total == 0 ? 0.0 : Math.round(((present + late + excused) * 10000.0) / total) / 100.0;
        return AttendanceSummaryDto.builder()
                .studentId(studentId)
                .totalSessions(total)
                .presentCount(present)
                .lateCount(late)
                .excusedCount(excused)
                .absentCount(absent)
                .attendancePercentage(pct)
                .build();
    }

    private AttendanceRecordDto toDto(AttendanceRecord r) {
        return AttendanceRecordDto.builder()
                .id(r.getId())
                .sessionId(r.getSession().getId())
                .courseOfferingId(r.getSession().getCourseOffering().getId())
                .courseCode(r.getSession().getCourseOffering().getCourse().getCourseCode())
                .courseTitle(r.getSession().getCourseOffering().getCourse().getTitle())
                .sessionDate(r.getSession().getSessionDate())
                .sessionNumber(r.getSession().getSessionNumber())
                .studentId(r.getStudent().getId())
                .studentCode(r.getStudent().getStudentCode())
                .studentName(r.getStudent().getUser().getFullName())
                .status(r.getStatus())
                .remarks(r.getRemarks())
                .build();
    }
}
