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

import jakarta.annotation.PreDestroy;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Detects whether the Ollama binary is installed, provides OS-appropriate installation
 * instructions, and pulls a configured model asynchronously.
 *
 * <p>{@link #runProcess}, {@link #getOsName}, and {@link #localAppDataPath} are package-private
 * seams for test-subclass override — no real processes are spawned in unit tests.
 */
@Service
@Slf4j
public class OllamaInstallService {

  /** Result of a process execution. */
  public record ProcessResult(int exitCode, String output) {}

  /** Result of an {@code ollama pull} invocation. */
  public record PullResult(boolean success, String output) {}

  private final ExecutorService executor = Executors.newCachedThreadPool();

  @PreDestroy
  void shutdown() {
    executor.shutdownNow();
  }

  /**
   * Returns {@code true} if the {@code ollama} binary is reachable. On Windows, also falls back to
   * checking the default installer path when the binary is not on PATH.
   */
  public boolean isOllamaInstalled() {
    try {
      ProcessResult result = runProcess(List.of("ollama", "--version"), 5);
      if (result.exitCode() == 0) {
        return true;
      }
      if (getOsName().startsWith("Windows")) {
        String appData = localAppDataPath();
        if (appData != null) {
          File exe =
              new File(
                  appData
                      + File.separator
                      + "Programs"
                      + File.separator
                      + "Ollama"
                      + File.separator
                      + "ollama.exe");
          return exe.exists();
        }
      }
      return false;
    } catch (Exception e) {
      log.debug("Ollama binary check failed", e);
      return false;
    }
  }

  /** Returns OS-specific installation instructions as plain text. */
  public String getPlatformInstallInstructions() {
    String os = getOsName().toLowerCase();
    if (os.contains("mac")) {
      return "Option 1 — Homebrew (recommended):\n"
          + "  brew install ollama\n\n"
          + "Option 2 — Official macOS installer:\n"
          + "  Download the .pkg from the Ollama website and run it.";
    }
    if (os.contains("win")) {
      return "Windows installer:\n"
          + "  Download OllamaSetup.exe from the Ollama website and run it.\n"
          + "  The installer adds ollama to your PATH automatically.";
    }
    return "Linux one-liner:\n"
        + "  curl -fsSL https://ollama.com/install.sh | sh\n\n"
        + "After installation, start the server with: ollama serve";
  }

  /**
   * Pulls {@code model} by running {@code ollama pull <model>} asynchronously. Returns a completed
   * future immediately if the model name is blank.
   */
  public CompletableFuture<PullResult> pullModel(final String model) {
    if (model == null || model.isBlank()) {
      return CompletableFuture.completedFuture(new PullResult(false, "No model configured"));
    }
    return CompletableFuture.supplyAsync(
        () -> {
          try {
            ProcessResult result = runProcess(List.of("ollama", "pull", model), 0);
            return new PullResult(result.exitCode() == 0, result.output());
          } catch (Exception e) {
            log.debug("ollama pull failed for model {}", model, e);
            return new PullResult(false, e.getMessage() != null ? e.getMessage() : "Unknown error");
          }
        },
        executor);
  }

  /**
   * Runs the given command. If {@code timeoutSeconds > 0} the process is killed after that many
   * seconds; {@code 0} means wait indefinitely. Output is drained concurrently to prevent
   * pipe-buffer deadlock on long-running commands.
   */
  ProcessResult runProcess(final List<String> cmd, final int timeoutSeconds)
      throws IOException, InterruptedException {
    ProcessBuilder pb = new ProcessBuilder(cmd);
    pb.redirectErrorStream(true);
    Process process = pb.start();

    // Drain stdout in a daemon thread — prevents OS pipe-buffer deadlock during long pulls.
    StringBuilder output = new StringBuilder();
    Thread reader =
        new Thread(() -> {
          try (InputStream is = process.getInputStream()) {
            output.append(new String(is.readAllBytes(), StandardCharsets.UTF_8));
          } catch (IOException e) {
            log.debug("Failed to read process output", e);
          }
        });
    reader.setDaemon(true);
    reader.start();

    if (timeoutSeconds > 0) {
      boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
      if (!finished) {
        process.destroyForcibly();
      }
    } else {
      process.waitFor();
    }

    reader.join(5_000);
    return new ProcessResult(process.exitValue(), output.toString());
  }

  /** Returns {@code System.getProperty("os.name")} — override in tests. */
  String getOsName() {
    return System.getProperty("os.name");
  }

  /** Returns {@code System.getenv("LOCALAPPDATA")} — override in tests. */
  String localAppDataPath() {
    return System.getenv("LOCALAPPDATA");
  }
}
