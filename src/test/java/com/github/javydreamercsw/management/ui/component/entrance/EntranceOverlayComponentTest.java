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
package com.github.javydreamercsw.management.ui.component.entrance;

import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EntranceOverlayComponentTest {

  @BeforeEach
  void setUp() {
    MockVaadin.setup();
  }

  @AfterEach
  void tearDown() {
    MockVaadin.tearDown();
  }

  private static Wrestler wrestler(final String name) {
    Wrestler w = new Wrestler();
    w.setName(name);
    return w;
  }

  @Test
  void emptyList_firesOnCompleteImmediately() {
    AtomicBoolean called = new AtomicBoolean(false);
    EntranceOverlayComponent overlay =
        new EntranceOverlayComponent(
            List.of(), () -> called.set(true), null, null, null, null, null, null, null, null);
    assertTrue(called.get(), "onComplete should fire immediately for empty participant list");
    assertFalse(overlay.isOpened());
  }

  @Test
  void firstWrestler_nameShownInHeading() {
    EntranceOverlayComponent overlay =
        new EntranceOverlayComponent(
            List.of(List.of(wrestler("Stone Cold")), List.of(wrestler("The Rock"))),
            () -> {},
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    assertTrue(overlay.isOpened());
    H2 heading = _get(overlay, H2.class, spec -> spec.withId("entrance-wrestler-name"));
    assertEquals("Stone Cold", heading.getText());
  }

  @Test
  void skipOnLastWrestler_firesOnCompleteAndCloses() {
    AtomicBoolean called = new AtomicBoolean(false);
    EntranceOverlayComponent overlay =
        new EntranceOverlayComponent(
            List.of(List.of(wrestler("Mick Foley"))),
            () -> called.set(true),
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    assertTrue(overlay.isOpened());
    Button skip = _get(overlay, Button.class, spec -> spec.withId("entrance-skip"));
    skip.click();
    assertTrue(called.get(), "onComplete should fire after skipping the last wrestler");
    assertFalse(overlay.isOpened(), "dialog should close after last wrestler");
  }
}
