package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long> {
    boolean existsByCourseCodeIgnoreCase(String courseCode);
    boolean existsByDepartmentId(Long departmentId);

    @Query(
        value = """
            SELECT c FROM Course c
            JOIN FETCH c.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:search IS NULL OR LOWER(c.courseCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.title) LIKE LOWER(CONCAT('%', :search, '%')))
        """,
        countQuery = """
            SELECT COUNT(c) FROM Course c
            JOIN c.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:search IS NULL OR LOWER(c.courseCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.title) LIKE LOWER(CONCAT('%', :search, '%')))
        """
    )
    Page<Course> search(
            @Param("departmentId") Long departmentId,
            @Param("search") String search,
            Pageable pageable
    );
}
