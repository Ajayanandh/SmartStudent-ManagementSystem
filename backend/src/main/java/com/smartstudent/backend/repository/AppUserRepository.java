package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.AppUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsernameIgnoreCase(String username);
    Optional<AppUser> findByEmailIgnoreCase(String email);
    Optional<AppUser> findByUsernameIgnoreCaseOrEmailIgnoreCase(String username, String email);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByEmailIgnoreCase(String email);

    @Query(
        value = """
            SELECT DISTINCT u FROM AppUser u
            LEFT JOIN u.roles r
            WHERE (:roleName IS NULL OR UPPER(r.name) = UPPER(:roleName))
              AND (:search IS NULL OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
        """,
        countQuery = """
            SELECT COUNT(DISTINCT u) FROM AppUser u
            LEFT JOIN u.roles r
            WHERE (:roleName IS NULL OR UPPER(r.name) = UPPER(:roleName))
              AND (:search IS NULL OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
        """
    )
    Page<AppUser> search(@Param("roleName") String roleName, @Param("search") String search, Pageable pageable);
}
