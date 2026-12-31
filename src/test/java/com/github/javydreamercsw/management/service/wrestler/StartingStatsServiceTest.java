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
package com.github.javydreamercsw.management.service.wrestler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StartingStatsServiceTest {

  @Mock private WrestlerService wrestlerService;
  @Mock private TitleService titleService;
  @Mock private UniverseContextService universeContextService;

  private StartingStatsService service;
  private Wrestler detached;
  private Wrestler detailed;

  @BeforeEach
  void setUp() {
    service = new StartingStatsService(wrestlerService, titleService, universeContextService);
    when(universeContextService.getCurrentUniverseId()).thenReturn(1L);

    // The view holds a detached wrestler whose lazy per-universe state throws when touched; the
    // service must reload it with details instead of reading the detached instance.
    detached = mock(Wrestler.class);
    when(detached.getId()).thenReturn(77L);
    when(detached.getEffectiveStartingHealth(any()))
        .thenThrow(new IllegalStateException("lazy state read from detached wrestler"));

    detailed = mock(Wrestler.class);
    when(wrestlerService.findByIdWithDetails(77L)).thenReturn(Optional.of(detailed));
    when(detailed.getEffectiveStartingHealth(1L)).thenReturn(13);
    when(detailed.getEffectiveStartingStamina()).thenReturn(10);
    when(detailed.getEffectiveStartingMomentum()).thenReturn(1);
    when(detailed.getEffectiveHandSize()).thenReturn(5);
  }

  @Test
  void resolveAppliesPassiveTitleEffectsToEffectiveStats() {
    doAnswer(
            inv -> {
              inv.<StartingStats>getArgument(1).gainHealth(2).grantInitiative().addRollModifier(1);
              return null;
            })
        .when(titleService)
        .applyPassiveTitleEffects(eq(detached), any(StartingStats.class));

    StartingStats stats = service.resolve(detached);

    assertThat(stats.getHealth()).isEqualTo(15);
    assertThat(stats.getStamina()).isEqualTo(10);
    assertThat(stats.getMomentum()).isEqualTo(1);
    assertThat(stats.getHandSize()).isEqualTo(5);
    assertThat(stats.isInitiative()).isTrue();
    assertThat(stats.getRollModifier()).isEqualTo(1);
  }

  @Test
  void resolveIsRepeatableBecauseEachCallStartsFromFreshStats() {
    doAnswer(
            inv -> {
              inv.<StartingStats>getArgument(1).gainHealth(2);
              return null;
            })
        .when(titleService)
        .applyPassiveTitleEffects(eq(detached), any(StartingStats.class));

    assertThat(service.resolve(detached).getHealth()).isEqualTo(15);
    assertThat(service.resolve(detached).getHealth()).isEqualTo(15);
  }

  @Test
  void unmodifiedSkipsModifiersSoDisplaysCanShowTheDelta() {
    StartingStats stats = service.unmodified(detached);

    assertThat(stats.getHealth()).isEqualTo(13);
    verify(titleService, never()).applyPassiveTitleEffects(any(), any());
  }

  @Test
  void resolveFallsBackToTheGivenWrestlerWhenReloadFindsNothing() {
    Wrestler transientWrestler = mock(Wrestler.class);
    when(transientWrestler.getId()).thenReturn(null);
    when(transientWrestler.getEffectiveStartingHealth(1L)).thenReturn(9);
    when(transientWrestler.getEffectiveStartingStamina()).thenReturn(8);
    when(transientWrestler.getEffectiveStartingMomentum()).thenReturn(0);
    when(transientWrestler.getEffectiveHandSize()).thenReturn(5);

    assertThat(service.resolve(transientWrestler).getHealth()).isEqualTo(9);
  }
}
