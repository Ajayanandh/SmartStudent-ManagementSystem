package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {
    List<Assessment> findByCourseOfferingId(Long courseOfferingId);
}
