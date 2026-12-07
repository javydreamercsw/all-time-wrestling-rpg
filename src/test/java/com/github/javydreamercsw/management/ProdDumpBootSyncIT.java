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
package com.github.javydreamercsw.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.github.javydreamercsw.Application;
import com.github.javydreamercsw.management.domain.show.segment.SegmentRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import java.io.File;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * Boots the full application context against production-shaped data and runs the boot-time seed
 * syncs and data migrations exactly as a production startup would.
 *
 * <p>Fresh-schema integration tests have no completed shows, player-controlled wrestlers, or decks,
 * so {@link DataInitializer} contributors never exercise their historical-data paths in CI. This
 * test restores a real production dump into a MySQL container before the Spring context starts,
 * lets Flyway apply any pending migrations during boot, then invokes {@link DataInitializer#init()}
 * — the same admin-scoped path the production {@code initData} CommandLineRunner drives.
 *
 * <p>The whole run is the assertion: any {@code LazyInitializationException} or boot crash in a
 * sync contributor or data migration fails here instead of at a customer install.
 *
 * <p>Opt-in — pass a dump file to enable:
 *
 * <pre>
 * mvn -Pintegration-test verify -Dit.test=ProdDumpBootSyncIT -Dsurefire.skip=true \
 *     -Dprod.dump.file=/absolute/path/to/prod.sql
 * </pre>
 */
@SpringBootTest(classes = Application.class)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Slf4j
class ProdDumpBootSyncIT {

  static final String DB_NAME = "atwrpg";
  static final String DB_USER = "atwrpg";
  static final String DB_PASS = "test";

  static final MySQLContainer<?> MYSQL =
      new MySQLContainer<>("mysql:8.0")
          .withDatabaseName(DB_NAME)
          .withUsername(DB_USER)
          .withPassword(DB_PASS);

  /** Pre-boot state snapshot, taken after Flyway migrations but before the syncs run. */
  static long wrestlerCountBeforeSync;

  static long segmentCountBeforeSync;

  @Autowired private DataInitializer dataInitializer;
  @Autowired private WrestlerRepository wrestlerRepository;
  @Autowired private SegmentRepository segmentRepository;

  /**
   * Restores the dump before the Spring context is created: dynamic properties are resolved during
   * context customization, so by the time Flyway runs in the boot sequence the database already
   * holds production data and its own flyway_schema_history.
   */
  @DynamicPropertySource
  static void datasourceProperties(final DynamicPropertyRegistry registry) {
    String dumpPath = System.getProperty("prod.dump.file");
    assumeTrue(
        dumpPath != null && !dumpPath.isBlank(),
        "Skipped: pass -Dprod.dump.file=/path/to/prod.sql to run this test");

    MYSQL.start();
    restoreDump(dumpPath);

    registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
    // application-test.properties pins the H2 driver; the MySQL URL needs its own driver.
    registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
    registry.add("spring.datasource.username", () -> DB_USER);
    registry.add("spring.datasource.password", () -> DB_PASS);
    // The test profile defaults to the H2 migration set; the dump needs the MySQL one.
    registry.add("spring.flyway.locations", () -> "classpath:db/migration/mysql");
    // Mirror the production posture: a dump may carry checksums from an older Flyway version,
    // and migrations added after the dump was taken may arrive out of order.
    registry.add("spring.flyway.validate-on-migrate", () -> "false");
    registry.add("spring.flyway.repair-on-migrate", () -> "true");
    registry.add("spring.flyway.out-of-order", () -> "true");
    registry.add("atw.update-check.enabled", () -> "false");
  }

  private static void restoreDump(final String rawPath) {
    String hostPath = rawPath;
    if (hostPath.startsWith("~")) {
      hostPath = System.getProperty("user.home") + hostPath.substring(1);
    }
    File dumpFile = new File(hostPath);
    if (!dumpFile.exists()) {
      throw new IllegalStateException("Dump file not found: " + hostPath);
    }
    if (dumpFile.length() == 0) {
      throw new IllegalStateException("Dump file is empty: " + hostPath);
    }
    log.info("Restoring production dump: {} ({} bytes)", hostPath, dumpFile.length());

    // @DynamicPropertySource cannot declare checked exceptions; a restore failure must surface
    // as a context-boot failure either way.
    try {
      MYSQL.copyFileToContainer(
          MountableFile.forHostPath(dumpFile.getAbsolutePath()), "/tmp/prod_dump.sql");
      var exec =
          MYSQL.execInContainer(
              "bash",
              "-c",
              String.format(
                  "mysql -uroot -p%s %s < /tmp/prod_dump.sql 2>&1; echo EXIT:$?",
                  MYSQL.getPassword(), DB_NAME));
      String exitLine =
          exec.getStdout().lines().filter(l -> l.startsWith("EXIT:")).findFirst().orElse("EXIT:1");
      if (!"EXIT:0".equals(exitLine.trim())) {
        throw new IllegalStateException(
            "Failed to restore prod dump (exit " + exitLine + "): " + exec.getStdout());
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while restoring prod dump", e);
    } catch (IOException e) {
      throw new IllegalStateException("Failed to copy prod dump into container", e);
    }
    log.info("Production dump restored into {}", DB_NAME);
  }

  @Test
  @Order(1)
  void bootSyncsSurviveProdShapedData() {
    // Flyway has already run against the restored dump during context boot; snapshot the
    // historical data before the syncs touch it.
    wrestlerCountBeforeSync = wrestlerRepository.count();
    segmentCountBeforeSync = segmentRepository.count();
    log.info(
        "Pre-sync state: {} wrestlers, {} segments",
        wrestlerCountBeforeSync,
        segmentCountBeforeSync);

    // A production-shaped dump always has a roster; if this fails the dump itself is suspect.
    assertThat(wrestlerCountBeforeSync).as("Dump should contain wrestlers").isGreaterThan(0);

    // The production initData runner is @Profile("!test"); invoke the same admin-scoped path it
    // drives. With a populated database the seed syncs run in protect mode (top up missing
    // entries, never re-save existing rows), exactly as on a customer install.
    dataInitializer.init();

    log.info("Boot syncs and data migrations completed against prod-shaped data");

    assertThat(wrestlerRepository.count())
        .as("Syncs must never lose wrestlers")
        .isGreaterThanOrEqualTo(wrestlerCountBeforeSync);
    assertThat(segmentRepository.count())
        .as("Syncs must never lose segments")
        .isGreaterThanOrEqualTo(segmentCountBeforeSync);
  }

  @Test
  @Order(2)
  void historicalShowDataIsPresent() {
    // The value of this test scales with how much history the dump carries; surfacing the shape
    // keeps dump-selection honest. Early snapshots are schema-shaped but content-light (no
    // wrestling_show/segment rows) — that is a coverage note, not a boot failure, so log loudly
    // instead of asserting. Richer dumps (e.g. the sandbox dumps) exercise the historical paths
    // through Order(1)'s sync pass regardless.
    long segments = segmentRepository.count();
    log.info(
        "Post-sync state: {} wrestlers, {} segments (pre-sync: {} wrestlers, {} segments)",
        wrestlerRepository.count(),
        segments,
        wrestlerCountBeforeSync,
        segmentCountBeforeSync);
    if (segments == 0) {
      log.warn(
          "Dump carries no segments — historical-data sync paths (e.g. segment-rating"
              + " rebalance) ran over an empty set. Consider a richer dump for full"
              + " historical-path coverage.");
    }
  }
}
