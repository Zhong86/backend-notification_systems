package com.example.notificaition.consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.notificaition.entity.NotificationLog;
import com.example.notificaition.entity.NotificationPreference;
import com.example.notificaition.entity.NotificationTemplate;
import com.example.notificaition.repository.NotificationLogRepository;
import com.example.notificaition.repository.NotificationPreferenceRepository;
import com.example.notificaition.repository.NotificationTemplateRepository;
import com.example.notificaition.services.EmailService;
import com.example.notificaition.services.TemplateRenderer;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
public class NotificationConsumerTest {

  @Mock private NotificationPreferenceRepository preferenceRepository;
  @Mock private NotificationTemplateRepository templateRepository;
  @Mock private NotificationLogRepository logRepository;
  @Mock private EmailService emailService; 
  @Mock private TemplateRenderer templateRenderer;
  @Mock private MeterRegistry meterRegistry;
  @Mock private Counter counter;

  @InjectMocks
  private NotificationConsumer consumer; 

  private static final String VALID_MESSAGE = """
    {
      "eventId": "test-event-id-123", 
      "eventType": "todo.created", 
      "data": {
        "userId": "1", 
        "email": "test@example.com", 
        "title": "Buy milk"
      }
    }
  """; 

  @BeforeEach
  void setup() {
    lenient().when(meterRegistry.counter(anyString(), any(String[].class)))
      .thenReturn(counter);
  }

  @Test
  void sendsEmailWhenTemplateFoundAndPreferenceEnabled() throws Exception {
    NotificationTemplate template = new NotificationTemplate();
    template.setEventType("todo.created");
    template.setChannel("email");
    template.setSubject("New task: {{title}}");
    template.setBodyTemplate("Your task {{title}} was created.");

    when(templateRepository.findByEventTypeAndChannel("todo.created", "email"))
      .thenReturn(Optional.of(template));
    when(logRepository.existsByEventIdAndStatus("test-event-id-123", "SENT"))
      .thenReturn(false);
    when(preferenceRepository.findByUserIdAndEventTypeAndChannel(1L, "todo.created", "email"))
      .thenReturn(Optional.empty()); // no preference row = send by default
    when(templateRenderer.render(eq("New task: {{title}}"), any()))
      .thenReturn("New task: Buy milk");
    when(templateRenderer.render(eq("Your task {{title}} was created."), any()))
      .thenReturn("Your task Buy milk was created.");

    consumer.consume(VALID_MESSAGE);

    verify(emailService).sendEmail("test@example.com", "New task: Buy milk", "Your task Buy milk was created.");

    // verify log saved with SENT status
    ArgumentCaptor<NotificationLog> logCaptor = ArgumentCaptor.forClass(NotificationLog.class);
    verify(logRepository, atLeastOnce()).save(logCaptor.capture());
    NotificationLog savedLog = logCaptor.getValue();
    assertEquals("SENT", savedLog.getStatus());
  }

  @Test
  void skipsWhenDuplicateEvent() {
    when(logRepository.existsByEventIdAndStatus("test-event-id-123", "SENT"))
      .thenReturn(true); // already processed

    consumer.consume(VALID_MESSAGE);

    verify(emailService, never()).sendEmail(any(), any(), any());
    verify(templateRepository, never()).findByEventTypeAndChannel(any(), any());
  }

  @Test
  void skipsWhenUserOptedOut() {
    NotificationPreference pref = new NotificationPreference();
    pref.setUserId(1L);
    pref.setEventType("todo.created");
    pref.setChannel("email");
    pref.setEnabled(false);

    when(logRepository.existsByEventIdAndStatus("test-event-id-123", "SENT"))
      .thenReturn(false);
    when(preferenceRepository.findByUserIdAndEventTypeAndChannel(1L, "todo.created", "email"))
      .thenReturn(Optional.of(pref));

    consumer.consume(VALID_MESSAGE);

    verify(emailService, never()).sendEmail(any(), any(), any());
  }

  @Test
  void logsFailedWhenNoTemplateFound() {
    when(logRepository.existsByEventIdAndStatus("test-event-id-123", "SENT"))
      .thenReturn(false);
    when(preferenceRepository.findByUserIdAndEventTypeAndChannel(1L, "todo.created", "email"))
      .thenReturn(Optional.empty());
    when(templateRepository.findByEventTypeAndChannel("todo.created", "email"))
      .thenReturn(Optional.empty()); // no template

    consumer.consume(VALID_MESSAGE);

    verify(emailService, never()).sendEmail(any(), any(), any());

    ArgumentCaptor<NotificationLog> logCaptor = ArgumentCaptor.forClass(NotificationLog.class);
    verify(logRepository, atLeastOnce()).save(logCaptor.capture());
    assertEquals("FAILED", logCaptor.getValue().getStatus());
  }

  @Test
  void logsFailedWhenEmailThrows() throws Exception {
    NotificationTemplate template = new NotificationTemplate();
    template.setSubject("Subject");
    template.setBodyTemplate("Body");

    when(logRepository.existsByEventIdAndStatus("test-event-id-123", "SENT"))
      .thenReturn(false);
    when(preferenceRepository.findByUserIdAndEventTypeAndChannel(1L, "todo.created", "email"))
      .thenReturn(Optional.empty());
    when(templateRepository.findByEventTypeAndChannel("todo.created", "email"))
      .thenReturn(Optional.of(template));
    when(templateRenderer.render(any(), any())).thenReturn("rendered");
    doThrow(new RuntimeException("Mailtrap down")).when(emailService)
      .sendEmail(any(), any(), any());

    consumer.consume(VALID_MESSAGE);

    ArgumentCaptor<NotificationLog> logCaptor = ArgumentCaptor.forClass(NotificationLog.class);
    verify(logRepository, atLeastOnce()).save(logCaptor.capture());
    assertEquals("FAILED", logCaptor.getValue().getStatus());
    assertEquals("Mailtrap down", logCaptor.getValue().getErrorMessage());
  }
}
