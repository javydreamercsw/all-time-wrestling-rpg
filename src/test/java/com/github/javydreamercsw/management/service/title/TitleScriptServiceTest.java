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
package com.github.javydreamercsw.management.service.title;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.ai.SegmentNarrationService.WrestlerContext;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRuleRepository;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import java.util.HashSet;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TitleScriptServiceTest {

  private TitleScriptService titleScriptService;
  private Title title;
  private Wrestler champion;

  @BeforeEach
  public void setUp() {
    titleScriptService = new TitleScriptService(mock(SegmentRuleRepository.class));
    champion = new Wrestler();
    champion.setName("John Cena");

    title = new Title();
    title.setName("World Championship");
    title.getChampion().add(champion);
  }

  @Test
  void testGainInitiativeEffect() {
    title.setEffectScript("gainInitiative()");
    StartingStats stats = new StartingStats(10, 10, 0, 5);

    TitleScriptService.modifierFor(title, "John Cena").apply(stats);

    assertTrue(stats.isInitiative(), "Initiative should be granted");
    assertTrue(
        stats.getNotes().get(0).contains("initiative at the start of the match"),
        "Notes should explain the initiative");
  }

  @Test
  void testGainHitPointsEffect() {
    title.setEffectScript("gainHitPoints(5)");
    StartingStats stats = new StartingStats(10, 10, 0, 5);

    TitleScriptService.modifierFor(title, "John Cena").apply(stats);

    assertEquals(15, stats.getHealth(), "Health should be increased by 5");
    assertTrue(
        stats.getNotes().get(0).contains("extra physical endurance (+ 5 HP)"),
        "Notes should explain the HP bonus");
  }

  @Test
  void testModifyRollEffect() {
    title.setEffectScript("modifyRoll(2)");
    StartingStats stats = new StartingStats(10, 10, 0, 5);

    TitleScriptService.modifierFor(title, "John Cena").apply(stats);

    assertEquals(2, stats.getRollModifier(), "Roll modifier should be recorded");
    assertTrue(
        stats.getNotes().get(0).contains("one-time bonus (+ 2)"),
        "Notes should explain the roll bonus");
  }

  @Test
  void testAddMatchRuleInjectsRuleIntoSegment() {
    SegmentRule noDqRule = new SegmentRule();
    noDqRule.setName("No DQ");

    SegmentRuleRepository ruleRepo = mock(SegmentRuleRepository.class);
    when(ruleRepo.findByName("No DQ")).thenReturn(Optional.of(noDqRule));
    TitleScriptService service = new TitleScriptService(ruleRepo);

    Segment segment = new Segment();
    segment.setSegmentRules(new HashSet<>());

    title.setEffectScript("addMatchRule('No DQ')");
    title.getChampion().clear();
    title.getChampion().add(champion);

    WrestlerContext wc = new WrestlerContext();
    wc.setName("John Cena");

    service.activateTitleSkill(title, segment, wc);

    verify(ruleRepo).findByName("No DQ");
    assertTrue(
        segment.getSegmentRules().contains(noDqRule), "No DQ rule should be added to segment");
  }

  @Test
  void testSetupWeaponCardReturnsTrueInResult() {
    SegmentRuleRepository ruleRepo = mock(SegmentRuleRepository.class);
    TitleScriptService service = new TitleScriptService(ruleRepo);

    Segment segment = new Segment();
    segment.setSegmentRules(new HashSet<>());

    title.setEffectScript("setupWeaponCard()");
    title.getChampion().clear();
    title.getChampion().add(champion);

    WrestlerContext wc = new WrestlerContext();
    wc.setName("John Cena");

    var result = service.activateTitleSkill(title, segment, wc);

    assertTrue(result.weaponCardSetupNeeded(), "Weapon card flag should be true");
  }

  @Test
  void modifierForAppliesPassiveScriptToStartingStatsWithoutStacking() {
    title.setEffectScript("gainHitPoints(2); modifyRoll(1); gainInitiative()");
    StartingStats stats = new StartingStats(13, 10, 0, 5);

    TitleScriptService.modifierFor(title, "Gail Kim").apply(stats);

    assertEquals(15, stats.getHealth());
    assertEquals(1, stats.getRollModifier());
    assertTrue(stats.isInitiative());
    assertEquals(3, stats.getNotes().size());

    // A fresh stats object gets the same result: the modifier holds no state.
    StartingStats again = new StartingStats(13, 10, 0, 5);
    TitleScriptService.modifierFor(title, "Gail Kim").apply(again);
    assertEquals(15, again.getHealth());
  }

  @Test
  void modifierForIgnoresMatchTimeCallsAndBrokenScripts() {
    StartingStats stats = new StartingStats(13, 10, 0, 5);

    title.setEffectScript("addMatchRule('No DQ'); setupWeaponCard()");
    TitleScriptService.modifierFor(title, "X").apply(stats);
    title.setEffectScript("notARealMethod(");
    TitleScriptService.modifierFor(title, "X").apply(stats);
    TitleScriptService.modifierFor(new Title(), "X").apply(stats);

    assertEquals(13, stats.getHealth());
    assertTrue(stats.getNotes().isEmpty());
  }

  @Test
  void hasActivatedEffectsIsTrueOnlyForMatchTimeScripts() {
    Title passive = new Title();
    passive.setEffectScript("gainHitPoints(2)");
    Title activated = new Title();
    activated.setEffectScript("addMatchRule('No DQ'); setupWeaponCard()");
    Title mixed = new Title();
    mixed.setEffectScript("gainHitPoints(2); addMatchRule('No DQ')");

    assertFalse(TitleScriptService.hasActivatedEffects(passive));
    assertTrue(TitleScriptService.hasActivatedEffects(activated));
    assertTrue(TitleScriptService.hasActivatedEffects(mixed));
    assertFalse(TitleScriptService.hasActivatedEffects(new Title()));
    assertFalse(TitleScriptService.hasActivatedEffects(null));
  }
}
