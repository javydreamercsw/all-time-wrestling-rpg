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
package com.github.javydreamercsw.management.service.show;

import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.management.config.CacheConfig;
import com.github.javydreamercsw.management.domain.AdjudicationStatus;
import com.github.javydreamercsw.management.domain.campaign.CampaignRepository;
import com.github.javydreamercsw.management.domain.commentator.CommentaryTeamRepository;
import com.github.javydreamercsw.management.domain.league.League;
import com.github.javydreamercsw.management.domain.league.LeagueRepository;
import com.github.javydreamercsw.management.domain.league.MatchFulfillment;
import com.github.javydreamercsw.management.domain.league.MatchFulfillmentRepository;
import com.github.javydreamercsw.management.domain.season.Season;
import com.github.javydreamercsw.management.domain.season.SeasonRepository;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.ShowRepository;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentRepository;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplate;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplateRepository;
import com.github.javydreamercsw.management.domain.show.type.ShowType;
import com.github.javydreamercsw.management.domain.show.type.ShowTypeRepository;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.universe.UniverseRepository;
import com.github.javydreamercsw.management.domain.world.ArenaRepository;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.event.AdjudicationCompletedEvent;
import com.github.javydreamercsw.management.event.ShowAdjudicationProgressEvent;
import com.github.javydreamercsw.management.event.dto.ShowFinalizedEvent;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.gm.GmModeService;
import com.github.javydreamercsw.management.service.legacy.LegacyService;
import com.github.javydreamercsw.management.service.match.SegmentAdjudicationService;
import com.github.javydreamercsw.management.service.news.NewsGenerationService;
import com.github.javydreamercsw.management.service.segment.SegmentNarrationGenerationService;
import com.github.javydreamercsw.management.service.tournament.TournamentService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService.NpcRecoveryResult;
import com.github.javydreamercsw.utils.DiceBag;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.lang.Nullable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Slf4j
public class ShowService {
  private final CampaignRepository campaignRepository;
  private final ShowRepository showRepository;
  private final ShowTypeRepository showTypeRepository;
  private final SeasonRepository seasonRepository;
  private final ShowTemplateRepository showTemplateRepository;
  private final UniverseRepository universeRepository;
  private final LeagueRepository leagueRepository;
  private final MatchFulfillmentRepository matchFulfillmentRepository;
  private final Clock clock;
  private final SegmentAdjudicationService segmentAdjudicationService;
  private final SegmentRepository segmentRepository;
  private final ApplicationEventPublisher eventPublisher;
  private final WrestlerService wrestlerService;
  private final WrestlerRepository wrestlerRepository;
  private final GameSettingService gameSettingService;
  private final CommentaryTeamRepository commentaryTeamRepository;
  private final NewsGenerationService newsGenerationService;
  private final LegacyService legacyService;
  private final SecurityUtils securityUtils;
  private final ArenaRepository arenaRepository;
  private final GmModeService gmModeService;
  private final ShowQualityService showQualityService;
  private final TournamentService tournamentService;
  private final SegmentNarrationGenerationService segmentNarrationGenerationService;

  ShowService(
      final CampaignRepository campaignRepository,
      final ShowRepository showRepository,
      final ShowTypeRepository showTypeRepository,
      final SeasonRepository seasonRepository,
      final ShowTemplateRepository showTemplateRepository,
      final UniverseRepository universeRepository,
      final LeagueRepository leagueRepository,
      final MatchFulfillmentRepository matchFulfillmentRepository,
      final Clock clock,
      final SegmentAdjudicationService segmentAdjudicationService,
      final SegmentRepository segmentRepository,
      final ApplicationEventPublisher eventPublisher,
      final WrestlerService wrestlerService,
      final WrestlerRepository wrestlerRepository,
      final GameSettingService gameSettingService,
      final CommentaryTeamRepository commentaryTeamRepository,
      final NewsGenerationService newsGenerationService,
      final LegacyService legacyService,
      final SecurityUtils securityUtils,
      final ArenaRepository arenaRepository,
      final GmModeService gmModeService,
      final ShowQualityService showQualityService,
      final TournamentService tournamentService,
      final SegmentNarrationGenerationService segmentNarrationGenerationService) {
    this.campaignRepository = campaignRepository;
    this.showRepository = showRepository;
    this.showTypeRepository = showTypeRepository;
    this.seasonRepository = seasonRepository;
    this.showTemplateRepository = showTemplateRepository;
    this.universeRepository = universeRepository;
    this.leagueRepository = leagueRepository;
    this.matchFulfillmentRepository = matchFulfillmentRepository;
    this.clock = clock;
    this.segmentAdjudicationService = segmentAdjudicationService;
    this.segmentRepository = segmentRepository;
    this.eventPublisher = eventPublisher;
    this.wrestlerService = wrestlerService;
    this.wrestlerRepository = wrestlerRepository;
    this.gameSettingService = gameSettingService;
    this.commentaryTeamRepository = commentaryTeamRepository;
    this.newsGenerationService = newsGenerationService;
    this.legacyService = legacyService;
    this.securityUtils = securityUtils;
    this.arenaRepository = arenaRepository;
    this.gmModeService = gmModeService;
    this.showQualityService = showQualityService;
    this.tournamentService = tournamentService;
    this.segmentNarrationGenerationService = segmentNarrationGenerationService;
  }

  @PreAuthorize("isAuthenticated()")
  public List<Show> list(final Pageable pageable) {
    return showRepository.findAllBy(pageable).toList();
  }

  public long count() {
    return showRepository.count();
  }

  @PreAuthorize("isAuthenticated()")
  public boolean existsAnyShow() {
    return showRepository.count() > 0;
  }

  /** Returns true when at least one show with at least one segment exists. Avoids lazy loading. */
  @PreAuthorize("isAuthenticated()")
  @Transactional(readOnly = true)
  public boolean existsShowWithSegments() {
    return showRepository.countShowsWithAtLeastOneSegment() > 0;
  }

  /** Returns true when at least one segment has been adjudicated. Avoids lazy loading. */
  @PreAuthorize("isAuthenticated()")
  @Transactional(readOnly = true)
  public boolean existsAdjudicatedSegment() {
    return segmentRepository.countByAdjudicationStatus(AdjudicationStatus.ADJUDICATED) > 0;
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')"
          + " or @universeAuthz.hasRoleInCurrentUniverse('BOOKER')")
  public Show save(@NonNull final Show show) {
    show.setCreationDate(clock.instant());
    Show saved = showRepository.saveAndFlush(show);
    // Covers the edit-dialog path too: scheduling a PLE later (or moving its date forward)
    // attaches the earliest unattached annual edition (ATW-cpca). Failure-isolated.
    try {
      tournamentService.autoAttachPayoffShow(saved);
    } catch (Exception e) {
      log.warn(
          "Payoff-show auto-attach skipped for show '{}': {}", saved.getName(), e.getMessage());
    }
    return saved;
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.SHOWS_CACHE, key = "'all'")
  public List<Show> findAll() {
    return showRepository.findAll();
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.SHOWS_CACHE, key = "'allWithRelationships'")
  public List<Show> findAllWithRelationships() {
    return showRepository.findAllWithRelationships();
  }

  @PreAuthorize("isAuthenticated()")
  public List<Show> findByName(final String showName) {
    return showRepository.findByName(showName);
  }

  @PreAuthorize("isAuthenticated()")
  public boolean existsByNameAndShowDate(final String name, final LocalDate showDate) {
    return showRepository.findByNameAndShowDate(name, showDate).isPresent();
  }

  @PreAuthorize("isAuthenticated()")
  public Page<Show> getAllShows(final Pageable pageable) {
    return showRepository.findAllBy(pageable);
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.SHOWS_CACHE, key = "#id")
  public Optional<Show> getShowById(final Long id) {
    return showRepository.findByIdWithArenaAndLocation(id);
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.CALENDAR_CACHE, key = "#startDate + '-' + #endDate")
  public List<Show> getShowsByDateRange(final LocalDate startDate, final LocalDate endDate) {
    return showRepository.findByShowDateBetweenOrderByShowDate(startDate, endDate);
  }

  @PreAuthorize("isAuthenticated()")
  public List<Show> getShowsForMonth(final int year, final int month) {
    YearMonth yearMonth = YearMonth.of(year, month);
    LocalDate startDate = yearMonth.atDay(1);
    LocalDate endDate = yearMonth.atEndOfMonth();
    return getShowsByDateRange(startDate, endDate);
  }

  @PreAuthorize("isAuthenticated()")
  public List<Show> getUpcomingShows(final int limit) {
    LocalDate referenceDate = gameSettingService.getCurrentGameDate();
    Pageable pageable = PageRequest.of(0, limit, Sort.by("showDate").ascending());
    return showRepository.findByShowDateGreaterThanEqualOrderByShowDate(referenceDate, pageable);
  }

  public List<Show> getUpcomingShowsWithRelationships(
      final LocalDate referenceDate, final int limit) {
    Pageable pageable = PageRequest.of(0, limit, Sort.by("showDate").ascending());
    return showRepository.findUpcomingWithRelationships(referenceDate, pageable);
  }

  @PreAuthorize("isAuthenticated()")
  public List<Show> getUpcomingShowsForWrestler(@NonNull final Wrestler wrestler, final int limit) {
    LocalDate referenceDate = gameSettingService.getCurrentGameDate();
    Sort sort = Sort.by("showDate").ascending();

    List<Object[]> results =
        showRepository.findUpcomingShowIdsAndDatesForWrestler(
            referenceDate, wrestler.getId(), limit, 0);
    List<Long> showIds = results.stream().map(result -> ((Number) result[0]).longValue()).toList();

    if (showIds.isEmpty()) {
      return Collections.emptyList();
    }

    return showRepository.findByIdsWithRelationships(showIds, sort);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')"
          + " or @universeAuthz.hasRoleInCurrentUniverse('BOOKER')")
  @CacheEvict(
      value = {CacheConfig.SHOWS_CACHE, CacheConfig.CALENDAR_CACHE},
      allEntries = true)
  public Show createShow(
      final String name,
      final String description,
      final Long showTypeId,
      final LocalDate showDate,
      final Long seasonId,
      final Long templateId,
      final Long universeId,
      @Nullable final Long leagueId,
      final Long commentaryTeamId,
      final Long arenaId) {

    Show show = new Show();
    show.setName(name);
    show.setDescription(description);
    show.setShowDate(showDate);
    show.setCreationDate(clock.instant());

    ShowType showType =
        showTypeRepository
            .findById(showTypeId)
            .orElseThrow(() -> new IllegalArgumentException("Show type not found: " + showTypeId));
    show.setType(showType);

    if (seasonId != null) {
      Season season =
          seasonRepository
              .findById(seasonId)
              .orElseThrow(() -> new IllegalArgumentException("Season not found: " + seasonId));
      show.setSeason(season);
    }

    if (templateId != null) {
      ShowTemplate template =
          showTemplateRepository
              .findById(templateId)
              .orElseThrow(() -> new IllegalArgumentException("Template not found: " + templateId));
      show.setTemplate(template);
    }

    if (universeId != null) {
      Universe universe =
          universeRepository
              .findById(universeId)
              .orElseThrow(() -> new IllegalArgumentException("Universe not found: " + universeId));
      show.setUniverse(universe);
    }

    if (leagueId != null) {
      League league = leagueRepository.findById(leagueId).orElse(null);
      if (league != null) {
        show.setLeague(league);
      }
    }

    if (commentaryTeamId != null) {
      show.setCommentaryTeam(
          commentaryTeamRepository
              .findById(commentaryTeamId)
              .orElseThrow(
                  () ->
                      new IllegalArgumentException(
                          "Commentary team not found: " + commentaryTeamId)));
    }

    if (arenaId != null) {
      show.setArena(
          arenaRepository
              .findById(arenaId)
              .orElseThrow(() -> new IllegalArgumentException("Arena not found: " + arenaId)));
    }

    Show saved = showRepository.saveAndFlush(show);
    // A newly scheduled PLE hosts the earliest unattached annual tournament edition's payoff
    // (ATW-cpca) — failure-isolated: scheduling a show never fails over the advisory attach.
    try {
      tournamentService.autoAttachPayoffShow(saved);
    } catch (Exception e) {
      log.warn("Payoff-show auto-attach skipped for PLE '{}': {}", saved.getName(), e.getMessage());
    }
    return saved;
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')"
          + " or @universeAuthz.hasRoleInCurrentUniverse('BOOKER')")
  @CacheEvict(
      value = {CacheConfig.SHOWS_CACHE, CacheConfig.CALENDAR_CACHE},
      allEntries = true)
  public Optional<Show> updateShow(
      final Long id,
      final String name,
      final String description,
      final Long showTypeId,
      final LocalDate showDate,
      final Long seasonId,
      final Long templateId,
      final Long universeId,
      final Long commentaryTeamId,
      final Long arenaId) {
    return updateShow(
        id,
        name,
        description,
        showTypeId,
        showDate,
        seasonId,
        templateId,
        universeId,
        commentaryTeamId,
        arenaId,
        null,
        null,
        null);
  }

  @Transactional
  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(
      value = {CacheConfig.SHOWS_CACHE, CacheConfig.CALENDAR_CACHE},
      allEntries = true)
  public Optional<Show> updateShow(
      final Long id,
      final String name,
      final String description,
      final Long showTypeId,
      final LocalDate showDate,
      final Long seasonId,
      final Long templateId,
      final Long universeId,
      final Long commentaryTeamId,
      final Long arenaId,
      final Long leagueId,
      final Integer attendance,
      final BigDecimal gateRevenue) {

    return showRepository
        .findById(id)
        .map(
            show -> {
              if (name != null) {
                show.setName(name);
              }
              if (description != null) {
                show.setDescription(description);
              }
              if (showDate != null) {
                show.setShowDate(showDate);
              }

              if (showTypeId != null) {
                ShowType showType =
                    showTypeRepository
                        .findById(showTypeId)
                        .orElseThrow(
                            () ->
                                new IllegalArgumentException("Show type not found: " + showTypeId));
                show.setType(showType);
              }

              if (seasonId != null) {
                Season season =
                    seasonRepository
                        .findById(seasonId)
                        .orElseThrow(
                            () -> new IllegalArgumentException("Season not found: " + seasonId));
                show.setSeason(season);
              } else {
                show.setSeason(null);
              }

              if (templateId != null) {
                ShowTemplate template =
                    showTemplateRepository
                        .findById(templateId)
                        .orElseThrow(
                            () ->
                                new IllegalArgumentException("Template not found: " + templateId));
                show.setTemplate(template);
              } else {
                show.setTemplate(null);
              }

              if (universeId != null) {
                Universe universe =
                    universeRepository
                        .findById(universeId)
                        .orElseThrow(
                            () ->
                                new IllegalArgumentException("Universe not found: " + universeId));
                show.setUniverse(universe);
              } else {
                show.setUniverse(null);
              }

              if (commentaryTeamId != null) {
                show.setCommentaryTeam(
                    commentaryTeamRepository
                        .findById(commentaryTeamId)
                        .orElseThrow(
                            () ->
                                new IllegalArgumentException(
                                    "Commentary team not found: " + commentaryTeamId)));
              } else {
                show.setCommentaryTeam(null);
              }

              if (arenaId != null) {
                show.setArena(
                    arenaRepository
                        .findById(arenaId)
                        .orElseThrow(
                            () -> new IllegalArgumentException("Arena not found: " + arenaId)));
              } else {
                show.setArena(null);
              }

              if (leagueId != null) {
                show.setLeague(
                    leagueRepository
                        .findById(leagueId)
                        .orElseThrow(
                            () -> new IllegalArgumentException("League not found: " + leagueId)));
              } else {
                show.setLeague(null);
              }

              if (attendance != null) {
                show.setAttendance(attendance);
              }

              if (gateRevenue != null) {
                show.setGateRevenue(gateRevenue);
              }

              return showRepository.saveAndFlush(show);
            });
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(
      value = {CacheConfig.SHOWS_CACHE, CacheConfig.CALENDAR_CACHE},
      allEntries = true)
  public boolean deleteShow(@NonNull final Long id) {
    if (showRepository.existsById(id)) {
      showRepository.deleteById(id);
      return true;
    }
    return false;
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  public AdjudicationPreFlight getAdjudicationPreFlight(@NonNull final Long showId) {
    Show show =
        showRepository
            .findById(showId)
            .orElseThrow(() -> new IllegalArgumentException("Show not found: " + showId));

    List<String> missingWinnerWarnings = new ArrayList<>();
    List<String> toNarrate = new ArrayList<>();
    List<String> playerSegments = new ArrayList<>();
    List<String> playerMissingWinnerWarnings = new ArrayList<>();
    int pendingSegmentCount = 0;
    Set<Long> playerWrestlerIds = findPlayerWrestlerIds(show);
    for (Segment segment : segmentRepository.findByShow(show)) {
      if (segment.getAdjudicationStatus() != AdjudicationStatus.PENDING) {
        continue;
      }
      pendingSegmentCount++;
      if (involvesPlayer(segment, playerWrestlerIds)) {
        boolean fulfillmentPending =
            matchFulfillmentRepository
                .findBySegment(segment)
                .map(f -> f.getStatus() == MatchFulfillment.FulfillmentStatus.PENDING_RESULTS)
                .orElse(true);
        if (fulfillmentPending) {
          playerSegments.add(
              "Segment %d: %s — involves player-controlled wrestler(s)"
                  .formatted(segment.getSegmentOrder(), describeSegment(segment)));
          boolean isPromo = WellKnownSegmentType.PROMO.matches(segment.getSegmentType());
          if (!isPromo
              && segment.getResult() == SegmentResult.WINNERS
              && segment.getWinners().isEmpty()) {
            playerMissingWinnerWarnings.add(
                "Segment %d: %s — no winner selected"
                    .formatted(segment.getSegmentOrder(), describeSegment(segment)));
          }
          continue;
        }
      }
      if (!segment.isNarrationGenerated()) {
        toNarrate.add(
            "Segment %d: %s (AI narration will be generated)"
                .formatted(segment.getSegmentOrder(), describeSegment(segment)));
      }
      boolean isPromo = WellKnownSegmentType.PROMO.matches(segment.getSegmentType());
      if (!isPromo
          && segment.getResult() == SegmentResult.WINNERS
          && segment.getWinners().isEmpty()) {
        missingWinnerWarnings.add(
            "Segment %d: %s — no winner selected"
                .formatted(segment.getSegmentOrder(), describeSegment(segment)));
      }
    }
    return new AdjudicationPreFlight(
        missingWinnerWarnings,
        toNarrate,
        segmentNarrationGenerationService.isNarrationProviderAvailable(),
        playerSegments,
        playerMissingWinnerWarnings,
        pendingSegmentCount);
  }

  /** IDs of participants on this show's segments flagged as player-controlled. */
  private Set<Long> findPlayerWrestlerIds(@NonNull final Show show) {
    return segmentRepository.findByShow(show).stream()
        .flatMap(s -> s.getWrestlers().stream())
        .filter(w -> Boolean.TRUE.equals(w.getIsPlayer()))
        .map(Wrestler::getId)
        .collect(Collectors.toSet());
  }

  /** Whether any of the segment's participants is a player-controlled wrestler (team-aware). */
  private boolean involvesPlayer(
      @NonNull final Segment segment, @NonNull final Set<Long> playerWrestlerIds) {
    return segment.getWrestlers().stream().anyMatch(w -> playerWrestlerIds.contains(w.getId()));
  }

  /**
   * Whether this run should EXCLUDE the segment because it involves player-controlled wrestlers.
   * True only when the player's outcome is still theirs to make: no league fulfillment exists for
   * the segment, or it is still PENDING_RESULTS (the player hasn't reported). A SUBMITTED (or
   * FINALIZED) fulfillment means the player already exercised their agency — the league finalize
   * flow depends on adjudicating that segment to honor the reported winner, so excluding it would
   * wedge the show at PENDING forever.
   */
  private boolean excludesPlayerSegment(
      @NonNull final Segment segment,
      @NonNull final Set<Long> playerWrestlerIds,
      final boolean includePlayerSegments) {
    if (includePlayerSegments || !involvesPlayer(segment, playerWrestlerIds)) {
      return false;
    }
    return matchFulfillmentRepository
        .findBySegment(segment)
        .map(f -> f.getStatus() == MatchFulfillment.FulfillmentStatus.PENDING_RESULTS)
        .orElse(true);
  }

  private String describeSegment(@NonNull final Segment segment) {
    String names =
        segment.getWrestlers().stream().map(Wrestler::getName).collect(Collectors.joining(" vs "));
    return names.isEmpty() ? "Unnamed segment" : names;
  }

  /**
   * Pre-adjudication summary shown in the ShowDetailView confirm dialog. {@code
   * narrationProviderAvailable} lets the dialog say up front when narration will be skipped (no AI
   * provider configured) instead of promising it in the to-narrate list. {@code playerSegments}
   * lists segments involving player-controlled wrestlers — excluded by default unless the user
   * confirms inclusion. {@code playerMissingWinnerWarnings} lists only the player-controlled
   * segments that also have no winner selected; shown in the dialog only when the user switches to
   * Include. {@code missingWinnerWarnings} and {@code toNarrate} never contain player segments —
   * those are excluded by default and tracked separately. {@code pendingSegmentCount} counts ALL
   * pending segments so the dialog can warn when exclusion leaves nothing to adjudicate.
   */
  public record AdjudicationPreFlight(
      List<String> missingWinnerWarnings,
      List<String> toNarrate,
      boolean narrationProviderAvailable,
      List<String> playerSegments,
      List<String> playerMissingWinnerWarnings,
      int pendingSegmentCount) {}

  /** Outcome of one adjudication (or narration-only retry) run, for the progress overlay. */
  public record AdjudicationResult(
      /** Segments the narration pass actually attempted (post filters). */
      int attemptedNarrationCount,
      /** Narrations that succeeded. */
      int narratedCount,
      /** Segments whose narration failed (marks persisted; retryable narration-only). */
      List<Long> failedSegmentIds,
      /** Segments excluded this run because they involve player-controlled wrestlers. */
      List<Long> skippedPlayerSegmentIds,
      /** Segments adjudicated this run (always 0 for a narration-only retry). */
      int adjudicatedCount) {}

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(
      value = {CacheConfig.SHOWS_CACHE, CacheConfig.CALENDAR_CACHE},
      allEntries = true)
  public void adjudicateShow(@NonNull final Long showId) {
    adjudicateShow(showId, false);
  }

  /**
   * Adjudicates the show: narration pass, outcomes, recovery, news. Segments involving
   * player-controlled wrestlers are excluded by default ({@code includePlayerSegments=false}) —
   * their outcomes are the player's story to tell; they stay PENDING. Excluded segments block
   * {@code finalizeShowIfComplete} (all-segments-ADJUDICATED gate) until a later run includes them.
   *
   * @param includePlayerSegments true only after the user explicitly confirmed inclusion
   *     (pre-flight dialog)
   */
  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(
      value = {CacheConfig.SHOWS_CACHE, CacheConfig.CALENDAR_CACHE},
      allEntries = true)
  public AdjudicationResult adjudicateShow(
      @NonNull final Long showId, final boolean includePlayerSegments) {
    Show show =
        showRepository
            .findById(showId)
            .orElseThrow(() -> new IllegalArgumentException("Show not found: " + showId));

    // Player-controlled participants on this show — excluded from BOTH loops by default.
    Set<Long> playerWrestlerIds = findPlayerWrestlerIds(show);
    List<Segment> pendingSegments =
        segmentRepository.findByShow(show).stream()
            .filter(segment -> segment.getAdjudicationStatus() == AdjudicationStatus.PENDING)
            .toList();
    List<Segment> narratableSegments =
        pendingSegments.stream()
            .filter(s -> !excludesPlayerSegment(s, playerWrestlerIds, includePlayerSegments))
            .toList();
    List<Long> skippedPlayerSegmentIds =
        pendingSegments.stream()
            .filter(s -> excludesPlayerSegment(s, playerWrestlerIds, includePlayerSegments))
            .map(Segment::getId)
            .toList();
    if (!skippedPlayerSegmentIds.isEmpty()) {
      log.info(
          "Adjudicating show '{}' excluding {} player-controlled segment(s): {}",
          show.getName(),
          skippedPlayerSegmentIds.size(),
          skippedPlayerSegmentIds);
    }

    Set<Long> participatingWrestlerIds = new HashSet<>();

    // Wrestlers on this show's segments wrestled — regardless of WHICH run adjudicated
    // their segment (this one, an earlier partial run, or the MatchView single-segment
    // flow). Post-show recovery must only roll for wrestlers who actually rested.
    // (ATW-binc follow-up: Gail Kim was adjudicated via MatchView before "Adjudicate
    // Fans" ran, fell out of the participant set, and got healed as if she rested.)
    // A run that excludes player segments must not treat excluded players as having
    // wrestled, and must not roll recovery for them (their segment didn't happen here).
    segmentRepository
        .findByShow(show)
        .forEach(
            segment -> {
              if (!WellKnownSegmentType.PROMO.matches(segment.getSegmentType())
                  && !excludesPlayerSegment(segment, playerWrestlerIds, includePlayerSegments)) {
                segment
                    .getParticipants()
                    .forEach(p -> participatingWrestlerIds.add(p.getWrestler().getId()));
              }
            });
    if (!includePlayerSegments) {
      participatingWrestlerIds.addAll(playerWrestlerIds);
    }

    // Narration phase (2.13.0): generate full narrations for pending segments still
    // carrying only the AI-planning brief description. Each segment commits in its own
    // transaction (REQUIRES_NEW) before adjudication starts, so news generation below
    // works from real narrations. AI failure never blocks the show: warn and continue.
    List<Segment> segmentsToNarrate =
        narratableSegments.stream().filter(s -> !s.isNarrationGenerated()).toList();
    List<Long> failedSegmentIds = new ArrayList<>();
    int narratedCount = 0;
    int narrationTarget = segmentsToNarrate.size();
    eventPublisher.publishEvent(
        new ShowAdjudicationProgressEvent(
            this,
            showId,
            ShowAdjudicationProgressEvent.Phase.NARRATION,
            0,
            narrationTarget,
            narrationTarget > 0
                ? describeSegment(segmentsToNarrate.get(0))
                : "Nothing to narrate"));
    int narrationIndex = 0;
    for (Segment pending : segmentsToNarrate) {
      try {
        SegmentNarrationGenerationService.GeneratedNarration generated =
            segmentNarrationGenerationService.generateForSegment(pending.getId());
        if (generated != null) {
          // The generation committed in its own transaction (REQUIRES_NEW); this outer
          // persistence context still holds the pre-generation copy — and on MySQL its
          // REPEATABLE READ snapshot would make even a re-read return that stale row.
          // Apply the returned values to the managed instance instead, so the
          // adjudication loop below persists the fresh narration, not the stale one.
          pending.setNarration(generated.narration());
          pending.setNarrationGenerated(true);
          if (generated.summary() != null) {
            pending.setSummary(generated.summary());
          }
          if (generated.referee() != null) {
            pending.setReferee(generated.referee());
            pending.setRefereeAwarenessLevel(generated.refereeAwareness());
          }
          narratedCount++;
        }
      } catch (Exception e) {
        log.warn(
            "Narration generation failed for segment {} — proceeding with the existing"
                + " description: {}",
            pending.getId(),
            e.getMessage());
        String failureMessage =
            e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        segmentNarrationGenerationService.recordNarrationFailure(pending.getId(), failureMessage);
        // recordNarrationFailure committed in its own REQUIRES_NEW transaction, but the outer
        // persistence context still holds narrationLastError=null for this entity — and the
        // adjudication loop below saves the same row with ADJUDICATED. Hibernate's full-column
        // UPDATE would clobber the committed mark on flush, so mirror it in memory here too.
        // (Mirroring is safe: unlike a re-read on MySQL REPEATABLE READ, this writes forward.)
        pending.setNarrationLastError(Segment.fitNarrationError(failureMessage));
        failedSegmentIds.add(pending.getId());
      }
      narrationIndex++;
      final String label = describeSegment(pending);
      eventPublisher.publishEvent(
          new ShowAdjudicationProgressEvent(
              this,
              showId,
              ShowAdjudicationProgressEvent.Phase.NARRATION,
              narrationIndex,
              narrationTarget,
              label));
    }

    List<Segment> segmentsToAdjudicate =
        segmentRepository.findByShow(show).stream()
            .filter(segment -> segment.getAdjudicationStatus() == AdjudicationStatus.PENDING)
            .filter(
                segment ->
                    !excludesPlayerSegment(segment, playerWrestlerIds, includePlayerSegments))
            .toList();
    int adjudicationTarget = segmentsToAdjudicate.size();
    eventPublisher.publishEvent(
        new ShowAdjudicationProgressEvent(
            this,
            showId,
            ShowAdjudicationProgressEvent.Phase.ADJUDICATION,
            0,
            adjudicationTarget,
            adjudicationTarget > 0
                ? describeSegment(segmentsToAdjudicate.get(0))
                : "Nothing to adjudicate"));
    int adjudicationIndex = 0;
    for (Segment segment : segmentsToAdjudicate) {
      segmentAdjudicationService.adjudicateMatch(segment);
      if (!WellKnownSegmentType.PROMO.matches(segment.getSegmentType())) {
        segment.getWrestlers().forEach(w -> participatingWrestlerIds.add(w.getId()));
      }
      segment.setAdjudicationStatus(AdjudicationStatus.ADJUDICATED);
      segmentRepository.save(segment);
      adjudicationIndex++;
      final String label = describeSegment(segment);
      eventPublisher.publishEvent(
          new ShowAdjudicationProgressEvent(
              this,
              showId,
              ShowAdjudicationProgressEvent.Phase.ADJUDICATION,
              adjudicationIndex,
              adjudicationTarget,
              label));
    }

    // All segments are now ADJUDICATED — compute attendance and quality score.
    // finalizeShowIfComplete must be called here (not from inside adjudicateMatch) because
    // the adjudicationStatus is set to ADJUDICATED after adjudicateMatch returns.
    eventPublisher.publishEvent(
        new ShowAdjudicationProgressEvent(
            this,
            showId,
            ShowAdjudicationProgressEvent.Phase.FINALIZING,
            0,
            0,
            "Computing attendance and quality"));
    finalizeShowIfComplete(show);

    // Campaign universes handle healing exclusively through BackstageActionService (RECOVERY).
    boolean isCampaignUniverse =
        show.getUniverse() != null && campaignRepository.existsByUniverse(show.getUniverse());
    if (!isCampaignUniverse) {
      List<NpcRecoveryResult> recoveries = new ArrayList<>();
      wrestlerRepository.findAll().stream()
          .filter(w -> !participatingWrestlerIds.contains(w.getId()))
          .forEach(
              resting -> {
                Long universeId = show.getUniverse() != null ? show.getUniverse().getId() : 1L;
                // ATW recovery: one die per Resilience point, 4+ per die is a success.
                int resilience = resting.getResilience() != null ? resting.getResilience() : 1;
                int[] dice = new int[Math.max(1, resilience)];
                Arrays.fill(dice, 6);
                recoveries.add(
                    wrestlerService.performNpcRecovery(
                        resting.getId(), universeId, new DiceBag(dice)));
                wrestlerService.recoverCondition(resting.getId(), universeId, 5);
              });
      long injuryHeals = recoveries.stream().filter(NpcRecoveryResult::injuryHealed).count();
      long bumpsHealed = recoveries.stream().mapToLong(NpcRecoveryResult::bumpsHealed).sum();
      log.info(
          "Post-show recovery for {} resting wrestler(s) in '{}': {} injury heal(s), {} bump(s)"
              + " healed",
          recoveries.size(),
          show.getName(),
          injuryHeals,
          bumpsHealed);
    }

    if (show.getShowDate() != null) {
      gameSettingService.saveCurrentGameDate(show.getShowDate().plusDays(1));
    }

    if ("SHOW".equals(gameSettingService.getNewsStrategy())) {
      newsGenerationService.generateNewsForShow(show);
    }

    newsGenerationService.rollForRumor();

    securityUtils
        .getAuthenticatedUser()
        .filter(details -> details.getId() != null && details.getId() > 0)
        .ifPresent(details -> legacyService.incrementShowsBooked(details.getAccount()));

    gmModeService.processShowUpdates(show, participatingWrestlerIds);

    eventPublisher.publishEvent(new AdjudicationCompletedEvent(this, show));
    return new AdjudicationResult(
        segmentsToNarrate.size(),
        narratedCount,
        List.copyOf(failedSegmentIds),
        List.copyOf(skippedPlayerSegmentIds),
        segmentsToAdjudicate.size());
  }

  /**
   * Re-runs NARRATION ONLY for the given segments (the "Retry failed" path). Never adjudicates:
   * failed segments were already adjudicated by the original run — re-running outcomes would
   * double-apply fan/title effects. Clears each segment's narration failure mark on success via
   * {@code generateForSegment}'s own REQUIRES_NEW transaction.
   *
   * <p>Ids that don't belong to this show or whose narration already exists are silently ignored.
   */
  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  public AdjudicationResult retryNarration(
      @NonNull final Long showId, @NonNull final List<Long> segmentIds) {
    Show show =
        showRepository
            .findById(showId)
            .orElseThrow(() -> new IllegalArgumentException("Show not found: " + showId));

    List<Long> retryableIds =
        segmentIds.stream()
            .filter(
                id ->
                    segmentRepository
                        .findById(id)
                        .map(
                            s ->
                                s.getShow() != null
                                    && showId.equals(s.getShow().getId())
                                    && !s.isNarrationGenerated())
                        .orElse(false))
            .toList();

    List<Long> failedSegmentIds = new ArrayList<>();
    int narratedCount = 0;
    int retryTarget = retryableIds.size();
    eventPublisher.publishEvent(
        new ShowAdjudicationProgressEvent(
            this,
            showId,
            ShowAdjudicationProgressEvent.Phase.RETRY,
            0,
            retryTarget,
            retryTarget > 0 ? "Retrying narration" : "Nothing to retry"));
    int retryIndex = 0;
    for (Long segmentId : retryableIds) {
      try {
        SegmentNarrationGenerationService.GeneratedNarration generated =
            segmentNarrationGenerationService.generateForSegment(segmentId);
        if (generated != null) {
          narratedCount++;
        }
      } catch (Exception e) {
        log.warn(
            "Narration retry failed for segment {} — keeping the failure mark: {}",
            segmentId,
            e.getMessage());
        segmentNarrationGenerationService.recordNarrationFailure(
            segmentId, e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
        failedSegmentIds.add(segmentId);
      }
      retryIndex++;
      final String label = "Segment " + segmentId;
      eventPublisher.publishEvent(
          new ShowAdjudicationProgressEvent(
              this,
              showId,
              ShowAdjudicationProgressEvent.Phase.RETRY,
              retryIndex,
              retryTarget,
              label));
    }
    return new AdjudicationResult(
        retryableIds.size(), narratedCount, List.copyOf(failedSegmentIds), List.of(), 0);
  }

  @PreAuthorize("isAuthenticated()")
  public List<Segment> getSegments(@NonNull final Show show) {
    return segmentRepository.findByShow(show);
  }

  @PreAuthorize("isAuthenticated()")
  public List<Show> getShowsByUniverse(@NonNull final Universe universe) {
    return showRepository.findByUniverseOrUniverseIsNull(universe);
  }

  @PreAuthorize("isAuthenticated()")
  public Page<Show> getShowsByUniverse(
      @NonNull final Universe universe, @NonNull final Pageable pageable) {
    return showRepository.findByUniverseOrUniverseIsNull(universe, pageable);
  }

  @PreAuthorize("isAuthenticated()")
  public long countShowsByUniverse(@NonNull final Universe universe) {
    return showRepository.countByUniverseOrUniverseIsNull(universe);
  }

  @PreAuthorize("isAuthenticated()")
  public List<Show> getShowsByLeague(@NonNull final League league) {
    return showRepository.findByLeague(league);
  }

  /**
   * Checks if all segments for the show are adjudicated and, if so, finalizes attendance and gate
   * revenue. The guard on existing attendance prevents re-running.
   */
  @PreAuthorize("hasAnyRole('ADMIN', 'BOOKER')")
  public void finalizeShowIfComplete(@NonNull final Show show) {
    if (show.getAttendance() != null && show.getAttendance() > 0) {
      return;
    }
    List<Segment> segments = segmentRepository.findByShow(show);
    if (segments.isEmpty()) {
      return;
    }
    boolean allAdjudicated =
        segments.stream()
            .allMatch(s -> AdjudicationStatus.ADJUDICATED.equals(s.getAdjudicationStatus()));
    if (allAdjudicated) {
      finalizeShow(show, segments);
    }
  }

  @PreAuthorize("hasAnyRole('ADMIN', 'BOOKER')")
  public Show finalizeShow(@NonNull final Show show, @NonNull final List<Segment> segments) {
    // Collect unique wrestlers across all segments
    Set<Long> seen = new HashSet<>();
    long totalFanWeight =
        segments.stream()
            .flatMap(s -> s.getWrestlers().stream())
            .filter(w -> w.getId() != null && seen.add(w.getId()))
            .mapToLong(
                w -> {
                  Long universeId = show.getUniverse() != null ? show.getUniverse().getId() : null;
                  return w.getFanWeight(universeId);
                })
            .sum();

    int baseAttendance =
        (int) (totalFanWeight / ShowEconomicsConstants.FAN_WEIGHT_ATTENDANCE_DIVISOR);

    double showMultiplier =
        show.isPremiumLiveEvent()
            ? ShowEconomicsConstants.PREMIUM_EVENT_MULTIPLIER
            : ShowEconomicsConstants.BASE_TRAIT_MULTIPLIER;

    double traitMultiplier = ShowEconomicsConstants.BASE_TRAIT_MULTIPLIER;
    if (show.getArena() != null && !show.getArena().getEnvironmentalTraits().isEmpty()) {
      long matchingTraits =
          show.getArena().getEnvironmentalTraits().stream()
              .filter(trait -> traitMatchesCard(trait, segments))
              .count();
      traitMultiplier =
          ShowEconomicsConstants.BASE_TRAIT_MULTIPLIER
              + Math.min(
                  matchingTraits * ShowEconomicsConstants.TRAIT_BONUS_PER_MATCH,
                  ShowEconomicsConstants.MAX_TRAIT_BONUS);
    }

    int projected = (int) (baseAttendance * showMultiplier * traitMultiplier);
    int finalAttendance =
        show.getArena() != null && show.getArena().getCapacity() != null
            ? Math.min(projected, show.getArena().getCapacity())
            : projected;

    BigDecimal ticketPrice =
        show.isPremiumLiveEvent()
            ? ShowEconomicsConstants.PREMIUM_TICKET_PRICE
            : ShowEconomicsConstants.STANDARD_TICKET_PRICE;
    BigDecimal gateRevenue = ticketPrice.multiply(BigDecimal.valueOf(finalAttendance));

    show.setAttendance(finalAttendance);
    show.setGateRevenue(gateRevenue);
    double qualityScore = showQualityService.computeAndPersist(show, segments);
    Show saved = showRepository.save(show);
    showQualityService.awardFanBonusesIfEligible(saved, segments, qualityScore);
    eventPublisher.publishEvent(new ShowFinalizedEvent(this, saved, segments));

    // Credit gate revenue to league budget (GM mode only)
    if (show.getLeague() != null) {
      League league = show.getLeague();
      BigDecimal current = league.getBudget() != null ? league.getBudget() : BigDecimal.ZERO;
      league.setBudget(current.add(gateRevenue));
      leagueRepository.save(league);
      log.info(
          "Show '{}' finalized: attendance={}, gate revenue={}, added to league '{}'",
          show.getName(),
          finalAttendance,
          gateRevenue,
          league.getName());
    } else {
      log.info(
          "Show '{}' finalized: attendance={}, gate revenue={}",
          show.getName(),
          finalAttendance,
          gateRevenue);
    }

    return saved;
  }

  private boolean traitMatchesCard(
      @NonNull final String trait, @NonNull final List<Segment> segments) {
    String t = trait.toLowerCase();
    boolean isHardcore = t.contains("hardcore") || t.contains("barbed-wire");
    if (isHardcore) {
      return segments.stream()
          .anyMatch(
              s ->
                  s.getSegmentRules().stream()
                      .anyMatch(
                          r ->
                              Boolean.TRUE.equals(r.getNoDq())
                                  || r.getName().toLowerCase().contains("hardcore")
                                  || r.getName().toLowerCase().contains("extreme")));
    }
    return false;
  }
}
