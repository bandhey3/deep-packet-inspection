package com.tsf.dpi.notificationservice.repository;

import com.tsf.dpi.notificationservice.entity.NotificationLog;
import com.tsf.dpi.notificationservice.entity.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationLog, Long> {

    List<NotificationLog> findByAlertId(UUID alertId);
    List<NotificationLog> findByChannel(String channel);
    List<NotificationLog> findByStatus(NotificationStatus status);  // ← enum not String
    List<NotificationLog> findByStatusAndChannelOrderByCreatedAtAsc(
            NotificationStatus status, String channel);
}