package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.Faculty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    boolean existsByFacultyCodeIgnoreCase(String facultyCode);
    boolean existsByUserId(Long userId);
    boolean existsByDepartmentId(Long departmentId);
    Optional<Faculty> findByUserId(Long userId);
    List<Faculty> findByDepartmentId(Long departmentId);

    @Query(
        value = """
            SELECT f FROM Faculty f
            JOIN FETCH f.user u
            JOIN FETCH f.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:search IS NULL OR LOWER(f.facultyCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.designation) LIKE LOWER(CONCAT('%', :search, '%')))
        """,
        countQuery = """
            SELECT COUNT(f) FROM Faculty f
            JOIN f.user u
            JOIN f.department d
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:search IS NULL OR LOWER(f.facultyCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(f.designation) LIKE LOWER(CONCAT('%', :search, '%')))
        """
    )
    Page<Faculty> search(
            @Param("departmentId") Long departmentId,
            @Param("search") String search,
            Pageable pageable
    );
}
