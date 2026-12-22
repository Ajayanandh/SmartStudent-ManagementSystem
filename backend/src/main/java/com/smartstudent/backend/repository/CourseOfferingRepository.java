package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.CourseOffering;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseOfferingRepository extends JpaRepository<CourseOffering, Long> {
    boolean existsByCourseIdAndAcademicTermIgnoreCaseAndSectionIgnoreCase(Long courseId, String academicTerm, String section);
    List<CourseOffering> findByFacultyId(Long facultyId);
    List<CourseOffering> findByCourseId(Long courseId);
}
