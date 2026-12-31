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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.javydreamercsw.base.config.StorageProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AudioStorageServiceTest {

  @TempDir Path tmpDir;

  private AudioStorageService service;

  @BeforeEach
  void setUp() {
    StorageProperties props = new StorageProperties();
    props.setAudioDir(tmpDir.toString());
    service = new AudioStorageService(props);
  }

  @Test
  void saveAudio_mp3_returnsSavedFilename() throws IOException {
    byte[] bytes = new byte[] {(byte) 0xFF, (byte) 0xFB, 0x00};

    String result = service.saveAudio(bytes, "audio/mpeg", "theme.mp3");

    assertThat(result).startsWith("audio/themes/");
    assertThat(result).endsWith(".mp3");
    Path saved = tmpDir.resolve(result.substring("audio/themes/".length()));
    assertThat(Files.exists(saved)).isTrue();
  }

  @Test
  void saveAudio_rejectedMimeType_throwsIllegalArgument() {
    assertThatThrownBy(() -> service.saveAudio(new byte[0], "audio/mp4", "bad.mp4"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void saveAudio_oversizedFile_throwsIllegalArgument() {
    byte[] tooBig = new byte[16 * 1024 * 1024];
    assertThatThrownBy(() -> service.saveAudio(tooBig, "audio/mpeg", "big.mp3"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void deleteAudio_existingFile_deletesFile() throws IOException {
    String filename = service.saveAudio(new byte[] {0x00}, "audio/wav", "x.wav");
    String justName = filename.substring("audio/themes/".length());

    service.deleteAudio(justName);

    assertThat(Files.exists(tmpDir.resolve(justName))).isFalse();
  }
}
