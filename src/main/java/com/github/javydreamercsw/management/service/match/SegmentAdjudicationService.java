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
package com.github.javydreamercsw.management.service.match;

import com.github.javydreamercsw.base.security.GeneralSecurityUtils;
import com.github.javydreamercsw.management.domain.campaign.WrestlerAlignment;
import com.github.javydreamercsw.management.domain.faction.Faction;
import com.github.javydreamercsw.management.domain.feud.MultiWrestlerFeud;
import com.github.javydreamercsw.management.domain.league.*;
import com.github.javydreamercsw.management.domain.outcome.OutcomeMatrixCategory;
import com.github.javydreamercsw.management.domain.rivalry.Rivalry;
import com.github.javydreamercsw.management.domain.rivalry.RivalryIntensity;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentParticipant;
import com.github.javydreamercsw.management.domain.show.segment.SegmentRepository;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.rule.BumpSource;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.team.Team;
import com.github.javydreamercsw.management.domain.team.TeamMember;
import com.github.javydreamercsw.management.domain.team.TeamRepository;
import com.github.javydreamercsw.management.domain.title.ChampionshipType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.title.TitleReign;
import com.github.javydreamercsw.management.domain.title.TitleRepository;
import com.github.javydreamercsw.management.domain.tournament.TournamentEntry;
import com.github.javydreamercsw.management.domain.tournament.TournamentEntryStatus;
import com.github.javydreamercsw.management.domain.tournament.TournamentMatch;
import com.github.javydreamercsw.management.domain.tournament.TournamentMatchRepository;
import com.github.javydreamercsw.management.domain.tournament.TournamentStatus;
import com.github.javydreamercsw.management.domain.world.Arena;
import com.github.javydreamercsw.management.domain.world.Location;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.event.ChampionDefeatedEvent;
import com.github.javydreamercsw.management.event.ChampionshipChangeEvent;
import com.github.javydreamercsw.management.event.ChampionshipDefendedEvent;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.achievement.ScriptedAchievementEvaluator;
import com.github.javydreamercsw.management.service.campaign.AlignmentService;
import com.github.javydreamercsw.management.service.campaign.WrestlerStatusService;
import com.github.javydreamercsw.management.service.faction.FactionService;
import com.github.javydreamercsw.management.service.feud.FeudResolutionService;
import com.github.javydreamercsw.management.service.feud.MultiWrestlerFeudService;
import com.github.javydreamercsw.management.service.legacy.LegacyService;
import com.github.javydreamercsw.management.service.outcome.OutcomeMatrixService;
import com.github.javydreamercsw.management.service.relationship.WrestlerRelationshipService;
import com.github.javydreamercsw.management.service.ringside.RingsideActionService;
import com.github.javydreamercsw.management.service.ringside.RingsideAiService;
import com.github.javydreamercsw.management.service.rivalry.RivalryService;
import com.github.javydreamercsw.management.service.show.ShowService;
import com.github.javydreamercsw.management.service.title.ContenderSelectionService;
import com.github.javydreamercsw.management.service.title.TitleOpportunityService;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.wrestler.RetirementService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import com.github.javydreamercsw.utils.DiceBag;
import jakarta.annotation.Nullable;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class SegmentAdjudicationService {

  private final RivalryService rivalryService;
  private final WrestlerService wrestlerService;
  private final FeudResolutionService feudResolutionService;
  private final MultiWrestlerFeudService feudService;
  private final Random random;
  private final TitleService titleService;
  private final MatchFulfillmentRepository matchFulfillmentRepository;
  private final LeagueRosterRepository leagueRosterRepository;
  private final LeagueRepository leagueRepository;
  private final LegacyService legacyService;
  private final FactionService factionService;
  private final RingsideActionService ringsideActionService;
  private final RingsideAiService ringsideAiService;
  private final RetirementService retirementService;
  final GameSettingService gameSettingService;
  private final WrestlerRelationshipService relationshipService;
  private final WrestlerStatusService wrestlerStatusService;
  private final UniverseContextService universeContextService;
  @Autowired private ApplicationEventPublisher eventPublisher;

  @Setter(onMethod_ = {@Autowired, @Lazy})
  private ShowService showService;

  // Field-injected to avoid changing the constructor (unit tests build this service manually).
  // Null-safe: when null (unit tests), reattach() is a no-op.
  @Setter(onMethod_ = {@Autowired})
  private SegmentRepository segmentRepository;

  // Field-injected for the same reason — null-safe, falls back to wrestler.getAlignment().
  @Setter(onMethod_ = {@Autowired})
  private AlignmentService alignmentService;

  @Setter(onMethod_ = {@Autowired})
  private OutcomeMatrixService outcomeMatrixService;

  // Field-injected for the same reason — null-safe, scripted achievement evaluation is skipped
  // when null (unit tests).
  @Setter(onMethod_ = {@Autowired})
  private ScriptedAchievementEvaluator scriptedAchievementEvaluator;

  // Field-injected for the same reason — null-safe, consecutive-wins tracking is skipped
  // when null (unit tests).
  @Setter(onMethod_ = {@Autowired})
  private WrestlerRepository wrestlerRepository;

  // Field-injected for the same reason — null-safe, contender automation is skipped
  // when null (unit tests).
  @Setter(onMethod_ = {@Autowired})
  private ContenderSelectionService contenderSelectionService;

  // Field-injected for the same reason — null-safe, champion-slayer detection is skipped
  // when null (unit tests).
  @Setter(onMethod_ = {@Autowired})
  private TitleRepository titleRepository;

  // Field-injected for the same reason — null-safe, briefcase grants are skipped when null
  // (unit tests). Lazy because TitleOpportunityService depends on NPCSegmentResolutionService,
  // which participates in this service's adjudication transactions.
  @Setter(onMethod_ = {@Autowired, @Lazy})
  private TitleOpportunityService titleOpportunityService;

  // Field-injected for the same reason — null-safe, briefcase grants are skipped when null
  // (unit tests).
  @Setter(onMethod_ = {@Autowired})
  private TournamentMatchRepository tournamentMatchRepository;

  // Field-injected for the same reason — null-safe, team fans accrual is skipped when null
  // (unit tests).
  @Setter(onMethod_ = {@Autowired})
  private TeamRepository teamRepository;

  @Autowired
  public SegmentAdjudicationService(
      final RivalryService rivalryService,
      final WrestlerService wrestlerService,
      final FeudResolutionService feudResolutionService,
      final MultiWrestlerFeudService feudService,
      final TitleService titleService,
      final MatchFulfillmentRepository matchFulfillmentRepository,
      final LeagueRepository leagueRepository,
      final LeagueRosterRepository leagueRosterRepository,
      final LegacyService legacyService,
      final FactionService factionService,
      final RingsideActionService ringsideActionService,
      final RingsideAiService ringsideAiService,
      final RetirementService retirementService,
      final GameSettingService gameSettingService,
      final WrestlerRelationshipService relationshipService,
      final WrestlerStatusService wrestlerStatusService,
      final UniverseContextService universeContextService) {
    this(
        rivalryService,
        wrestlerService,
        feudResolutionService,
        feudService,
        titleService,
        matchFulfillmentRepository,
        leagueRepository,
        leagueRosterRepository,
        legacyService,
        factionService,
        ringsideActionService,
        ringsideAiService,
        retirementService,
        gameSettingService,
        relationshipService,
        wrestlerStatusService,
        universeContextService,
        new Random());
  }

  public SegmentAdjudicationService(
      final RivalryService rivalryService,
      final WrestlerService wrestlerService,
      final FeudResolutionService feudResolutionService,
      final MultiWrestlerFeudService feudService,
      final TitleService titleService,
      final MatchFulfillmentRepository matchFulfillmentRepository,
      final LeagueRepository leagueRepository,
      final LeagueRosterRepository leagueRosterRepository,
      final LegacyService legacyService,
      final FactionService factionService,
      final RingsideActionService ringsideActionService,
      final RingsideAiService ringsideAiService,
      final RetirementService retirementService,
      final GameSettingService gameSettingService,
      final WrestlerRelationshipService relationshipService,
      final WrestlerStatusService wrestlerStatusService,
      final UniverseContextService universeContextService,
      final Random random) {
    this(
        new Dependencies(
            rivalryService,
            wrestlerService,
            feudResolutionService,
            feudService,
            titleService,
            matchFulfillmentRepository,
            leagueRepository,
            leagueRosterRepository,
            legacyService,
            factionService,
            ringsideActionService,
            ringsideAiService,
            retirementService,
            gameSettingService,
            relationshipService,
            wrestlerStatusService,
            universeContextService,
            random));
  }

  public SegmentAdjudicationService(final Dependencies dep) {
    this.rivalryService = dep.rivalryService;
    this.wrestlerService = dep.wrestlerService;
    this.feudResolutionService = dep.feudResolutionService;
    this.feudService = dep.feudService;
    this.titleService = dep.titleService;
    this.matchFulfillmentRepository = dep.matchFulfillmentRepository;
    this.leagueRepository = dep.leagueRepository;
    this.leagueRosterRepository = dep.leagueRosterRepository;
    this.legacyService = dep.legacyService;
    this.factionService = dep.factionService;
    this.ringsideActionService = dep.ringsideActionService;
    this.ringsideAiService = dep.ringsideAiService;
    this.retirementService = dep.retirementService;
    this.gameSettingService = dep.gameSettingService;
    this.relationshipService = dep.relationshipService;
    this.wrestlerStatusService = dep.wrestlerStatusService;
    this.universeContextService = dep.universeContextService;
    this.random = dep.random;
  }

  /**
   * Match-time starting stats: the wrestler's universe-effective values plus the passive effects of
   * any title they currently hold. Every match input (entry fields, half-health trigger,
   * adjudication) must read this so they agree.
   */
  public StartingStats getMatchStartingStats(final Wrestler wrestler) {
    // Callers (the match view) hold detached wrestlers whose per-universe state is lazy, so reload
    // with the details the effective-stat getters read.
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
   * Groups all constructor dependencies into a single parameter object, reducing the visible
   * constructor surface from 18 parameters to 1.
   */
  public record Dependencies(
      RivalryService rivalryService,
      WrestlerService wrestlerService,
      FeudResolutionService feudResolutionService,
      MultiWrestlerFeudService feudService,
      TitleService titleService,
      MatchFulfillmentRepository matchFulfillmentRepository,
      LeagueRepository leagueRepository,
      LeagueRosterRepository leagueRosterRepository,
      LegacyService legacyService,
      FactionService factionService,
      RingsideActionService ringsideActionService,
      RingsideAiService ringsideAiService,
      RetirementService retirementService,
      GameSettingService gameSettingService,
      WrestlerRelationshipService relationshipService,
      WrestlerStatusService wrestlerStatusService,
      UniverseContextService universeContextService,
      Random random) {}

  /**
   * Adjudicates a segment by ID. Preferred entry point from UI callers (e.g. MatchView) that hold a
   * detached {@link Segment} between Vaadin push events — passing the ID instead of the entity
   * avoids {@code LazyInitializationException} on any lazy proxy (show, wrestlers, statuses, …).
   * The segment is loaded fresh inside this {@code @Transactional} boundary.
   */
  @PreAuthorize("hasAnyRole('ADMIN', 'BOOKER')")
  @Transactional
  public void adjudicateMatch(@NonNull final Long segmentId) {
    Segment segment =
        segmentRepository
            .findByIdWithDetails(segmentId)
            .orElseThrow(() -> new IllegalArgumentException("Segment not found: " + segmentId));
    adjudicateMatchInternal(segment, 1.0);
  }

  @PreAuthorize("hasAnyRole('ADMIN', 'BOOKER')")
  public void adjudicateMatch(@NonNull final Segment segment) {
    adjudicateMatch(segment, 1.0);
  }

  @PreAuthorize("hasAnyRole('ADMIN', 'BOOKER')")
  @Transactional
  public void adjudicateMatch(@NonNull final Segment segment, final double multiplier) {
    adjudicateMatchInternal(segment, multiplier);
  }

  /** Called by CampaignService where the player security context cannot be elevated. */
  @PreAuthorize("hasAnyRole('ADMIN', 'BOOKER', 'PLAYER')")
  @Transactional
  public void adjudicateMatchForCampaign(@NonNull final Segment segment, final double multiplier) {
    adjudicateMatchInternal(segment, multiplier);
  }

  @Transactional
  private void adjudicateMatchInternal(@NonNull final Segment segment, final double multiplier) {
    // Process match fulfillment first so that a player-reported winner is reflected
    // in the winners/losers lists used by every downstream method. A segment with a
    // booked non-WINNERS result (draw/no-contest) is authoritative — player-reported
    // winners are ignored for those (owner decision: players cannot enter results
    // on booked draws/no-contests).
    matchFulfillmentRepository
        .findBySegment(segment)
        .ifPresent(fulfillment -> {
          if (fulfillment.getReportedWinner() != null
              && segment.getResult() == SegmentResult.WINNERS
              && segment.getWinners().isEmpty()) {
            segment.setWinners(List.of(fulfillment.getReportedWinner()));
          }
          fulfillment.setStatus(MatchFulfillment.FulfillmentStatus.FINALIZED);
          matchFulfillmentRepository.save(fulfillment);
        });

    List<Wrestler> winners = segment.getWinners();
    List<Wrestler> losers = new ArrayList<>(segment.getWrestlers());
    losers.removeAll(winners);

    // Contender matches are high-profile: boost fan gains for everyone involved.
    double effectiveMultiplier =
        segment.isContenderMatch()
            ? multiplier * gameSettingService.getContenderMatchFanMultiplier()
            : multiplier;

    applyLeagueStats(segment, winners, losers);
    processRewards(segment, effectiveMultiplier);
    applyOutcomeMatrix(segment, winners, losers);
    applyRatingAndNoise(segment);
    Set<Long> wearAndTearBumpedIds = applyWearAndTear(segment);
    applyRingsideActions(segment);
    // Snapshot the pre-adjudication reign state before applyTitleChange can mutate it — the
    // team payoff stamp (below) must decide defense-vs-change from the state BEFORE the grant
    // (after it, champions == winners on every change and the defense guard would misfire).
    Map<Title, Optional<TitleReign>> reignsBefore = snapshotCurrentReigns(segment);
    applyTitleChange(segment, winners, losers);
    applyContenderOutcomes(segment, winners);
    applyChampionSlayerOutcomes(segment, winners);
    applyBriefcaseOutcomes(segment, winners);
    applyTeamPayoffOutcomes(segment, winners, reignsBefore);
    // Advisor-booked ambush (ATW-2b9u): carry the champion's same-show wear into the ambush
    // resolution. Null-safe and exception-safe — never fails adjudication.
    if (titleOpportunityService != null) {
      try {
        titleOpportunityService.applyAmbushWearIfApplicable(segment);
      } catch (Exception e) {
        log.error("Ambush wear carry-over failed for segment {}", segment.getId(), e);
      }
    }

    Long universeId =
        segment.getShow().getUniverse() != null ? segment.getShow().getUniverse().getId() : 1L;

    assignBumps(segment, universeId, wearAndTearBumpedIds);

    applyFactionAffinity(segment, winners, universeId);
    applyHeatToRivaltiesAndFeuds(segment, segment.getWrestlers(), universeId);
    resolveRivalriesAndFeuds(segment, winners);
    // The blowoff vent runs AFTER resolution: the dice roll should see full heat, then the
    // survivor cools into the resolution-eligible band for the finale.
    applyBlowoffHeatVent(segment);
    triggerAchievements(segment, winners);

    if (showService != null) {
      showService.finalizeShowIfComplete(segment.getShow());
    }

    evaluateStatusCards(segment, winners, segment.getWrestlers());
  }

  private void applyLeagueStats(
      @NonNull final Segment segment,
      @NonNull final List<Wrestler> winners,
      @NonNull final List<Wrestler> losers) {
    // Update League Stats if applicable — check show.getLeague() first, then fall back to
    // the universe-based lookup for shows that were associated via universe rather than directly.
    League effectiveLeague = segment.getShow().getLeague();
    if (effectiveLeague == null && segment.getShow().getUniverse() != null) {
      effectiveLeague =
          leagueRepository.findByUniverse(segment.getShow().getUniverse()).orElse(null);
    }
    if (effectiveLeague != null) {
      final League league = effectiveLeague;
      Map<Long, LeagueRoster> rosterByWrestlerId =
          leagueRosterRepository.findByLeague(league).stream()
              .filter(r -> r.getWrestler() != null)
              .collect(Collectors.toMap(r -> r.getWrestler().getId(), r -> r));

      List<LeagueRoster> toSave = new ArrayList<>();
      List<Wrestler> wrestlersToSave = new ArrayList<>();
      if (winners.isEmpty()) {
        SegmentResult result = segment.getResult();
        for (Wrestler w : segment.getWrestlers()) {
          LeagueRoster roster = rosterByWrestlerId.get(w.getId());
          if (roster != null) {
            if (result == SegmentResult.NO_CONTEST) {
              // A booked no-contest is not a draw: it lands on its own counter.
              roster.setNoContests(roster.getNoContests() + 1);
            } else {
              // Declared draws and legacy empty-winner segments both count as draws.
              roster.setDraws(roster.getDraws() + 1);
            }
            toSave.add(roster);
          }
        }
      } else {
        for (Wrestler w : winners) {
          LeagueRoster roster = rosterByWrestlerId.get(w.getId());
          if (roster != null) {
            roster.setWins(roster.getWins() + 1);
            toSave.add(roster);
          }
          w.setConsecutiveWins(w.getConsecutiveWins() == null ? 1 : w.getConsecutiveWins() + 1);
          wrestlersToSave.add(w);
        }
        for (Wrestler w : losers) {
          LeagueRoster roster = rosterByWrestlerId.get(w.getId());
          if (roster != null) {
            roster.setLosses(roster.getLosses() + 1);
            toSave.add(roster);
          }
          w.setConsecutiveWins(0);
          wrestlersToSave.add(w);
        }
      }
      leagueRosterRepository.saveAll(toSave);
      if (wrestlerRepository != null && !wrestlersToSave.isEmpty()) {
        wrestlerRepository.saveAll(wrestlersToSave);
      }
    }
  }

  private void applyOutcomeMatrix(
      @NonNull final Segment segment,
      @NonNull final List<Wrestler> winners,
      @NonNull final List<Wrestler> losers) {
    if (outcomeMatrixService == null || segment.getWrestlers().isEmpty()) {
      return;
    }
    OutcomeMatrixCategory category =
        WellKnownSegmentType.PROMO.matches(segment.getSegmentType())
            ? OutcomeMatrixCategory.PROMO
            : OutcomeMatrixCategory.MATCH_FLOW;
    Map<String, String> chartVars = new HashMap<>();
    Wrestler chartPrimary = winners.isEmpty() ? segment.getWrestlers().get(0) : winners.get(0);
    chartVars.put("{WRESTLER_1}", chartPrimary.getName());
    Wrestler chartOpponent = null;
    if (segment.getWrestlers().size() > 1) {
      // Pick the opponent: prefer the first loser, but if losers is empty or only contains the
      // primary (promo with no declared winner), fall back to the second wrestler in the list.
      chartOpponent =
          losers.stream()
              .filter(w -> !w.equals(chartPrimary))
              .findFirst()
              .orElse(segment.getWrestlers().get(1));
      chartVars.put("{WRESTLER_2}", chartOpponent.getName());
    }
    Long chartUniverseId =
        segment.getShow().getUniverse() != null
            ? segment.getShow().getUniverse().getId()
            : universeContextService.getCurrentUniverseId();
    if (chartUniverseId != null) {
      final Long chartPrimaryId = chartPrimary.getId();
      final Long chartSecondaryId = chartOpponent != null ? chartOpponent.getId() : null;
      final Long finalChartUniverseId = chartUniverseId;
      outcomeMatrixService
          .resolveRandomRoll(category, chartVars)
          .ifPresent(result ->
              outcomeMatrixService.applyEffects(
                  result.entry(),
                  chartPrimaryId,
                  chartSecondaryId,
                  finalChartUniverseId,
                  result.renderedText()));
    }
  }

  private void applyRatingAndNoise(@NonNull final Segment segment) {
    // Update segment rating
    double chemistryBonus = relationshipService.calculateChemistryBonus(segment.getWrestlers());
    int baseRating = calculateBaseRating();
    int finalRating = (int) Math.min(100, baseRating * (1.0 + chemistryBonus));
    segment.setSegmentRating(finalRating);

    // Set crowd noise level (Rating with some random variance)
    int noiseVariance = random.nextInt(11) - 5; // -5 to +5
    segment.setCrowdNoiseLevel(Math.clamp(finalRating + noiseVariance, 0, 100));
  }

  private void applyRingsideActions(@NonNull final Segment segment) {
    // Automated Ringside Actions
    if (!WellKnownSegmentType.PROMO.matches(segment.getSegmentType())) {
      for (Wrestler w : segment.getWrestlers()) {
        Object supporter = ringsideActionService.getBestSupporter(segment, w);
        if (supporter != null) {
          ringsideAiService.evaluateRingsideAction(segment, supporter, w);
        }
      }
    }
  }

  private void applyTitleChange(
      @NonNull final Segment segment,
      @NonNull final List<Wrestler> winners,
      @NonNull final List<Wrestler> losers) {
    if (!WellKnownSegmentType.PROMO.matches(segment.getSegmentType())) {
      if (segment.getIsTitleSegment()) {
        for (Title title : segment.getTitles()) {
          List<Wrestler> currentChampions = title.getCurrentChampions();
          Set<Wrestler> winnerSet = new HashSet<>(winners);
          // Defense: at least one current champion won (handles tag team matches where
          // only one partner gets the pin — requiring all champions would falsely trigger
          // a title change when only the pin-taker is in the winners list).
          boolean championsDefended =
              !winnerSet.isEmpty()
                  && !currentChampions.isEmpty()
                  && currentChampions.stream().anyMatch(winnerSet::contains);
          if (championsDefended || winnerSet.isEmpty()) {
            if (championsDefended) {
              titleService.recordSuccessfulDefense(title);
              // A challenger who lost the title match no longer holds #1 contender status.
              // A draw keeps the challenger in place — the match is undecided.
              titleService.removeChallengers(title, losers);
            }
            eventPublisher.publishEvent(
                new ChampionshipDefendedEvent(this, title, currentChampions, losers));
          } else {
            titleService.awardTitleTo(title, winners, segment);
            eventPublisher.publishEvent(
                new ChampionshipChangeEvent(this, title, currentChampions, winners));
          }
        }
      }
    }
  }

  /**
   * Handles contender-match automation after a segment is adjudicated: the winner of a contender
   * match becomes the #1 contender for the attached title(s), and after any title defence or change
   * the next contender is auto-selected from the rankings. Null-safe: skipped when the contender
   * service is not injected (unit tests).
   */
  private void applyContenderOutcomes(
      @NonNull final Segment segment, @NonNull final List<Wrestler> winners) {
    if (contenderSelectionService == null
        || WellKnownSegmentType.PROMO.matches(segment.getSegmentType())) {
      return;
    }
    // Contender match (title not on the line): the winner EARNED the #1 contender spot —
    // designation bypasses the tier gate (cooldown is enforced inside the earned path).
    if (segment.isContenderMatch() && !segment.getIsTitleSegment() && !winners.isEmpty()) {
      for (Title title : segment.getTitles()) {
        contenderSelectionService.designateEarnedContender(title, winners.get(0));
      }
    }
    // After a title defence or title change, rotate to the next contender.
    if (segment.getIsTitleSegment()) {
      segment.getTitles().forEach(contenderSelectionService::autoSelectNextContender);
    }
  }

  /**
   * Champion-slayer rule (ATW-9ub4): beating the reigning champion of an active SINGLE-type title
   * in a NON-title match makes the winner available as a challenger for that title — appended to
   * the challenger list, never displacing the designated #1 contender. Title segments are excluded
   * (applyTitleChange owns their outcomes); empty winner lists (booked draws/no-contests) fire
   * nothing. Null-safe (unit tests) and failure-isolated — a grant problem never fails
   * adjudication.
   */
  private void applyChampionSlayerOutcomes(
      @NonNull final Segment segment, @NonNull final List<Wrestler> winners) {
    if (contenderSelectionService == null
        || titleRepository == null
        || WellKnownSegmentType.PROMO.matches(segment.getSegmentType())
        || Boolean.TRUE.equals(segment.getIsTitleSegment())
        || winners.isEmpty()) {
      return;
    }
    try {
      Long universeId =
          segment.getShow().getUniverse() != null ? segment.getShow().getUniverse().getId() : null;
      if (universeId == null) {
        return;
      }
      List<Wrestler> losers = new ArrayList<>(segment.getWrestlers());
      losers.removeAll(winners);
      for (Wrestler loser : losers) {
        for (Title title : titleRepository.findTitlesHeldByWrestler(loser, universeId)) {
          if (!title.getIsActive()
              || title.getChampionshipType() != ChampionshipType.SINGLE
              || title.getUniverse() == null
              || !universeId.equals(title.getUniverse().getId())) {
            continue;
          }
          if (contenderSelectionService.grantChampionSlayerAvailability(title, winners.get(0))) {
            eventPublisher.publishEvent(
                new ChampionDefeatedEvent(this, title, loser, winners.get(0)));
          }
        }
      }
    } catch (Exception e) {
      log.error(
          "Champion-slayer grant after adjudication failed for segment {}", segment.getId(), e);
    }
  }

  /**
   * Briefcase grant (ATW-8p72): when a briefcase-deciding tournament's payoff final is adjudicated,
   * its winner earns the cashable briefcase. The tournament's WINNER entry (stamped at booking) is
   * authoritative; adjudication is only the trigger. Null-safe (unit tests) and failure-isolated —
   * a grant problem never fails adjudication (the same contract as the PLE auto-start listener).
   */
  private void applyBriefcaseOutcomes(
      @NonNull final Segment segment, @NonNull final List<Wrestler> winners) {
    if (titleOpportunityService == null || tournamentMatchRepository == null) {
      return;
    }
    if (WellKnownSegmentType.PROMO.matches(segment.getSegmentType()) || winners.isEmpty()) {
      return;
    }
    try {
      Optional<TournamentMatch> matchOpt =
          tournamentMatchRepository.findBySegmentId(segment.getId());
      if (matchOpt.isEmpty()) {
        return; // not a tournament segment (includes campaign mode) — nothing to grant
      }
      var tournament = matchOpt.get().getRound().getTournament();
      if (!tournament.isBriefcaseDeciding()
          || tournament.getStatus() != TournamentStatus.COMPLETE) {
        return;
      }
      // The bracket's WINNER entry is authoritative; warn on a mismatch with the segment result.
      Wrestler bracketWinner =
          tournament.getEntries().stream()
              .filter(e -> e.getStatus() == TournamentEntryStatus.WINNER)
              .map(e -> e.getWrestler())
              .findFirst()
              .orElse(null);
      if (bracketWinner == null) {
        log.warn(
            "Briefcase tournament '{}' is COMPLETE with no winner entry — grant skipped",
            tournament.getName());
        return;
      }
      if (!winners.contains(bracketWinner)) {
        log.warn(
            "Segment winner(s) {} do not include the bracket winner {} of '{}' — the bracket"
                + " entry stays authoritative for the briefcase grant",
            winners.stream().map(Wrestler::getName).collect(Collectors.joining(", ")),
            bracketWinner.getName(),
            tournament.getName());
      }
      titleOpportunityService.grantFromTournament(tournament, bracketWinner);
    } catch (Exception e) {
      log.error("Briefcase grant after adjudication failed for segment {}", segment.getId(), e);
    }
  }

  /**
   * Pre-adjudication reign snapshots for every title attached to {@code segment} — the
   * defense-vs-change baseline for the team payoff stamp (which runs after applyTitleChange has
   * mutated the persistence-context instances, making post-hoc champion reads meaningless).
   */
  private Map<Title, Optional<TitleReign>> snapshotCurrentReigns(@NonNull final Segment segment) {
    Map<Title, Optional<TitleReign>> snapshots = new HashMap<>();
    if (segment.getIsTitleSegment() == null || !segment.getIsTitleSegment()) {
      return snapshots;
    }
    for (Title title : segment.getTitles()) {
      try {
        snapshots.put(title, title.getCurrentReign());
      } catch (Exception e) {
        log.warn(
            "Could not snapshot current reign for title {} — the payoff defense guard degrades"
                + " to false",
            title,
            e);
      }
    }
    return snapshots;
  }

  /**
   * Team tournament payoff (ATW-01g2): when the adjudicated segment is a TEAM tournament match that
   * carries the championship on the line (a title segment — the booking path attaches the title
   * only to the payoff final and the champion showcase), the reign adjudication just created
   * carries the winning team's reference — exact champion-team matching for contender filtering and
   * rankings. Adjudication's title-change path already granted the belt to every winning
   * participant; this only stamps the team.
   *
   * <p>Two resolution paths for the winning team: the bracket's WINNER entry when a TournamentMatch
   * row points at the segment (the payoff final), else — the champion showcase, whose synthetic
   * match is deliberately not persisted — the segment side (teamNumber group of ≥2 participants)
   * whose member set matches a persisted team, for a {@code ChampionshipType.TEAM} title. A singles
   * tournament with no match row is untouched.
   *
   * <p>Defense-vs-change is decided from the PRE-adjudication reign snapshot ({@code
   * reignsBefore}): a title CHANGE (pre-change reign present and none of its champions won) or a
   * vacant-title award carries the winner's team; a successful defense keeps the reigning team
   * reference untouched. When no reign exists even after the grant (a direct-award shape), the
   * fallback awards the title to the team outright via {@code Title.awardTitleTo(Team, members,
   * now, segment)}, which creates the reign with the team set and the members as champions.
   * Null-safe (unit tests) and failure-isolated — a payoff stamp problem never fails adjudication.
   */
  private void applyTeamPayoffOutcomes(
      @NonNull final Segment segment,
      @NonNull final List<Wrestler> winners,
      @NonNull final Map<Title, Optional<TitleReign>> reignsBefore) {
    if (tournamentMatchRepository == null || winners.isEmpty()) {
      return;
    }
    if (WellKnownSegmentType.PROMO.matches(segment.getSegmentType())) {
      return;
    }
    // Gate on the title segment flag: only the payoff final (vacant title) and the champion
    // showcase attach the championship in booking — mid-bracket team rounds must never award
    // or re-stamp anything championship-related, no matter which entry the bracket says won.
    if (segment.getIsTitleSegment() == null || !segment.getIsTitleSegment()) {
      return;
    }
    try {
      // Resolve (title, winningTeam) for the payoff stamp. Every gated branch below returns
      // silently when its shape does not hold — only a team payoff proceeds to stamping.
      Title title;
      Team winningTeam;
      Optional<TournamentMatch> matchOpt =
          tournamentMatchRepository.findBySegmentId(segment.getId());
      if (matchOpt.isEmpty()) {
        // Champion showcase: the synthetic match is deliberately not persisted. Resolve the
        // winning side from the segment's teamNumber sides against persisted teams — the
        // attached TEAM title (the showcase always carries one) carries the team shape.
        title = attachedTeamTitleOf(segment);
        if (title == null) {
          return; // no TEAM championship attached — nothing team-shaped to stamp
        }
        winningTeam = winningSideTeamOf(segment, winners);
        if (winningTeam == null) {
          return; // no resolvable team on the winning side (singles showcase, ad-hoc side)
        }
      } else {
        var tournament = matchOpt.get().getRound().getTournament();
        if (tournament.getTeamSize() == null || tournament.getLinkedTitle() == null) {
          return; // singles tournament or no linked championship — legacy behavior is correct
        }
        // The winning entry's team is authoritative: the bracket's WINNER entry when the payoff
        // already completed it, else the entry matching the segment winners (final books before
        // adjudication records the bracket result on some paths).
        winningTeam =
            tournament.getEntries().stream()
                .filter(e -> e.getStatus() == TournamentEntryStatus.WINNER)
                .map(TournamentEntry::getTeam)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseGet(() -> winningEntryTeamOf(matchOpt.get(), winners));
        if (winningTeam == null) {
          return; // singles entries — not a team payoff
        }
        title = tournament.getLinkedTitle();
      }
      if (!title.equals(
          segment.getTitles().stream().filter(t -> t.equals(title)).findFirst().orElse(null))) {
        return; // the adjudicated segment does not carry the resolved championship
      }
      stampReignTeam(title, winningTeam, winners, reignsBefore, segment);
    } catch (Exception e) {
      log.error("Team payoff reign stamp failed for segment {}", segment.getId(), e);
    }
  }

  /**
   * The TEAM championship attached to {@code segment} — the champion showcase always carries
   * exactly one title (the linked one), and only a TEAM championship makes the segment's sides
   * team-shaped. Null when none is attached (singles showcase, contender rows).
   */
  @Nullable private Title attachedTeamTitleOf(@NonNull final Segment segment) {
    return segment.getTitles().stream()
        .filter(t -> t.getChampionshipType() == ChampionshipType.TEAM)
        .findFirst()
        .orElse(null);
  }

  /**
   * The team behind the winning side of {@code segment}: a side (teamNumber group of ≥2
   * participants) whose member set matches a persisted team. Null when the winning side does not
   * resolve to a persisted team — the stamp is skipped rather than guessed.
   */
  @Nullable private Team winningSideTeamOf(@NonNull final Segment segment, List<Wrestler> winners) {
    Map<Integer, List<SegmentParticipant>> sides =
        segment.getParticipants().stream()
            .collect(
                Collectors.groupingBy(
                    SegmentParticipant::getTeamNumber,
                    Collectors.mapping(p -> p, Collectors.toList())));
    return sides.values().stream()
        .filter(side -> side.size() >= 2)
        .map(side -> side.stream().map(SegmentParticipant::getWrestler).toList())
        .filter(side -> !winners.isEmpty() && winners.containsAll(side))
        .map(this::resolveTeam)
        .flatMap(Optional::stream)
        .findFirst()
        .orElse(null);
  }

  /**
   * Stamp the winning team onto the reign just created (or keep it on a successful defense).
   * Defense decided from the PRE-change snapshot: any pre-change champion on the winning side means
   * the champions defended — the reign keeps its (unchanged) team reference. No current reign after
   * the grant (direct-award shape) falls back to awarding the title to the team outright, creating
   * the reign with the team set and the members as champions.
   */
  private void stampReignTeam(
      @NonNull final Title title,
      @NonNull final Team winningTeam,
      @NonNull final List<Wrestler> winners,
      @NonNull final Map<Title, Optional<TitleReign>> reignsBefore,
      @NonNull final Segment segment) {
    Optional<TitleReign> reignBefore = reignsBefore.getOrDefault(title, Optional.empty());
    // Defense decided from the PRE-change snapshot: any pre-change champion on the winning
    // side means the champions defended — the reign keeps its (unchanged) team reference.
    boolean championsDefended =
        reignBefore.isPresent()
            && reignBefore.get().getChampions().stream().anyMatch(winners::contains);
    if (championsDefended) {
      log.debug(
          "Team payoff — champions defended '{}'; reign team reference stays", title.getName());
      return;
    }
    Optional<TitleReign> reign = title.getCurrentReign();
    if (reign.isPresent()) {
      reign.get().setTeam(winningTeam);
      log.info(
          "Team payoff — reign for '{}' now references team '{}'",
          title.getName(),
          winningTeam.getName());
    } else {
      List<Wrestler> members =
          winningTeam.getMembers().stream().map(TeamMember::getWrestler).toList();
      title.awardTitleTo(winningTeam, members, Instant.now(), segment);
      log.info(
          "Team payoff — '{}' awarded to team '{}' (fallback team award)",
          title.getName(),
          winningTeam.getName());
    }
  }

  /**
   * The team of the match entry whose members all won the segment — used when the bracket's WINNER
   * entry is not yet stamped. Null when no entry matches (the segment result disagrees with the
   * bracket; the stamp is skipped rather than guessed).
   */
  @Nullable private Team winningEntryTeamOf(TournamentMatch match, List<Wrestler> winners) {
    Set<Long> winnerIds = winners.stream().map(Wrestler::getId).collect(Collectors.toSet());
    return match.entrants().stream()
        .filter(e -> e.getTeam() != null && !e.getTeam().getMembers().isEmpty())
        .filter(e ->
            e.getTeam().getMembers().stream()
                .map(TeamMember::getWrestler)
                .map(Wrestler::getId)
                .allMatch(winnerIds::contains))
        .map(TournamentEntry::getTeam)
        .findFirst()
        .orElse(null);
  }

  private void applyFactionAffinity(
      @NonNull final Segment segment,
      @NonNull final List<Wrestler> winners,
      @NonNull final Long universeId) {
    // Faction Affinity Logic
    Map<Long, Integer> factionParticipants = new HashMap<>();
    Map<Long, Integer> factionWinners = new HashMap<>();

    for (Wrestler participant : segment.getWrestlers()) {
      Faction faction =
          participant.getState(universeId).map(WrestlerState::getFaction).orElse(null);
      if (faction != null) {
        Long factionId = faction.getId();
        factionParticipants.put(factionId, factionParticipants.getOrDefault(factionId, 0) + 1);
        if (winners.contains(participant)) {
          factionWinners.put(factionId, factionWinners.getOrDefault(factionId, 0) + 1);
        }
      }
    }

    // Reward factions for participation and victory
    factionParticipants.forEach((factionId, count) -> {
      if (count > 1) {
        int affinityGain = count - 1; // Base participation gain

        // Victory bonus: +2 if multiple members from the same faction won
        if (factionWinners.getOrDefault(factionId, 0) > 1) {
          affinityGain += 2;
        }

        // Context multipliers
        if (segment.isMainEvent()) {
          affinityGain *= 2;
        }
        if (segment.getShow().isPremiumLiveEvent()) {
          affinityGain *= 2;
        }

        // Promo bonus: +1 for shared spotlight
        if (WellKnownSegmentType.PROMO.matches(segment.getSegmentType())) {
          affinityGain += 1;
        }

        if (affinityGain > 0) {
          factionService.addAffinity(factionId, affinityGain);
        }
      }
    });
  }

  /**
   * Whether the two wrestlers are current members of the same faction in the given universe. Shared
   * by the AI-targeted heat guard and the generic pair-scan: faction-mates don't build rivalry heat
   * from booked segments.
   */
  private boolean areFactionMates(Wrestler a, Wrestler b, @NonNull final Long universeId) {
    Faction fa = a.getState(universeId).map(WrestlerState::getFaction).orElse(null);
    Faction fb = b.getState(universeId).map(WrestlerState::getFaction).orElse(null);
    return fa != null && fa.equals(fb);
  }

  private void applyHeatToRivaltiesAndFeuds(
      @NonNull final Segment segment,
      @NonNull final List<Wrestler> participants,
      @NonNull final Long universeId) {
    // If the AI tagged a specific rivalry, boost its heat directly. Its wrestler pair is captured
    // so the generic pair-scan below skips it — a tagged segment heats its rivalry exactly once
    // (the old code added the targeted boost AND the pair-scan heat to the same rivalry).
    Long taggedWrestler1Id = null;
    Long taggedWrestler2Id = null;
    if (segment.getRivalryId() != null) {
      // Same-faction rivalries are modeling errors (e.g. two stablemates at 117 heat): heating
      // them keeps the planner proposing stablemate matches forever, and heat decay never fires
      // because every segment re-heats them. Parity with the generic pair-scan's faction-mate
      // skip below. An unloadable rivalry (deleted) keeps today's behavior — addHeat no-ops.
      var taggedRivalryOpt = rivalryService.getRivalryByIdWithWrestlers(segment.getRivalryId());
      boolean factionMates =
          taggedRivalryOpt
              .map(rivalry ->
                  areFactionMates(rivalry.getWrestler1(), rivalry.getWrestler2(), universeId))
              .orElse(false);
      if (factionMates) {
        log.debug(
            "Skipping targeted heat for rivalry {} — participants are faction-mates",
            segment.getRivalryId());
      } else {
        // Contender-match bonus folds into the targeted branch (it used to stack on top via the
        // pair-scan). A tagged promo now nets +5/+8 instead of the old +6/+7 mixed stack.
        int targetedHeat =
            (segment.getShow().isPremiumLiveEvent() ? 8 : 5)
                + (segment.isContenderMatch()
                    ? gameSettingService.getContenderMatchHeatBonus()
                    : 0);
        rivalryService.addHeat(
            segment.getRivalryId(),
            targetedHeat,
            "AI-booked segment: " + segment.getSegmentType().getName());
        log.debug(
            "Added {} heat to rivalry {} from AI-booked segment {}",
            targetedHeat,
            segment.getRivalryId(),
            segment.getId());
        taggedWrestler1Id = taggedRivalryOpt.map(r -> r.getWrestler1().getId()).orElse(null);
        taggedWrestler2Id = taggedRivalryOpt.map(r -> r.getWrestler2().getId()).orElse(null);
      }
    }

    // Add heat to rivalries
    String segmentTypeCode = segment.getSegmentType().getCode();
    boolean isPromo = WellKnownSegmentType.PROMO.matches(segment.getSegmentType());
    boolean isAiTargeted = segment.getRivalryId() != null;
    final int heat = isPromo ? 10 : 3;

    // Skip all-pairs heat addition for Rumbles to avoid performance issues,
    // excessive rivalry creation, and because determining eliminations from
    // narration is complex. Bookers can manage these rivalries manually.
    if (!WellKnownSegmentType.ABU_DHABI_RUMBLE.matches(segment.getSegmentType())) {
      for (int i = 0; i < participants.size(); i++) {
        for (int j = i + 1; j < participants.size(); j++) {
          Wrestler wi = participants.get(i);
          Wrestler wj = participants.get(j);
          // The AI-targeted rivalry was already heated once above — skip its pair here.
          boolean isTaggedPair =
              (wi.getId().equals(taggedWrestler1Id) && wj.getId().equals(taggedWrestler2Id))
                  || (wi.getId().equals(taggedWrestler2Id) && wj.getId().equals(taggedWrestler1Id));
          if (isTaggedPair) {
            continue;
          }
          Faction fi = wi.getState(universeId).map(WrestlerState::getFaction).orElse(null);
          Faction fj = wj.getState(universeId).map(WrestlerState::getFaction).orElse(null);
          if (fi != null && fi.equals(fj)) {
            log.debug(
                "Skipping heat between teammates {} and {} (faction: {})",
                wi.getName(),
                wj.getName(),
                fi.getName());
            continue;
          }
          // (areFactionMates() helper shares this check with the targeted-heat path above.)
          if (isPromo || isAiTargeted) {
            // Promos and AI-targeted segments may create a new rivalry if none exists.
            rivalryService.addHeatBetweenWrestlers(
                wi.getId(), wj.getId(), heat, "From segment: " + segmentTypeCode, universeId);
          } else {
            // Plain matches only add heat to an already-established rivalry; they do not
            // spawn new ones for every random pairing.
            rivalryService
                .getRivalryBetweenWrestlers(wi.getId(), wj.getId())
                .ifPresent(r ->
                    rivalryService.addHeat(r.getId(), heat, "From segment: " + segmentTypeCode));
          }
          if (segment.isContenderMatch() && !isAiTargeted) {
            // Contender matches are high-stakes: boost any established rivalry further. For the
            // AI-targeted rivalry the bonus is already folded into the targeted branch above.
            rivalryService
                .getRivalryBetweenWrestlers(wi.getId(), wj.getId())
                .ifPresent(r ->
                    rivalryService.addHeat(
                        r.getId(),
                        gameSettingService.getContenderMatchHeatBonus(),
                        "Number one contender match"));
          }
        }
      }
    } else {
      log.info(
          "Skipping automatic rivalry processing for Rumble segment: {}",
          segment.getShow().getName());
    }

    // Add heat to feuds
    Set<MultiWrestlerFeud> feudsToUpdate = new HashSet<>();
    for (Wrestler participant : participants) {
      feudsToUpdate.addAll(feudService.getActiveFeudsForWrestler(participant.getId()));
    }

    for (MultiWrestlerFeud feud : feudsToUpdate) {
      List<Wrestler> feudParticipants = feud.getActiveWrestlers();
      long segmentParticipantsInFeud =
          participants.stream().filter(feudParticipants::contains).count();

      if (segmentParticipantsInFeud > 1) {
        feudService.addHeat(
            feud.getId(), heat, "From segment: " + segment.getSegmentType().getName());
      }
    }
  }

  /**
   * Blowoff cooling: when a segment carries an EXPLOSIVE-tier stipulation (any rule rated 75+),
   * vent the tagged rivalry's heat after adjudication. The vent lands the feud in the INTENSE band,
   * which is resolution-eligible — the climax-then-finale arc. One vent per segment; vents fire
   * only for rivalry-backed segments (stipulation-required matches are rivalry-backed by
   * validateCard, so a null rivalryId just logs and skips).
   */
  private void applyBlowoffHeatVent(@NonNull final Segment segment) {
    int maxRating =
        segment.getSegmentRules().stream()
            .mapToInt(SegmentRule::getIntensityRating)
            .max()
            .orElse(0);
    if (maxRating < RivalryIntensity.EXPLOSIVE.getMinHeat()) {
      return;
    }
    if (segment.getRivalryId() == null) {
      log.debug(
          "EXPLOSIVE stipulation on segment {} has no tagged rivalry — no blowoff vent",
          segment.getId());
      return;
    }
    int vent = gameSettingService.getRivalryBlowoffHeatVent();
    rivalryService
        .getRivalryById(segment.getRivalryId())
        .filter(Rivalry::getIsActive)
        .ifPresent(rivalry -> {
          rivalryService.addHeat(
              rivalry.getId(), -vent, "Blowoff: " + segment.getSegmentType().getName());
          log.info(
              "Blowoff vent: -{} heat on rivalry {} from {}",
              vent,
              rivalry.getId(),
              segment.getSegmentRules().stream()
                  .filter(r -> r.getIntensityRating() >= 75)
                  .map(SegmentRule::getName)
                  .collect(Collectors.joining(", ")));
        });
  }

  private void resolveRivalriesAndFeuds(
      @NonNull final Segment segment, @NonNull final List<Wrestler> winners) {
    // Attempt to resolve feuds and rivalries after qualifying matches.
    // PLEs always trigger; regular shows only when the setting is enabled.
    boolean isPle = segment.getShow().isPremiumLiveEvent();
    boolean regularResolutionEnabled =
        gameSettingService.isRivalryResolutionOnRegularShowsEnabled();

    if (isPle || regularResolutionEnabled) {
      int threshold =
          isPle
              ? gameSettingService.getRivalryResolutionThresholdPle()
              : gameSettingService.getRivalryResolutionThresholdRegular();

      log.info(
          "Attempting rivalry/feud resolution after {} match: {} (threshold: {})",
          isPle ? "PLE" : "regular",
          segment.getShow().getName(),
          threshold);

      // Attempt each distinct feud only once — a feud with several participants in this
      // segment must not get one resolution roll per participant.
      Set<MultiWrestlerFeud> feudsToResolve = new HashSet<>();
      for (Wrestler wrestler : segment.getWrestlers()) {
        feudsToResolve.addAll(feudService.getActiveFeudsForWrestler(wrestler.getId()));
      }
      for (MultiWrestlerFeud feud : feudsToResolve) {
        feudResolutionService.attemptFeudResolution(feud);
      }

      // Track rivalries already attempted this segment so no rivalry gets two rolls.
      Set<Long> attemptedRivalryIds = new HashSet<>();

      // If the AI tagged a specific rivalry, attempt resolution on it directly.
      if (segment.getRivalryId() != null) {
        DiceBag diceBag = new DiceBag(20);
        if (isPle) {
          rivalryService.resolveAtPle(
              segment.getRivalryId(), diceBag.roll(), diceBag.roll(), segment.getShow().getId());
        } else {
          rivalryService.attemptResolution(
              segment.getRivalryId(), diceBag.roll(), diceBag.roll(), threshold);
        }
        attemptedRivalryIds.add(segment.getRivalryId());
        log.info(
            "Attempted resolution of AI-tagged rivalry {} after {} segment {}",
            segment.getRivalryId(),
            isPle ? "PLE" : "regular",
            segment.getId());
      }

      // Always run the generic pair-scan so every eligible rivalry between participants
      // gets its qualifying attempt. Previously the scan was skipped entirely when an
      // AI-tagged rivalry was present, so other active rivalries never accrued PLE
      // resolution attempts and could survive indefinitely.
      if (WellKnownSegmentType.TAG_TEAM.matches(segment.getSegmentType())) {
        attemptRivalryResolution(
            segment.getWrestlers().get(0),
            segment.getWrestlers().get(2),
            threshold,
            isPle,
            segment.getShow().getId(),
            attemptedRivalryIds);
        attemptRivalryResolution(
            segment.getWrestlers().get(0),
            segment.getWrestlers().get(3),
            threshold,
            isPle,
            segment.getShow().getId(),
            attemptedRivalryIds);
        attemptRivalryResolution(
            segment.getWrestlers().get(1),
            segment.getWrestlers().get(2),
            threshold,
            isPle,
            segment.getShow().getId(),
            attemptedRivalryIds);
        attemptRivalryResolution(
            segment.getWrestlers().get(1),
            segment.getWrestlers().get(3),
            threshold,
            isPle,
            segment.getShow().getId(),
            attemptedRivalryIds);
      } else {
        List<Wrestler> wrestlers = segment.getWrestlers();
        if (!wrestlers.isEmpty()) {
          Wrestler baseWrestler = winners.isEmpty() ? wrestlers.get(0) : winners.get(0);
          for (Wrestler other : wrestlers) {
            if (!baseWrestler.equals(other)) {
              attemptRivalryResolution(
                  baseWrestler,
                  other,
                  threshold,
                  isPle,
                  segment.getShow().getId(),
                  attemptedRivalryIds);
            }
          }
        }
      }
    }
  }

  private void triggerAchievements(
      @NonNull final Segment segment, @NonNull final List<Wrestler> winners) {
    // Trigger Achievements
    List<String> achievementKeys = new ArrayList<>();
    achievementKeys.add(segment.getSegmentType().getName());
    segment.getSegmentRules().forEach(rule -> achievementKeys.add(rule.getName()));

    // Build per-participant maps once for scripted achievement context variables.
    Map<Long, Integer> momentumById =
        segment.getParticipants().stream()
            .filter(p -> p.getFinalMomentum() != null)
            .collect(
                Collectors.toMap(
                    p -> p.getWrestler().getId(),
                    SegmentParticipant::getFinalMomentum,
                    (a, b) -> a));
    Map<Long, Map<String, Integer>> abilitiesUsedById =
        segment.getParticipants().stream()
            .filter(p -> p.getAbilitiesUsed() != null && !p.getAbilitiesUsed().isEmpty())
            .collect(
                Collectors.toMap(
                    p -> p.getWrestler().getId(),
                    SegmentParticipant::getAbilitiesUsed,
                    (a, b) -> a));
    Map<Long, String> winningCardById =
        segment.getParticipants().stream()
            .filter(p -> p.getWinningCardName() != null)
            .collect(
                Collectors.toMap(
                    p -> p.getWrestler().getId(),
                    SegmentParticipant::getWinningCardName,
                    (a, b) -> a));
    String winnerWinningCardName =
        winners.stream()
            .filter(w -> winningCardById.containsKey(w.getId()))
            .map(w -> winningCardById.get(w.getId()))
            .findFirst()
            .orElse(null);
    Integer winnerMomentum =
        winners.stream()
            .filter(w -> momentumById.containsKey(w.getId()))
            .map(w -> momentumById.get(w.getId()))
            .findFirst()
            .orElse(null);

    for (Wrestler participant : segment.getWrestlers()) {
      if (participant.getAccount() != null) {
        for (String baseKey : achievementKeys) {
          String keySuffix =
              baseKey.toUpperCase().replaceAll("[^A-Z0-9 ]", "").trim().replace(" ", "_");
          legacyService.unlockAchievement(participant.getAccount(), "PARTICIPATE_" + keySuffix);
          if (winners.contains(participant)) {
            legacyService.unlockAchievement(participant.getAccount(), "WIN_" + keySuffix);
          }
        }

        if (winners.contains(participant)
            && WellKnownSegmentType.ABU_DHABI_RUMBLE.matches(segment.getSegmentType())) {
          legacyService.unlockAchievement(participant.getAccount(), "RUMBLE_WINNER");
        }

        if (segment.isMainEvent()) {
          legacyService.unlockAchievement(participant.getAccount(), "MAIN_EVENT");
          if (segment.getShow().isPremiumLiveEvent()) {
            legacyService.unlockAchievement(participant.getAccount(), "MAIN_EVENT_PLE");
          }
        }

        if (scriptedAchievementEvaluator != null) {
          Map<String, Object> context = new HashMap<>();
          context.put("segment", segment);
          context.put("winners", winners);
          context.put("participant", participant);
          context.put("isWinner", winners.contains(participant));
          context.put("isMainEvent", segment.isMainEvent());
          context.put("isPremiumLiveEvent", segment.getShow().isPremiumLiveEvent());
          context.put("segmentTypeName", segment.getSegmentType().getName());
          context.put(
              "segmentRuleNames",
              segment.getSegmentRules().stream().map(SegmentRule::getName).toList());
          context.put("segmentRating", segment.getSegmentRating());
          context.put("isChampionshipMatch", Boolean.TRUE.equals(segment.getIsTitleSegment()));
          context.put("winningCardName", winnerWinningCardName);
          context.put(
              "abilitiesUsed", abilitiesUsedById.getOrDefault(participant.getId(), Map.of()));
          context.put("participantMomentum", momentumById.get(participant.getId()));
          context.put("winnerMomentum", winnerMomentum);
          context.put(
              "gameDate",
              gameSettingService.getCurrentGameDate().atStartOfDay(ZoneOffset.UTC).toInstant());
          scriptedAchievementEvaluator
              .resolveNewlyUnlockedKeys(participant.getAccount(), context)
              .forEach(key -> legacyService.unlockAchievement(participant.getAccount(), key));
        }
      }
    }
  }

  private void evaluateStatusCards(
      @NonNull final Segment segment,
      @NonNull final List<Wrestler> winners,
      @NonNull final List<Wrestler> participants) {
    if (wrestlerStatusService.isStatusMechanicEnabled()) {
      Map<Long, Integer> recordedMomentum =
          segment.getParticipants().stream()
              .filter(p -> p.getFinalMomentum() != null)
              .collect(
                  Collectors.toMap(
                      p -> p.getWrestler().getId(), SegmentParticipant::getFinalMomentum));
      for (Wrestler participant : participants) {
        boolean lost = !winners.contains(participant);
        int finalMomentum =
            recordedMomentum.getOrDefault(
                participant.getId(), participant.getEffectiveStartingMomentum());
        participant
            .getStatuses()
            .forEach(status ->
                wrestlerStatusService.evaluateTriggerConditions(status, finalMomentum, lost));
      }
    }
  }

  @Transactional
  public void processRewards(@NonNull final Segment segment, final double difficultyMultiplier) {
    List<Wrestler> winners = segment.getWinners();
    List<Wrestler> losers = new ArrayList<>(segment.getWrestlers());
    losers.removeAll(winners);

    DiceBag d20 = new DiceBag(random, new int[] {20});
    int roll = d20.roll();

    if (!WellKnownSegmentType.PROMO.matches(segment.getSegmentType())) {
      handleMatchRewards(segment, winners, losers, roll, difficultyMultiplier);
    } else {
      handlePromoRewards(segment, roll, difficultyMultiplier);
    }
  }

  private void handleMatchRewards(
      @NonNull final Segment segment,
      @NonNull final List<Wrestler> winners,
      @NonNull final List<Wrestler> losers,
      final int roll,
      final double difficultyMultiplier) {
    int matchQualityBonus = calculateMatchQualityBonus(segment, roll);

    Long universeId = universeContextService.getCurrentUniverseId();

    // Deduct fan fees for challengers in title segments
    if (segment.getIsTitleSegment() && !segment.getTitles().isEmpty()) {
      handleTitleContenderFees(segment);
    }

    // Award fans to winners
    for (Wrestler winner : winners) {
      if (winner.getId() != null) {
        DiceBag wdb = new DiceBag(random, new int[] {6, 6});
        // for winners 2d6 + 3 + (quality bonus) fans
        long baseAward = (wdb.roll() + 3) * 1_000L + matchQualityBonus;
        long finalAward = (long) (baseAward * difficultyMultiplier);

        // Apply Arena & Location Bonuses
        finalAward = applyVenueBonuses(segment, winner, finalAward);

        final long awardToGrant = finalAward;
        GeneralSecurityUtils.runAsAdmin(
                () -> wrestlerService.awardFans(winner.getId(), universeId, awardToGrant))
            .ifPresent(w -> log.debug("Awarded {} fans to winner {}", awardToGrant, w.getName()));
      }
    }

    // Award/deduct fans from losers
    for (Wrestler loser : losers) {
      if (loser.getId() != null) {
        DiceBag ldb = new DiceBag(random, new int[] {6});
        // for losers 1d6 - 4 + (quality bonus) fans. Can be negative
        long baseChange = (ldb.roll() - 4) * 1_000L + matchQualityBonus;
        long finalChange = (long) (baseChange * difficultyMultiplier);

        // Apply Arena & Location Bonuses (only if change is positive)
        if (finalChange > 0) {
          finalChange = applyVenueBonuses(segment, loser, finalChange);
        }

        final long changeToApply = finalChange;
        GeneralSecurityUtils.runAsAdmin(
                () -> wrestlerService.awardFans(loser.getId(), universeId, changeToApply))
            .ifPresent(
                w -> log.debug("Deducted/awarded {} fans to loser {}", changeToApply, w.getName()));
      }
    }

    // Improve relationships between participants based on match quality
    if (roll >= 15) {
      relationshipService.improveGameplayRelationships(segment.getWrestlers(), roll >= 18 ? 2 : 1);
    }

    awardTeamFans(segment, winners, roll, difficultyMultiplier);
  }

  /**
   * Team fans accrual (ATW-01g2): every side of ≥2 participants carrying the same {@code
   * teamNumber} is a team; each team it resolves to gains fans from EVERY team segment appearance
   * (win or lose). Rate (documented per spec — builders aligned it under the individual curve):
   * winners earn 2d6×250 (mean 1_750), losers 1d6×250 (mean 875), both plus the same {@code
   * matchQualityBonus} the wrestlers earned — roughly a quarter of the individual win curve (2d6+3
   * ×1_000), so a team never out-earns its own members from one appearance. Dice and quality are
   * reused from the caller's scope; venue bonuses do not apply (no single alignment represents a
   * whole team). Persisted straight through {@link TeamRepository} — no {@code PreAuthorize} gate
   * on team saves, and adjudication already runs as ADMIN/BOOKER.
   *
   * <p>Null-safe ({@code teamRepository} absent in unit tests) and failure-isolated: a team-fans
   * problem never fails adjudication.
   */
  private void awardTeamFans(
      @NonNull final Segment segment,
      @NonNull final List<Wrestler> winners,
      final int roll,
      final double difficultyMultiplier) {
    if (teamRepository == null) {
      return;
    }
    try {
      // Group participants by side; a side of ≥2 same-teamNumber participants is a team.
      Map<Integer, List<SegmentParticipant>> sides =
          segment.getParticipants().stream()
              .collect(
                  Collectors.groupingBy(
                      SegmentParticipant::getTeamNumber,
                      Collectors.mapping(p -> p, Collectors.toList())));
      List<List<Wrestler>> teamSides =
          sides.values().stream()
              .filter(side -> side.size() >= 2)
              .map(side -> side.stream().map(SegmentParticipant::getWrestler).toList())
              .toList();
      if (teamSides.isEmpty()) {
        return; // singles (or odd shapes) — team fans are a team-segment mechanic only
      }
      int qualityBonus = calculateMatchQualityBonus(segment, roll);
      for (List<Wrestler> side : teamSides) {
        boolean winningSide = !winners.isEmpty() && winners.containsAll(side);
        DiceBag dice = new DiceBag(random, winningSide ? new int[] {6, 6} : new int[] {6});
        long base = dice.roll() * 250L + qualityBonus;
        long amount = (long) (base * difficultyMultiplier);
        resolveTeam(side)
            .ifPresentOrElse(
                team -> {
                  team.setFans(Math.max(0L, team.getFans() + amount));
                  teamRepository.save(team);
                  log.debug(
                      "Awarded {} appearance fans to team {} ({})",
                      amount,
                      team.getName(),
                      winningSide ? "win" : "loss");
                },
                () ->
                    log.debug(
                        "Team segment side without a resolvable team — no team fans accrued"));
      }
    } catch (Exception e) {
      log.error("Team fans accrual failed for segment {}", segment.getId(), e);
    }
  }

  /**
   * Resolve the team behind a segment side: a team whose member set equals the side's wrestler set
   * (either wrestler of the side finds it; first match wins). Empty when no persisted team matches
   * — ad-hoc groups and malformed sides simply don't accrue.
   */
  private Optional<Team> resolveTeam(List<Wrestler> side) {
    if (side.isEmpty()) {
      return Optional.empty();
    }
    Set<Long> sideIds = side.stream().map(Wrestler::getId).collect(Collectors.toSet());
    return teamRepository.findByWrestler(side.get(0)).stream()
        .filter(team ->
            team.getMembers().stream()
                .map(m -> m.getWrestler().getId())
                .collect(Collectors.toSet())
                .equals(sideIds))
        .findFirst();
  }

  private WrestlerAlignment resolveAlignment(final Wrestler wrestler, final Segment segment) {
    if (alignmentService != null && segment.getShow().getUniverse() != null) {
      return alignmentService.getOrCreateUniverseAlignment(
          wrestler, segment.getShow().getUniverse());
    }
    return wrestler.getAlignment();
  }

  private long applyVenueBonuses(
      final Segment segment, final Wrestler wrestler, final long amount) {
    double modifier = 1.0;

    // Arena Alignment Bias (+25%)
    if (segment.getShow().getArena() != null) {
      WrestlerAlignment effectiveAlignment = resolveAlignment(wrestler, segment);
      Arena arena = segment.getShow().getArena();
      if (effectiveAlignment != null && effectiveAlignment.getAlignmentType() != null) {
        String wrestlerAlignment = effectiveAlignment.getAlignmentType().name();
        boolean matches = false;
        switch (arena.getAlignmentBias()) {
          case FACE_FAVORABLE -> matches = "FACE".equals(wrestlerAlignment);
          case HEEL_FAVORABLE -> matches = "HEEL".equals(wrestlerAlignment);
          case ANARCHIC -> matches = true; // Everyone gets a boost in anarchy
        }
        if (matches) {
          modifier += 0.25;
          log.debug(
              "Applying 25% Arena Bias bonus to {}. Arena: {}, Bias: {}",
              wrestler.getName(), arena.getName(), arena.getAlignmentBias());
        }
      }
    }

    // Home Territory Bonus (+10%)
    if (segment.getShow().getArena() != null
        && segment.getShow().getArena().getLocation() != null
        && wrestler.getHeritageTag() != null
        && !wrestler.getHeritageTag().isBlank()) {
      Location location = segment.getShow().getArena().getLocation();
      String[] heritageTags = wrestler.getHeritageTag().toLowerCase().split(",");
      boolean matched = false;
      for (String heritage : heritageTags) {
        String trimmedHeritage = heritage.trim();
        if (trimmedHeritage.isEmpty()) {
          continue;
        }
        if (location.getName().toLowerCase().contains(trimmedHeritage)
            || location.getCulturalTags().stream()
                .anyMatch(tag -> tag.toLowerCase().contains(trimmedHeritage))) {
          matched = true;
          break;
        }
      }

      if (matched) {
        modifier += 0.10;
        log.info(
            "Applying 10% Home Territory bonus to {} in {}",
            wrestler.getName(), location.getName());
      }
    }

    return (long) (amount * modifier);
  }

  private void handlePromoRewards(
      @NonNull final Segment segment, final int roll, final double difficultyMultiplier) {
    int promoQualityBonus = calculatePromoQualityBonus(roll);

    // Assign fans to all participants
    for (Wrestler participant : segment.getWrestlers()) {
      if (participant.getId() != null) {
        long baseAward = promoQualityBonus * 1_000L;
        long finalAward = (long) (baseAward * difficultyMultiplier);

        // Apply Arena & Location Bonuses
        finalAward = applyVenueBonuses(segment, participant, finalAward);

        final long awardToGrant = finalAward;
        Long universeId =
            segment.getShow().getUniverse() != null ? segment.getShow().getUniverse().getId() : 1L;
        GeneralSecurityUtils.runAsAdmin(
                () -> wrestlerService.awardFans(participant.getId(), universeId, awardToGrant))
            .ifPresent(w ->
                log.debug(
                    "Awarded {} fans to wrestler {} during promo", awardToGrant, w.getName()));
      }
    }

    // Improve relationships between participants based on promo quality
    if (roll >= 15) {
      relationshipService.improveGameplayRelationships(segment.getWrestlers(), roll >= 18 ? 2 : 1);
    }
  }

  private int calculateMatchQualityBonus(@NonNull final Segment segment, final int roll) {
    int bonus = 0;
    if (11 <= roll && roll <= 15) {
      bonus += 1_000;
    } else if (16 <= roll && roll <= 18) {
      bonus += 3_000;
    } else if (roll == 19) {
      bonus += 5_000;
    } else if (roll == 20) {
      bonus += 10_000;
    }
    return bonus;
  }

  private int calculatePromoQualityBonus(final int roll) {
    int bonus = 0;
    if (2 <= roll && roll <= 3) {
      bonus += new DiceBag(random, new int[] {3}).roll();
    } else if (4 <= roll && roll <= 16) {
      bonus += new DiceBag(random, new int[] {6}).roll();
    } else if (17 <= roll && roll <= 19) {
      bonus += new DiceBag(random, new int[] {6, 6}).roll();
    } else if (roll == 20) {
      bonus += new DiceBag(random, new int[] {6, 6, 6}).roll();
    }
    return bonus;
  }

  private void handleTitleContenderFees(@NonNull final Segment segment) {
    Long universeId =
        segment.getShow().getUniverse() != null ? segment.getShow().getUniverse().getId() : 1L;
    for (Title title : segment.getTitles()) {
      List<Wrestler> currentChampions = title.getCurrentChampions();
      Long contenderEntryFee = titleService.getContenderEntryFee(title);

      for (Wrestler participant : segment.getWrestlers()) {
        if (!currentChampions.contains(participant)) {
          GeneralSecurityUtils.runAsAdmin(() ->
                  wrestlerService.awardFans(participant.getId(), universeId, -contenderEntryFee))
              .ifPresentOrElse(
                  w ->
                      log.info(
                          "Wrestler {} paid {} fans for contending in title segment {}",
                          w.getName(),
                          contenderEntryFee,
                          segment.getId()),
                  () ->
                      log.warn(
                          "Wrestler {} could not afford {} fans for contending in title segment {}",
                          participant.getName(),
                          contenderEntryFee,
                          segment.getId()));
        }
      }
    }
  }

  private void assignBumps(
      @NonNull final Segment segment,
      final Long universeId,
      @NonNull final Set<Long> alreadyBumpedIds) {
    for (SegmentRule rule : segment.getSegmentRules()) {
      if (rule.getBumpAddition() == null) {
        continue;
      }
      switch (rule.getBumpAddition()) {
        case WINNERS:
          for (Wrestler winner : segment.getWinners()) {
            if (winner.getId() != null && !alreadyBumpedIds.contains(winner.getId())) {
              GeneralSecurityUtils.runAsAdmin(
                      () -> wrestlerService.addBump(winner.getId(), universeId, BumpSource.RULE))
                  .ifPresent(w -> log.debug("Added rule bump to winner {}", w.getName()));
            } else if (winner.getId() != null) {
              log.debug(
                  "Skipping rule bump for winner {} — already bumped by wear and tear",
                  winner.getName());
            }
          }
          break;
        case LOSERS:
          for (Wrestler loser : segment.getLosers()) {
            if (loser.getId() != null && !alreadyBumpedIds.contains(loser.getId())) {
              GeneralSecurityUtils.runAsAdmin(
                      () -> wrestlerService.addBump(loser.getId(), universeId, BumpSource.RULE))
                  .ifPresent(w -> log.debug("Added rule bump to loser {}", w.getName()));
            } else if (loser.getId() != null) {
              log.debug(
                  "Skipping rule bump for loser {} — already bumped by wear and tear",
                  loser.getName());
            }
          }
          break;
        case ALL:
          for (Wrestler participant : segment.getWrestlers()) {
            if (participant.getId() != null && !alreadyBumpedIds.contains(participant.getId())) {
              GeneralSecurityUtils.runAsAdmin(() ->
                      wrestlerService.addBump(participant.getId(), universeId, BumpSource.RULE))
                  .ifPresent(w -> log.debug("Added rule bump to participant {}", w.getName()));
            } else if (participant.getId() != null) {
              log.debug(
                  "Skipping rule bump for participant {} — already bumped by wear and tear",
                  participant.getName());
            }
          }
          break;
        case NONE:
        default:
          break;
      }
    }
  }

  private void attemptRivalryResolution(
      @NonNull final Wrestler w1,
      @NonNull final Wrestler w2,
      final int threshold,
      final boolean isPle,
      @NonNull final Long showId,
      @NonNull final Set<Long> attemptedRivalryIds) {
    DiceBag diceBag = new DiceBag(20);
    Optional<Rivalry> rivalryBetweenWrestlers =
        rivalryService.getRivalryBetweenWrestlers(w1.getId(), w2.getId());
    rivalryBetweenWrestlers.ifPresent(rivalry -> {
      if (!attemptedRivalryIds.add(rivalry.getId())) {
        // Already attempted this segment (e.g. as the AI-tagged rivalry) — one roll only.
        return;
      }
      if (isPle) {
        rivalryService.resolveAtPle(rivalry.getId(), diceBag.roll(), diceBag.roll(), showId);
      } else {
        rivalryService.attemptResolution(
            rivalry.getId(), diceBag.roll(), diceBag.roll(), threshold);
      }
    });
  }

  private Set<Long> applyWearAndTear(@NonNull final Segment segment) {
    Set<Long> bumpedIds = new HashSet<>();

    if (WellKnownSegmentType.PROMO.matches(segment.getSegmentType())
        || !gameSettingService.isWearAndTearEnabled()) {
      return bumpedIds;
    }

    int baseLoss = 1 + random.nextInt(3); // 1-3% base loss
    boolean isIntense =
        segment.getSegmentRules().stream()
            .anyMatch(r ->
                r.getName() != null
                    && ("Extreme".equalsIgnoreCase(r.getName())
                        || "No DQ".equalsIgnoreCase(r.getName())
                        || "Cage".equalsIgnoreCase(r.getName())));

    if (isIntense) {
      baseLoss *= 2;
    }

    if (segment.isMainEvent()) {
      baseLoss += 1;
    }

    Long universeId = universeContextService.getCurrentUniverseId();

    // Build a map of wrestler ID -> reported final health for player-controlled wrestlers
    Map<Long, Integer> reportedHealth =
        segment.getParticipants().stream()
            .filter(p -> p.getFinalHealth() != null && p.getWrestler().getAccount() != null)
            .collect(
                Collectors.toMap(
                    p -> p.getWrestler().getId(), SegmentParticipant::getFinalHealth, (a, b) -> a));

    for (Wrestler wrestler : segment.getWrestlers()) {
      WrestlerState state = wrestlerService.getOrCreateState(wrestler.getId(), universeId);
      int current = state.getPhysicalCondition();
      int effectiveLoss;
      if (wrestler.getAccount() != null && reportedHealth.containsKey(wrestler.getId())) {
        // Player reported their actual end-health — derive loss from starting health
        int startingHealth = getMatchStartingStats(wrestler).getHealth();
        int endHealth = reportedHealth.get(wrestler.getId());
        int rawLoss = startingHealth > 0 ? (startingHealth - endHealth) * 100 / startingHealth : 0;
        // Scale HP% loss to condition loss: 100% HP loss ≈ 10 pts, capped at 15 pts per match.
        // Keeps condition on the same slow-decay scale as the NPC path (1–3 pts/match).
        effectiveLoss = Math.min(15, Math.max(1, rawLoss / 10));
        log.info(
            "Using reported health for {}: starting={}, end={}, loss={}%",
            wrestler.getName(), startingHealth, endHealth, effectiveLoss);
      } else {
        effectiveLoss = baseLoss;
      }
      int newCondition = Math.max(0, current - effectiveLoss);
      state.setPhysicalCondition(newCondition);
      log.info(
          "Applied {}% wear and tear to {} in league {}. New condition: {}%",
          effectiveLoss, wrestler.getName(), universeId, newCondition);

      if (wrestler.getAccount() != null && reportedHealth.containsKey(wrestler.getId())) {
        int endHealth = reportedHealth.get(wrestler.getId());
        if (endHealth == 1) {
          wrestlerService.addBump(wrestler.getId(), universeId, BumpSource.WEAR_AND_TEAR);
          wrestlerService.addBump(wrestler.getId(), universeId, BumpSource.WEAR_AND_TEAR);
          bumpedIds.add(wrestler.getId());
          log.info("Health-based bumps (x2) for {} — ended at 1 HP", wrestler.getName());
        } else if (endHealth <= wrestler.getLowHealth()) {
          wrestlerService.addBump(wrestler.getId(), universeId, BumpSource.WEAR_AND_TEAR);
          bumpedIds.add(wrestler.getId());
          log.info(
              "Health-based bump (x1) for {} — ended at {} HP (low health threshold: {})",
              wrestler.getName(),
              endHealth,
              wrestler.getLowHealth());
        }
      }

      int bumpChance = Math.max(0, 75 - newCondition);
      if (!bumpedIds.contains(wrestler.getId())
          && bumpChance > 0
          && random.nextInt(100) < bumpChance) {
        log.info(
            "Wear-and-tear bump triggered for {} (condition: {}%, chance: {}%)",
            wrestler.getName(), newCondition, bumpChance);
        wrestlerService.addBump(wrestler.getId(), universeId, BumpSource.WEAR_AND_TEAR);
        bumpedIds.add(wrestler.getId());
      }

      // Check for retirement
      retirementService.checkRetirement(wrestler, universeId);
    }

    return bumpedIds;
  }

  private int calculateBaseRating() {
    DiceBag d20 = new DiceBag(random, new int[] {20});
    int roll = d20.roll();

    // 1-20 roll mapped to 0-100 base rating
    if (roll <= 5) {
      return roll * 4; // 1-5 -> 4-20
    }
    if (roll <= 10) {
      return 20 + (roll - 5) * 6; // 6-10 -> 26-50
    }
    if (roll <= 15) {
      return 50 + (roll - 10) * 6; // 11-15 -> 56-80
    }
    if (roll <= 18) {
      return 80 + (roll - 15) * 5; // 16-18 -> 85-95
    }
    if (roll == 19) {
      return 96 + random.nextInt(2); // 96-97
    }
    return 98 + random.nextInt(3); // 98-100
  }
}
