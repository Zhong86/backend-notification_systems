package com.example.notificaition.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.notificaition.entity.NotificationLog;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long>{
  boolean existsByEventIdAndStatus(String eventId, String status);
}
