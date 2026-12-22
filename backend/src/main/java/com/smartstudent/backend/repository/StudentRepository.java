package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    boolean existsByStudentCodeIgnoreCase(String studentCode);
    boolean existsByUserId(Long userId);
    boolean existsByDepartmentId(Long departmentId);
    Optional<Student> findByUserId(Long userId);
    List<Student> findByDepartmentId(Long departmentId);

    @Query(
        value = """
            SELECT s FROM Student s
            JOIN FETCH s.user u
            JOIN FETCH s.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:academicYear IS NULL OR s.academicYear = :academicYear)
              AND (:search IS NULL OR LOWER(s.studentCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
        """,
        countQuery = """
            SELECT COUNT(s) FROM Student s
            JOIN s.user u
            JOIN s.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:academicYear IS NULL OR s.academicYear = :academicYear)
              AND (:search IS NULL OR LOWER(s.studentCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
        """
    )
    Page<Student> search(
            @Param("departmentId") Long departmentId,
            @Param("academicYear") Integer academicYear,
            @Param("search") String search,
            Pageable pageable
    );
}
