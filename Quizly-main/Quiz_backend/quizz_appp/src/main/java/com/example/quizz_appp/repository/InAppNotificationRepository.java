package com.example.quizz_appp.repository;

import com.example.quizz_appp.entity.InAppNotification;
import com.example.quizz_appp.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface InAppNotificationRepository extends JpaRepository<InAppNotification, Long> {

    List<InAppNotification> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    long countByUserAndReadAtIsNull(User user);

    @Modifying
    @Query("UPDATE InAppNotification n SET n.readAt = :readAt WHERE n.user = :user AND n.id IN :ids AND n.readAt IS NULL")
    int markReadForUser(@Param("user") User user, @Param("ids") List<Long> ids, @Param("readAt") Instant readAt);
}
