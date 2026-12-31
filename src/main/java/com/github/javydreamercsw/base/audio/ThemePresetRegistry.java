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

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Loads and exposes the bundled royalty-free entrance theme preset library at startup. */
@Component
@Slf4j
public class ThemePresetRegistry {

  private static final String MANIFEST_PATH = "static/audio/themes/presets/manifest.json";

  private final ObjectMapper objectMapper;
  private List<ThemeAudioPreset> presets = Collections.emptyList();

  @Autowired
  public ThemePresetRegistry(final ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @PostConstruct
  public void loadManifest() throws IOException {
    InputStream is = getClass().getClassLoader().getResourceAsStream(MANIFEST_PATH);
    if (is == null) {
      log.warn("Theme preset manifest not found at classpath:{}", MANIFEST_PATH);
      return;
    }
    presets =
        Collections.unmodifiableList(
            objectMapper.readValue(is, new TypeReference<List<ThemeAudioPreset>>() {}));
    log.info("Loaded {} theme audio presets", presets.size());
  }

  /** Returns all available presets. */
  public List<ThemeAudioPreset> getAll() {
    return presets;
  }

  /** Finds a preset by its unique key. */
  public Optional<ThemeAudioPreset> findByKey(final String key) {
    return presets.stream().filter(p -> p.key().equals(key)).findFirst();
  }
}
