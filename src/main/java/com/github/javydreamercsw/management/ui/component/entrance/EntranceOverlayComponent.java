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

import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import java.util.List;

/**
 * Full-screen entrance overlay shown before a match starts, cycling through each participant. Calls
 * {@code onComplete} when all entrances have been shown or skipped.
 */
public class EntranceOverlayComponent extends Dialog {

  private final List<Wrestler> participants;
  private final Runnable onComplete;
  private int currentIndex = 0;

  private final H2 wrestlerName;
  private final Paragraph wrestlerDetails;
  private final Button skipBtn;

  public EntranceOverlayComponent(final List<Wrestler> participants, final Runnable onComplete) {
    this.participants = List.copyOf(participants);
    this.onComplete = onComplete;

    if (this.participants.isEmpty()) {
      onComplete.run();
      // Field assignments required by Java — values are never displayed
      wrestlerName = new H2();
      wrestlerDetails = new Paragraph();
      skipBtn = new Button();
      return;
    }

    setModal(true);
    setDraggable(false);
    setResizable(false);
    setCloseOnEsc(false);
    setCloseOnOutsideClick(false);
    setWidth("100%");
    setMaxWidth("600px");

    wrestlerName = new H2();
    wrestlerName.setId("entrance-wrestler-name");

    wrestlerDetails = new Paragraph();
    wrestlerDetails.setId("entrance-wrestler-details");

    skipBtn = new Button("Skip");
    skipBtn.setId("entrance-skip");
    skipBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    skipBtn.addClickListener(e -> advance());

    VerticalLayout content = new VerticalLayout(wrestlerName, wrestlerDetails, skipBtn);
    content.setAlignItems(FlexComponent.Alignment.CENTER);
    content.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
    add(content);

    showWrestler(0);
    open();
  }

  private void showWrestler(final int index) {
    Wrestler w = participants.get(index);
    wrestlerName.setText(w.getName() != null ? w.getName() : "");
    wrestlerDetails.setText("Making their way to the ring…");
  }

  private void advance() {
    currentIndex++;
    if (currentIndex >= participants.size()) {
      close();
      onComplete.run();
    } else {
      showWrestler(currentIndex);
    }
  }
}
