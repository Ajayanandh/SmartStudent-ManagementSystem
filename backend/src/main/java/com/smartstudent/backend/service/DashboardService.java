package com.smartstudent.backend.service;

import com.smartstudent.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final AssessmentRepository assessmentRepository;

    @Transactional(readOnly = true)
    public Map<String, Long> getSummaryStats() {
        return Map.of(
                "totalStudents", studentRepository.count(),
                "totalFaculty", facultyRepository.count(),
                "totalDepartments", departmentRepository.count(),
                "totalCourses", courseRepository.count(),
                "totalAssessments", assessmentRepository.count()
        );
    }
}
