package com.example.notificaition.controller;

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
  public String publish(@RequestParam(defaultValue = "user.registered") String event) {
    producer.publish(event);
    return "Published event: " + event;
  }
}
