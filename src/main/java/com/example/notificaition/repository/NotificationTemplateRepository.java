package com.example.notificaition.repository;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.notificaition.entity.NotificationTemplate;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Long>{
  Optional<NotificationTemplate> findByEventTypeAndChannel(String event, String channel);
}
