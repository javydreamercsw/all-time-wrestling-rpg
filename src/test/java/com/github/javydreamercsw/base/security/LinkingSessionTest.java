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
package com.github.javydreamercsw.base.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

/**
 * Pins the marker semantics the linking security rests on: one-shot consumption, session scoping (a
 * marker armed in session A never leaks into session B), type safety (a forged or corrupt attribute
 * is treated as absent), and null-session tolerance.
 */
class LinkingSessionTest {

  private LinkingSession linkingSession;

  @BeforeEach
  void setup() {
    linkingSession = new LinkingSession();
  }

  @Test
  @DisplayName("Armed marker yields the account id on consume")
  void armedMarkerConsumesToAccountId() {
    MockHttpSession session = new MockHttpSession();

    linkingSession.beginLinking(session, 42L);

    assertEquals(Optional.of(42L), linkingSession.consumeIfLinking(session));
  }

  @Test
  @DisplayName("Consumption is one-shot: the second consume is empty")
  void consumeIsOneShot() {
    MockHttpSession session = new MockHttpSession();
    linkingSession.beginLinking(session, 42L);

    linkingSession.consumeIfLinking(session);

    assertEquals(Optional.empty(), linkingSession.consumeIfLinking(session));
  }

  @Test
  @DisplayName("Unarmed session consumes to empty — the normal-login path")
  void unarmedSessionIsEmpty() {
    assertEquals(Optional.empty(), linkingSession.consumeIfLinking(new MockHttpSession()));
  }

  @Test
  @DisplayName("Markers are session-scoped: session B never sees session A's marker")
  void markersDoNotLeakAcrossSessions() {
    MockHttpSession armed = new MockHttpSession();
    MockHttpSession other = new MockHttpSession();
    linkingSession.beginLinking(armed, 42L);

    assertEquals(Optional.empty(), linkingSession.consumeIfLinking(other));
    assertEquals(Optional.of(42L), linkingSession.consumeIfLinking(armed));
  }

  @Test
  @DisplayName("A corrupt (non-Long) attribute is treated as absent, not a bind id")
  void corruptAttributeIsIgnored() {
    MockHttpSession session = new MockHttpSession();
    session.setAttribute(LinkingSession.MARKER_ATTRIBUTE, "not-a-long");

    assertEquals(Optional.empty(), linkingSession.consumeIfLinking(session));
  }

  @Test
  @DisplayName("Null session (outside request scope) is tolerated as empty")
  void nullSessionIsEmpty() {
    assertEquals(Optional.empty(), linkingSession.consumeIfLinking((HttpSession) null));
  }

  @Test
  @DisplayName("A consumed corrupt attribute is also removed (no retry-with-garbage)")
  void corruptAttributeIsCleared() {
    MockHttpSession session = new MockHttpSession();
    session.setAttribute(LinkingSession.MARKER_ATTRIBUTE, "garbage");

    linkingSession.consumeIfLinking(session);

    assertTrue(session.getAttribute(LinkingSession.MARKER_ATTRIBUTE) == null);
  }
}
