/*
* Copyright (C) 2026 Software Consulting Dreams LLC
*
* This program is free software: you can redistribute it and/or modify
* it under the terms of the GNU General Public License as published by
* the Free Software Foundation, either version 3 of the License, or
* (at your option) any later version.
*
* This program is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
* GNU General Public License for more details.
*
* You should have received a copy of the GNU General Public License
* along with this program.  If not, see <www.gnu.org>.
*/
package com.github.javydreamercsw.base.ai.ollama;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.javydreamercsw.base.ai.service.AiSettingsService;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/** Unit tests for {@link OllamaValidationService} — no real Ollama server required. */
class OllamaValidationServiceTest {

  private AiSettingsService settings;
  private OllamaValidationService service;
  private HttpServer server;

  @BeforeEach
  void setUp() {
    settings = Mockito.mock(AiSettingsService.class);
    service = new OllamaValidationService(settings);
  }

  @AfterEach
  void tearDown() {
    if (server != null) {
      server.stop(0);
      server = null;
    }
  }

  private String startServer(String body, int status) throws IOException {
    server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
    server.createContext(
        "/api/tags",
        exchange -> {
          byte[] payload = body.getBytes();
          exchange.sendResponseHeaders(status, payload.length);
          try (OutputStream os = exchange.getResponseBody()) {
            os.write(payload);
          }
        });
    server.start();
    return "http://localhost:" + server.getAddress().getPort();
  }

  @Test
  void validate_unconfigured_reportsNotConfigured() {
    Mockito.when(settings.getOllamaBaseUrl()).thenReturn("");

    OllamaValidationService.ValidationResult result = service.validate();

    assertFalse(result.reachable());
    assertEquals(null, result.effectiveBaseUrl());
    assertTrue(result.message().contains("not configured"));
  }

  @Test
  void validate_reachableWithModelPulled_reportsReady() throws IOException {
    String url = startServer("{\"models\":[{\"name\":\"llama3.2:1b\"}]}", 200);
    Mockito.when(settings.getOllamaBaseUrl()).thenReturn(url);

    OllamaValidationService.ValidationResult result = service.validate();

    assertTrue(result.reachable());
    assertEquals(url, result.effectiveBaseUrl());
    assertTrue(result.message().contains("pulled and ready"));
  }

  @Test
  void validate_reachableWithoutModel_reportsPullCommand() throws IOException {
    String url = startServer("{\"models\":[{\"name\":\"other-model\"}]}", 200);
    Mockito.when(settings.getOllamaBaseUrl()).thenReturn(url);

    OllamaValidationService.ValidationResult result = service.validate();

    assertTrue(result.reachable());
    assertTrue(result.message().contains("ollama pull"));
  }

  @Test
  void validate_serverError_reportsHttpError() throws IOException {
    String url = startServer("{}", 500);
    Mockito.when(settings.getOllamaBaseUrl()).thenReturn(url);

    OllamaValidationService.ValidationResult result = service.validate();

    assertFalse(result.reachable());
    assertTrue(result.message().contains("500"));
  }

  @Test
  void validate_unreachableHost_reportsCouldNotReach() {
    Mockito.when(settings.getOllamaBaseUrl()).thenReturn("http://localhost:1");

    OllamaValidationService.ValidationResult result = service.validate();

    assertFalse(result.reachable());
    assertTrue(result.message().contains("Could not reach"));
  }
}
