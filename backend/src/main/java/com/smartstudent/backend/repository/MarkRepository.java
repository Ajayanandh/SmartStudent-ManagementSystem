package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.Mark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MarkRepository extends JpaRepository<Mark, Long> {
    boolean existsByAssessmentIdAndStudentId(Long assessmentId, Long studentId);
    Optional<Mark> findByAssessmentIdAndStudentId(Long assessmentId, Long studentId);
    List<Mark> findByAssessmentId(Long assessmentId);

    @Query("""
        SELECT m FROM Mark m
        JOIN FETCH m.assessment a
        JOIN FETCH a.courseOffering co
        JOIN FETCH co.course c
        JOIN FETCH m.student s
        JOIN FETCH s.user u
        WHERE (:studentId IS NULL OR s.id = :studentId)
          AND (:assessmentId IS NULL OR a.id = :assessmentId)
          AND (:onlyPublished = false OR a.published = true)
        ORDER BY a.assessmentDate DESC, m.id DESC
    """)
    List<Mark> filterMarks(
            @Param("studentId") Long studentId,
            @Param("assessmentId") Long assessmentId,
            @Param("onlyPublished") boolean onlyPublished
    );
}
