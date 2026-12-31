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
package com.github.javydreamercsw.management.service.show.planning;

import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.management.domain.drama.DramaEventType;
import com.github.javydreamercsw.management.domain.faction.Faction;
import com.github.javydreamercsw.management.domain.injury.InjurySeverity;
import com.github.javydreamercsw.management.domain.rivalry.Rivalry;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentRepository;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRuleRepository;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplateRepository;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplateSegmentAssignment;
import com.github.javydreamercsw.management.domain.title.BriefcaseCashInMode;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.title.TitleOpportunity;
import com.github.javydreamercsw.management.domain.title.TitleReign;
import com.github.javydreamercsw.management.domain.title.TitleReignRepository;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.event.SegmentsApprovedEvent;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.drama.DramaEventService;
import com.github.javydreamercsw.management.service.faction.FactionService;
import com.github.javydreamercsw.management.service.feud.FeudScriptService;
import com.github.javydreamercsw.management.service.injury.InjuryService;
import com.github.javydreamercsw.management.service.npc.NpcService;
import com.github.javydreamercsw.management.service.rivalry.RivalryService;
import com.github.javydreamercsw.management.service.segment.SegmentService;
import com.github.javydreamercsw.management.service.segment.SegmentSummaryService;
import com.github.javydreamercsw.management.service.segment.type.SegmentTypeService;
import com.github.javydreamercsw.management.service.show.ShowService;
import com.github.javydreamercsw.management.service.show.planning.dto.BriefcaseCashInPreviewDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningContextDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningDtoMapper;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningRivalryDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.TournamentSlotPreviewDTO;
import com.github.javydreamercsw.management.service.title.BriefcaseCashInAdvisorService;
import com.github.javydreamercsw.management.service.title.ContenderSelectionService;
import com.github.javydreamercsw.management.service.title.TitleOpportunityService;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.tournament.TournamentTemplateBookingService;
import com.github.javydreamercsw.management.service.tournament.TrophyReignService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShowPlanningService {
  private final SegmentRepository segmentRepository;
  private final RivalryService rivalryService;
  private final ShowPlanningDtoMapper mapper;
  private final Clock clock;
  private final TitleService titleService;
  private final ShowService showService;
  private final SegmentService segmentService;
  private final SegmentSummaryService segmentSummaryService;
  private final SegmentTypeService segmentTypeService;
  private final WrestlerRepository wrestlerRepository;
  private final WrestlerService wrestlerService;
  private final FactionService factionService;
  private final SegmentRuleRepository segmentRuleRepository;
  private final NpcService npcService;
  private final ApplicationEventPublisher eventPublisher;
  private final TitleReignRepository titleReignRepository;
  private final InjuryService injuryService;
  private final GameSettingService gameSettingService;
  private final DramaEventService dramaEventService;
  private final FeudScriptService feudScriptService;
  private final ShowTemplateRepository showTemplateRepository;
  private final TournamentTemplateBookingService tournamentTemplateBookingService;
  private final TitleOpportunityService titleOpportunityService;
  private final TrophyReignService trophyReignService;
  private final BriefcaseCashInAdvisorService briefcaseCashInAdvisorService;
  private final ContenderSelectionService contenderSelectionService;

  @Transactional
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER')")
  public ShowPlanningContextDTO getShowPlanningContext(@NonNull final Show show) {
    if (show.getShowDate() == null) {
      throw new IllegalStateException(
          "Show '"
              + show.getName()
              + "' (id="
              + show.getId()
              + ") has no showDate set. "
              + "Set a scheduled date before opening Show Planning.");
    }
    if (show.getUniverse() == null) {
      throw new IllegalStateException(
          "Show '" + show.getName() + "' (id=" + show.getId() + ") has no universe assigned.");
    }

    ShowPlanningContext context = new ShowPlanningContext();

    // Resolve gender constraint early — needed to filter rivalries, titles, and roster
    Gender genderConstraint =
        show.getTemplate() != null ? show.getTemplate().getGenderConstraint() : null;

    // Bookable roster first (ATW-1nyv): injuries and low-condition wrestlers are excluded here and
    // every other context channel below is scrubbed against this set. A wrestler the AI cannot
    // book must not surface anywhere else (rivalries, championships, briefcases, trophies,
    // factions, recent segments, drama events) — mixed signals make the model book them anyway.
    Long universeId = show.getUniverse().getId();
    int conditionThreshold = gameSettingService.getConditionRestThreshold();
    List<Wrestler> candidates =
        wrestlerService.findAllFiltered(null, genderConstraint, universeId, null, null);
    List<Wrestler> allWrestlers = new ArrayList<>();
    List<String> unavailableNames = new ArrayList<>();
    List<String> minorlyInjuredNames = new ArrayList<>();
    for (Wrestler candidate : candidates) {
      if (isUnavailable(candidate, universeId, conditionThreshold)) {
        unavailableNames.add(candidate.getName());
      } else {
        allWrestlers.add(candidate);
        if (injuryService.getActiveInjuriesForWrestler(candidate.getId(), universeId).stream()
            .anyMatch(injury -> injury.getSeverity() == InjurySeverity.MINOR)) {
          minorlyInjuredNames.add(candidate.getName());
        }
      }
    }
    Set<Long> availableIds = allWrestlers.stream().map(Wrestler::getId).collect(Collectors.toSet());
    log.debug(
        "Found {} available wrestlers in the roster ({} withheld for injury/condition)",
        allWrestlers.size(),
        unavailableNames.size());
    context.setFullRoster(allWrestlers);

    // Get segments from the last 21 days (3 weeks of shows) for richer anti-repetition context
    Instant showDate = show.getShowDate().atStartOfDay(clock.getZone()).toInstant();
    context.setShowDate(showDate);
    context.setPremiumLiveEvent(show.isPremiumLiveEvent());
    context.setIntergenderAllowed(gameSettingService.isIntergenderMatchesEnabled());
    Instant lookbackStart = showDate.minus(21, ChronoUnit.DAYS);
    log.debug("Getting segments between {} and {}", lookbackStart, showDate);
    List<Segment> lastWeekSegments =
        segmentRepository.findBySegmentDateBetween(lookbackStart, showDate);
    log.debug("Found {} segments", lastWeekSegments.size());

    // New logic to generate summaries
    lastWeekSegments.forEach(segment -> {
      if ((segment.getSummary() == null || segment.getSummary().isEmpty())
          && (segment.getNarration() != null && !segment.getNarration().isEmpty())) {
        try {
          segmentSummaryService.summarizeSegment(segment.getId());
          // After summarizing, reload the segment to get the updated summary
          segmentService
              .findById(segment.getId())
              .ifPresent(updatedSegment -> {
                segment.setSummary(updatedSegment.getSummary());
              });
        } catch (Exception e) {
          log.error("Failed to generate summary for segment: {}", segment.getId(), e);
        }
      }
    });

    context.setRecentSegments(lastWeekSegments);

    // Get current rivalries, filtered by gender constraint so the AI isn't prompted to book
    // wrestlers that aren't in the allowed roster for this show. Rivalries with an unavailable
    // participant (injury/rest — ATW-1nyv) are withheld entirely: the MUST_BOOK classification
    // would otherwise pressure the AI into booking the unavailable wrestler to satisfy the feud.
    List<Rivalry> currentRivalries =
        rivalryService.getActiveRivalries().stream()
            .filter(r ->
                genderConstraint == null
                    || (r.getWrestler1().getGender() == genderConstraint
                        && r.getWrestler2().getGender() == genderConstraint))
            .filter(r ->
                r.getWrestler1().getId() != null
                    && r.getWrestler2().getId() != null
                    && availableIds.contains(r.getWrestler1().getId())
                    && availableIds.contains(r.getWrestler2().getId()))
            .collect(Collectors.toList());
    log.debug(
        "Found {} active rivalries after gender/availability filtering (constraint={})",
        currentRivalries.size(),
        genderConstraint);
    context.setCurrentRivalries(currentRivalries);

    // Get show template
    ShowTemplate template = new ShowTemplate();
    template.setShowName(show.getName());
    template.setDescription(show.getDescription());

    // Use template's expected values if set, otherwise fallback to show type defaults
    if (show.getTemplate() != null && show.getTemplate().getExpectedMatches() != null) {
      template.setExpectedMatches(show.getTemplate().getExpectedMatches());
    } else {
      template.setExpectedMatches(show.getType().getExpectedMatches());
    }

    if (show.getTemplate() != null && show.getTemplate().getExpectedPromos() != null) {
      template.setExpectedPromos(show.getTemplate().getExpectedPromos());
    } else {
      template.setExpectedPromos(show.getType().getExpectedPromos());
    }
    if (show.getTemplate() != null) {
      template.setGenderConstraint(show.getTemplate().getGenderConstraint());
      // Template assignments (ATW-0331): event-only types the AI may use plus encouraged and
      // auto-attach rules. show.getTemplate() may be a detached reference (e.g. loaded by an
      // earlier request into a combo box) whose segmentAssignments lazy collection is bound to
      // an already-closed session — re-fetch it fresh, attached to this transaction, instead.
      com.github.javydreamercsw.management.domain.show.template.ShowTemplate managedTemplate =
          showTemplateRepository
              .findByIdWithAssignments(show.getTemplate().getId())
              .orElse(show.getTemplate());
      template.setEventSegmentTypes(
          managedTemplate.getAssignedEventTypes().stream()
              .map(a -> a.getSegmentType().getName())
              .toList());
      template.setEncouragedRules(
          managedTemplate.getEncouragedRuleAssignments().stream()
              .map(a -> a.getSegmentRule().getName())
              .toList());
      template.setAutoAttachRules(
          managedTemplate.getRuleAutoAttachAssignments().stream()
              .map(a -> a.getSegmentRule().getName())
              .toList());
    }
    context.setShowTemplate(template);

    // Get championships
    List<ShowPlanningChampionship> championships = new ArrayList<>();
    List<Title> activeTitles = titleService.getActiveTitles();

    log.debug(
        "Found {} active titles, filtering by gender: {}", activeTitles.size(), genderConstraint);
    for (Title title : activeTitles) {
      // Skip titles that don't match the gender constraint
      if (genderConstraint != null
          && title.getGender() != null
          && title.getGender() != genderConstraint) {
        continue;
      }

      ShowPlanningChampionship championship = new ShowPlanningChampionship();
      championship.setTitle(title);
      if (!title.getCurrentChampions().isEmpty()) {
        championship.getChampions().addAll(title.getCurrentChampions());
      }
      // Use only the current #1 contender(s) for this title
      List<Wrestler> numberOneContenders = title.getChallengers();
      if (numberOneContenders != null && !numberOneContenders.isEmpty()) {
        championship.getContenders().addAll(numberOneContenders);
      }

      // ATW-1nyv: unavailable wrestlers must not surface in the championship block either.
      // A championship whose champion (or every contender) is out drops off the card context —
      // "every championship MUST be defended" is unachievable while the champion recovers.
      boolean championUnavailable =
          championship.getChampions().stream()
              .anyMatch(w -> w.getId() != null && !availableIds.contains(w.getId()));
      if (championUnavailable) {
        log.debug(
            "Championship '{}' withheld from planning context: champion unavailable",
            title.getName());
        continue;
      }
      championship
          .getContenders()
          .removeIf(w -> w.getId() != null && !availableIds.contains(w.getId()));

      // Calculate days since last defense.
      // Query directly instead of title.getCurrentReign() — getActiveTitles() may return
      // cached detached entities whose lazy titleReigns collection cannot be initialized
      // outside the original session (causes LazyInitializationException in async context).
      Instant lastDefense =
          titleReignRepository.findByTitleAndEndDateIsNull(title).stream()
              .map(TitleReign::getStartDate)
              .findFirst()
              .orElse(null);

      // Check if there are any title matches after the start of the reign.
      // Query directly instead of title.getSegments() — same lazy-collection issue as above.
      Optional<Instant> lastMatch =
          segmentRepository.findByTitle(title).stream()
              .map(Segment::getSegmentDate)
              .max(Comparator.naturalOrder());

      if (lastMatch.isPresent() && (lastDefense == null || lastMatch.get().isAfter(lastDefense))) {
        lastDefense = lastMatch.get();
      }

      if (lastDefense != null) {
        championship.setDaysSinceLastDefense(ChronoUnit.DAYS.between(lastDefense, showDate));
      }

      championships.add(championship);
    }
    context.setChampionships(championships);

    // Held briefcases (ATW-brrz): a cash-in or champion-vs-holder angle is a strong proposal
    // candidate — give the planning AI the same visibility champions get. ATW-1nyv: an
    // unavailable holder is scrubbed — an injured wrestler cannot cash in.
    for (TitleOpportunity opportunity : titleOpportunityService.findHeld()) {
      Wrestler holder = opportunity.getWrestler();
      if (holder != null && holder.getId() != null && availableIds.contains(holder.getId())) {
        wrestlerRepository
            .findById(holder.getId())
            .ifPresent(
                w -> context.getHeldBriefcases().add(w.getName() + " — " + opportunity.getName()));
      }
    }

    // Trophy honors: past tournament glory on the roster — backstory the planning
    // AI can lean on, and a returning-trophy edition is a strong proposal candidate.
    // Unavailable wrestlers are scrubbed here too (ATW-1nyv): honors are proposal bait.
    for (Wrestler rosterWrestler : wrestlerRepository.findAll()) {
      if (rosterWrestler.getId() != null && !availableIds.contains(rosterWrestler.getId())) {
        continue;
      }
      List<String> honors = trophyReignService.trophyHonorsOf(rosterWrestler.getId());
      for (String honor : honors) {
        context.getTrophyHonors().add(rosterWrestler.getName() + " — " + honor);
      }
    }

    // Get all factions, filtered by gender constraint
    List<Faction> allFactions =
        factionService.findAll().stream()
            .filter(faction ->
                genderConstraint == null
                    || faction.getMembers().stream()
                        .anyMatch(m -> m.getGender() == genderConstraint))
            .collect(Collectors.toList());
    log.debug("Found {} factions after filtering", allFactions.size());
    context.setFactions(allFactions);

    // Get next PLE
    Optional<Show> nextPle =
        showService.getUpcomingShows(10).stream().filter(Show::isPremiumLiveEvent).findFirst();
    if (nextPle.isPresent()) {
      ShowPlanningPle ple = new ShowPlanningPle();
      ple.setPle(nextPle.get());
      context.setNextPle(ple);
    }

    ShowPlanningContextDTO dto = mapper.toDto(context);

    // ATW-1nyv: surface who was withheld so the booker sees a missing wrestler instead of a
    // silent absence. Same wiring as excludedBeatWarnings — set directly on the DTO.
    dto.setUnavailableWrestlerNames(unavailableNames);
    dto.setMinorInjuredWrestlerNames(minorlyInjuredNames);

    // ATW-1nyv: name-based channels built from entities/DTOs are scrubbed here, after mapping.
    // Recent segments, factions, and the next PLE's matches name wrestlers the roster filter
    // already excluded — the AI must not see them as bookable (or recently-active) names.
    Set<String> availableNames =
        allWrestlers.stream().map(Wrestler::getName).collect(Collectors.toSet());
    if (dto.getRecentSegments() != null) {
      dto.setRecentSegments(
          dto.getRecentSegments().stream()
              .filter(seg ->
                  seg.getParticipants() == null
                      || seg.getParticipants().isEmpty()
                      || availableNames.containsAll(seg.getParticipants()))
              .toList());
    }
    if (dto.getFactions() != null) {
      dto.getFactions()
          .forEach(faction -> {
            if (faction.getLeader() != null && !availableNames.contains(faction.getLeader())) {
              faction.setLeader(null);
            }
            faction.getMembers().removeIf(name -> !availableNames.contains(name));
          });
      // A faction with no remaining leadership or members is noise — drop it entirely.
      dto.setFactions(
          dto.getFactions().stream()
              .filter(faction -> !faction.getMembers().isEmpty() || faction.getLeader() != null)
              .toList());
    }
    if (dto.getNextPle() != null && dto.getNextPle().getMatches() != null) {
      dto.getNextPle()
          .setMatches(
              dto.getNextPle().getMatches().stream()
                  .filter(match ->
                      match.getParticipants() == null
                          || match.getParticipants().isEmpty()
                          || availableNames.containsAll(match.getParticipants()))
                  .toList());
    }

    // Stamp each rivalry with its most recent completed segment type: the prompt builder uses
    // it to classify PROMO_COOLDOWN feuds whose last appearance was a Promo. The same query
    // also feeds the stipulation memory (lastRuleNames — anti-repeat) and the rotation
    // counter (completedSegmentCount) the local planner's stipulation pick consumes.
    if (dto.getCurrentRivalries() != null) {
      dto.getCurrentRivalries()
          .forEach(rivalryDto -> {
            List<Segment> completed =
                segmentRepository.findCompletedByRivalryId(rivalryDto.getId());
            completed.stream()
                .findFirst()
                .ifPresent(seg ->
                    rivalryDto.setLastRuleNames(
                        seg.getSegmentRules().stream().map(SegmentRule::getName).toList()));
            rivalryDto.setCompletedSegmentCount(completed.size());
            completed.stream()
                .findFirst()
                .map(seg -> seg.getSegmentType().getName())
                .ifPresent(rivalryDto::setLastSegmentType);
          });
    }

    List<String> dramaLines =
        dramaEventService.getRecentEvents().stream()
            .filter(de -> de.getEventType() != DramaEventType.OUTCOME_MATRIX_RESULT)
            .filter(de ->
                de.getPrimaryWrestler() == null
                    || de.getPrimaryWrestler().getId() == null
                    || availableIds.contains(de.getPrimaryWrestler().getId()))
            .limit(15)
            .map(de ->
                "[%s] %s — %s: %s"
                    .formatted(
                        de.getEventType().getDisplayName(),
                        de.getPrimaryWrestler().getName(),
                        de.getTitle(),
                        truncateDramaDescription(de.getDescription(), 100)))
            .toList();
    dto.setRecentDramaEvents(dramaLines);

    // Inject scripted beat slots so the AI honours pre-planned match types and winner intent.
    // Beats without an explicit target show (the common case) fall back to the next pending beat
    // of every active arc — but only when all of the arc's participants are on this roster.
    // Beats with an explicit target stay on that show, and untargeted Culmination/Blowoff beats
    // are reserved for PLEs (subject to the arc's PLE appearance cap).
    Set<Long> rosterIds = allWrestlers.stream().map(Wrestler::getId).collect(Collectors.toSet());
    var beatInjection = feudScriptService.getUpcomingBeatDTOsWithExclusionsForShow(show, rosterIds);
    var scriptedBeats = beatInjection.beats();
    log.info(
        "Planning context for show '{}': {} scripted beat(s) injected, {} withheld (participants"
            + " unavailable), from an available roster of {}",
        show.getName(),
        scriptedBeats.size(),
        beatInjection.exclusions().size(),
        rosterIds.size());
    dto.setUpcomingScriptedBeats(scriptedBeats);
    // Show-attached tournament slots due on this card (ATW-xbn4): paced rounds / payoff previews
    // so the booker sees them at planning time — same treatment as scripted beats.
    var tournamentSlots =
        tournamentTemplateBookingService.previewShowAttachedTournamentSlots(show).stream()
            .map(p -> {
              var slotDto = new TournamentSlotPreviewDTO();
              slotDto.setTournamentName(p.tournamentName());
              slotDto.setTypeName(p.typeName());
              slotDto.setRuleName(p.ruleName());
              slotDto.setShape(p.shape());
              slotDto.setTitleName(p.expectedTitle() != null ? p.expectedTitle().getName() : null);
              // The entity rides along (FeudScriptBeatDTO pattern): the proposal must carry
              // it so the Edit dialog's title selector pre-selects the championship.
              slotDto.setTitle(p.expectedTitle());
              slotDto.setTeams(p.teams());
              return slotDto;
            })
            .toList();
    dto.setTournamentSlots(tournamentSlots);
    if (!tournamentSlots.isEmpty()) {
      log.info(
          "Planning context for show '{}': {} show-attached tournament slot(s) previewed",
          show.getName(),
          tournamentSlots.size());
    }
    // NPC briefcase cash-in proposals (ATW-2b9u): deterministic advisor output, previewed as
    // consent rows on the card by ShowPlanningAiService.applyBriefcaseProposals.
    briefcaseCashInAdvisorService
        .proposalsFor(show)
        .forEach(proposal -> dto.getBriefcaseProposals().add(briefcasePreviewOf(proposal)));
    // Booker-facing warnings for beats that were withheld — mirrors the MUST_BOOK warning style.
    dto.setExcludedBeatWarnings(
        beatInjection.exclusions().stream()
            .map(FeudScriptService.BeatExclusion::toWarning)
            .toList());
    // A rivalry whose arc still has a pending beat is reserved for that scripted slot. Keep it
    // out of the "unbooked rivalry" hints so the AI cannot improvise a phantom match for it —
    // including beats withheld above (the arc will pick them up when the participant returns).
    List<Long> reservedRivalryIds =
        beatInjection.exclusions().stream()
            .map(FeudScriptService.BeatExclusion::rivalryId)
            .filter(Objects::nonNull)
            .toList();
    if (!reservedRivalryIds.isEmpty()) {
      List<ShowPlanningRivalryDTO> visible =
          dto.getCurrentRivalries() == null
              ? List.of()
              : dto.getCurrentRivalries().stream()
                  .filter(r -> !reservedRivalryIds.contains(r.getId()))
                  .toList();
      dto.setCurrentRivalries(visible);
      log.info(
          "Suppressed {} arc-reserved rivalry hint(s) from the planning prompt",
          reservedRivalryIds.size());
    }

    return dto;
  }

  private static String truncateDramaDescription(final String text, final int maxLen) {
    if (text == null || text.length() <= maxLen) {
      return text == null ? "" : text;
    }
    int cut = text.lastIndexOf(' ', maxLen);
    return (cut > 0 ? text.substring(0, cut) : text.substring(0, maxLen)) + "…";
  }

  /**
   * Returns active rivalries (heat ≥ 10) not covered by the given segments, sorted by heat
   * descending. Useful for surfacing the highest-priority unbooked feuds in UI hints and dialogs.
   */
  public List<Rivalry> getUnbookedRivalriesByHeat(
      @NonNull final List<ProposedSegment> proposedSegments) {
    return getUnbookedRivalriesByHeat(proposedSegments, rivalryService.getActiveRivalries());
  }

  /**
   * Returns rivalries (heat ≥ 10) not covered by the given segments from the supplied rivalry list,
   * sorted by heat descending.
   */
  public List<Rivalry> getUnbookedRivalriesByHeat(
      @NonNull final List<ProposedSegment> proposedSegments,
      @NonNull final List<Rivalry> activeRivalries) {
    return activeRivalries.stream()
        .filter(r -> r.getHeat() >= 25)
        .filter(r -> !isRivalryCovered(r, proposedSegments))
        .sorted(Comparator.comparingInt(Rivalry::getHeat).reversed())
        .collect(Collectors.toList());
  }

  /**
   * Validates the proposed card against active rivalries.
   *
   * <ul>
   *   <li>Warnings — MUST_BOOK (heat ≥ 10): rivalry not on the card. Advisory only; the booker may
   *       acknowledge and proceed when a large roster makes full coverage impossible.
   *   <li>Errors — STIPULATION_REQUIRED (heat ≥ 30): rivalry is on the card but has no match rule.
   *       Must be fixed before approval.
   * </ul>
   */
  public CardValidationResult validateCard(
      @NonNull final List<ProposedSegment> proposedSegments,
      @NonNull final List<Rivalry> activeRivalries) {
    List<String> errors = new ArrayList<>();
    List<String> warnings = new ArrayList<>();

    List<Rivalry> requiredRivalries =
        activeRivalries.stream().filter(r -> r.getHeat() >= 25).toList();

    // Title-on-the-line and #1-contender designation are mutually exclusive segment states:
    // a segment with both flags would adjudicate as a title change AND rotate the contender —
    // swapping the champion and the #1 contender. Contender matches carry a title (the one the
    // winner becomes #1 contender for) but isTitleSegment must be false.
    for (ProposedSegment segment : proposedSegments) {
      if (Boolean.TRUE.equals(segment.getIsTitleSegment())
          && Boolean.TRUE.equals(segment.getIsContenderMatch())) {
        errors.add(
            "Invalid segment flags: '"
                + segment.getType()
                + "' is marked as both a title match and a #1 contender match — pick one"
                + " (title on the line, or title not on the line with the winner becoming the"
                + " #1 contender)");
      }
    }

    // One contender designation per title per card: two #1 contender matches for the
    // same title on one show both adjudicate as designations, and the second winner silently
    // replaces the first. Happens when a rule-only contender-deciding template assignment (e.g.
    // "Royal Rumble match decides the ATW Title's contender") matches multiple approved segments
    // carrying that rule. Any source — template assignment, AI, or hand-built card — is ambiguous
    // the same way, so this gates on the card shape, not on where the flags came from.
    Map<Long, List<String>> contenderTitlesOnCard = new LinkedHashMap<>();
    for (ProposedSegment segment : proposedSegments) {
      if (!Boolean.TRUE.equals(segment.getIsContenderMatch())
          || segment.getContenderTitleId() == null) {
        continue;
      }
      List<String> types =
          contenderTitlesOnCard.computeIfAbsent(
              segment.getContenderTitleId(), k -> new ArrayList<>());
      types.add(segment.getType() == null ? "<untyped>" : segment.getType());
    }
    for (Map.Entry<Long, List<String>> entry : contenderTitlesOnCard.entrySet()) {
      if (entry.getValue().size() > 1) {
        titleService
            .getTitleById(entry.getKey())
            .ifPresentOrElse(
                title ->
                    errors.add(
                        "Multiple #1 contender matches for '"
                            + title.getName()
                            + "' on one card ("
                            + entry.getValue().stream().collect(Collectors.joining(", "))
                            + ") — only the last-adjudicated winner would be designated. Keep one"
                            + " contender-deciding segment for the title"),
                () ->
                    errors.add(
                        "Multiple #1 contender matches for title id "
                            + entry.getKey()
                            + " on one card — only the last-adjudicated winner would be"
                            + " designated. Keep one contender-deciding segment for the title"));
      }
    }

    for (Rivalry rivalry : requiredRivalries) {
      String w1 = rivalry.getWrestler1().getName();
      String w2 = rivalry.getWrestler2().getName();

      if (!isRivalryCovered(rivalry, proposedSegments)) {
        warnings.add(
            "MUST_BOOK rivalry not on card: "
                + w1
                + " vs "
                + w2
                + " (heat="
                + rivalry.getHeat()
                + ")");
      } else if (rivalry.getHeat() >= 75) {
        Optional<ProposedSegment> matchingSegment = findCoveringSegment(rivalry, proposedSegments);
        matchingSegment.ifPresent(seg -> {
          boolean hasStipulation = seg.getRules() != null && !seg.getRules().isEmpty();
          if (!hasStipulation) {
            errors.add(
                "STIPULATION_REQUIRED rivalry booked without a stipulation: "
                    + w1
                    + " vs "
                    + w2
                    + " (heat="
                    + rivalry.getHeat()
                    + ")");
          } else {
            // STIPULATION_RATING guard: a stipulation is only legal when the rivalry's heat
            // can afford it — the authoritative version of the planner's rating gate.
            seg.getRules().stream()
                .map(segmentRuleRepository::findByName)
                .flatMap(Optional::stream)
                .filter(rule -> !rule.isBookableAtHeat(rivalry.getHeat()))
                .forEach(rule ->
                    errors.add(
                        "STIPULATION_RATING: "
                            + w1
                            + " vs "
                            + w2
                            + " (heat="
                            + rivalry.getHeat()
                            + ") cannot book '"
                            + rule.getName()
                            + "' (requires heat "
                            + rule.getIntensityRating()
                            + ")"));
            // STIPULATION_REPEAT warning: repeating the feud's last stipulation is the
            // Barbwire-three-weeks-running pattern. Deliberate blowoff rematches stay
            // possible — this is advisory, mirroring MUST_BOOK.
            boolean lastRulesOverlap =
                segmentRepository.findCompletedByRivalryId(rivalry.getId()).stream()
                    .findFirst()
                    .map(last ->
                        last.getSegmentRules().stream()
                            .map(SegmentRule::getName)
                            .anyMatch(seg.getRules()::contains))
                    .orElse(false);
            if (lastRulesOverlap) {
              warnings.add(
                  "STIPULATION_REPEAT: "
                      + w1
                      + " vs "
                      + w2
                      + " repeats the stipulation from its most recent show — vary the"
                      + " stipulation or make this a deliberate blowoff rematch");
            }
          }
        });
      }

      // PROMO_COOLDOWN guard: prompts are advisory; a Promo covering a rivalry whose most recent
      // completed segment was also a Promo books the same talking segment show after show (the
      // six-promo loop this guard was written for). Block it at approval time.
      Optional<ProposedSegment> covering = findCoveringSegment(rivalry, proposedSegments);
      if (covering.isPresent() && isPromoSegment(covering.get())) {
        boolean lastWasPromo =
            segmentRepository.findCompletedByRivalryId(rivalry.getId()).stream()
                .findFirst()
                .map(last ->
                    last.getSegmentType() != null
                        && WellKnownSegmentType.PROMO.matches(last.getSegmentType()))
                .orElse(false);
        if (lastWasPromo) {
          errors.add(
              "PROMO_COOLDOWN: "
                  + w1
                  + " vs "
                  + w2
                  + " was booked as a Promo on its most recent show — book a match or a"
                  + " different segment format instead of another Promo");
        }
      }
    }

    // Intergender enforcement: the AI is instructed not to mix genders in matches, but prompts
    // are advisory — this is the authoritative check.
    if (!gameSettingService.isIntergenderMatchesEnabled()) {
      for (ProposedSegment segment : proposedSegments) {
        if (isPromoSegment(segment) || segment.getTeams() == null) {
          continue;
        }
        Set<Gender> genders =
            segment.getTeams().stream()
                .flatMap(List::stream)
                .map(name -> wrestlerRepository.findByName(name).map(Wrestler::getGender))
                .flatMap(Optional::stream)
                .collect(Collectors.toSet());
        if (genders.size() > 1) {
          errors.add(
              "Intergender matches are disabled but this match mixes genders: "
                  + segment.getTeams().stream()
                      .map(team -> String.join(" & ", team))
                      .collect(Collectors.joining(" vs ")));
        }
      }
    }

    // Ranking-criteria gate (ATW-9ub4): to PARTICIPATE in a #1 contender match a wrestler must
    // meet the title's ranking criteria (ranked, or already a designated challenger). Skipped
    // for tournament/briefcase-sourced rows — their participants were gated at entry, and a
    // mid-tournament ranking shift must not strand the payoff.
    for (ProposedSegment segment : proposedSegments) {
      if (!Boolean.TRUE.equals(segment.getIsContenderMatch())
          || segment.getContenderTitleId() == null
          || segment.getSource() != null
              && (segment.getSource().startsWith("Tournament")
                  || segment.getSource().startsWith("Briefcase"))) {
        continue;
      }
      titleService
          .getTitleById(segment.getContenderTitleId())
          .ifPresent(title -> {
            List<Wrestler> participants = resolveParticipants(segment);
            // Unresolvable names must not silently pass the gate — an empty
            // participant list would make contendersMissingRankingCriteria report nothing,
            // deferring the failure to approval's participant resolution. Fail here with the
            // actionable cause instead.
            List<String> proposedNames =
                segment.getTeams() == null
                    ? List.of()
                    : segment.getTeams().stream()
                        .filter(Objects::nonNull)
                        .flatMap(List::stream)
                        .filter(name -> name != null && !name.isBlank())
                        .toList();
            if (participants.size() < proposedNames.size()) {
              errors.add(
                  "Participants unresolvable for the #1 contender match for '"
                      + title.getName()
                      + "': proposed ["
                      + String.join(", ", proposedNames)
                      + "] but "
                      + (proposedNames.size() - participants.size())
                      + " name(s) match no wrestler — fix the names or drop the contender"
                      + " designation");
              return;
            }
            List<Wrestler> missing =
                contenderSelectionService.contendersMissingRankingCriteria(title, participants);
            for (Wrestler wrestler : missing) {
              errors.add(
                  wrestler.getName()
                      + " does not meet ranking criteria for a #1 contender match for '"
                      + title.getName()
                      + "'");
            }
          });
    }

    return new CardValidationResult(errors, warnings);
  }

  /** Resolves a proposed segment's participants to wrestlers (by name; blank entries skipped). */
  private List<Wrestler> resolveParticipants(@NonNull final ProposedSegment segment) {
    if (segment.getTeams() == null) {
      return List.of();
    }
    return segment.getTeams().stream()
        .filter(Objects::nonNull)
        .flatMap(List::stream)
        .filter(name -> name != null && !name.isBlank())
        .map(name -> wrestlerRepository.findByName(name.trim()))
        .flatMap(Optional::stream)
        .toList();
  }

  /** True when the proposed segment's type resolves to the well-known Promo type. */
  private boolean isPromoSegment(final ProposedSegment segment) {
    if (segment.getType() == null) {
      return false;
    }
    return segmentTypeService
        .findByName(segment.getType())
        .map(WellKnownSegmentType.PROMO::matches)
        .orElseGet(() -> segment.getType().toLowerCase().contains("promo"));
  }

  /** Convenience overload — validates against live active rivalries from the database. */
  public CardValidationResult validateCard(@NonNull final List<ProposedSegment> proposedSegments) {
    return validateCard(proposedSegments, rivalryService.getActiveRivalries());
  }

  /**
   * ATW-1nyv: MUST_BOOK pressure is advisory, but it should not scold the booker for leaving an
   * injured wrestler off the card. Rivalries whose participants are ALL unavailable for this show
   * (injury or below the rest threshold) are removed from the required set; rivalries with an
   * unavailable *side* are downgraded from MUST_BOOK to a warning that names the unavailability.
   *
   * <p>Availability mirrors the planning roster: active injuries plus the condition rest threshold.
   */
  public CardValidationResult validateCard(
      @NonNull final Show show, @NonNull final List<ProposedSegment> proposedSegments) {
    Long universeId = show.getUniverse() != null ? show.getUniverse().getId() : null;
    if (universeId == null) {
      // No universe → injuries/condition are unresolvable; fall back to the unfiltered check
      // rather than crashing (pre-ATW-1nyv behavior).
      return validateCard(proposedSegments, rivalryService.getActiveRivalries());
    }
    int conditionThreshold = gameSettingService.getConditionRestThreshold();
    List<Rivalry> activeRivalries =
        rivalryService.getActiveRivalries().stream()
            .filter(r -> {
              boolean w1Available =
                  r.getWrestler1().getId() != null
                      && !isUnavailable(r.getWrestler1(), universeId, conditionThreshold);
              boolean w2Available =
                  r.getWrestler2().getId() != null
                      && !isUnavailable(r.getWrestler2(), universeId, conditionThreshold);
              return w1Available || w2Available;
            })
            .toList();
    return validateCard(proposedSegments, activeRivalries);
  }

  /**
   * ATW-1nyv: proposed participants who are unavailable for this show (active injury or condition
   * below the rest threshold). Advisory — the booker may approve anyway (e.g. an injury angle), but
   * the approval dialog surfaces these before any segment is written.
   *
   * <p>Mirrors the planning roster's availability predicate so the prompt and the approval gate can
   * never disagree.
   */
  public List<String> injuredParticipantWarnings(
      @NonNull final Show show, @NonNull final List<ProposedSegment> proposedSegments) {
    Long universeId = show.getUniverse() != null ? show.getUniverse().getId() : null;
    if (universeId == null) {
      // No universe → availability is unresolvable; no warnings (pre-ATW-1nyv behavior).
      return List.of();
    }
    int conditionThreshold = gameSettingService.getConditionRestThreshold();
    List<String> warnings = new ArrayList<>();
    // Dedup by resolved wrestler id: the same wrestler may appear id-based in one row and
    // name-based in another; one warning per unavailable wrestler keeps the dialog readable.
    Set<Long> reported = new HashSet<>();
    for (int i = 0; i < proposedSegments.size(); i++) {
      ProposedSegment ps = proposedSegments.get(i);
      final int segmentIndex = i;
      if (ps.getTeamIds() != null && !ps.getTeamIds().isEmpty()) {
        for (List<Long> team : ps.getTeamIds()) {
          if (team == null) {
            continue;
          }
          for (Long id : team) {
            if (id == null || reported.contains(id)) {
              continue;
            }
            wrestlerRepository
                .findById(id)
                .filter(w -> isUnavailable(w, universeId, conditionThreshold))
                .ifPresent(w -> {
                  reported.add(w.getId());
                  warnings.add(describeUnavailable(segmentIndex, ps, w, universeId));
                });
          }
        }
      }
      if (ps.getTeams() != null) {
        for (List<String> team : ps.getTeams()) {
          if (team == null) {
            continue;
          }
          for (String name : team) {
            if (name == null || name.isBlank()) {
              continue;
            }
            wrestlerRepository
                .findByName(name.trim())
                .filter(w -> !reported.contains(w.getId()))
                .filter(w -> isUnavailable(w, universeId, conditionThreshold))
                .ifPresent(w -> {
                  reported.add(w.getId());
                  warnings.add(describeUnavailable(segmentIndex, ps, w, universeId));
                });
          }
        }
      }
    }
    return warnings;
  }

  private String describeUnavailable(
      int index, ProposedSegment ps, Wrestler wrestler, Long universeId) {
    WrestlerState state = wrestlerService.getOrCreateState(wrestler.getId(), universeId);
    String reason =
        injuryService.getActiveInjuriesForWrestler(wrestler.getId(), universeId).isEmpty()
            ? "condition below rest threshold (" + state.getPhysicalCondition() + ")"
            : "active injury";
    return describeSegment(index, ps) + " books " + wrestler.getName() + " — " + reason;
  }

  private boolean isRivalryCovered(
      final Rivalry rivalry, final List<ProposedSegment> proposedSegments) {
    return findCoveringSegment(rivalry, proposedSegments).isPresent();
  }

  private Optional<ProposedSegment> findCoveringSegment(
      final Rivalry rivalry, final List<ProposedSegment> proposedSegments) {
    String w1 = rivalry.getWrestler1().getName();
    String w2 = rivalry.getWrestler2().getName();
    return proposedSegments.stream()
        .filter(s ->
            (rivalry.getId() != null && rivalry.getId().equals(s.getRivalryId()))
                || (s.getTeams() != null
                    && s.getTeams().stream().flatMap(List::stream).anyMatch(w1::equals)
                    && s.getTeams().stream().flatMap(List::stream).anyMatch(w2::equals)))
        .findFirst();
  }

  @Transactional
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER')")
  public void approveSegments(
      @NonNull final Show show, @NonNull final List<ProposedSegment> proposedSegments) {
    if (show.getShowDate() == null) {
      throw new IllegalStateException(
          "Cannot approve segments for show '"
              + show.getName()
              + "' (id="
              + show.getId()
              + ") "
              + "because showDate is not set.");
    }

    // Tournament marker rows (ATW-xbn4 preview) are consents, not card content — they carry
    // no participants (or placeholders) and are consumed by the show-attached booking block
    // below. Strip them before reconciliation/validation so placeholder names cannot trip
    // duplicate-participant or intergender checks.
    List<ProposedSegment> cardSegments =
        proposedSegments.stream()
            .filter(ps ->
                !ProposedSegment.SOURCE_TOURNAMENT.equals(ps.getSource())
                    && !ProposedSegment.SOURCE_BRIEFCASE.equals(ps.getSource()))
            .toList();

    reconcileTeamsWithIds(cardSegments);

    // Tournament matches must resolve — a booked draw/no-contest would stall the bracket
    // forever (owner decision). Force WINNERS on tournament-source rows.
    for (ProposedSegment ps : proposedSegments) {
      if (ProposedSegment.SOURCE_TOURNAMENT.equals(ps.getSource())
          && ps.getResult() != null
          && ps.getResult() != SegmentResult.WINNERS) {
        log.info(
            "Tournament segment proposed with result {} — forcing WINNERS so the bracket"
                + " resolves",
            ps.getResult());
        ps.setResult(SegmentResult.WINNERS);
      }
    }

    // ATW-1nyv: show-aware validation — rivalries whose participants are ALL unavailable
    // (injury/rest) don't generate MUST_BOOK pressure; the feud waits for the return.
    CardValidationResult validation = validateCard(show, cardSegments);
    if (!validation.isValid()) {
      throw new IllegalStateException(
          "Show card validation failed for '"
              + show.getName()
              + "':\n"
              + String.join("\n", validation.getErrors()));
    }
    if (validation.hasWarnings()) {
      log.warn(
          "Approving card for '{}' with {} unbooked rivalry warnings",
          show.getName(),
          validation.getWarnings().size());
    }

    validateNoDuplicateParticipants(cardSegments);
    validateTeamLayouts(cardSegments);

    // ATW-1nyv: the UI warns before calling this; approval proceeds (injury angles are legal).
    // The log keeps an audit trail of exactly when an unavailable wrestler was booked anyway.
    List<String> injuryWarnings = injuredParticipantWarnings(show, cardSegments);
    if (!injuryWarnings.isEmpty()) {
      log.warn(
          "Approving card for '{}' with {} unavailable participant(s): {}",
          show.getName(),
          injuryWarnings.size(),
          injuryWarnings);
    }

    List<Segment> segmentsToSave = new ArrayList<>();
    int currentSegmentCount = segmentRepository.findByShow(show).size();
    // Re-fetch the template (if any) attached to this transaction, once, before the loop —
    // show.getTemplate() may be a detached reference whose segmentAssignments lazy collection
    // is bound to an already-closed session (ATW-0331).
    com.github.javydreamercsw.management.domain.show.template.ShowTemplate managedTemplate =
        show.getTemplate() != null
            ? showTemplateRepository
                .findByIdWithAssignments(show.getTemplate().getId())
                .orElse(show.getTemplate())
            : null;
    for (int i = 0; i < cardSegments.size(); i++) {
      ProposedSegment proposedSegment = cardSegments.get(i);
      log.debug("Processing segment: {}", proposedSegment);
      Segment segment = new Segment();
      segment.setShow(show);
      Optional<SegmentType> segmentTypeOpt =
          segmentTypeService.findByName(proposedSegment.getType());
      if (segmentTypeOpt.isEmpty()) {
        log.warn("Segment type not found: {}. Skipping segment.", proposedSegment.getType());
        continue;
      }
      segment.setSegmentType(segmentTypeOpt.get());

      // Tournament-fed booking (ATW-oahn): when the show's template pairs this segment's type
      // with a tournament (AUTO_ATTACH), the tournament — not the AI — fills the match's
      // participants. Empty result (tournament cannot supply participants) falls through to the
      // AI-proposed path unchanged.
      Optional<ShowTemplateSegmentAssignment> tournamentAssignment =
          managedTemplate != null
              ? managedTemplate.findTournamentForSegmentType(segmentTypeOpt.get())
              : Optional.empty();
      if (tournamentAssignment.isPresent()) {
        Optional<TournamentTemplateBookingService.TournamentBooking> tournamentBooking =
            tournamentTemplateBookingService.bookTournamentFedSegment(
                tournamentAssignment.get(), segmentTypeOpt.get(), show);
        if (tournamentBooking.isPresent()) {
          Segment booked = tournamentBooking.get().segment();
          // The match mechanics created the segment (type, participants, winners, paired rule).
          // Inherit the proposal's placement and content so it slots into the card exactly
          // where the AI put it.
          booked.setSegmentOrder(currentSegmentCount + i + 1);
          booked.setSegmentDate(show.getShowDate().atStartOfDay(clock.getZone()).toInstant());
          booked.setNarration(proposedSegment.getNarration());
          booked.setSummary(proposedSegment.getSummary());
          booked.setNotes(proposedSegment.getNotes());
          booked.setRivalryId(proposedSegment.getRivalryId());
          // Title-segment state comes from the tournament payoff, not the AI proposal — the
          // adjudication path awards or defends the linked championship off these fields
          // (ATW-z963: final at the PLE / champion showcase). titleMatch=false with a non-null
          // title means contender designation (ATW-ewrp): the title attaches WITHOUT being on
          // the line and the segment flags contenderMatch, so adjudication names the winner the
          // #1 contender.
          if (tournamentBooking.get().titleMatch()) {
            booked.setIsTitleSegment(true);
            if (tournamentBooking.get().title() != null) {
              booked.getTitles().add(tournamentBooking.get().title());
            }
          } else {
            booked.setIsTitleSegment(false);
            if (tournamentBooking.get().title() != null) {
              booked.setContenderMatch(true);
              booked.getTitles().add(tournamentBooking.get().title());
            }
          }
          segmentsToSave.add(booked);
          log.info(
              "Tournament '{}' fed segment ({}) on show '{}': {}",
              tournamentBooking.get().tournament().getName(),
              tournamentBooking.get().detail(),
              show.getName(),
              segmentTypeOpt.get().getName());
          continue;
        }
        log.warn(
            "Tournament assignment for segment type '{}' on show '{}' cannot supply participants"
                + " — falling back to AI-proposed participants",
            segmentTypeOpt.get().getName());
      }

      segment.setSegmentDate(show.getShowDate().atStartOfDay(clock.getZone()).toInstant());
      segment.setNarration(proposedSegment.getNarration());
      segment.setSummary(proposedSegment.getSummary());
      segment.setNotes(proposedSegment.getNotes());
      segment.setRivalryId(proposedSegment.getRivalryId());
      segment.setSegmentOrder(currentSegmentCount + i + 1);
      segment.setIsTitleSegment(proposedSegment.getIsTitleSegment());
      if (proposedSegment.getTitles() != null && !proposedSegment.getTitles().isEmpty()) {
        // Segment.setTitles copies on assign, so even immutable caller sets are safe to
        // mutate below (title resolution, contender resolution).
        segment.setTitles(proposedSegment.getTitles());
      }
      if (proposedSegment.getTitleId() != null) {
        // Local-planner championship defense (ATW-wbch): resolve the defended title by id —
        // the real champion is on this segment, unlike the narration AI's invented context.
        titleService
            .getTitleById(proposedSegment.getTitleId())
            .ifPresent(title -> segment.getTitles().add(title));
      }
      if (Boolean.TRUE.equals(proposedSegment.getIsContenderMatch())) {
        segment.setContenderMatch(true);
        if (proposedSegment.getContenderTitleId() != null) {
          titleService
              .getTitleById(proposedSegment.getContenderTitleId())
              .ifPresent(title -> segment.getTitles().add(title));
        }
      }

      if (proposedSegment.getRefereeName() != null) {
        segment.setReferee(npcService.findByName(proposedSegment.getRefereeName()));
      }

      // First, clear existing participants if any, to re-sync
      segment.getParticipants().clear();

      // Add participants with team assignments when available. Reconciliation (above) has already
      // made teams/teamIds agree; resolve per wrestler — id first, name as fallback — so a stale
      // or hallucinated id cannot drop a wrestler whose name resolves.
      List<Wrestler> actualParticipants = new ArrayList<>();
      List<List<String>> teams =
          proposedSegment.getTeams() != null ? proposedSegment.getTeams() : List.of();
      List<List<Long>> teamIds =
          proposedSegment.getTeamIds() != null ? proposedSegment.getTeamIds() : List.of();
      int teamCount = Math.max(teams.size(), teamIds.size());
      for (int teamIndex = 0; teamIndex < teamCount; teamIndex++) {
        int teamNumber = teamIndex + 1;
        List<String> nameTeam = teamIndex < teams.size() ? teams.get(teamIndex) : List.of();
        List<Long> idTeam = teamIndex < teamIds.size() ? teamIds.get(teamIndex) : List.of();
        Set<String> unresolvedNames = new LinkedHashSet<>();
        nameTeam.stream().filter(n -> n != null && !n.isBlank()).forEach(unresolvedNames::add);
        for (int slot = 0; slot < Math.max(nameTeam.size(), idTeam.size()); slot++) {
          if (slot < idTeam.size()) {
            Optional<Wrestler> byId = wrestlerRepository.findById(idTeam.get(slot));
            if (byId.isPresent()) {
              segment.addParticipant(byId.get(), teamNumber);
              actualParticipants.add(byId.get());
              unresolvedNames.remove(byId.get().getName());
              continue;
            }
          }
          if (slot < nameTeam.size()) {
            String name = nameTeam.get(slot);
            if (name != null && !name.isBlank()) {
              wrestlerRepository
                  .findByName(name.trim())
                  .ifPresent(wrestler -> {
                    segment.addParticipant(wrestler, teamNumber);
                    actualParticipants.add(wrestler);
                  });
            }
          }
        }
      }

      // Declared result first: DRAW/NO_CONTEST clear any winner flags — a booked
      // draw/no-contest must not carry winners, and the declared result is what the
      // missing-winner warning keys off.
      segment.declareResult(
          proposedSegment.getResult() != null
              ? proposedSegment.getResult()
              : SegmentResult.WINNERS);
      if (segment.getResult() != SegmentResult.WINNERS
          && proposedSegment.getWinners() != null
          && !proposedSegment.getWinners().isEmpty()) {
        log.info(
            "AI proposed result {} with winners {} for segment — clearing winners",
            segment.getResult(),
            proposedSegment.getWinners());
      }
      if (segment.getResult() == SegmentResult.WINNERS) {
        // Set winners — prefer ID-based lookup, fall back to name
        List<Wrestler> actualWinners = new ArrayList<>();
        if (proposedSegment.getWinners() != null && !proposedSegment.getWinners().isEmpty()) {
          for (String winnerName : proposedSegment.getWinners()) {
            wrestlerRepository.findByName(winnerName).ifPresent(actualWinners::add);
          }
        }
        segment.setWinners(actualWinners);
      }

      if (proposedSegment.getRules() != null && !proposedSegment.getRules().isEmpty()) {
        List<SegmentRule> newSegmentRules =
            proposedSegment.getRules().stream()
                .map(ruleName -> segmentRuleRepository.findByName(ruleName))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
        segment.syncSegmentRules(newSegmentRules);
      }

      // Template AUTO_ATTACH rules (ATW-0331): deterministically merge rules assigned to the
      // show's template — type-paired rows when this segment's type matches, rule-only rows on
      // every match segment. Runs after the AI-proposed rules so it is visible on approval.
      if (managedTemplate != null
          && !WellKnownSegmentType.PROMO.matches(segment.getSegmentType())) {
        List<SegmentRule> merged = new ArrayList<>(segment.getSegmentRules());
        managedTemplate
            .getTypePairedAutoAttachAssignments()
            .forEach(a -> {
              if (a.getSegmentType().getId().equals(segment.getSegmentType().getId())
                  && merged.stream().noneMatch(r -> r.getId().equals(a.getSegmentRule().getId()))) {
                merged.add(a.getSegmentRule());
              }
            });
        managedTemplate
            .getRuleAutoAttachAssignments()
            .forEach(a -> {
              if (merged.stream().noneMatch(r -> r.getId().equals(a.getSegmentRule().getId()))) {
                merged.add(a.getSegmentRule());
              }
            });
        if (merged.size() != segment.getSegmentRules().size()) {
          log.debug(
              "Auto-attached {} template rule(s) to segment of type {}",
              merged.size() - segment.getSegmentRules().size(),
              segment.getSegmentType().getName());
          segment.syncSegmentRules(merged);
        }

        // Contender-deciding assignments: a row declaring contenderTitle flags its matching
        // segments as #1 contender determinations (e.g. the Rumble on the All Time Rumble PLE).
        // The title attaches but is NOT on the line — adjudication designates the winner as the
        // title's next #1 contender. Title segments and tournament-fed contender payoffs already
        // carry their own contender/title semantics and are left untouched.
        managedTemplate.getSegmentAssignments().stream()
            .filter(a -> a.getContenderTitle() != null)
            .filter(a -> matchesSegment(a, segment))
            .findFirst()
            .ifPresent(a -> {
              if (!Boolean.TRUE.equals(segment.getIsTitleSegment())
                  && !segment.isContenderMatch()) {
                segment.setContenderMatch(true);
                segment.getTitles().add(a.getContenderTitle());
                log.info(
                    "Segment '{}' decides the #1 contender for '{}' (template assignment)",
                    segment.getSegmentType().getName(),
                    a.getContenderTitle().getName());
              }
            });
      }
      segmentsToSave.add(segment);
    }

    // One-time show-attached tournaments (ATW-xbn4): the payoff books on the host show itself,
    // paced rounds book on earlier weekly shows — no template row involved. The template path
    // below stays for recurring tournaments. Never blocks approval: empty results add nothing.
    // The planning grid previews these slots (source="Tournament"): every preview row that
    // survived the booker's edits consents to one booking of its type, and deleting rows trims
    // the bookings accordingly (keep 2 of 3 round rows → 2 book). A card with no preview rows
    // (hand-built, or previews dropped) falls back to booking everything due — the slots are
    // required unless the booker visibly trimmed them on the card.
    List<ProposedSegment> tournamentRows =
        proposedSegments.stream().filter(ps -> "Tournament".equals(ps.getSource())).toList();
    List<String> remainingConsents =
        tournamentRows.stream()
            .map(ProposedSegment::getType)
            .collect(Collectors.toCollection(ArrayList::new));
    List<TournamentTemplateBookingService.TournamentBooking> showAttachedBookings =
        tournamentTemplateBookingService.bookShowAttachedTournamentSegments(show);
    for (TournamentTemplateBookingService.TournamentBooking booking : showAttachedBookings) {
      String type = booking.segment().getSegmentType().getName();
      if (!remainingConsents.isEmpty()) {
        int consentIndex = remainingConsents.indexOf(type);
        if (consentIndex < 0) {
          log.info(
              "Show-attached tournament '{}' trimmed on '{}': the booker removed that slot"
                  + " from the planning card",
              booking.tournament().getName(),
              show.getName());
          continue;
        }
        remainingConsents.remove(consentIndex);
      }
      Segment booked = booking.segment();
      booked.setSegmentOrder(segmentRepository.findByShow(show).size() + 1 + segmentsToSave.size());
      booked.setSegmentDate(show.getShowDate().atStartOfDay(clock.getZone()).toInstant());
      // Same contract as the template path: titleMatch=true puts the title on the line;
      // titleMatch=false with a title designates a contender (ATW-ewrp).
      if (booking.titleMatch()) {
        booked.setIsTitleSegment(true);
        if (booking.title() != null) {
          booked.getTitles().add(booking.title());
        }
      } else {
        booked.setIsTitleSegment(false);
        if (booking.title() != null) {
          booked.setContenderMatch(true);
          booked.getTitles().add(booking.title());
        }
      }
      segmentsToSave.add(booked);
      log.info(
          "Show-attached tournament '{}' booked on '{}': {}",
          booking.tournament().getName(),
          show.getName(),
          booking.detail());
    }

    // Tournament pacing on weekly shows (ATW-z963): a tournament-only AUTO_ATTACH assignment on
    // this template books the bracket's next paced match(es) as extra card slots — the AI does
    // not propose them. PLE payoffs are NOT booked here; the PLE path (bookTournamentFedSegment)
    // owns them. Never blocks approval: empty results simply add nothing.
    if (managedTemplate != null && !show.isPremiumLiveEvent()) {
      for (ShowTemplateSegmentAssignment ta : managedTemplate.getTournamentAssignments()) {
        for (TournamentTemplateBookingService.TournamentBooking booking :
            tournamentTemplateBookingService.bookWeeklyRounds(ta, show)) {
          Segment booked = booking.segment();
          booked.setSegmentOrder(
              segmentRepository.findByShow(show).size() + 1 + segmentsToSave.size());
          booked.setSegmentDate(show.getShowDate().atStartOfDay(clock.getZone()).toInstant());
          segmentsToSave.add(booked);
          log.info(
              "Tournament '{}' paced round onto weekly show '{}': {}",
              booking.tournament().getName(),
              show.getName(),
              booking.detail());
        }
      }
    }

    // NPC briefcase cash-in consent rows (ATW-2b9u): every kept row books its cash-in; a
    // candidate with no row on the card was declined by the booker (cooldown). The setting gate
    // makes the whole block inert when the feature is off. Never blocks approval: per-row
    // try/catch — a failed cash-in is logged, not propagated.
    if (gameSettingService.isNpcBriefcaseCashInEnabled()) {
      bookBriefcaseConsents(show, proposedSegments, cardSegments, segmentsToSave);
    }

    segmentRepository.saveAll(segmentsToSave);
    log.debug("Approved and saved {} segments for show: {}", segmentsToSave.size(), show.getName());
    // Auto-complete any pending arc beat whose participants match a saved card segment — this is
    // the primary completion path for beats with no target show (ATW-1csz). Runs BEFORE
    // markBeatsBookedForShow so participant matching sees the still-PENDING state and the beat
    // ends COMPLETED (linked to its segment), not merely BOOKED.
    for (Segment segment : segmentsToSave) {
      feudScriptService.autoCompleteBeatForSegment(segment);
    }
    // Booked beats drop out of AI planning queries (PENDING-only) so the slot cannot be
    // double-booked, while remaining visible/editable on the arc card. Only beats that actually
    // target this show flip to BOOKED; beats without a target show stay completable by
    // participant matching.
    feudScriptService.markBeatsBookedForShow(show);
    eventPublisher.publishEvent(new SegmentsApprovedEvent(this, show));
  }

  /**
   * Books the briefcase cash-ins consented to on the approved card (ATW-2b9u). A kept row with a
   * live advisor candidate books per its {@code briefcaseMode}: PLANNED appends a cash-in segment,
   * AMBUSH inserts one right after the champion's card match (downgrading to PLANNED when the
   * champion's match was removed), RUN_IN stays inert. A candidate with no row was declined — the
   * cooldown records it. Identity is {@code briefcaseOpportunityId}: booker edits to a row never
   * change what books.
   */
  private void bookBriefcaseConsents(
      Show show,
      List<ProposedSegment> proposedSegments,
      List<ProposedSegment> cardSegments,
      List<Segment> segmentsToSave) {
    List<BriefcaseCashInAdvisorService.BriefcaseProposal> candidates =
        briefcaseCashInAdvisorService.proposalsFor(show);
    List<ProposedSegment> briefcaseRows =
        proposedSegments.stream()
            .filter(ps -> ProposedSegment.SOURCE_BRIEFCASE.equals(ps.getSource()))
            .toList();
    for (BriefcaseCashInAdvisorService.BriefcaseProposal candidate : candidates) {
      Long opportunityId = candidate.opportunity().getId();
      ProposedSegment keptRow =
          briefcaseRows.stream()
              .filter(ps -> opportunityId.equals(ps.getBriefcaseOpportunityId()))
              .findFirst()
              .orElse(null);
      if (keptRow == null) {
        try {
          titleOpportunityService.recordDecline(opportunityId);
          log.info(
              "Briefcase proposal for '{}' declined on '{}' (row deleted) — cooldown recorded",
              candidate.opportunity().getName(),
              show.getName());
        } catch (Exception e) {
          log.warn(
              "Failed to record briefcase decline for opportunity {}: {}",
              opportunityId,
              e.getMessage());
        }
        continue;
      }
      BriefcaseCashInMode mode =
          keptRow.getBriefcaseMode() != null
              ? keptRow.getBriefcaseMode()
              : BriefcaseCashInMode.PLANNED;
      switch (mode) {
        case PLANNED -> bookPlannedCashIn(show, candidate, segmentsToSave);
        case AMBUSH -> {
          Segment championSegment =
              championSegmentOnCard(show, cardSegments, segmentsToSave, candidate);
          if (championSegment != null) {
            bookAmbushAfterChampion(show, candidate, championSegment, segmentsToSave);
          } else {
            log.info(
                "Ambush proposal for '{}' downgraded to PLANNED on '{}': the champion's match"
                    + " is not on the submitted card",
                candidate.opportunity().getName(),
                show.getName());
            bookPlannedCashIn(show, candidate, segmentsToSave);
          }
        }
        case RUN_IN ->
            log.info(
                "RUN_IN briefcase proposal for '{}' is inert on '{}' (ATW-qsm9 wires the trigger)",
                candidate.opportunity().getName(),
                show.getName());
      }
    }
    // Stale rows (candidate lapsed between card load and approval) are ignored — never booked,
    // never declined.
    for (ProposedSegment row : briefcaseRows) {
      boolean hasCandidate =
          candidates.stream()
              .anyMatch(c -> c.opportunity().getId().equals(row.getBriefcaseOpportunityId()));
      if (!hasCandidate) {
        log.info(
            "Ignoring stale briefcase row (opportunity {}) on '{}': no live advisor candidate",
            row.getBriefcaseOpportunityId(),
            show.getName());
      }
    }
  }

  /** Books a planned cash-in segment, appending it after the existing card. */
  private void bookPlannedCashIn(
      Show show,
      BriefcaseCashInAdvisorService.BriefcaseProposal candidate,
      List<Segment> segmentsToSave) {
    try {
      Segment segment =
          titleOpportunityService.cashIn(
              candidate.opportunity().getId(), candidate.title().getId(), show.getId());
      segment.setSegmentOrder(
          segmentRepository.findByShow(show).size() + 1 + segmentsToSave.size());
      segment.setSegmentDate(show.getShowDate().atStartOfDay(clock.getZone()).toInstant());
      segmentsToSave.add(segment);
      log.info(
          "Briefcase cash-in booked on '{}': {} challenges for {}",
          show.getName(),
          candidate.opportunity().getWrestler().getName(),
          candidate.title().getName());
    } catch (Exception e) {
      log.warn(
          "Briefcase cash-in for opportunity {} failed on '{}': {}",
          candidate.opportunity().getId(),
          show.getName(),
          e.getMessage());
    }
  }

  /** Books an ambush segment immediately after the champion's match on the card. */
  private void bookAmbushAfterChampion(
      Show show,
      BriefcaseCashInAdvisorService.BriefcaseProposal candidate,
      Segment championSegment,
      List<Segment> segmentsToSave) {
    try {
      Segment segment =
          titleOpportunityService.bookAmbush(
              candidate.opportunity().getId(),
              candidate.title().getId(),
              show.getId(),
              championSegment);
      int championOrder = championSegment.getSegmentOrder();
      // Bump every pending segment below the champion's match down one slot, then insert.
      for (Segment pending : segmentsToSave) {
        if (pending.getSegmentOrder() > championOrder) {
          pending.setSegmentOrder(pending.getSegmentOrder() + 1);
        }
      }
      segment.setSegmentOrder(championOrder + 1);
      segment.setSegmentDate(show.getShowDate().atStartOfDay(clock.getZone()).toInstant());
      segmentsToSave.add(segment);
      log.info(
          "Briefcase ambush booked on '{}' right after segment {}: {} vs {}",
          show.getName(),
          championOrder,
          candidate.opportunity().getWrestler().getName(),
          candidate.champions().stream().map(Wrestler::getName).collect(Collectors.joining(" & ")));
    } catch (Exception e) {
      log.warn(
          "Briefcase ambush for opportunity {} failed on '{}': {}",
          candidate.opportunity().getId(),
          show.getName(),
          e.getMessage());
    }
  }

  /**
   * The champion's non-promo match on the submitted card: an in-memory card segment carrying the
   * champion's name (the card is reconciled but not yet persisted), or a segment already saved to
   * the show by a previous approval.
   */
  private Segment championSegmentOnCard(
      Show show,
      List<ProposedSegment> cardSegments,
      List<Segment> segmentsToSave,
      BriefcaseCashInAdvisorService.BriefcaseProposal candidate) {
    List<String> championNames = candidate.champions().stream().map(Wrestler::getName).toList();
    // In-memory first: the champion's match may be part of this very approval.
    for (ProposedSegment ps : cardSegments) {
      if (ps.getTeams() == null
          || (ps.getType() != null && ps.getType().toLowerCase(Locale.ROOT).contains("promo"))) {
        continue;
      }
      boolean hasChampion =
          ps.getTeams().stream().flatMap(List::stream).anyMatch(championNames::contains);
      if (hasChampion) {
        // Find the corresponding saved/pending segment (same approval saves them together).
        return segmentsToSave.stream()
            .filter(s ->
                s.getWrestlers() != null
                    && s.getWrestlers().stream().anyMatch(w -> championNames.contains(w.getName())))
            .findFirst()
            .orElse(null);
      }
    }
    // Fallback: already-persisted segments on the show (previous approval).
    return segmentRepository.findByShowOrderBySegmentOrderAsc(show).stream()
        .filter(s ->
            s.getWrestlers() != null
                && s.getWrestlers().stream().anyMatch(w -> championNames.contains(w.getName())))
        .reduce((first, second) -> second) // highest order
        .orElse(null);
  }

  /**
   * Makes each segment's {@code teams} (names) and {@code teamIds} consistent before validation and
   * persistence, because the AI can emit arrays that disagree — and approval persists from IDs
   * while the planning grid and edit dialog display names, so a mismatch makes phantom participants
   * appear or real ones vanish.
   *
   * <p>Precedence: names win when every name resolves to a real wrestler (models copy roster names
   * reliably but hallucinate id numbers — observed: teamIds referencing nonexistent rows and
   * pulling in the wrong wrestler, which intergender validation then rejected). Otherwise — blank
   * or unresolvable names — teamIds are the fallback and names are derived from them.
   */
  private void reconcileTeamsWithIds(final List<ProposedSegment> proposedSegments) {
    for (ProposedSegment ps : proposedSegments) {
      boolean hasNames = ps.getTeams() != null && !ps.getTeams().isEmpty();
      boolean hasIds = ps.getTeamIds() != null && !ps.getTeamIds().isEmpty();
      if (!hasNames && !hasIds) {
        continue;
      }
      if (hasNames && allNamesResolve(ps.getTeams())) {
        List<List<Long>> ids = idsFromNames(ps.getTeams());
        if (ids == null) {
          // A resolved wrestler has no id (not yet persisted) — names must stay authoritative,
          // so drop the AI's ids entirely and let approval resolve from names.
          log.info("Cleared teamIds for a {} segment: a named participant has no id", ps.getType());
          ps.setTeamIds(null);
        } else if (!ids.equals(ps.getTeamIds())) {
          log.info(
              "Rebuilt teamIds from names for a {} segment: {} -> {}",
              ps.getType(),
              ps.getTeamIds(),
              ids);
          ps.setTeamIds(ids);
        }
      } else if (hasIds) {
        List<List<String>> names = namesFromIds(ps.getTeamIds());
        List<List<String>> current = ps.getTeams() == null ? List.of() : ps.getTeams();
        if (!current.equals(names)) {
          log.info(
              "Rebuilt teams from teamIds for a {} segment: {} -> {}",
              ps.getType(),
              current,
              names);
          ps.setTeams(names);
        }
      }
    }
  }

  /** True when every entry is non-blank and resolves to a wrestler by name. */
  private boolean allNamesResolve(final List<List<String>> teams) {
    return teams.stream()
        .filter(Objects::nonNull)
        .flatMap(List::stream)
        .allMatch(name ->
            name != null
                && !name.isBlank()
                && wrestlerRepository.findByName(name.trim()).isPresent());
  }

  /**
   * Whether a template assignment targets a segment: type-paired rows match the segment's type,
   * rule-only rows match any of the segment's rules, type+rule rows must match both. Mirrors the
   * targeting semantics of the AUTO_ATTACH rule merge above.
   */
  private boolean matchesSegment(
      @NonNull final ShowTemplateSegmentAssignment assignment, @NonNull final Segment segment) {
    boolean typeMatches =
        assignment.getSegmentType() == null
            || (segment.getSegmentType() != null
                && assignment.getSegmentType().getId().equals(segment.getSegmentType().getId()));
    boolean ruleMatches =
        assignment.getSegmentRule() == null
            || segment.getSegmentRules().stream()
                .anyMatch(r -> r.getId().equals(assignment.getSegmentRule().getId()));
    return assignment.getSegmentType() != null || assignment.getSegmentRule() != null
        ? typeMatches && ruleMatches
        : false;
  }

  /** Team ids resolved from names; null when any named wrestler has no id (not persisted). */
  private List<List<Long>> idsFromNames(final List<List<String>> teams) {
    List<List<Long>> ids = new ArrayList<>();
    for (List<String> team : teams) {
      List<Long> teamIds = new ArrayList<>();
      if (team != null) {
        for (String name : team) {
          Optional<Wrestler> wrestler = wrestlerRepository.findByName(name.trim());
          if (wrestler.isEmpty() || wrestler.get().getId() == null) {
            return null;
          }
          teamIds.add(wrestler.get().getId());
        }
      }
      ids.add(teamIds);
    }
    return ids;
  }

  private List<List<String>> namesFromIds(final List<List<Long>> teamIds) {
    List<List<String>> names = new ArrayList<>();
    for (List<Long> team : teamIds) {
      List<String> teamNames = new ArrayList<>();
      if (team != null) {
        for (Long id : team) {
          String name = wrestlerRepository.findById(id).map(Wrestler::getName).orElse(null);
          if (name != null) {
            teamNames.add(name);
          } else {
            log.warn("teamIds reference wrestler id {} which does not exist; dropping it", id);
          }
        }
      }
      names.add(teamNames);
    }
    return names;
  }

  /** Maps an advisor proposal to the planning-card preview DTO (ATW-2b9u). */
  private BriefcaseCashInPreviewDTO briefcasePreviewOf(
      BriefcaseCashInAdvisorService.BriefcaseProposal proposal) {
    BriefcaseCashInPreviewDTO dto = new BriefcaseCashInPreviewDTO();
    dto.setOpportunityId(proposal.opportunity().getId());
    dto.setTitleId(proposal.title().getId());
    dto.setMode(proposal.mode().name());
    dto.setHolderName(proposal.opportunity().getWrestler().getName());
    dto.setTitleName(proposal.title().getName());
    proposal.champions().forEach(champion -> dto.getChampionNames().add(champion.getName()));
    proposal.champions().forEach(champion -> dto.getTeams().add(List.of(champion.getName())));
    dto.getTeams().add(List.of(proposal.opportunity().getWrestler().getName()));
    dto.setSummary(
        "NPC briefcase cash-in — "
            + proposal.opportunity().getWrestler().getName()
            + " challenges for "
            + proposal.title().getName());
    return dto;
  }

  private void validateNoDuplicateParticipants(final List<ProposedSegment> proposedSegments) {
    for (int i = 0; i < proposedSegments.size(); i++) {
      ProposedSegment ps = proposedSegments.get(i);
      String segmentLabel = describeSegment(i, ps);

      if (ps.getTeamIds() != null && !ps.getTeamIds().isEmpty()) {
        Set<Long> seen = new HashSet<>();
        for (List<Long> team : ps.getTeamIds()) {
          if (team == null) {
            continue;
          }
          for (Long id : team) {
            if (!seen.add(id)) {
              String name =
                  wrestlerRepository.findById(id).map(w -> w.getName()).orElse("ID " + id);
              throw new IllegalArgumentException(
                  "'"
                      + name
                      + "' appears in multiple teams in the "
                      + segmentLabel
                      + ". Edit the segment and remove the duplicate before approving.");
            }
          }
        }
      } else if (ps.getTeams() != null && !ps.getTeams().isEmpty()) {
        Set<String> seen = new HashSet<>();
        for (List<String> team : ps.getTeams()) {
          if (team == null) {
            continue;
          }
          for (String name : team) {
            if (!seen.add(name)) {
              throw new IllegalArgumentException(
                  "'"
                      + name
                      + "' appears in multiple teams in the "
                      + segmentLabel
                      + ". Edit the segment and remove the duplicate before approving.");
            }
          }
        }
      }
    }
  }

  /**
   * Rejects team-type segments whose team layout does not match the type's participant shape — e.g.
   * a "Tag Team" proposal with team 1 filled and team 2 empty. Participants are modeled as flat
   * {@code teams} lists (team index → member names/ids); a tag layout needs at least two teams of
   * at least one wrestler each, so a single-team (or empty-second-team) proposal would otherwise
   * persist as a phantom match with one side missing.
   */
  private void validateTeamLayouts(final List<ProposedSegment> proposedSegments) {
    for (int i = 0; i < proposedSegments.size(); i++) {
      ProposedSegment ps = proposedSegments.get(i);
      if (ps.getType() == null || isPromoSegment(ps) || !isTagTeamSegment(ps)) {
        continue;
      }
      int nameTeams = filledTeams(ps.getTeams());
      int idTeams = filledTeams(ps.getTeamIds());
      if (Math.max(nameTeams, idTeams) < 2) {
        throw new IllegalArgumentException(
            describeSegment(i, ps)
                + " needs two teams for a Tag Team match — team 2 is missing or empty."
                + " Edit the segment and assign wrestlers to both teams before approving.");
      }
    }
  }

  /**
   * True when the proposal's type resolves to the well-known Tag Team type — by the AI's display
   * name ("Tag Team") normalized to the code, or via the {@link SegmentType} entity looked up by
   * name (which carries the authoritative code).
   */
  private boolean isTagTeamSegment(ProposedSegment ps) {
    if (ps.getType() == null) {
      return false;
    }
    String normalized = ps.getType().trim().toLowerCase().replace(' ', '_').replace('-', '_');
    if (WellKnownSegmentType.TAG_TEAM.getCode().equals(normalized)) {
      return true;
    }
    return segmentTypeService
        .findByName(ps.getType())
        .map(WellKnownSegmentType.TAG_TEAM::matches)
        .orElse(false);
  }

  /** Number of non-empty teams in a team layout (names or ids); null-safe. */
  private static int filledTeams(List<?> teams) {
    if (teams == null) {
      return 0;
    }
    return (int) teams.stream().filter(team -> team instanceof List<?> l && !l.isEmpty()).count();
  }

  /**
   * Grid-position label for a proposed segment in error messages. Names the segment by its summary
   * (shown in the grid) and participants rather than a bare position number: deletions shift the
   * numbering, leaving the booker hunting for a row that no longer exists.
   */
  private String describeSegment(int index, ProposedSegment ps) {
    String summary = ps.getSummary();
    String participants =
        ps.getTeams() == null
            ? ""
            : ps.getTeams().stream().flatMap(List::stream).collect(Collectors.joining(", "));
    return String.format(
        "%s segment (%s%s%s)",
        ordinal(index + 1),
        ps.getType() == null ? "unknown type" : ps.getType(),
        summaryPart(summary),
        participants.isEmpty() ? "" : " — " + participants);
  }

  private String summaryPart(String summary) {
    if (summary == null || summary.isBlank()) {
      return "";
    }
    String trimmed = summary.trim();
    return ", \"" + (trimmed.length() > 60 ? trimmed.substring(0, 60) + "…" : trimmed) + "\"";
  }

  private String ordinal(int n) {
    int mod100 = n % 100;
    if (mod100 >= 11 && mod100 <= 13) {
      return n + "th";
    }
    return switch (n % 10) {
      case 1 -> n + "st";
      case 2 -> n + "nd";
      case 3 -> n + "rd";
      default -> n + "th";
    };
  }

  private boolean isUnavailable(
      final Wrestler wrestler, final Long universeId, final int conditionThreshold) {
    // Canonical predicate lives on WrestlerService (ATW-1nyv) so every booking layer agrees.
    return !wrestlerService.isAvailableForBooking(wrestler.getId(), universeId, conditionThreshold);
  }
}
