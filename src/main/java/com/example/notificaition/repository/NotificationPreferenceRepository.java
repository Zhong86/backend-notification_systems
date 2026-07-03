package com.example.notificaition.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.notificaition.entity.NotificationPreference;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, Long>{
  Optional<NotificationPreference> findByUserIdAndEventTypeAndChannel(Long userId, String eventType, String channel);  
}
