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

import com.github.javydreamercsw.management.domain.faction.Faction;
import com.github.javydreamercsw.management.domain.rivalry.Rivalry;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentParticipant;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.type.PromoType;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.dto.FactionDTO;
import com.github.javydreamercsw.management.dto.ranking.RankedWrestlerDTO;
import com.github.javydreamercsw.management.service.ranking.RankingService;
import com.github.javydreamercsw.management.service.show.ShowService;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningChampionship;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningContext;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningPle;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class ShowPlanningDtoMapper {
  private final ShowService showService;
  private final RankingService rankingService;

  public ShowPlanningDtoMapper(final ShowService showService, final RankingService rankingService) {
    this.showService = showService;
    this.rankingService = rankingService;
  }

  public ShowPlanningContextDTO toDto(@NonNull final ShowPlanningContext context) {
    ShowPlanningContextDTO dto = new ShowPlanningContextDTO();
    dto.setRecentSegments(
        context.getRecentSegments().stream().map(this::toDto).collect(Collectors.toList()));
    dto.setCurrentRivalries(
        context.getCurrentRivalries().stream()
            .filter(r -> r.getHeat() >= 25)
            .map(this::toDto)
            .collect(Collectors.toList()));
    dto.setShowTemplate(context.getShowTemplate());
    if (context.getChampionships() != null) {
      dto.setChampionships(
          context.getChampionships().stream().map(this::toDto).collect(Collectors.toList()));
    }
    if (context.getNextPle() != null) {
      dto.setNextPle(toDto(context.getNextPle()));
    }
    if (context.getFullRoster() != null) {
      dto.setFullRoster(
          context.getFullRoster().stream()
              .map(this::toRosterEntryDto)
              .collect(Collectors.toList()));
    }
    if (context.getFactions() != null) {
      dto.setFactions(context.getFactions().stream().map(this::toDto).collect(Collectors.toList()));
    }
    dto.setShowDate(context.getShowDate());
    dto.setPremiumLiveEvent(context.isPremiumLiveEvent());
    dto.setIntergenderAllowed(context.isIntergenderAllowed());
    dto.setHeldBriefcases(context.getHeldBriefcases());
    dto.setTrophyHonors(context.getTrophyHonors());
    return dto;
  }

  public ShowPlanningSegmentDTO toDto(@NonNull final Segment segment) {
    ShowPlanningSegmentDTO dto = new ShowPlanningSegmentDTO();
    dto.setId(segment.getId());
    dto.setSegmentDate(segment.getSegmentDate());
    dto.setShowName(segment.getShow().getName());
    // PLE flag on the segment's source show — the tracker excludes PLE appearances from the
    // this-week guard ("same week excluding PLE", ATW-wbch requirement).
    dto.setPremiumLiveEvent(segment.getShow().isPremiumLiveEvent());
    if (segment.getShow().getShowDate() != null) {
      dto.setShowDate(segment.getShow().getShowDate().atStartOfDay(ZoneOffset.UTC).toInstant());
    }
    if (segment.getSegmentType() != null) {
      dto.setSegmentType(segment.getSegmentType().getName());
    }
    dto.setParticipants(
        segment.getParticipants().stream()
            .map(p -> p.getWrestler().getName())
            .collect(Collectors.toList()));
    if (segment.getSegmentType() != null
        && WellKnownSegmentType.PROMO.matches(segment.getSegmentType())) {
      // Find the first segment rule that matches a PromoType and use its display name
      segment.getSegmentRules().stream()
          .map(SegmentRule::getName)
          .filter(name ->
              Arrays.stream(PromoType.values()).anyMatch(pt -> pt.getDisplayName().equals(name)))
          .findFirst()
          .ifPresentOrElse(
              dto::setName,
              () -> dto.setName("Promo") // Fallback if no specific promo rule name is found
              );
      dto.setWinners(
          segment.getParticipants().stream()
              .filter(SegmentParticipant::getIsWinner)
              .map(p -> p.getWrestler().getName())
              .collect(Collectors.toList()));
    } else {
      dto.setName(segment.getSegmentRulesAsString());
      dto.setWinners(
          segment.getParticipants().stream()
              .filter(SegmentParticipant::getIsWinner)
              .map(p -> p.getWrestler().getName())
              .collect(Collectors.toList()));
    }
    dto.setSummary(segment.getSummary());
    // Rule names on the segment — makes past stipulations visible to the planner (anti-repeat).
    dto.setRules(
        segment.getSegmentRules().stream().map(SegmentRule::getName).collect(Collectors.toList()));
    return dto;
  }

  public ShowPlanningShowDTO toDto(@NonNull final Show show) {
    ShowPlanningShowDTO dto = new ShowPlanningShowDTO();
    dto.setId(show.getId());
    dto.setName(show.getName());
    return dto;
  }

  public ShowPlanningRivalryDTO toDto(@NonNull final Rivalry rivalry) {
    ShowPlanningRivalryDTO dto = new ShowPlanningRivalryDTO();
    dto.setId(rivalry.getId());
    dto.setName(rivalry.getDisplayName());
    dto.setParticipants(
        Arrays.asList(rivalry.getWrestler1().getName(), rivalry.getWrestler2().getName()));
    dto.setHeat(rivalry.getHeat());
    dto.setPriority(rivalry.getPriority());
    return dto;
  }

  public ShowPlanningChampionshipDTO toDto(@NonNull final ShowPlanningChampionship championship) {
    ShowPlanningChampionshipDTO dto = new ShowPlanningChampionshipDTO();
    dto.setChampionshipName(championship.getTitle().getName());
    dto.setTitleId(championship.getTitle().getId());
    if (!championship.getChampions().isEmpty()) {
      dto.setChampionName(
          championship.getChampions().stream()
              .map(Wrestler::getName)
              .collect(Collectors.joining(" & ")));
    }
    if (!championship.getContenders().isEmpty()) {
      dto.setContenderName(
          championship.getContenders().stream()
              .map(Wrestler::getName)
              .collect(Collectors.joining(" & ")));
    }
    // Real rankings (ATW-wbch field bug: challenger picks ignored rankings — the Intertemporal
    // defense booked champion-vs-champion against the World champion from roster order). The
    // ranking service encodes tier filters, champion removal, cooldowns, and fans ordering;
    // top 5 is plenty for challenger selection.
    try {
      dto.setRankedContenderNames(
          rankingService.getRankedContenders(championship.getTitle().getId()).stream()
              .filter(ranked -> ranked instanceof RankedWrestlerDTO)
              .filter(ranked -> !((RankedWrestlerDTO) ranked).isOnCooldown())
              .map(ranked -> ((RankedWrestlerDTO) ranked).getName())
              .limit(5)
              .toList());
    } catch (Exception e) {
      log.debug(
          "Rankings unavailable for '{}': {}", championship.getTitle().getName(), e.getMessage());
    }
    dto.setDefenseFrequencyType(championship.getTitle().getEffectiveDefenseFrequencyType());
    dto.setDaysSinceLastDefense(championship.getDaysSinceLastDefense());
    return dto;
  }

  public ShowPlanningPleDTO toDto(@NonNull final ShowPlanningPle ple) {
    ShowPlanningPleDTO dto = new ShowPlanningPleDTO();
    dto.setPleName(ple.getPle().getName());
    if (ple.getPle().getShowDate() != null) {
      dto.setPleDate(ple.getPle().getShowDate().atStartOfDay(ZoneOffset.UTC).toInstant());
    }
    dto.setSummary(ple.getPle().getDescription());
    dto.setMatches(
        showService.getSegments(ple.getPle()).stream()
            .map(this::toDto)
            .collect(Collectors.toList()));
    return dto;
  }

  public FactionDTO toDto(@NonNull final Faction faction) {
    FactionDTO dto = new FactionDTO();
    dto.setName(faction.getName());
    dto.setDescription(faction.getDescription());
    if (faction.getLeader() != null) {
      dto.setLeader(faction.getLeader().getName());
    }
    dto.setMembers(
        faction.getMembers().stream()
            .map(m -> m.getWrestler().getName())
            .collect(Collectors.toList()));
    dto.setIsActive(faction.isActive());
    if (faction.getFormedDate() != null) {
      dto.setFormedDate(faction.getFormedDate().toString());
    }
    if (faction.getDisbandedDate() != null) {
      dto.setDisbandedDate(faction.getDisbandedDate().toString());
    }
    return dto;
  }

  public ShowPlanningRosterEntryDTO toRosterEntryDto(@NonNull final Wrestler wrestler) {
    ShowPlanningRosterEntryDTO dto = new ShowPlanningRosterEntryDTO();
    dto.setId(wrestler.getId());
    dto.setName(wrestler.getName());
    dto.setGender(wrestler.getGender() != null ? wrestler.getGender().name() : "MALE");
    wrestler
        .getDefaultState()
        .ifPresent(state -> {
          dto.setTier(state.getTier());
          dto.setFans(state.getFans());
        });
    if (wrestler.getAlignment() != null && wrestler.getAlignment().getAlignmentType() != null) {
      dto.setAlignment(wrestler.getAlignment().getAlignmentType().name());
    }
    return dto;
  }
}
