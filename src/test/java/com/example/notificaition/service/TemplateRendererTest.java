package com.example.notificaition.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.notificaition.services.TemplateRenderer;

class TemplateRendererTest {

  private TemplateRenderer renderer;

  @BeforeEach
  void setUp() {
    renderer = new TemplateRenderer();
  }

  @Test
  void replaceSinglePlaceholder() {
    String result = renderer.render("Hi {{name}}!", Map.of("name", "Jonathan"));
    assertEquals("Hi Jonathan!", result);
  }

  @Test
  void replaceMultiplePlaceholders() {
    String result = renderer.render("Hi {{name}}, your task {{title}}!", Map.of(
      "name", "Jonathan", 
      "title", "Wash"
    ));
    assertEquals("Hi Jonathan, your task Wash!", result);
  }

  @Test
  void missingPlaceholderLeftAsIs() {
    String result = renderer.render("Hi {{name}}!", Map.of());
    assertEquals("Hi {{name}}!", result);
  }

  @Test
  void extraVariablesIgnored() {
    String result = renderer.render("Hi {{name}}!", Map.of("name", "Jonathan", "email", "test@example.com"));
    assertEquals("Hi Jonathan!", result);
  }

  @Test
  void emptyTemplateReturnsEmpty() {
    String result = renderer.render("", Map.of("name", "Jonathan"));
    assertEquals("", result);
  }

  @Test
  void noPlaceholdersReturnsTemplateUnchanged() {
    String result = renderer.render("No placeholders here.", Map.of("name", "Jonathan"));
    assertEquals("No placeholders here.", result);
  }
}
