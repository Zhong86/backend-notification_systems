package com.example.notificaition.config;

import java.util.Map;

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
    return new Queue(queue, true, false, false, Map.of(
      "x-dead-letter-exchange", "notification.dlx", 
      "x-dead-letter-routing-key", "notification.dead"
    ));
  }
  
  @Bean
  public Binding binding(Queue notificationQueue, TopicExchange notificationExchange) {
    return BindingBuilder
      .bind(notificationQueue)
      .to(notificationExchange)
      .with(routingKey);
  }

  // ------- Dead letter exchange/queue/binding ---------
  @Bean
  public DirectExchange deadLetterExchange() {
    return new DirectExchange("notification.dlx");
  }

  @Bean
  public Queue deadLetterQueue() {
    return new Queue("notification.dlq", true);
  }

  @Bean
  public Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
    return BindingBuilder
      .bind(deadLetterQueue)
      .to(deadLetterExchange)
      .with("notification.dead");
  }
}
