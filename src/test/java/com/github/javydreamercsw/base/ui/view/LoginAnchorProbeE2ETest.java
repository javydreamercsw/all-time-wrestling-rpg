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
package com.github.javydreamercsw.base.ui.view;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.javydreamercsw.AbstractE2ETest;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 * Browser-level probe for the IdP login anchor: karibu tests cannot exercise the URL resolution
 * layer, and the context-path regression (anchor href resolved against the server root, 404ing
 * under /atw-rpg) was only caught with a real browser.
 *
 * <p>The E2E profile runs without OAuth2 client registrations, so the config-absence flag is off
 * and the anchor correctly does not render — this pins the OFF state. The ON state's href
 * correctness is pinned by LoginViewTest (karibu, stubbed flag) plus the context-path prefix logic;
 * a browser-level ON-state probe would require real provider credentials (secret material) and
 * lives in the manual dev-verification checklist.
 */
@Slf4j
@Tag("e2e")
class LoginAnchorProbeE2ETest extends AbstractE2ETest {

  @Test
  void noGoogleAnchorWithoutProviderRegistration() {
    driver.get("http://localhost:" + serverPort + getContextPath() + "/login");
    waitForVaadinElement(driver, By.id("vaadinLoginFormWrapper"));

    // The test profile carries no OAuth2 registrations: the config-absence flag must keep
    // the login view free of any IdP anchor.
    boolean anchorPresent =
        driver.findElements(By.id("google-login-anchor")).stream()
            .anyMatch(WebElement::isDisplayed);
    assertThat(anchorPresent)
        .as(
            "Without a provider registration the login view must not render an IdP anchor"
                + " (config-absence flag off)")
        .isFalse();
  }
}
