package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {
    boolean existsByCourseOfferingIdAndSessionDateAndSessionNumber(Long courseOfferingId, LocalDate sessionDate, Integer sessionNumber);
    List<AttendanceSession> findByCourseOfferingIdOrderBySessionDateDesc(Long courseOfferingId);
}
