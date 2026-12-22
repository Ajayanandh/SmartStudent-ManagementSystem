package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.Enrollment;
import com.smartstudent.backend.entity.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    boolean existsByStudentIdAndCourseOfferingId(Long studentId, Long courseOfferingId);
    boolean existsByStudentIdAndCourseOfferingIdAndStatus(Long studentId, Long courseOfferingId, EnrollmentStatus status);
    Optional<Enrollment> findByStudentIdAndCourseOfferingId(Long studentId, Long courseOfferingId);
    List<Enrollment> findByStudentId(Long studentId);
    List<Enrollment> findByCourseOfferingId(Long courseOfferingId);
    long countByCourseOfferingId(Long courseOfferingId);
    long countByCourseOfferingIdAndStatus(Long courseOfferingId, EnrollmentStatus status);
}
