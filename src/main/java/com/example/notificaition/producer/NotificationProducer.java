package com.example.notificaition.producer;

import java.util.Map;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

@Component
public class NotificationProducer {
  
  private final RabbitTemplate rabbitTemplate; 
  private final ObjectMapper objectMapper = new ObjectMapper();

  @Value("${notification.rabbitmq.exchange}")
  private String exchange;

  @Value("${notification.rabbitmq.routing-key}")
  private String routingKey;

  public NotificationProducer(RabbitTemplate rabbitTemplate) {
    this.rabbitTemplate = rabbitTemplate;
  }
  
  public void publish(String eventType, Map<String, String>data) throws Exception {
    Map<String, Object> event = Map.of(
      "eventId", java.util.UUID.randomUUID().toString(),
      "eventType", eventType, 
      "data", data
    );
    String json = objectMapper.writeValueAsString(event);
    rabbitTemplate.convertAndSend(exchange, routingKey, json);
    System.out.println("Published: " + json);
  }
}
