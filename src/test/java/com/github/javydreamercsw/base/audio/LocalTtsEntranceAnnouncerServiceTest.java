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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.ai.service.AiSettingsService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LocalTtsEntranceAnnouncerServiceTest {

  private AiSettingsService aiSettingsService;
  private LocalTtsEntranceAnnouncerService service;

  @BeforeEach
  void setUp() {
    aiSettingsService = mock(AiSettingsService.class);
    service = new LocalTtsEntranceAnnouncerService(aiSettingsService);
  }

  @Test
  void isAvailable_whenUrlConfigured_returnsTrue() {
    when(aiSettingsService.getEntranceTtsBaseUrl()).thenReturn("http://localhost:8880");
    assertTrue(service.isAvailable());
  }

  @Test
  void isAvailable_whenUrlEmpty_returnsFalse() {
    when(aiSettingsService.getEntranceTtsBaseUrl()).thenReturn("");
    assertFalse(service.isAvailable());
  }

  @Test
  void generateAnnouncement_whenUnavailable_returnsEmpty() {
    when(aiSettingsService.getEntranceTtsBaseUrl()).thenReturn("");
    Optional<byte[]> result = service.generateAnnouncement("John Cena", "Icon", "West Newbury");
    assertFalse(result.isPresent());
  }
}
