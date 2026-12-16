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
package com.github.javydreamercsw.management.ui.view.show;

import com.github.javydreamercsw.management.service.show.ShowService;
import com.vaadin.flow.component.ModalityMode;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.listbox.ListBox;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.theme.lumo.LumoUtility;

/**
 * Pre-flight dialog for show adjudication (ATW-v0vh): lists what will be narrated, winnerless
 * warnings, and — new — segments involving player-controlled wrestlers, which are excluded by
 * default. The user must explicitly choose Include to adjudicate them.
 *
 * <p>A custom {@link Dialog} rather than {@code ConfirmDialog}: the Exclude/Include choice needs a
 * radio group plus a conditionally disabled confirm button, which ConfirmDialog's fixed-height
 * content flex area makes fragile (see the ListBox overflow workaround this replaces).
 */
public class AdjudicationPreFlightDialog extends Dialog {

  /** Callbacks into the owning view. */
  public interface Callbacks {
    /** Confirmed — start adjudication with the chosen player-segment handling. */
    void onConfirm(boolean includePlayerSegments);

    /** Cancelled — re-enable the trigger button. */
    void onCancel();
  }

  private final Button confirmButton = new Button("Adjudicate");
  private final Div content = new Div();
  private final Callbacks callbacks;
  private boolean includePlayerSegments = false;

  public AdjudicationPreFlightDialog(
      ShowService.AdjudicationPreFlight preFlight, Callbacks callbacks) {
    this.callbacks = callbacks;
    setHeaderTitle("Adjudicate Show");
    setModality(ModalityMode.STRICT);
    setCloseOnEsc(false);
    setCloseOnOutsideClick(false);

    buildContent(preFlight);

    // "Adjudicate Anyway" (error-toned) only for non-player missing-winner segments — player
    // segments are excluded by default, so their missing winner is not an active problem on open.
    confirmButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    confirmButton.setId("adjudicate-confirm-btn");
    if (!preFlight.missingWinnerWarnings().isEmpty()) {
      confirmButton.setText("Adjudicate Anyway");
      confirmButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
    }
    confirmButton.addClickListener(e -> {
      close();
      callbacks.onConfirm(includePlayerSegments);
    });
    Button cancelButton =
        new Button(
            "Go Back",
            e -> {
              close();
              callbacks.onCancel();
            });
    cancelButton.setId("adjudicate-cancel-btn");
    getFooter().add(cancelButton, confirmButton);
  }

  private void buildContent(ShowService.AdjudicationPreFlight preFlight) {
    // Plain Div flow (not VerticalLayout): a fixed-height dialog content slot makes
    // a VerticalLayout child collapse and its items overlap (same ConfirmDialog lesson).
    if (!preFlight.toNarrate().isEmpty() && preFlight.narrationProviderAvailable()) {
      Paragraph narrateIntro =
          new Paragraph(
              "AI narration will be generated for "
                  + preFlight.toNarrate().size()
                  + " segment(s) before adjudication:");
      narrateIntro.addClassNames(LumoUtility.TextColor.SECONDARY);
      content.add(narrateIntro);
      ListBox<String> narrateList = new ListBox<>();
      narrateList.setItems(preFlight.toNarrate());
      narrateList.setMaxHeight("220px");
      narrateList.getElement().getStyle().set("overflowY", "auto");
      content.add(narrateList);
    } else if (!preFlight.toNarrate().isEmpty()) {
      // No provider: say what actually happens instead of promising narration (ATW-ktta).
      Paragraph noProviderNote =
          new Paragraph(
              "No AI narration provider is configured. "
                  + preFlight.toNarrate().size()
                  + " segment(s) will be adjudicated with their booked descriptions.");
      noProviderNote.addClassNames(LumoUtility.TextColor.SECONDARY);
      content.add(noProviderNote);
    }
    if (!preFlight.missingWinnerWarnings().isEmpty()) {
      Paragraph warningIntro =
          new Paragraph("These segments have no winner selected — they will be recorded as draws:");
      warningIntro.addClassNames(LumoUtility.TextColor.ERROR);
      content.add(warningIntro);
      ListBox<String> warningList = new ListBox<>();
      warningList.setItems(preFlight.missingWinnerWarnings());
      warningList.setMaxHeight("220px");
      warningList.getElement().getStyle().set("overflowY", "auto");
      content.add(warningList);
    }
    if (!preFlight.playerSegments().isEmpty()) {
      Paragraph playerIntro =
          new Paragraph(
              preFlight.playerSegments().size()
                  + " segment(s) involve player-controlled wrestlers. These are excluded by default"
                  + " so their outcomes remain the player's story to tell:");
      playerIntro.addClassNames(LumoUtility.TextColor.BODY);
      content.add(playerIntro);
      ListBox<String> playerList = new ListBox<>();
      playerList.setItems(preFlight.playerSegments());
      playerList.setMaxHeight("160px");
      playerList.getElement().getStyle().set("overflowY", "auto");
      content.add(playerList);

      // Shown only when the user switches to Include — player segments are excluded by default.
      Div playerWarningSection = new Div();
      playerWarningSection.setId("player-warning-section");
      playerWarningSection.setVisible(false);
      if (!preFlight.playerMissingWinnerWarnings().isEmpty()) {
        Paragraph playerWarnIntro =
            new Paragraph(
                "These player segments have no winner selected — if included, they will be draws:");
        playerWarnIntro.addClassNames(LumoUtility.TextColor.ERROR);
        ListBox<String> playerWarnList = new ListBox<>();
        playerWarnList.setItems(preFlight.playerMissingWinnerWarnings());
        playerWarnList.setMaxHeight("120px");
        playerWarnList.getElement().getStyle().set("overflowY", "auto");
        playerWarningSection.add(playerWarnIntro, playerWarnList);
      }

      RadioButtonGroup<String> includeChoice = new RadioButtonGroup<>();
      includeChoice.setId("player-segment-choice");
      includeChoice.setItems("Exclude (default)", "Include (their outcomes count)");
      includeChoice.setValue("Exclude (default)");
      Div nothingLeftWarning = new Div();
      nothingLeftWarning.setVisible(false);
      boolean nothingLeftWithoutPlayers =
          preFlight.pendingSegmentCount() == preFlight.playerSegments().size();
      boolean hasNonPlayerWarnings = !preFlight.missingWinnerWarnings().isEmpty();
      boolean hasPlayerWarnings = !preFlight.playerMissingWinnerWarnings().isEmpty();

      // Apply initial Exclude state immediately so the button is correct before the first click.
      if (nothingLeftWithoutPlayers) {
        nothingLeftWarning.setText(
            "Nothing to adjudicate — every pending segment involves player wrestlers.");
        nothingLeftWarning.addClassNames(LumoUtility.TextColor.ERROR);
        nothingLeftWarning.setVisible(true);
        confirmButton.setEnabled(false);
      }

      includeChoice.addValueChangeListener(
          e -> {
            includePlayerSegments = "Include (their outcomes count)".equals(e.getValue());
            if (includePlayerSegments) {
              nothingLeftWarning.setVisible(false);
              confirmButton.setEnabled(true);
              playerWarningSection.setVisible(hasPlayerWarnings);
              if (hasPlayerWarnings || hasNonPlayerWarnings) {
                confirmButton.setText("Adjudicate Anyway");
                confirmButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
              }
            } else {
              playerWarningSection.setVisible(false);
              if (nothingLeftWithoutPlayers) {
                nothingLeftWarning.setVisible(true);
                confirmButton.setEnabled(false);
              } else {
                nothingLeftWarning.setVisible(false);
                confirmButton.setEnabled(true);
              }
              // Restore button to base state (non-player warnings still drive "Anyway").
              if (hasNonPlayerWarnings) {
                confirmButton.setText("Adjudicate Anyway");
                confirmButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
              } else {
                confirmButton.setText("Adjudicate");
                confirmButton.removeThemeVariants(ButtonVariant.LUMO_ERROR);
              }
            }
          });
      content.add(includeChoice, nothingLeftWarning, playerWarningSection);
    }
    add(content);
  }
}
