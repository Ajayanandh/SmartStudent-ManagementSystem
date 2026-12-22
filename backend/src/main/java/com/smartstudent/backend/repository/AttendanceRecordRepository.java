package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {
    boolean existsBySessionIdAndStudentId(Long sessionId, Long studentId);
    Optional<AttendanceRecord> findBySessionIdAndStudentId(Long sessionId, Long studentId);
    List<AttendanceRecord> findBySessionId(Long sessionId);
    List<AttendanceRecord> findByStudentId(Long studentId);

    @Query("""
        SELECT r FROM AttendanceRecord r
        JOIN FETCH r.session s
        JOIN FETCH s.courseOffering co
        JOIN FETCH co.course c
        JOIN FETCH r.student st
        JOIN FETCH st.user u
        WHERE (:studentId IS NULL OR st.id = :studentId)
          AND (:courseId IS NULL OR c.id = :courseId)
          AND (:departmentId IS NULL OR c.department.id = :departmentId)
          AND (:sessionDate IS NULL OR s.sessionDate = :sessionDate)
        ORDER BY s.sessionDate DESC, r.id DESC
    """)
    List<AttendanceRecord> filterRecords(
            @Param("departmentId") Long departmentId,
            @Param("studentId") Long studentId,
            @Param("courseId") Long courseId,
            @Param("sessionDate") LocalDate sessionDate
    );
}
