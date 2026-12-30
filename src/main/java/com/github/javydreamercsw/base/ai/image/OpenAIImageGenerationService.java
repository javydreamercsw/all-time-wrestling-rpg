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
package com.github.javydreamercsw.base.ai.image;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javydreamercsw.base.ai.AIServiceException;
import com.github.javydreamercsw.base.ai.service.AiSettingsService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Image generation service using OpenAI. */
@Service
@RequiredArgsConstructor
@Slf4j
@Profile("!test & !e2e")
public class OpenAIImageGenerationService implements ImageGenerationService {

  private final AiSettingsService aiSettings;
  private final ObjectMapper objectMapper = new ObjectMapper();
  private HttpClient httpClient;

  @Override
  public String generateImage(@NonNull final ImageRequest request) {
    if (!isAvailable()) {
      throw new AIServiceException(
          503, "Service Unavailable", getProviderName(), "OpenAI image service is not available.");
    }

    try {
      log.info("Generating image with OpenAI. Prompt: {}", request.getPrompt());

      HttpClient client = getHttpClient(aiSettings.getAiTimeout());

      String model =
          request.getModel() != null ? request.getModel() : aiSettings.getOpenAIImageModel();

      Map<String, Object> requestBodyMap =
          Map.of(
              "prompt", request.getPrompt(),
              "size", request.getSize(),
              "n", request.getN(),
              "model", model,
              "response_format", request.getResponseFormat());

      String requestBody = objectMapper.writeValueAsString(requestBodyMap);

      HttpRequest httpRequest =
          HttpRequest.newBuilder()
              .uri(URI.create("https://api.openai.com/v1/images/generations"))
              .header("Content-Type", "application/json")
              .header("Authorization", "Bearer " + aiSettings.getOpenAIApiKey())
              .timeout(Duration.ofSeconds(aiSettings.getAiTimeout()))
              .POST(HttpRequest.BodyPublishers.ofString(requestBody))
              .build();

      HttpResponse<String> response =
          client.send(httpRequest, HttpResponse.BodyHandlers.ofString());

      if (response.statusCode() == 200) {
        return extractImageFromResponse(response.body(), request.getResponseFormat());
      }

      throw new AIServiceException(
          response.statusCode(),
          "API Error",
          getProviderName(),
          "Failed to generate image: " + response.body());

    } catch (AIServiceException e) {
      throw e;
    } catch (Exception e) {
      log.error("Error generating image with OpenAI", e);
      throw new AIServiceException(
          500, "Internal Server Error", getProviderName(), "Error during image generation", e);
    }
  }

  protected HttpClient getHttpClient(final int timeoutSeconds) {
    if (httpClient == null) {
      httpClient =
          HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(timeoutSeconds)).build();
    }
    return httpClient;
  }

  @Override
  public String getProviderName() {
    return "OpenAI";
  }

  @Override
  public boolean isAvailable() {
    return aiSettings.isOpenAIEnabled() && !aiSettings.getOpenAIApiKey().isEmpty();
  }

  @SuppressWarnings("unchecked")
  private String extractImageFromResponse(final String responseBody, final String format)
      throws Exception {
    Map<String, Object> responseMap =
        objectMapper.readValue(responseBody, new TypeReference<Map<String, Object>>() {});
    List<Map<String, Object>> data = (List<Map<String, Object>>) responseMap.get("data");
    if (data != null && !data.isEmpty()) {
      Map<String, Object> firstImage = data.get(0);
      if ("b64_json".equalsIgnoreCase(format)) {
        return (String) firstImage.get("b64_json");
      } else {
        return (String) firstImage.get("url");
      }
    }
    throw new RuntimeException("No image data found in response");
  }
}
