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
package com.github.javydreamercsw.management.ui.component;

import com.github.javydreamercsw.base.ai.SegmentNarrationService.Move;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.MoveSet;
import com.github.javydreamercsw.management.domain.npc.Npc;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerDTO;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.customfield.CustomField;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A reusable form field that wraps a {@link TextArea} with a contextual toolbar for injecting
 * wrestler names, move names, and NPC names from a segment's participant list.
 *
 * <p>Drop-in replacement for {@link TextArea} in generation-feedback / match-notes fields.
 * Implements {@link CustomField}{@literal <String>} so {@code getValue()}, {@code setValue()},
 * {@code isEmpty()}, and Vaadin Binder integration all work transparently.
 *
 * <p>The toolbar hides automatically when both {@code participants} and {@code npcs} are empty.
 *
 * <p><b>Limitation (V1):</b> The NPC list reflects the construction-time snapshot. Dynamic changes
 * to NPC combo-box selections in the host dialog are not propagated automatically.
 */
public class GenerationFeedbackEditor extends CustomField<String> {

  private final TextArea textArea;

  // Package-private for tests
  final ComboBox<WrestlerDTO> wrestlerPicker;
  final ComboBox<Move> movePicker;
  final Button insertNameButton;
  final Button insertMoveButton;
  final ComboBox<Npc> npcPicker;
  final Button insertNpcNameButton;
  final VerticalLayout toolbar;

  // Tracks which moves belong to each category so the label generator can prefix them.
  private Set<Move> finisherMoves = new HashSet<>();
  private Set<Move> trademarkMoves = new HashSet<>();

  public GenerationFeedbackEditor(
      final String label, final List<WrestlerDTO> participants, final List<Npc> npcs) {
    setLabel(label);

    textArea = new TextArea();
    textArea.setWidthFull();
    textArea.addValueChangeListener(e -> updateValue());

    // Initialize buttons before pickers so the listener lambdas can reference them safely.
    insertNameButton = new Button("+ Name");
    insertNameButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
    insertNameButton.setEnabled(false);

    insertMoveButton = new Button("+ Move");
    insertMoveButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
    insertMoveButton.setEnabled(false);

    insertNpcNameButton = new Button("+ NPC Name");
    insertNpcNameButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
    insertNpcNameButton.setEnabled(false);

    wrestlerPicker = new ComboBox<>("Wrestler");
    wrestlerPicker.setItemLabelGenerator(WrestlerDTO::getName);
    wrestlerPicker.setItems(participants);
    wrestlerPicker.setWidth("160px");
    wrestlerPicker.addValueChangeListener(e -> {
      insertNameButton.setEnabled(e.getValue() != null);
      repopulateMovePicker(e.getValue());
    });

    movePicker = new ComboBox<>("Move");
    movePicker.setItemLabelGenerator(this::moveLabelFor);
    movePicker.setWidth("200px");
    movePicker.addValueChangeListener(e -> insertMoveButton.setEnabled(e.getValue() != null));

    npcPicker = new ComboBox<>("NPC");
    npcPicker.setItemLabelGenerator(npc -> npc.getNpcType() + ": " + npc.getName());
    npcPicker.setItems(npcs);
    npcPicker.setWidth("200px");
    npcPicker.addValueChangeListener(e -> insertNpcNameButton.setEnabled(e.getValue() != null));

    insertNameButton.addClickListener(e -> {
      if (wrestlerPicker.getValue() != null) {
        insertTextAtCursor(wrestlerPicker.getValue().getName());
      }
    });
    insertMoveButton.addClickListener(e -> {
      if (movePicker.getValue() != null) {
        insertTextAtCursor(movePicker.getValue().getName());
      }
    });
    insertNpcNameButton.addClickListener(e -> {
      if (npcPicker.getValue() != null) {
        insertTextAtCursor(npcPicker.getValue().getName());
      }
    });

    HorizontalLayout wrestlerRow =
        new HorizontalLayout(wrestlerPicker, insertNameButton, movePicker, insertMoveButton);
    wrestlerRow.setAlignItems(Alignment.BASELINE);
    wrestlerRow.setVisible(!participants.isEmpty());

    HorizontalLayout npcRow = new HorizontalLayout(npcPicker, insertNpcNameButton);
    npcRow.setAlignItems(Alignment.BASELINE);
    npcRow.setVisible(!npcs.isEmpty());

    toolbar = new VerticalLayout(wrestlerRow, npcRow);
    toolbar.setPadding(false);
    toolbar.setSpacing(false);
    toolbar.setVisible(!participants.isEmpty() || !npcs.isEmpty());

    VerticalLayout root = new VerticalLayout(toolbar, textArea);
    root.setPadding(false);
    root.setSpacing(false);
    root.setWidthFull();
    add(root);
    setWidthFull();
  }

  @Override
  protected String generateModelValue() {
    return textArea.getValue();
  }

  @Override
  protected void setPresentationValue(final String value) {
    textArea.setValue(value == null ? "" : value);
  }

  /** Always returns the TextArea's current text; never returns {@code null}. */
  @Override
  public String getValue() {
    String v = textArea.getValue();
    return v == null ? "" : v;
  }

  @Override
  public String getEmptyValue() {
    return "";
  }

  /** Delegates placeholder to the inner TextArea. */
  public void setPlaceholder(final String placeholder) {
    textArea.setPlaceholder(placeholder);
  }

  private void repopulateMovePicker(final WrestlerDTO wrestler) {
    finisherMoves = new HashSet<>();
    trademarkMoves = new HashSet<>();
    movePicker.clear();
    insertMoveButton.setEnabled(false);

    if (wrestler == null) {
      movePicker.setItems(List.of());
      return;
    }

    MoveSet ms = wrestler.getMoveSet();
    List<Move> allMoves = new ArrayList<>();

    if (ms != null) {
      if (ms.getFinishers() != null) {
        finisherMoves.addAll(ms.getFinishers());
        allMoves.addAll(ms.getFinishers());
      }
      if (ms.getTrademarks() != null) {
        trademarkMoves.addAll(ms.getTrademarks());
        allMoves.addAll(ms.getTrademarks());
      }
      if (ms.getCommonMoves() != null) {
        allMoves.addAll(ms.getCommonMoves());
      }
    }

    movePicker.setItems(allMoves);
  }

  private String moveLabelFor(final Move move) {
    if (finisherMoves.contains(move)) {
      return "⚡ " + move.getName();
    } else if (trademarkMoves.contains(move)) {
      return "★ " + move.getName();
    }
    return "  " + move.getName();
  }

  /**
   * Inserts {@code text} at the cursor position inside the shadow-DOM {@code <textarea>}. Falls
   * back to appending at the end when no cursor position is available (field not yet focused). Adds
   * a space separator when needed and fires {@code value-changed} so Vaadin picks up the new value.
   */
  private void insertTextAtCursor(final String text) {
    textArea
        .getElement()
        .executeJs(
            """
            const ta = this.inputElement
                       ?? this.shadowRoot?.querySelector('textarea');
            if (!ta) return;
            const pos = ta.selectionStart ?? ta.value.length;
            const end = ta.selectionEnd ?? pos;
            const before = ta.value.substring(0, pos);
            const after = ta.value.substring(end);
            const sep = (before.length > 0
                         && !before.endsWith(' ')
                         && !before.endsWith('\\n')) ? ' ' : '';
            const newVal = before + sep + $0 + ' ' + after.trimStart();
            ta.value = newVal;
            this.value = newVal;
            this.dispatchEvent(new CustomEvent('value-changed', {
              bubbles: true,
              composed: true,
              detail: { value: newVal }
            }));
            ta.selectionStart = ta.selectionEnd = pos + sep.length + $0.length + 1;
            ta.focus();
            """,
            text);
  }
}
