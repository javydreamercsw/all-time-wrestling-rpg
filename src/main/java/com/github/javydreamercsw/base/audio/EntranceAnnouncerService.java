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

import java.util.Optional;

/** Generates a spoken entrance announcement audio clip for a wrestler. */
public interface EntranceAnnouncerService {

  /** Returns true if a TTS back-end is reachable and configured. */
  boolean isAvailable();

  /**
   * Generates a WAV/MP3 audio clip of the wrestler's entrance announcement.
   *
   * @return audio bytes, or empty when the service is unavailable or the call fails
   */
  Optional<byte[]> generateAnnouncement(String wrestlerName, String tier, String city);

  /**
   * Speaks arbitrary pre-built announcement text. Used when the overlay has already composed the
   * full paced/CAPS text so TTS speaks what the user sees.
   *
   * @return audio bytes, or empty when unavailable
   */
  default Optional<byte[]> generateFromText(String text) {
    return Optional.empty();
  }

  /**
   * Like {@link #generateFromText(String)} but uses {@code voice} instead of the system-configured
   * default. Pass {@code null} to fall back to the system default.
   *
   * @return audio bytes, or empty when unavailable
   */
  default Optional<byte[]> generateFromText(String text, String voice) {
    return generateFromText(text);
  }
}
