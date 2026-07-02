package com.example.notificaition.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "notification_log")
public class NotificationLog {

  @Id 
  @GeneratedValue(strategy =  GenerationType.IDENTITY)
  private Long id; 

  private String eventId;
  private String eventType; 
  private Long userId; 
  private String channel; 
  private String status;

  @Column(columnDefinition = "TEXT")
  private String payload;

  @Column(columnDefinition = "TEXT")
  private String errorMessage;

  private Integer attempts = 0; 
  private LocalDateTime sentAt; 
  private LocalDateTime createdAt = LocalDateTime.now();

  public String getEventId() {
    return eventId;
  }
  public void setEventId(String eventId) {
    this.eventId = eventId;
  }

  public Long getId() {
    return id;
  }
  public void setId(Long id) {
    this.id = id;
  }
  public String getEventType() {
    return eventType;
  }
  public void setEventType(String eventType) {
    this.eventType = eventType;
  }
  public Long getUserId() {
    return userId;
  }
  public void setUserId(Long userId) {
    this.userId = userId;
  }
  public String getChannel() {
    return channel;
  }
  public void setChannel(String channel) {
    this.channel = channel;
  }
  public String getPayload() {
    return payload;
  }
  public void setPayload(String payload) {
    this.payload = payload;
  }
  public String getErrorMessage() {
    return errorMessage;
  }
  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }
  public Integer getAttempts() {
    return attempts;
  }
  public void setAttempts(Integer attempts) {
    this.attempts = attempts;
  }
  public LocalDateTime getSentAt() {
    return sentAt;
  }
  public void setSentAt(LocalDateTime sentAt) {
    this.sentAt = sentAt;
  }
  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }
  public String getStatus() {
    return status;
  }
  public void setStatus(String status) {
    this.status = status;
  }
}
