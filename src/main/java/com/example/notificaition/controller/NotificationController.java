package com.example.notificaition.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.notificaition.producer.NotificationProducer;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

@RestController
@RequestMapping("/notif")
public class NotificationController {
  
  private final NotificationProducer producer; 
  @Autowired private final MeterRegistry meterRegistry;

  public NotificationController(NotificationProducer producer, MeterRegistry meterRegistry) {
    this.producer = producer;
    this.meterRegistry = meterRegistry;
  }
  
  @PostMapping("/publish")
  public String publish(@RequestParam(defaultValue = "user.registered") String event) throws Exception {
    producer.publish(event, Map.of(
      "userId", "1", 
     "email", "test@example.com", 
      "name", "Jonathan"
    ));
    return "Published event: " + event;
  }

  @GetMapping("/observability/summary")
  public Map<String, Object> summary() {
    double sent = meterRegistry.find("notifications.sent").counters()
            .stream().mapToDouble(Counter::count).sum();
    double failed = meterRegistry.find("notifications.failed").counters()
            .stream().mapToDouble(Counter::count).sum();
    double skipped = meterRegistry.find("notifications.skipped").counters()
            .stream().mapToDouble(Counter::count).sum();

    return Map.of(
            "sent", sent,
            "failed", failed,
            "skipped", skipped
    );
  }
}
