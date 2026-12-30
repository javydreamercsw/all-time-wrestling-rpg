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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import com.github.javydreamercsw.base.ai.ollama.OllamaInstallService.ProcessResult;
import com.github.javydreamercsw.base.ai.ollama.OllamaInstallService.PullResult;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import org.junit.jupiter.api.Test;

class OllamaInstallServiceTest {

  /** Test-double that overrides all I/O seams so no real processes are spawned. */
  static class StubInstallService extends OllamaInstallService {
    private final ProcessResult stub;

    @Getter(AccessLevel.PACKAGE)
    private final String osName;

    private final String localAppData;

    StubInstallService(ProcessResult stub, String osName) {
      this(stub, osName, null);
    }

    StubInstallService(ProcessResult stub, String osName, String localAppData) {
      this.stub = stub;
      this.osName = osName;
      this.localAppData = localAppData;
    }

    @Override
    ProcessResult runProcess(List<String> cmd, int timeoutSeconds) {
      return stub;
    }

    @Override
    String localAppDataPath() {
      return localAppData != null ? localAppData : super.localAppDataPath();
    }
  }

  // ── isOllamaInstalled ──────────────────────────────────────────────────────

  @Test
  void isInstalled_returnsTrueWhenVersionExitsZero() {
    var svc = new StubInstallService(new ProcessResult(0, "ollama version 0.5.1"), "Linux");
    assertThat(svc.isOllamaInstalled()).isTrue();
  }

  @Test
  void isInstalled_returnsFalseWhenVersionExitsNonZero() {
    var svc = new StubInstallService(new ProcessResult(1, "not found"), "Linux");
    assertThat(svc.isOllamaInstalled()).isFalse();
  }

  @Test
  void isInstalled_returnsTrueWhenWindowsPathExists() throws IOException {
    Path tmpDir = Files.createTempDirectory("ollama-test");
    Path exeDir = tmpDir.resolve("Programs").resolve("Ollama");
    Files.createDirectories(exeDir);
    File exe = exeDir.resolve("ollama.exe").toFile();
    exe.createNewFile();

    var svc =
        new StubInstallService(new ProcessResult(1, "not found"), "Windows 10", tmpDir.toString());
    assertThat(svc.isOllamaInstalled()).isTrue();

    // cleanup
    exe.delete();
    exeDir.toFile().delete();
    exeDir.getParent().toFile().delete();
    tmpDir.toFile().delete();
  }

  @Test
  void isInstalled_returnsWithin5Seconds() {
    var svc = new StubInstallService(new ProcessResult(0, "ollama version 0.5.1"), "Linux");
    assertTimeout(Duration.ofMillis(500), svc::isOllamaInstalled);
  }

  // ── getPlatformInstallInstructions ─────────────────────────────────────────

  @Test
  void instructions_returnsMacText_whenMacOs() {
    var svc = new StubInstallService(new ProcessResult(1, ""), "Mac OS X");
    assertThat(svc.getPlatformInstallInstructions()).containsIgnoringCase("brew");
  }

  @Test
  void instructions_returnsWindowsText_whenWindows() {
    var svc = new StubInstallService(new ProcessResult(1, ""), "Windows 10");
    assertThat(svc.getPlatformInstallInstructions()).containsIgnoringCase("windows");
  }

  @Test
  void instructions_returnsLinuxText_whenLinux() {
    var svc = new StubInstallService(new ProcessResult(1, ""), "Linux");
    assertThat(svc.getPlatformInstallInstructions()).contains("install.sh");
  }

  // ── pullModel ──────────────────────────────────────────────────────────────

  @Test
  void pullModel_returnsFailure_whenModelBlank() throws Exception {
    var svc = new StubInstallService(new ProcessResult(0, ""), "Linux");
    PullResult result = svc.pullModel("").get();
    assertThat(result.success()).isFalse();
    assertThat(result.output()).contains("No model configured");
  }

  @Test
  void pullModel_returnsFailure_whenModelNull() throws Exception {
    var svc = new StubInstallService(new ProcessResult(0, ""), "Linux");
    PullResult result = svc.pullModel(null).get();
    assertThat(result.success()).isFalse();
    assertThat(result.output()).contains("No model configured");
  }

  @Test
  void pullModel_returnsSuccess_whenProcessExitsZero() throws Exception {
    var svc = new StubInstallService(new ProcessResult(0, "pulling manifest\n...done"), "Linux");
    PullResult result = svc.pullModel("llama3.2:1b").get();
    assertThat(result.success()).isTrue();
    assertThat(result.output()).contains("done");
  }

  @Test
  void pullModel_returnsFailure_whenProcessExitsNonZero() throws Exception {
    var svc = new StubInstallService(new ProcessResult(1, "error: model not found"), "Linux");
    PullResult result = svc.pullModel("bad:tag").get();
    assertThat(result.success()).isFalse();
    assertThat(result.output()).isEqualTo("error: model not found");
  }
}
