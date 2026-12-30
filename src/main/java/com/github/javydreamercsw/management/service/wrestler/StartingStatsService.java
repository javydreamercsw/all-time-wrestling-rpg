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

import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Single source of a wrestler's match starting stats: the universe-effective values (campaign,
 * bumps, injuries) plus the passive effects of everything that modifies them, today the titles the
 * wrestler holds. Every surface that shows or consumes a starting baseline (match entry,
 * adjudication, narration, dashboards) resolves through here so a passive effect applies once and
 * the numbers always agree.
 */
@Service
@RequiredArgsConstructor
public class StartingStatsService {

  private final WrestlerService wrestlerService;
  private final TitleService titleService;
  private final UniverseContextService universeContextService;

  /**
   * Resolves the wrestler's starting stats for the current universe.
   *
   * <p>Callers (views) usually hold detached wrestlers whose per-universe state is lazy, so the
   * wrestler is reloaded with the details the effective-stat getters read.
   */
  @Transactional(readOnly = true)
  public StartingStats resolve(@NonNull final Wrestler wrestler) {
    Wrestler detailed =
        wrestler.getId() == null
            ? wrestler
            : wrestlerService.findByIdWithDetails(wrestler.getId()).orElse(wrestler);
    StartingStats stats =
        StartingStats.effective(detailed, universeContextService.getCurrentUniverseId());
    titleService.applyPassiveTitleEffects(wrestler, stats);
    return stats;
  }

  /**
   * The effective stats without any modifier applied, so a display can show how much of a value
   * comes from titles: {@code resolve(w).getX() - unmodified(w).getX()}.
   */
  @Transactional(readOnly = true)
  public StartingStats unmodified(@NonNull final Wrestler wrestler) {
    Wrestler detailed =
        wrestler.getId() == null
            ? wrestler
            : wrestlerService.findByIdWithDetails(wrestler.getId()).orElse(wrestler);
    return StartingStats.effective(detailed, universeContextService.getCurrentUniverseId());
  }
}
