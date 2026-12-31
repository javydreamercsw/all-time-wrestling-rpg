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

import com.github.javydreamercsw.base.config.StorageProperties;
import com.vaadin.flow.server.StreamResource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** Service for storing uploaded wrestler theme audio files locally. */
@Service
@Slf4j
public class AudioStorageService {

  public static final String PUBLIC_PATH = "audio/themes/";
  private static final int MAX_BYTES = 15 * 1024 * 1024;
  private static final Set<String> ALLOWED_TYPES = Set.of("audio/mpeg", "audio/ogg", "audio/wav");
  private static final Map<String, String> EXTENSION_MAP =
      Map.of("audio/mpeg", ".mp3", "audio/ogg", ".ogg", "audio/wav", ".wav");

  private final StorageProperties storageProperties;

  @Autowired
  public AudioStorageService(final StorageProperties storageProperties) {
    this.storageProperties = storageProperties;
  }

  /**
   * Saves an audio file uploaded by the user.
   *
   * @param data raw bytes of the audio file
   * @param mimeType MIME type (must be audio/mpeg, audio/ogg, or audio/wav)
   * @param originalFilename original file name (used only for logging)
   * @return the public path string (e.g. "audio/themes/uuid.mp3")
   * @throws IllegalArgumentException if the MIME type is not allowed or file exceeds 15 MB
   * @throws IOException if writing to disk fails
   */
  public String saveAudio(final byte[] data, final String mimeType, final String originalFilename)
      throws IOException {
    if (!ALLOWED_TYPES.contains(mimeType)) {
      throw new IllegalArgumentException(
          "Unsupported audio MIME type: " + mimeType + ". Allowed: " + ALLOWED_TYPES);
    }
    if (data.length > MAX_BYTES) {
      throw new IllegalArgumentException(
          "Audio file exceeds 15 MB limit (" + data.length + " bytes)");
    }

    String extension = EXTENSION_MAP.get(mimeType);
    String filename = UUID.randomUUID() + extension;
    Path dest = storageProperties.getResolvedAudioDir().resolve(filename);
    Files.write(dest, data);
    log.info("Saved theme audio '{}' as {}", originalFilename, dest);
    return PUBLIC_PATH + filename;
  }

  /**
   * Deletes a previously saved audio file.
   *
   * @param filename bare filename (without the PUBLIC_PATH prefix)
   * @throws IOException if deletion fails for a reason other than the file not existing
   */
  public void deleteAudio(final String filename) throws IOException {
    Path target = storageProperties.getResolvedAudioDir().resolve(filename);
    Files.deleteIfExists(target);
    log.info("Deleted theme audio: {}", target);
  }

  /**
   * Returns a Vaadin StreamResource for serving the audio file to the browser.
   *
   * @param filename bare filename (without the PUBLIC_PATH prefix)
   * @return a StreamResource backed by the file
   */
  public StreamResource resolveStreamResource(final String filename) {
    Path target = storageProperties.getResolvedAudioDir().resolve(filename);
    return new StreamResource(
        filename,
        () -> {
          try {
            return Files.newInputStream(target);
          } catch (IOException e) {
            log.warn("Could not open audio stream for {}", filename, e);
            return null;
          }
        });
  }
}
