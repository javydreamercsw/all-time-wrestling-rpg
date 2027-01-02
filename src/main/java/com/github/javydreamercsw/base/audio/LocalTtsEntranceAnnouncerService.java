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
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Calls a local Kokoro-compatible TTS HTTP endpoint to generate entrance announcements. When ffmpeg
 * is on PATH, adds arena PA reverb/EQ and mixes in a crowd track. Active only when {@code
 * AI_ENTRANCE_TTS_BASE_URL} is configured. Degrades gracefully when unavailable.
 */
@Service
@Primary
@Slf4j
public class LocalTtsEntranceAnnouncerService implements EntranceAnnouncerService {

  static final String DEFAULT_CROWD_TRACK = "crowd-01-strong-rhythmic.mp3";
  private static final String CROWD_RESOURCE_PREFIX = "static/audio/crowd/";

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
    String text = buildAnnouncerText(wrestlerName, city);
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      HttpEntity<Map<String, String>> request =
          new HttpEntity<>(Map.of("model", "kokoro", "input", text, "voice", voice), headers);
      byte[] rawAudio =
          restTemplate.postForObject(baseUrl + "/v1/audio/speech", request, byte[].class);
      if (rawAudio == null) {
        return Optional.empty();
      }
      return Optional.of(postProcess(rawAudio));
    } catch (RestClientException e) {
      log.warn("TTS announcement failed for '{}': {}", wrestlerName, e.getMessage());
      return Optional.empty();
    }
  }

  @Override
  public Optional<byte[]> generateFromText(final String text) {
    return generateFromText(text, null);
  }

  @Override
  public Optional<byte[]> generateFromText(final String text, final String voice) {
    if (!isAvailable()) {
      return Optional.empty();
    }
    String baseUrl = aiSettingsService.getEntranceTtsBaseUrl();
    String resolvedVoice =
        (voice != null && !voice.isBlank()) ? voice : aiSettingsService.getEntranceTtsVoice();
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      HttpEntity<Map<String, String>> request =
          new HttpEntity<>(
              Map.of("model", "kokoro", "input", text, "voice", resolvedVoice), headers);
      byte[] rawAudio =
          restTemplate.postForObject(baseUrl + "/v1/audio/speech", request, byte[].class);
      if (rawAudio == null) {
        return Optional.empty();
      }
      return Optional.of(postProcess(rawAudio));
    } catch (RestClientException e) {
      log.warn("TTS announcement failed: {}", e.getMessage());
      return Optional.empty();
    }
  }

  /** Announcement text with CAPS emphasis and ellipsis pauses for arena pacing. */
  private static String buildAnnouncerText(final String name, final String city) {
    String displayName = name != null ? name.toUpperCase() : "UNKNOWN";
    if (city != null && !city.isBlank()) {
      return String.format("Introducing FIRST... from %s... %s!", city, displayName);
    }
    return String.format("Introducing FIRST... %s!", displayName);
  }

  /**
   * Applies arena PA reverb/EQ and mixes in a crowd track via ffmpeg. Falls back to raw bytes if
   * ffmpeg is not available or post-processing fails.
   */
  private byte[] postProcess(final byte[] rawTts) {
    if (!ffmpegAvailable()) {
      return rawTts;
    }
    Path ttsFile = null;
    Path crowdFile = null;
    Path outFile = null;
    try {
      ttsFile = Files.createTempFile("atw-tts-", ".mp3");
      Files.write(ttsFile, rawTts);

      crowdFile = extractCrowdResource();
      outFile = Files.createTempFile("atw-entrance-", ".mp3");

      String crowdPath = crowdFile != null ? crowdFile.toAbsolutePath().toString() : null;
      boolean hasCrowd = crowdPath != null;

      ProcessBuilder pb;
      if (hasCrowd) {
        pb =
            new ProcessBuilder(
                "ffmpeg",
                "-y",
                "-i",
                ttsFile.toAbsolutePath().toString(),
                "-stream_loop",
                "-1",
                "-i",
                crowdPath,
                "-filter_complex",
                "[0]aecho=0.7:0.6:80|160:0.25|0.15,"
                    + "highpass=f=180,lowpass=f=4000,"
                    + "equalizer=f=1200:width_type=h:width=800:g=4,"
                    + "acompressor=threshold=-20dB:ratio=3:attack=5:release=50,"
                    + "volume=3.0[tts];"
                    + "[1]atrim=duration="
                    + getTtsDuration(ttsFile)
                    + ",volume=0.4[crowd];"
                    + "[tts][crowd]amix=inputs=2:duration=first[out]",
                "-map",
                "[out]",
                outFile.toAbsolutePath().toString());
      } else {
        pb =
            new ProcessBuilder(
                "ffmpeg",
                "-y",
                "-i",
                ttsFile.toAbsolutePath().toString(),
                "-af",
                "aecho=0.7:0.6:80|160:0.25|0.15,"
                    + "highpass=f=180,lowpass=f=4000,"
                    + "equalizer=f=1200:width_type=h:width=800:g=4,"
                    + "acompressor=threshold=-20dB:ratio=3:attack=5:release=50,"
                    + "volume=3.0",
                outFile.toAbsolutePath().toString());
      }

      pb.redirectErrorStream(true);
      Process proc = pb.start();
      int exit = proc.waitFor();
      if (exit != 0) {
        log.warn("ffmpeg post-processing exited with code {}, using raw TTS", exit);
        return rawTts;
      }
      return Files.readAllBytes(outFile);
    } catch (Exception e) {
      log.warn("ffmpeg post-processing failed, using raw TTS: {}", e.getMessage());
      return rawTts;
    } finally {
      deleteSilently(ttsFile);
      deleteSilently(crowdFile);
      deleteSilently(outFile);
    }
  }

  private static boolean ffmpegAvailable() {
    try {
      Process p = new ProcessBuilder("ffmpeg", "-version").start();
      p.waitFor();
      return p.exitValue() == 0;
    } catch (Exception e) {
      return false;
    }
  }

  /** Extracts the crowd track from classpath to a temp file for ffmpeg access. */
  private static Path extractCrowdResource() {
    try {
      ClassPathResource res =
          new ClassPathResource(
              CROWD_RESOURCE_PREFIX + DEFAULT_CROWD_TRACK,
              LocalTtsEntranceAnnouncerService.class.getClassLoader());
      if (!res.exists()) {
        log.warn("Crowd track resource not found: {}", DEFAULT_CROWD_TRACK);
        return null;
      }
      Path tmp = Files.createTempFile("atw-crowd-", ".mp3");
      try (InputStream in = res.getInputStream()) {
        Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
      }
      return tmp;
    } catch (IOException e) {
      log.warn("Could not extract crowd track: {}", e.getMessage());
      return null;
    }
  }

  private static double getTtsDuration(final Path mp3) {
    try {
      Process p =
          new ProcessBuilder(
                  "ffprobe",
                  "-v",
                  "quiet",
                  "-show_entries",
                  "format=duration",
                  "-of",
                  "csv=p=0",
                  mp3.toAbsolutePath().toString())
              .start();
      String out = new String(p.getInputStream().readAllBytes()).trim();
      p.waitFor();
      return Double.parseDouble(out);
    } catch (Exception e) {
      return 30.0;
    }
  }

  private static void deleteSilently(final Path path) {
    if (path != null) {
      try {
        Files.deleteIfExists(path);
      } catch (IOException ignored) {
      }
    }
  }
}
