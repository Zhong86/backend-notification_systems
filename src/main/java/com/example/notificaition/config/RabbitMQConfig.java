package com.example.notificaition.config;

import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
  
  @Value("${notification.rabbitmq.exchange}")
  private String exchange; 

  @Value("${notification.rabbitmq.queue}")
  private String queue;

  @Value("${notification.rabbitmq.routing-key}")
  private String routingKey;

  @Bean
  public TopicExchange notificationExchange() {
    return new TopicExchange(exchange);
  }

  @Bean
  public Queue notificationQueue() {
    return new Queue(queue, true);
  }
  
  @Bean
  public Binding binding(Queue notificationQueue, TopicExchange notificationExchange) {
    return BindingBuilder
      .bind(notificationQueue)
      .to(notificationExchange)
      .with(routingKey);
  }
}
