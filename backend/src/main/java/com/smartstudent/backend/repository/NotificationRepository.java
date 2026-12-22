package com.smartstudent.backend.repository;

import com.smartstudent.backend.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("""
        SELECT n FROM Notification n
        WHERE n.recipientUser.id = :userId
           OR (n.recipientUser IS NULL AND n.targetRole IN :roles)
           OR (n.recipientUser IS NULL AND n.targetRole IS NULL)
        ORDER BY n.createdAt DESC
    """)
    List<Notification> findForUser(@Param("userId") Long userId, @Param("roles") Set<String> roles);

    @Query("""
        SELECT COUNT(n) FROM Notification n
        WHERE n.read = false
          AND (n.recipientUser.id = :userId
               OR (n.recipientUser IS NULL AND n.targetRole IN :roles)
               OR (n.recipientUser IS NULL AND n.targetRole IS NULL))
    """)
    long countUnreadForUser(@Param("userId") Long userId, @Param("roles") Set<String> roles);
}
