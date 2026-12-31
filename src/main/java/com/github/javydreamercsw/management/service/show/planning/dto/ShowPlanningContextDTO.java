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
package com.github.javydreamercsw.management.service.show.planning.dto;

import com.github.javydreamercsw.management.dto.FactionDTO;
import com.github.javydreamercsw.management.service.show.planning.ShowTemplate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class ShowPlanningContextDTO {
  private List<ShowPlanningSegmentDTO> recentSegments;
  private List<ShowPlanningRivalryDTO> currentRivalries;
  private ShowTemplate showTemplate;
  private List<ShowPlanningChampionshipDTO> championships;
  private ShowPlanningPleDTO nextPle;
  private List<ShowPlanningRosterEntryDTO> fullRoster;
  private List<FactionDTO> factions;
  private Instant showDate;
  private boolean isPremiumLiveEvent;
  private boolean intergenderAllowed;
  private List<String> recentDramaEvents = new ArrayList<>();

  /** Bookable wrestlers with minor injuries. Local planning prefers healthy alternatives first. */
  private List<String> minorInjuredWrestlerNames = new ArrayList<>();

  /** Currently held Money in the Bank-style briefcases ("holder — name" lines, ATW-brrz). */
  private List<String> heldBriefcases = new ArrayList<>();

  /**
   * Named-tournament trophy honors on the roster: "wrestler — 2026 Dusty Cup winner" lines — past
   * tournament glory usable as backstory.
   */
  private List<String> trophyHonors = new ArrayList<>();

  private List<FeudScriptBeatDTO> upcomingScriptedBeats;

  /**
   * Show-attached tournament slots due on this show (ATW-xbn4): paced rounds on a weekly show
   * before the host show, or the payoff on the host show itself. Planning-card previews only —
   * approval re-derives the real bookings transactionally.
   */
  private List<TournamentSlotPreviewDTO> tournamentSlots = new ArrayList<>();

  /**
   * Proposed NPC briefcase cash-ins for this show (ATW-2b9u): planning-card previews only —
   * approval re-derives the bookings transactionally. Keep row = approve, delete = decline.
   */
  private List<BriefcaseCashInPreviewDTO> briefcaseProposals = new ArrayList<>();

  /**
   * Booker-facing warnings for pending arc beats that were withheld from the planning context
   * because their participants are unavailable (injury, low condition, or show constraints).
   * Show-planning UIs render these next to the unbooked-rivalry warnings so a reserved beat missing
   * from the card is visible instead of silent.
   */
  private List<String> excludedBeatWarnings = new ArrayList<>();

  /**
   * Wrestlers excluded from the bookable roster for this show (active moderate or worse injury, or
   * condition below the rest threshold — ATW-1nyv). Every context channel has been scrubbed of
   * them; UIs surface the list so a missing wrestler is visible instead of silent.
   */
  private List<String> unavailableWrestlerNames = new ArrayList<>();
}
