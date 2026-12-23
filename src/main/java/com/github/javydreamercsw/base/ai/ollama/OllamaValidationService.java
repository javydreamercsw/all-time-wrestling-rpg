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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javydreamercsw.base.ai.service.AiSettingsService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Connectivity check for the configured local Ollama server, backing the AI Settings panel's
 * validate button. Resolution mirrors {@link OllamaSegmentNarrationService} exactly (env var first,
 * then game setting) so what the button validates is what the runtime would use.
 *
 * <p>Pings {@code GET /api/tags} — the lightweight, unauthenticated model-list endpoint — with a
 * short timeout, and reports reachability plus whether the configured model is actually pulled.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OllamaValidationService {

  private final AiSettingsService aiSettingsService;

  private ObjectMapper objectMapper = new ObjectMapper();

  /** Result of a validate attempt — never throws; callers render {@link #message()} directly. */
  public record ValidationResult(boolean reachable, String effectiveBaseUrl, String message) {}

  /**
   * Pings the effective base URL (env var wins over game setting, mirroring the runtime) and checks
   * the configured model against the server's pulled-model list.
   */
  public ValidationResult validate() {
    String env = System.getenv("OLLAMA_BASE_URL");
    String url =
        env != null && !env.isBlank() ? env.trim() : aiSettingsService.getOllamaBaseUrl().trim();

    if (url == null || url.isBlank()) {
      return new ValidationResult(
          false,
          null,
          "Ollama is not configured: OLLAMA_BASE_URL is unset and no AI_OLLAMA_BASE_URL setting is"
              + " saved. Enter a base URL and save it first.");
    }

    String normalized = url.replaceAll("/$", "");
    try {
      HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
      HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create(normalized + "/api/tags"))
              .timeout(Duration.ofSeconds(5))
              .GET()
              .build();
      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

      if (response.statusCode() != 200) {
        return new ValidationResult(
            false,
            normalized,
            "Ollama at " + normalized + " responded with HTTP " + response.statusCode());
      }

      String model = model();
      boolean modelPulled = modelPulled(response.body(), model);
      if (modelPulled) {
        return new ValidationResult(
            true,
            normalized,
            "Ollama reachable at " + normalized + " — model '" + model + "' is pulled and ready.");
      }
      return new ValidationResult(
          true,
          normalized,
          "Ollama reachable at "
              + normalized
              + ", but model '"
              + model
              + "' is not pulled. Run: ollama pull "
              + model);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return new ValidationResult(false, normalized, "Validation interrupted.");
    } catch (Exception e) {
      log.debug("Ollama validation ping failed for {}", normalized, e);
      return new ValidationResult(
          false, normalized, "Could not reach Ollama at " + normalized + ": " + e.getMessage());
    }
  }

  /** Effective model name — env var first, then setting, then the runtime's default. */
  public String model() {
    String env = System.getenv("OLLAMA_MODEL");
    if (env != null && !env.isBlank()) {
      return env.trim();
    }
    String setting = aiSettingsService.getOllamaModel();
    return setting != null && !setting.isBlank() ? setting.trim() : "llama3.2:1b";
  }

  private boolean modelPulled(final String tagsBody, final String model) {
    try {
      JsonNode models = objectMapper.readTree(tagsBody).path("models");
      if (models.isMissingNode() || !models.isArray()) {
        return false;
      }
      for (JsonNode m : models) {
        if (model.equalsIgnoreCase(m.path("name").asText())) {
          return true;
        }
      }
      return false;
    } catch (Exception e) {
      log.debug("Failed to parse /api/tags response", e);
      return false;
    }
  }
}
