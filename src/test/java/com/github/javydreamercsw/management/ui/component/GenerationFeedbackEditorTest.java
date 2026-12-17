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

import static org.assertj.core.api.Assertions.assertThat;

import com.github.javydreamercsw.base.ai.SegmentNarrationService.Move;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.MoveSet;
import com.github.javydreamercsw.management.domain.npc.Npc;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerDTO;
import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GenerationFeedbackEditorTest {

  @BeforeEach
  void setUp() {
    MockVaadin.setup(new Routes());
  }

  @AfterEach
  void tearDown() {
    MockVaadin.tearDown();
  }

  @Test
  void emptyParticipants_toolbarIsHidden() {
    var editor = new GenerationFeedbackEditor("Feedback", List.of(), List.of());
    assertThat(editor.toolbar.isVisible()).isFalse();
  }

  @Test
  void withParticipants_toolbarIsVisible() {
    var wrestler = sampleWrestlerDTO("Eddie");
    var editor = new GenerationFeedbackEditor("Feedback", List.of(wrestler), List.of());
    assertThat(editor.toolbar.isVisible()).isTrue();
  }

  @Test
  void withNpcsOnly_toolbarIsVisible() {
    var npc = sampleNpc("Mike Chioda", "Referee");
    var editor = new GenerationFeedbackEditor("Feedback", List.of(), List.of(npc));
    assertThat(editor.toolbar.isVisible()).isTrue();
  }

  @Test
  void getValue_returnsTextAreaValue() {
    var editor = new GenerationFeedbackEditor("Feedback", List.of(), List.of());
    editor.setValue("hello");
    assertThat(editor.getValue()).isEqualTo("hello");
  }

  @Test
  void setValue_null_treatedAsEmpty() {
    var editor = new GenerationFeedbackEditor("Feedback", List.of(), List.of());
    editor.setValue(null);
    assertThat(editor.getValue()).isEqualTo("");
  }

  @Test
  void wrestlerPicker_listsOnlyParticipants() {
    var eddie = sampleWrestlerDTO("Eddie");
    var rey = sampleWrestlerDTO("Rey");
    var editor = new GenerationFeedbackEditor("Feedback", List.of(eddie, rey), List.of());
    assertThat(editor.wrestlerPicker.getListDataView().getItemCount()).isEqualTo(2);
  }

  @Test
  void movePicker_disabledWhenWrestlerHasNoMoves() {
    var wrestler = sampleWrestlerDTO("Eddie");
    var editor = new GenerationFeedbackEditor("Feedback", List.of(wrestler), List.of());
    editor.wrestlerPicker.setValue(wrestler);
    assertThat(editor.insertMoveButton.isEnabled()).isFalse();
  }

  @Test
  void movePicker_populatedFromFinishersThenTrademarksThenCommon() {
    var wrestler = sampleWrestlerDTOWithMoves();
    var editor = new GenerationFeedbackEditor("Feedback", List.of(wrestler), List.of());
    editor.wrestlerPicker.setValue(wrestler);
    var items = editor.movePicker.getListDataView().getItems().toList();
    assertThat(items).hasSize(3);
    assertThat(items.get(0).getName()).isEqualTo("Frog Splash");
    assertThat(items.get(1).getName()).isEqualTo("Three Amigos");
    assertThat(items.get(2).getName()).isEqualTo("Dropkick");
  }

  @Test
  void npcPicker_listsOnlyProvidedNpcs() {
    var ref = sampleNpc("Mike Chioda", "Referee");
    var editor = new GenerationFeedbackEditor("Feedback", List.of(), List.of(ref));
    assertThat(editor.npcPicker.getListDataView().getItemCount()).isEqualTo(1);
    assertThat(editor.toolbar.isVisible()).isTrue();
  }

  @Test
  void insertNameButton_disabledBeforeWrestlerSelected() {
    var wrestler = sampleWrestlerDTO("Eddie");
    var editor = new GenerationFeedbackEditor("Feedback", List.of(wrestler), List.of());
    assertThat(editor.insertNameButton.isEnabled()).isFalse();
  }

  @Test
  void insertNameButton_enabledAfterWrestlerSelected() {
    var wrestler = sampleWrestlerDTO("Eddie");
    var editor = new GenerationFeedbackEditor("Feedback", List.of(wrestler), List.of());
    editor.wrestlerPicker.setValue(wrestler);
    assertThat(editor.insertNameButton.isEnabled()).isTrue();
  }

  @Test
  void insertMoveButton_enabledAfterMoveSelected() {
    var wrestler = sampleWrestlerDTOWithMoves();
    var editor = new GenerationFeedbackEditor("Feedback", List.of(wrestler), List.of());
    editor.wrestlerPicker.setValue(wrestler);
    var firstMove = editor.movePicker.getListDataView().getItems().findFirst().orElseThrow();
    editor.movePicker.setValue(firstMove);
    assertThat(editor.insertMoveButton.isEnabled()).isTrue();
  }

  @Test
  void insertNpcNameButton_disabledBeforeNpcSelected() {
    var ref = sampleNpc("Mike Chioda", "Referee");
    var editor = new GenerationFeedbackEditor("Feedback", List.of(), List.of(ref));
    assertThat(editor.insertNpcNameButton.isEnabled()).isFalse();
  }

  @Test
  void insertNpcNameButton_enabledAfterNpcSelected() {
    var ref = sampleNpc("Mike Chioda", "Referee");
    var editor = new GenerationFeedbackEditor("Feedback", List.of(), List.of(ref));
    editor.npcPicker.setValue(ref);
    assertThat(editor.insertNpcNameButton.isEnabled()).isTrue();
  }

  // helpers

  private WrestlerDTO sampleWrestlerDTO(String name) {
    WrestlerDTO dto = new WrestlerDTO();
    dto.setName(name);
    MoveSet ms = new MoveSet();
    ms.setFinishers(List.of());
    ms.setTrademarks(List.of());
    ms.setCommonMoves(List.of());
    dto.setMoveSet(ms);
    return dto;
  }

  private WrestlerDTO sampleWrestlerDTOWithMoves() {
    WrestlerDTO dto = new WrestlerDTO();
    dto.setName("Eddie");
    MoveSet ms = new MoveSet();
    ms.setFinishers(List.of(new Move("Frog Splash", "Frog Splash (Finisher)", "Finish")));
    ms.setTrademarks(List.of(new Move("Three Amigos", "Three Amigos (Signature)", "Signature")));
    ms.setCommonMoves(List.of(new Move("Dropkick", "Dropkick", "Move")));
    dto.setMoveSet(ms);
    return dto;
  }

  private Npc sampleNpc(String name, String type) {
    Npc npc = new Npc();
    npc.setName(name);
    npc.setNpcType(type);
    return npc;
  }
}
