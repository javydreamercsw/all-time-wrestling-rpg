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
package com.github.javydreamercsw.management.domain.show.segment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Unit tests for {@link Segment} result and narration-generated state. */
class SegmentTest {

  private Segment segmentWithParticipant() {
    Segment segment = new Segment();
    SegmentType type = new SegmentType();
    type.setName("Match");
    segment.setSegmentType(type);
    Wrestler wrestler = new Wrestler();
    wrestler.setName("Test Wrestler");
    segment.addParticipant(wrestler);
    return segment;
  }

  @Test
  void newSegmentDefaultsToWinnersResultAndUnnarrated() {
    Segment segment = new Segment();
    assertEquals(SegmentResult.WINNERS, segment.getResult());
    assertFalse(segment.isNarrationGenerated());
  }

  @Test
  void setTitlesCopiesImmutableCallerSet() {
    // Approval and UI flows mutate the segment's titles via getTitles().add(...), so a
    // by-reference immutable set from the caller (Set.of(...) in the planner, Vaadin
    // multiselect values in the views) would make setTitles alias it and .add() throw
    // UnsupportedOperationException.
    Segment segment = new Segment();
    Title title = new Title();
    Set<Title> immutable = Set.of(title);

    segment.setTitles(immutable);

    assertNotSame(immutable, segment.getTitles(), "setTitles must copy, not alias");
    assertTrue(segment.getTitles().contains(title));
    segment.getTitles().add(new Title()); // must not throw
  }

  @Test
  void declareResultDrawClearsWinnerFlags() {
    Segment segment = segmentWithParticipant();
    segment.getParticipants().forEach(p -> p.setIsWinner(true));
    assertFalse(segment.getWinners().isEmpty());

    segment.declareResult(SegmentResult.DRAW);

    assertEquals(SegmentResult.DRAW, segment.getResult());
    assertTrue(segment.getWinners().isEmpty());
  }

  @Test
  void declareResultNoContestClearsWinnerFlags() {
    Segment segment = segmentWithParticipant();
    segment.getParticipants().forEach(p -> p.setIsWinner(true));

    segment.declareResult(SegmentResult.NO_CONTEST);

    assertEquals(SegmentResult.NO_CONTEST, segment.getResult());
    assertTrue(segment.getWinners().isEmpty());
  }

  @Test
  void declareResultWinnersLeavesWinnerFlagsAlone() {
    Segment segment = segmentWithParticipant();
    segment.getParticipants().forEach(p -> p.setIsWinner(true));

    segment.declareResult(SegmentResult.WINNERS);

    assertEquals(SegmentResult.WINNERS, segment.getResult());
    assertEquals(1, segment.getWinners().size());
  }

  @Test
  void fitNarrationErrorTruncatesToColumnWidthAndPassesShortValuesThrough() {
    assertEquals(null, Segment.fitNarrationError(null));
    assertEquals("short", Segment.fitNarrationError("short"));
    String exact = "e".repeat(Segment.NARRATION_LAST_ERROR_MAX_LENGTH);
    assertEquals(exact, Segment.fitNarrationError(exact));
    assertEquals(
        Segment.NARRATION_LAST_ERROR_MAX_LENGTH,
        Segment.fitNarrationError("e".repeat(2000)).length());
  }

  @Test
  void involvesPlayerWrestlerTrueWhenAnyParticipantIsPlayer() {
    Segment segment = new Segment();
    Wrestler npc = new Wrestler();
    npc.setName("NPC");
    npc.setIsPlayer(false);
    Wrestler player = new Wrestler();
    player.setName("Player");
    player.setIsPlayer(true);
    segment.addParticipant(npc);
    segment.addParticipant(player);

    assertTrue(segment.involvesPlayerWrestler());
  }

  @Test
  void involvesPlayerWrestlerFalseWhenAllParticipantsAreNpcs() {
    Segment segment = segmentWithParticipant();
    segment.getWrestlers().forEach(w -> w.setIsPlayer(false));

    assertFalse(segment.involvesPlayerWrestler());
  }

  @Test
  void involvesPlayerWrestlerFalseWhenPlayerFlagIsNull() {
    Segment segment = segmentWithParticipant();
    segment.getWrestlers().forEach(w -> w.setIsPlayer(null));

    assertFalse(segment.involvesPlayerWrestler());
  }

  @Test
  void involvesPlayerWrestlerFalseWithNoParticipants() {
    Segment segment = new Segment();

    assertFalse(segment.involvesPlayerWrestler());
  }

  @Test
  void involvesPlayerWrestlerTrueForAccountLinkedWrestlerWithoutFlag() {
    // The manual account-assignment path (WrestlerDialog → setAccountForWrestler) sets the
    // account but not the isPlayer flag — account ownership is the authoritative player
    // signal everywhere else in the app, so the segment predicate must match.
    Segment segment = new Segment();
    Wrestler owned = new Wrestler();
    owned.setName("Owned");
    owned.setIsPlayer(false);
    owned.setAccount(new Account());
    segment.addParticipant(owned);

    assertTrue(segment.involvesPlayerWrestler());
  }
}
