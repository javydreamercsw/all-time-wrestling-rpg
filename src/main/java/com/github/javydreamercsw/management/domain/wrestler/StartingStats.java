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
package com.github.javydreamercsw.management.domain.wrestler;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.Getter;

/**
 * A wrestler's starting match stats, built once from the universe-effective values and then
 * adjusted by any number of {@link StartingStatsModifier}s. Every consumer that needs a match
 * baseline (entry fields, half-health trigger, adjudication, narration) reads this object so a
 * passive benefit is applied in exactly one place.
 *
 * <p>Instances are transient: nothing here is persisted, so rebuilding one never stacks bonuses.
 */
@Getter
public class StartingStats {

  private int health;
  private int stamina;
  private int momentum;
  private int handSize;
  private boolean initiative;
  private int rollModifier;
  private final List<String> notes = new ArrayList<>();

  public StartingStats(
      final int health, final int stamina, final int momentum, final int handSize) {
    this.health = health;
    this.stamina = stamina;
    this.momentum = momentum;
    this.handSize = handSize;
  }

  /** Builds the universe-effective starting stats (campaign, bumps and injuries included). */
  public static StartingStats effective(final Wrestler wrestler, final Long universeId) {
    return new StartingStats(
        wrestler.getEffectiveStartingHealth(universeId),
        wrestler.getEffectiveStartingStamina(),
        wrestler.getEffectiveStartingMomentum(),
        wrestler.getEffectiveHandSize());
  }

  public StartingStats gainHealth(final int amount) {
    health += amount;
    return this;
  }

  public StartingStats gainStamina(final int amount) {
    stamina += amount;
    return this;
  }

  public StartingStats gainMomentum(final int amount) {
    momentum += amount;
    return this;
  }

  public StartingStats gainHandSize(final int amount) {
    handSize += amount;
    return this;
  }

  public StartingStats grantInitiative() {
    initiative = true;
    return this;
  }

  public StartingStats addRollModifier(final int modifier) {
    rollModifier += modifier;
    return this;
  }

  /** Records a human-readable explanation of a change, used as narration instructions. */
  public StartingStats addNote(final String note) {
    notes.add(note);
    return this;
  }

  /** Applies every modifier in order and returns this instance. */
  public StartingStats apply(final Collection<? extends StartingStatsModifier> modifiers) {
    modifiers.forEach(m -> m.apply(this));
    return this;
  }
}
