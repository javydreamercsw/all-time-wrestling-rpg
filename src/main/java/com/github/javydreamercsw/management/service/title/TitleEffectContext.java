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

import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRuleRepository;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * Context object exposed to Groovy scripts in Titles. Provides methods to adjust a wrestler's
 * {@link StartingStats} and to shape match flow.
 *
 * <p>Two kinds of effect:
 *
 * <ul>
 *   <li><b>Passive</b> — {@link #gainInitiative()}, {@link #gainHitPoints(int)}, {@link
 *       #modifyRoll(int)}. They only change the {@link StartingStats} handed in, so they apply
 *       automatically wherever a baseline is built, with no activation.
 *   <li><b>Activated</b> — {@link #addMatchRule(String)} and {@link #setupWeaponCard()}. They need
 *       a live segment, so they only take effect on the player-triggered path. Calling either marks
 *       the script as {@linkplain #isActivationRequired() requiring activation}, even when no
 *       segment is present (used to probe a script without running it for real).
 * </ul>
 */
@Slf4j
public class TitleEffectContext {

  private final StartingStats stats;
  private final String championName;
  private final Segment segment;
  private final SegmentRuleRepository segmentRuleRepository;

  @Getter private boolean weaponCardSetupNeeded = false;
  @Getter private boolean activationRequired = false;

  /** Passive constructor — no live segment access. */
  public TitleEffectContext(final StartingStats stats, final String championName) {
    this(stats, championName, null, null);
  }

  /** Match-time constructor — enables {@link #addMatchRule} and {@link #setupWeaponCard}. */
  public TitleEffectContext(
      final StartingStats stats,
      final String championName,
      final Segment segment,
      final SegmentRuleRepository segmentRuleRepository) {
    this.stats = stats;
    this.championName = championName;
    this.segment = segment;
    this.segmentRuleRepository = segmentRuleRepository;
  }

  // ── Passive methods ─────────────────────────────────────────────────────

  public void gainInitiative() {
    stats.grantInitiative();
    stats.addNote(
        "IMPORTANT: The champion, "
            + championName
            + ", has the initiative at the start of the match.");
    log.info("[Title Script] {} gained initiative", championName);
  }

  public void gainHitPoints(final int amount) {
    stats.gainHealth(amount);
    stats.addNote(
        "NOTE: "
            + championName
            + " starts the match with extra physical endurance (+ "
            + amount
            + " HP) due to being the champion.");
    log.info("[Title Script] {} gained {} HP", championName, amount);
  }

  public void modifyRoll(final int modifier) {
    stats.addRollModifier(modifier);
    stats.addNote(
        "NOTE: "
            + championName
            + " has a championship advantage—they have a one-time bonus (+ "
            + modifier
            + ") to a critical roll during the match.");
    log.info("[Title Script] {} granted roll bonus: {}", championName, modifier);
  }

  // ── Match-time methods ──────────────────────────────────────────────────

  /**
   * Adds a named rule to the live segment. Only available in match-time activation path.
   *
   * @param ruleName the name of the {@code SegmentRule} to inject (e.g. {@code "No DQ"})
   */
  public void addMatchRule(final String ruleName) {
    activationRequired = true;
    if (segment == null || segmentRuleRepository == null) {
      log.warn(
          "[Title Script] addMatchRule('{}') called outside match-time context — ignored",
          ruleName);
      return;
    }
    segmentRuleRepository
        .findByName(ruleName)
        .ifPresentOrElse(
            rule -> {
              segment.addSegmentRule(rule);
              log.info("[Title Script] Added rule '{}' to segment {}", ruleName, segment.getId());
            },
            () -> log.warn("[Title Script] SegmentRule '{}' not found — skipping", ruleName));
  }

  /**
   * Signals that a weapon card must be set up from the physical display. The caller reads {@link
   * #isWeaponCardSetupNeeded()} and prompts the user accordingly. Only meaningful in match-time
   * activation path.
   */
  public void setupWeaponCard() {
    activationRequired = true;
    this.weaponCardSetupNeeded = true;
    log.info("[Title Script] Weapon card setup requested by {}", championName);
  }
}
