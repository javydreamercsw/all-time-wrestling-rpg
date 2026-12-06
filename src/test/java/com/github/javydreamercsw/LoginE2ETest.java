/*
* Copyright (C) 2025 Software Consulting Dreams LLC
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
package com.github.javydreamercsw;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class LoginE2ETest extends AbstractE2ETest {

  @Test
  public void testSuccessfulLogin() {
    // The setup method in AbstractE2ETest already logs in.
    // This test will log out and log back in to verify.
    logout();
    login("admin", "admin123");

    // Verify redirection to the main view
    waitForVaadinElement(driver, By.tagName("vaadin-app-layout"));
    String currentUrl = Objects.requireNonNull(driver.getCurrentUrl());
    assertTrue(currentUrl.contains(getContextPath() + "/"), currentUrl);
  }

  @Test
  public void testFailedLogin() {
    logout();
    navigateTo("login");

    WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));
    WebElement loginFormHost =
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("vaadinLoginFormWrapper")));

    WebElement usernameField = loginFormHost.findElement(By.id("vaadinLoginUsername"));
    usernameField.sendKeys("invalid");

    WebElement passwordField = loginFormHost.findElement(By.id("vaadinLoginPassword"));
    passwordField.sendKeys("invalid");

    WebElement signInButton =
        loginFormHost.findElement(By.cssSelector("vaadin-button[slot='submit']"));
    clickElement(signInButton);
    // Wait for Spring Security's failed-login redirect before asserting the URL
    new WebDriverWait(driver, Duration.ofSeconds(30))
        .until(
            d ->
                Objects.requireNonNull(d.getCurrentUrl())
                    .endsWith(getContextPath() + "/login?error"));
    assertTrue(
        Objects.requireNonNull(driver.getCurrentUrl()).endsWith(getContextPath() + "/login?error"),
        driver.getCurrentUrl());
  }

  @Test
  public void testLogout() { // The user is already logged in by the setup method.
    logout();

    // Verify redirection to the login view
    waitForVaadinElement(driver, By.id("vaadinLoginFormWrapper"));
    assertTrue(Objects.requireNonNull(driver.getCurrentUrl()).contains("/login"));
  }

  @Test
  public void testRememberMeIssuesCookieAndSurvivesBrowserRestart() {
    logout();
    navigateTo("login");

    // Tick the remember-me checkbox (light-DOM child of the login form, no shadow boundary)
    WebElement rememberMeCheckbox = waitForVaadinElement(driver, By.id("remember-me-checkbox"));
    clickElement(rememberMeCheckbox);

    WebElement loginFormHost = waitForVaadinElement(driver, By.id("vaadinLoginFormWrapper"));
    WebElement usernameField = loginFormHost.findElement(By.id("vaadinLoginUsername"));
    usernameField.sendKeys("admin");
    WebElement passwordField = loginFormHost.findElement(By.id("vaadinLoginPassword"));
    passwordField.sendKeys("admin123");
    WebElement signInButton =
        loginFormHost.findElement(By.cssSelector("vaadin-button[slot='submit']"));
    clickElement(signInButton);

    // Login must succeed
    waitForVaadinElement(driver, By.id("logout-button"));

    // The remember-me cookie must have been issued with ~7 days of validity
    Cookie rememberMe = driver.manage().getCookieNamed("remember-me");
    assertNotNull(rememberMe, "remember-me cookie must be issued when the box is checked");
    long validitySeconds = (rememberMe.getExpiry().getTime() - System.currentTimeMillis()) / 1000;
    assertTrue(
        validitySeconds > 6 * 24 * 3600,
        "remember-me cookie must be valid for ~7 days, got " + validitySeconds + "s");

    // Simulate a browser restart: the session cookie dies, the persistent remember-me
    // cookie survives. Reopening the app must auto-authenticate from the cookie alone.
    driver.manage().deleteCookieNamed("JSESSIONID");
    driver.get("http://localhost:" + serverPort + getContextPath() + "/");

    waitForVaadinElement(driver, By.id("logout-button"));
    String currentUrl = Objects.requireNonNull(driver.getCurrentUrl());
    assertFalse(
        currentUrl.contains("/login"),
        "auto-login via the remember-me cookie must not land on the login page");
  }

  @Test
  public void testRememberMeUncheckedIssuesNoCookie() {
    logout();
    navigateTo("login");

    // Leave the remember-me checkbox unticked
    WebElement loginFormHost = waitForVaadinElement(driver, By.id("vaadinLoginFormWrapper"));
    loginFormHost.findElement(By.id("vaadinLoginUsername")).sendKeys("admin");
    loginFormHost.findElement(By.id("vaadinLoginPassword")).sendKeys("admin123");
    WebElement signInButton =
        loginFormHost.findElement(By.cssSelector("vaadin-button[slot='submit']"));
    clickElement(signInButton);

    waitForVaadinElement(driver, By.id("logout-button"));

    assertNull(
        driver.manage().getCookieNamed("remember-me"),
        "no remember-me cookie must be issued when the box is left unchecked");
  }
}
