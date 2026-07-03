package com.example.notificaition.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.notificaition.producer.NotificationProducer;

@RestController
@RequestMapping("/notif")
public class NotificationController {
  
  private final NotificationProducer producer; 

  public NotificationController(NotificationProducer producer) {
    this.producer = producer; 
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
}
