package com.example.notificaition.consumer;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.example.notificaition.entity.NotificationLog;
import com.example.notificaition.entity.NotificationPreference;
import com.example.notificaition.entity.NotificationTemplate;
import com.example.notificaition.repository.NotificationLogRepository;
import com.example.notificaition.repository.NotificationPreferenceRepository;
import com.example.notificaition.repository.NotificationTemplateRepository;
import com.example.notificaition.services.EmailService;
import com.example.notificaition.services.TemplateRenderer;

import io.micrometer.core.instrument.MeterRegistry;
import tools.jackson.databind.ObjectMapper;

@Component
public class NotificationConsumer {

  @Autowired private NotificationPreferenceRepository preferenceRepository;
  @Autowired private NotificationTemplateRepository templateRepository;
  @Autowired private NotificationLogRepository logRepository;
  @Autowired private MeterRegistry meterRegistry;
  @Autowired private EmailService emailService; 
  @Autowired private TemplateRenderer templateRenderer;

  private final ObjectMapper objectMapper = new ObjectMapper(); 

  @RabbitListener(queues = "${notification.rabbitmq.queue}")
  public void consume(String message) {
    NotificationLog log = new NotificationLog();
    log.setChannel("email");

    Map<String, Object> event = objectMapper.readValue(message, Map.class);
    String eventId = (String) event.get("eventId");
    String eventType = (String) event.get("eventType");
    Map<String, String> data = (Map<String, String>) event.get("data");
    try {
      if (logRepository.existsByEventIdAndStatus(eventId, "SENT")) {
        System.out.println("Duplicate event, skipping: " + eventId);
        return;
      }

      log.setEventId(eventId);
      log.setEventType(eventType);
      if (data.get("userId") != null) {
        log.setUserId(Long.valueOf(data.get("userId")));
      }
      log.setPayload(message);

      if (log.getUserId() != null) {
        Optional<NotificationPreference> pref = preferenceRepository.findByUserIdAndEventTypeAndChannel(log.getUserId(), eventType, "email");

        if (pref.isPresent() && !pref.get().isEnabled()) {
          meterRegistry.counter("notifications.skipped", 
            "eventType", eventType, 
            "channel", "email").increment();
          log.setStatus("SENT");
          log.setSentAt(LocalDateTime.now());
          log.setAttempts(1);
          logRepository.save(log);
          System.out.println("User " + log.getUserId() + " has opted out of " + eventType + " emails, skipping.");
          return;
        }
      }

      Optional<NotificationTemplate> templateOpt = templateRepository.findByEventTypeAndChannel(eventType, "email");

      if (templateOpt.isEmpty()) {
        log.setStatus("FAILED"); 
        log.setErrorMessage("No template found for event: " + eventType);
        logRepository.save(log); 
        System.out.println("No template for event: " + eventType);
        return;
      }

      NotificationTemplate template = templateOpt.get(); 

      String renderedSubject = templateRenderer.render(template.getSubject(), data); 
      String renderedBody = templateRenderer.render(template.getBodyTemplate(), data); 

      emailService.sendEmail(data.get("email"), renderedSubject, renderedBody);

      meterRegistry.counter("notifications.sent", 
        "eventType", eventType,  
        "channel", "email").increment();
      System.out.println("Sent email to " + data.get("email"));

      log.setStatus("SENT");
      log.setSentAt(LocalDateTime.now());
      log.setAttempts(1);
      logRepository.save(log);

      System.out.println("Sent email to " + data.get("email"));
    } catch (Exception e) {
      meterRegistry.counter("notifications.failed", 
        "eventType", eventType, 
        "channel", "email").increment();
      log.setStatus("FAILED"); 
      log.setErrorMessage(e.getMessage());
      log.setAttempts(1);
      logRepository.save(log); 
      System.out.println("Failed to process notification: " + e.getMessage());
    }
    System.out.println("Received: " + message);
  }
}
