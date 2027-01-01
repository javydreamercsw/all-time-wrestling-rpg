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

import jakarta.annotation.PreDestroy;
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
 * Detects whether Docker is installed, checks whether the Kokoro FastAPI TTS container is running,
 * and starts/stops it on demand. Mirrors the shape of {@code OllamaInstallService} so the UI can
 * present a consistent "install guide → run → validate" flow for both local AI providers.
 *
 * <p>{@link #runProcess} and {@link #getOsName} are package-private seams for test overrides — no
 * real Docker processes are spawned in unit tests.
 */
@Service
@Slf4j
public class KokoroInstallService {

  public static final String CONTAINER_NAME = "kokoro-fastapi";
  public static final String CONTAINER_IMAGE = "ghcr.io/remsky/kokoro-fastapi-cpu:latest";
  public static final String DEFAULT_PORT = "8880";

  /** Result of a Docker operation. */
  public record ContainerResult(boolean success, String output) {}

  /** Result of a raw process execution. */
  public record ProcessResult(int exitCode, String output) {}

  private final ExecutorService executor = Executors.newCachedThreadPool();

  @PreDestroy
  void shutdown() {
    executor.shutdownNow();
  }

  /** Returns {@code true} if the Docker CLI responds successfully to {@code docker --version}. */
  public boolean isDockerInstalled() {
    try {
      ProcessResult result = runProcess(List.of("docker", "--version"), 5);
      return result.exitCode() == 0;
    } catch (Exception e) {
      log.debug("Docker binary check failed", e);
      return false;
    }
  }

  /**
   * Returns {@code true} if a running container named {@value #CONTAINER_NAME} is found via {@code
   * docker ps}.
   */
  public boolean isKokoroRunning() {
    try {
      ProcessResult result =
          runProcess(
              List.of(
                  "docker", "ps", "--filter", "name=" + CONTAINER_NAME, "--format", "{{.Names}}"),
              5);
      return result.exitCode() == 0 && !result.output().isBlank();
    } catch (Exception e) {
      log.debug("Kokoro container check failed", e);
      return false;
    }
  }

  /**
   * Starts the Kokoro container asynchronously. Attempts {@code docker start} first to reuse a
   * stopped container; falls back to {@code docker run} if none exists.
   *
   * <p>On success, the container binds port {@value #DEFAULT_PORT} on localhost.
   */
  public CompletableFuture<ContainerResult> startKokoro() {
    return CompletableFuture.supplyAsync(
        () -> {
          try {
            ProcessResult start = runProcess(List.of("docker", "start", CONTAINER_NAME), 30);
            if (start.exitCode() == 0) {
              return new ContainerResult(
                  true, "Started existing " + CONTAINER_NAME + " container.");
            }
            ProcessResult run =
                runProcess(
                    List.of(
                        "docker",
                        "run",
                        "-d",
                        "--name",
                        CONTAINER_NAME,
                        "-p",
                        DEFAULT_PORT + ":" + DEFAULT_PORT,
                        CONTAINER_IMAGE),
                    60);
            return new ContainerResult(run.exitCode() == 0, run.output().trim());
          } catch (Exception e) {
            log.debug("Kokoro start failed", e);
            return new ContainerResult(
                false, e.getMessage() != null ? e.getMessage() : "Unknown error");
          }
        },
        executor);
  }

  /** Stops the {@value #CONTAINER_NAME} container asynchronously. */
  public CompletableFuture<ContainerResult> stopKokoro() {
    return CompletableFuture.supplyAsync(
        () -> {
          try {
            ProcessResult result = runProcess(List.of("docker", "stop", CONTAINER_NAME), 30);
            return new ContainerResult(result.exitCode() == 0, result.output().trim());
          } catch (Exception e) {
            log.debug("Kokoro stop failed", e);
            return new ContainerResult(
                false, e.getMessage() != null ? e.getMessage() : "Unknown error");
          }
        },
        executor);
  }

  /** Returns Docker + Kokoro setup instructions appropriate for the current OS. */
  public String getPlatformSetupInstructions() {
    String os = getOsName().toLowerCase();
    String dockerInstall;
    if (os.contains("mac")) {
      dockerInstall =
          "Install Docker Desktop:\n"
              + "  Download from docker.com/products/docker-desktop and install it.";
    } else if (os.contains("win")) {
      dockerInstall =
          "Install Docker Desktop:\n"
              + "  Download Docker Desktop from docker.com/products/docker-desktop"
              + " and run the installer.";
    } else {
      dockerInstall = "Install Docker Engine:\n" + "  curl -fsSL https://get.docker.com | sh";
    }
    return dockerInstall
        + "\n\nOnce Docker is running, use the Start button above or run manually:\n"
        + "  docker run -d --name "
        + CONTAINER_NAME
        + " -p "
        + DEFAULT_PORT
        + ":"
        + DEFAULT_PORT
        + " "
        + CONTAINER_IMAGE;
  }

  /**
   * Runs the given command. If {@code timeoutSeconds > 0} the process is killed after that many
   * seconds; {@code 0} means wait indefinitely. Output is drained concurrently to prevent
   * pipe-buffer deadlock.
   */
  ProcessResult runProcess(final List<String> cmd, final int timeoutSeconds)
      throws IOException, InterruptedException {
    ProcessBuilder pb = new ProcessBuilder(cmd);
    pb.redirectErrorStream(true);
    Process process = pb.start();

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
}
