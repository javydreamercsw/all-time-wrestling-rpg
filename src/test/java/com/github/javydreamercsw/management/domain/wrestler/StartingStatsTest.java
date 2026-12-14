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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;

class StartingStatsTest {

  @Test
  void effectiveReadsUniverseEffectiveWrestlerValues() {
    Wrestler wrestler = mock(Wrestler.class);
    when(wrestler.getEffectiveStartingHealth(7L)).thenReturn(11);
    when(wrestler.getEffectiveStartingStamina()).thenReturn(9);
    when(wrestler.getEffectiveStartingMomentum()).thenReturn(2);
    when(wrestler.getEffectiveHandSize()).thenReturn(4);

    StartingStats stats = StartingStats.effective(wrestler, 7L);

    assertThat(stats.getHealth()).isEqualTo(11);
    assertThat(stats.getStamina()).isEqualTo(9);
    assertThat(stats.getMomentum()).isEqualTo(2);
    assertThat(stats.getHandSize()).isEqualTo(4);
    assertThat(stats.isInitiative()).isFalse();
    assertThat(stats.getRollModifier()).isZero();
  }

  @Test
  void modifiersAdjustAnyStat() {
    StartingStats stats = new StartingStats(13, 10, 0, 5);
    StartingStatsModifier champion =
        s -> s.gainHealth(2).gainStamina(1).gainMomentum(1).gainHandSize(1).grantInitiative();
    StartingStatsModifier roll = s -> s.addRollModifier(1).addNote("roll bonus");

    stats.apply(List.of(champion, roll));

    assertThat(stats.getHealth()).isEqualTo(15);
    assertThat(stats.getStamina()).isEqualTo(11);
    assertThat(stats.getMomentum()).isEqualTo(1);
    assertThat(stats.getHandSize()).isEqualTo(6);
    assertThat(stats.isInitiative()).isTrue();
    assertThat(stats.getRollModifier()).isEqualTo(1);
    assertThat(stats.getNotes()).containsExactly("roll bonus");
  }
}
