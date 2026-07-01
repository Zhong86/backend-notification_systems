package com.example.notificaition.consumer;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumer {
  
  @RabbitListener(queues = "${notification.rabbitmq.queue}")
  public void consume(String message) {
    System.out.println("Received: " + message);
  }
}
