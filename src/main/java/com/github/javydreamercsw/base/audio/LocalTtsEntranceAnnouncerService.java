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
package com.github.javydreamercsw.base.audio;

import com.github.javydreamercsw.base.ai.service.AiSettingsService;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Calls a local Kokoro/Piper-compatible TTS HTTP endpoint to generate entrance announcements.
 * Active only when {@code AI_ENTRANCE_TTS_BASE_URL} is configured.
 */
@Service
@Slf4j
public class LocalTtsEntranceAnnouncerService implements EntranceAnnouncerService {

  private final AiSettingsService aiSettingsService;
  private final RestTemplate restTemplate;

  @Autowired
  public LocalTtsEntranceAnnouncerService(final AiSettingsService aiSettingsService) {
    this(aiSettingsService, new RestTemplate());
  }

  LocalTtsEntranceAnnouncerService(
      final AiSettingsService aiSettingsService, final RestTemplate restTemplate) {
    this.aiSettingsService = aiSettingsService;
    this.restTemplate = restTemplate;
  }

  @Override
  public boolean isAvailable() {
    return !aiSettingsService.getEntranceTtsBaseUrl().isBlank();
  }

  @Override
  public Optional<byte[]> generateAnnouncement(
      final String wrestlerName, final String tier, final String city) {
    if (!isAvailable()) {
      return Optional.empty();
    }
    String baseUrl = aiSettingsService.getEntranceTtsBaseUrl();
    String voice = aiSettingsService.getEntranceTtsVoice();
    String text = String.format("Now making his way to the ring, from %s… %s!", city, wrestlerName);
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      HttpEntity<Map<String, String>> request =
          new HttpEntity<>(Map.of("model", "kokoro", "input", text, "voice", voice), headers);
      byte[] audio =
          restTemplate.postForObject(baseUrl + "/v1/audio/speech", request, byte[].class);
      return Optional.ofNullable(audio);
    } catch (RestClientException e) {
      log.warn("TTS announcement failed for '{}': {}", wrestlerName, e.getMessage());
      return Optional.empty();
    }
  }
}
