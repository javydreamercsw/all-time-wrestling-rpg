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

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ThemePresetRegistryTest {

  private ThemePresetRegistry registry;

  @BeforeEach
  void setUp() throws Exception {
    registry = new ThemePresetRegistry(new ObjectMapper());
    registry.loadManifest();
  }

  @Test
  void getAll_returnsAllManifestEntries() {
    List<ThemeAudioPreset> all = registry.getAll();
    assertThat(all).hasSize(2);
  }

  @Test
  void findByKey_knownKey_returnsPreset() {
    Optional<ThemeAudioPreset> result = registry.findByKey("rock-anthem-01");
    assertThat(result).isPresent();
    assertThat(result.get().style()).isEqualTo(ThemeStyle.ROCK);
  }

  @Test
  void findByKey_unknownKey_returnsEmpty() {
    assertThat(registry.findByKey("does-not-exist")).isEmpty();
  }
}
