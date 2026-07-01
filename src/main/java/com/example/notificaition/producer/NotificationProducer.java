package com.example.notificaition.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class NotificationProducer {
  
  private final RabbitTemplate rabbitTemplate; 

  @Value("${notification.rabbitmq.exchange}")
  private String exchange;

  @Value("${notification.rabbitmq.routing-key}")
  private String routingKey;

  public NotificationProducer(RabbitTemplate rabbitTemplate) {
    this.rabbitTemplate = rabbitTemplate;
  }
  
  public void publish(String message) {
    rabbitTemplate.convertAndSend(exchange, routingKey, message);
    System.out.println("Published: " + message);
  }
}
