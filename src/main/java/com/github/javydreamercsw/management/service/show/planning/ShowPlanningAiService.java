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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javydreamercsw.base.ai.SegmentNarrationServiceFactory;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.title.BriefcaseCashInMode;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.HolidayService;
import com.github.javydreamercsw.management.service.segment.SegmentRuleService;
import com.github.javydreamercsw.management.service.segment.type.SegmentTypeService;
import com.github.javydreamercsw.management.service.show.planning.dto.AiGeneratedSegmentDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.BriefcaseCashInPreviewDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.FeudScriptBeatDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningContextDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningRivalryDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.TournamentSlotPreviewDTO;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class ShowPlanningAiService {

  private static final Pattern ROUND_MATCHES_PATTERN = Pattern.compile("(\\d++) round matches?");

  private final SegmentNarrationServiceFactory narrationServiceFactory;
  private final ObjectMapper objectMapper;
  private final SegmentTypeService segmentTypeService;
  private final SegmentRuleService segmentRuleService;
  private final HolidayService holidayService;
  private final ShowPlanningPromptBuilder promptBuilder;
  private final LocalShowPlanner localShowPlanner;
  private final LocalPlannerFormatAssistService formatAssistService;
  private final GameSettingService gameSettingService;

  @Autowired
  ShowPlanningAiService(
      final SegmentNarrationServiceFactory narrationServiceFactory,
      final ObjectMapper objectMapper,
      final SegmentTypeService segmentTypeService,
      final SegmentRuleService segmentRuleService,
      final HolidayService holidayService,
      final LocalShowPlanner localShowPlanner,
      final LocalPlannerFormatAssistService formatAssistService,
      final GameSettingService gameSettingService) {
    this.narrationServiceFactory = narrationServiceFactory;
    this.objectMapper = objectMapper;
    this.segmentTypeService = segmentTypeService;
    this.segmentRuleService = segmentRuleService;
    this.holidayService = holidayService;
    this.localShowPlanner = localShowPlanner;
    this.formatAssistService = formatAssistService;
    this.gameSettingService = gameSettingService;
    this.promptBuilder =
        new ShowPlanningPromptBuilder(segmentTypeService, segmentRuleService, holidayService);
  }

  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER')")
  public ProposedShow planShow(@NonNull final ShowPlanningContextDTO context) {
    int expectedMatches = 0;
    int expectedPromos = 0;
    if (context.getShowTemplate() != null) {
      expectedMatches = Math.max(0, context.getShowTemplate().getExpectedMatches());
      expectedPromos = Math.max(0, context.getShowTemplate().getExpectedPromos());
    }
    // Beats may claim promo slots too — count each claim against the right budget.
    int[] claimed = preClaimedSlotCount(context);
    int freeMatches = Math.max(0, expectedMatches - claimed[0]);
    int freePromos = Math.max(0, expectedPromos - claimed[1]);
    if (freeMatches == 0 && freePromos == 0) {
      // Every slot on this card is pre-determined (scripted beats + tournament brackets). No
      // booking pass needed — the deterministic passes build the card; narration still runs.
      log.info(
          "All match/promo slots on this card are pre-determined ({} claim(s)) — deterministic"
              + " passes build the card",
          claimed[0] + claimed[1]);
      ProposedShow proposedShow = new ProposedShow();
      applyScriptedBeats(proposedShow, context);
      applyTournamentSlots(proposedShow, context);
      applyBriefcaseProposals(proposedShow, context);
      if (gameSettingService.isShowPlanningLocalPlannerEnabled()) {
        narrateFixedCard(proposedShow, context);
      }
      applyDefaultRules(proposedShow);
      return proposedShow;
    }
    if (gameSettingService.isShowPlanningLocalPlannerEnabled()) {
      return planShowLocally(context, freeMatches, freePromos, claimed);
    }
    ProposedShow proposedShow = planShowWithAi(context);
    dropPromoCooldownProposals(proposedShow, context);
    dropHolderPromoProposals(proposedShow, context);
    dropDuplicateMatchBookings(proposedShow);
    applyScriptedBeats(proposedShow, context);
    applyTournamentSlots(proposedShow, context);
    applyBriefcaseProposals(proposedShow, context);
    applyDefaultRules(proposedShow);
    return proposedShow;
  }

  /**
   * Local-planner flow (ATW-wbch): the deterministic claims land first, the {@link
   * LocalShowPlanner} fills the free slots, and the AI narrates the fixed card in one call. The
   * AI's output maps description → narration and outcome → summary on the SAME rows — the card's
   * participants/types/rules are never touched by the AI.
   */
  private ProposedShow planShowLocally(
      @NonNull final ShowPlanningContextDTO context,
      int freeMatches,
      int freePromos,
      int[] claimed) {
    ProposedShow proposedShow = new ProposedShow();
    applyScriptedBeats(proposedShow, context);
    applyTournamentSlots(proposedShow, context);
    applyBriefcaseProposals(proposedShow, context);

    // Claimed wrestler names (normalized) off the deterministic rows already on the card.
    Set<String> claimedNames = new HashSet<>();
    proposedShow
        .getSegments()
        .forEach(row ->
            rowNamesOf(row).forEach(name -> claimedNames.add(name.toLowerCase(Locale.ROOT))));

    List<ProposedSegment> planned =
        localShowPlanner.plan(context, freeMatches, freePromos, claimedNames);
    proposedShow.getSegments().addAll(planned);
    // Heat-based stipulations land BEFORE narration so the prompt shows the final rules.
    localShowPlanner.applyHeatBasedStipulations(proposedShow.getSegments(), context);
    // Optional Ollama format-flavor pass (ATW-iipg): ONE constrained call suggests per-slot match
    // formats and promo-vs-confrontation flavor; validated against the catalog, silent fallback
    // to the deterministic rotation when Ollama is absent or the output is invalid.
    formatAssistService.enrich(planned, context);
    log.info(
        "Local planner flow: {} deterministic + {} planned row(s) on the card ({} free slots)",
        proposedShow.getSegments().size() - planned.size(),
        planned.size(),
        freeMatches + freePromos);

    narrateFixedCard(proposedShow, context);
    applyDefaultRules(proposedShow);
    return proposedShow;
  }

  /**
   * One narration call over the assembled card: the AI writes description/outcome per slot; the
   * mapping back keeps every booking field untouched. Any AI failure (unavailable provider, bad
   * JSON, wrong length) leaves the card as-is — summaries already carry the planner's context so
   * the booker can still read the card.
   */
  private void narrateFixedCard(
      @NonNull final ProposedShow proposedShow, @NonNull final ShowPlanningContextDTO context) {
    List<ProposedSegment> segments = proposedShow.getSegments();
    if (segments.isEmpty() || narrationServiceFactory.getBestAvailableService() == null) {
      return;
    }
    try {
      String prompt = promptBuilder.buildNarrationPrompt(context, segments);
      String aiResponse = narrationServiceFactory.generateText(prompt);
      if (aiResponse == null || aiResponse.trim().isEmpty()) {
        log.warn("Narration call returned empty — card keeps planner summaries");
        return;
      }
      String jsonString = extractJsonArray(aiResponse);
      if (jsonString == null) {
        log.warn("Narration response contained no JSON array — card keeps planner summaries");
        return;
      }
      List<AiGeneratedSegmentDTO> narrations =
          objectMapper.readValue(
              jsonString,
              objectMapper
                  .getTypeFactory()
                  .constructCollectionType(List.class, AiGeneratedSegmentDTO.class));
      if (narrations.size() != segments.size()) {
        log.warn(
            "Narration response covered {} of {} segments — mismatch, card keeps planner"
                + " summaries",
            narrations.size(),
            segments.size());
        return;
      }
      for (int i = 0; i < narrations.size(); i++) {
        AiGeneratedSegmentDTO narration = narrations.get(i);
        ProposedSegment segment = segments.get(i);
        if (narration.getDescription() != null && !narration.getDescription().isBlank()) {
          segment.setNarration(narration.getDescription());
        }
        if (narration.getOutcome() != null && !narration.getOutcome().isBlank()) {
          segment.setSummary(narration.getOutcome());
        }
      }
      log.info("AI narration applied to {} segment(s)", segments.size());
    } catch (Exception e) {
      log.warn("AI narration failed — card keeps planner summaries: {}", e.getMessage());
    }
  }

  /**
   * Deterministic PROMO_COOLDOWN enforcement: prompts are advisory — the AI may still propose
   * Promos for feuds whose most recent completed segment was a Promo, booking the same talking
   * segment show after show. Drop AI-proposed Promo rows covering such rivalries, mirroring the
   * approval-time guard in ShowPlanningService.validateCard. Runs on the raw AI output BEFORE the
   * scripted-beat pass, so booker-mandated, tournament, and briefcase rows are never touched.
   */
  private void dropPromoCooldownProposals(
      @NonNull final ProposedShow proposedShow, @NonNull final ShowPlanningContextDTO context) {
    if (context.getCurrentRivalries() == null || proposedShow.getSegments().isEmpty()) {
      return;
    }
    List<ShowPlanningRivalryDTO> cooldowns =
        context.getCurrentRivalries().stream()
            .filter(rivalry -> "Promo".equals(rivalry.getLastSegmentType()))
            .toList();
    if (cooldowns.isEmpty()) {
      return;
    }
    List<ProposedSegment> kept = new ArrayList<>();
    int dropped = 0;
    for (ProposedSegment segment : proposedShow.getSegments()) {
      ShowPlanningRivalryDTO hit = null;
      if (isPromoRow(segment)) {
        for (ShowPlanningRivalryDTO cooldown : cooldowns) {
          if (coversCooldownRivalry(segment, cooldown)) {
            hit = cooldown;
            break;
          }
        }
      }
      if (hit != null) {
        dropped++;
        log.warn(
            "Dropped AI-proposed Promo for '{}' — the rivalry's most recent segment was already a"
                + " Promo (PROMO_COOLDOWN)",
            String.join(" vs ", hit.getParticipants()));
      } else {
        kept.add(segment);
      }
    }
    if (dropped > 0) {
      proposedShow.setSegments(kept);
    }
  }

  /**
   * Same coverage test as ShowPlanningService.findCoveringSegment: the AI row names the rivalry by
   * id, or it fields both rivalry participants.
   */
  private boolean coversCooldownRivalry(
      @NonNull final ProposedSegment segment, @NonNull final ShowPlanningRivalryDTO rivalry) {
    if (rivalry.getId() != null && rivalry.getId().equals(segment.getRivalryId())) {
      return true;
    }
    if (segment.getTeams() == null
        || rivalry.getParticipants() == null
        || rivalry.getParticipants().size() < 2) {
      return false;
    }
    Set<String> rowNames =
        segment.getTeams().stream().flatMap(List::stream).collect(Collectors.toSet());
    return rowNames.contains(rivalry.getParticipants().get(0))
        && rowNames.contains(rivalry.getParticipants().get(1));
  }

  /**
   * Deterministic briefcase-holder promo guard (ATW-eqo0, extending ATW-u1hr): prompts are advisory
   * — the AI keeps funneling held-briefcase holders into Promos ("hypes up his impending cash-in")
   * instead of building the program with matches. Drop AI-proposed Promo rows naming a current
   * holder, mirroring the cooldown drop pass. Runs BEFORE the deterministic passes so
   * booker-mandated, tournament, and briefcase rows are never touched — and so the briefcase pass's
   * champion-on-card check sees the match rows the AI must book instead.
   */
  private void dropHolderPromoProposals(
      @NonNull final ProposedShow proposedShow, @NonNull final ShowPlanningContextDTO context) {
    Set<String> holders = holderNamesOf(context);
    if (holders.isEmpty() || proposedShow.getSegments().isEmpty()) {
      return;
    }
    List<ProposedSegment> kept = new ArrayList<>();
    int dropped = 0;
    for (ProposedSegment segment : proposedShow.getSegments()) {
      Set<String> rowNames = rowNamesOf(segment);
      boolean holderPromo = isPromoRow(segment) && rowNames.stream().anyMatch(holders::contains);
      if (holderPromo) {
        dropped++;
        log.warn(
            "Dropped AI-proposed Promo naming briefcase holder(s) {} — a holder builds toward"
                + " the cash-in with matches, not another talking segment (ATW-u1hr)",
            rowNames.stream().filter(holders::contains).collect(Collectors.joining(", ")));
      } else {
        kept.add(segment);
      }
    }
    if (dropped > 0) {
      proposedShow.setSegments(kept);
    }
  }

  /** Held-briefcase holder names parsed from the context's "holder — case" lines. */
  private Set<String> holderNamesOf(ShowPlanningContextDTO context) {
    if (context.getHeldBriefcases() == null) {
      return Set.of();
    }
    return context.getHeldBriefcases().stream()
        .filter(line -> line != null && line.contains("—"))
        .map(line -> line.substring(0, line.indexOf('—')).trim())
        .filter(name -> !name.isEmpty())
        .collect(Collectors.toSet());
  }

  /** Participant names on a proposed row, null-safe and blank-free. */
  private Set<String> rowNamesOf(ProposedSegment segment) {
    if (segment.getTeams() == null) {
      return Set.of();
    }
    return segment.getTeams().stream()
        .filter(Objects::nonNull)
        .flatMap(List::stream)
        .filter(name -> name != null && !name.isBlank())
        .map(String::trim)
        .collect(Collectors.toSet());
  }

  /**
   * Deterministic one-match-per-day guard (ATW-eqo0): prompts are advisory — the AI double-books
   * wrestlers across match rows even with 30+ available names, sometimes narrating the double duty
   * in the segment description itself. A wrestler may appear in at most ONE match (non-promo row)
   * per card; the first match row claiming them wins and later overlapping match rows are dropped
   * whole (a match missing a side is unsalvageable). Promos and backstage segments never count —
   * the prompt's calendar rule only restricts matches. Runs BEFORE the deterministic passes so
   * scripted beats, tournament slots, and briefcase rows are never touched.
   */
  private void dropDuplicateMatchBookings(@NonNull final ProposedShow proposedShow) {
    if (proposedShow.getSegments().isEmpty()) {
      return;
    }
    Set<String> bookedWrestlers = new HashSet<>();
    List<ProposedSegment> kept = new ArrayList<>();
    int dropped = 0;
    for (ProposedSegment segment : proposedShow.getSegments()) {
      if (isPromoRow(segment)) {
        kept.add(segment);
        continue;
      }
      Set<String> rowNames = rowNamesOf(segment);
      // Case-insensitive: the AI capitalizes inconsistently across rows.
      Set<String> claimed =
          rowNames.stream().map(name -> name.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
      List<String> alreadyBooked =
          claimed.stream().filter(bookedWrestlers::contains).collect(Collectors.toList());
      if (alreadyBooked.isEmpty()) {
        bookedWrestlers.addAll(claimed);
        kept.add(segment);
      } else {
        dropped++;
        log.warn(
            "Dropped AI-proposed match re-booking {} — a wrestler may appear in only one match"
                + " per card (ATW-eqo0)",
            String.join(", ", alreadyBooked));
      }
    }
    if (dropped > 0) {
      proposedShow.setSegments(kept);
    }
  }

  /**
   * NPC briefcase cash-in proposals (ATW-2b9u) preview as consent rows on the card, ahead of the
   * AI's segments — keep row = approve, delete row = decline. The row's identity is the opportunity
   * id; booker edits to teams/notes never change what books. Mode: AMBUSH when the reigning
   * champion already has a non-promo row on the assembled card (the holder strikes right after
   * their match), PLANNED otherwise.
   */
  private void applyBriefcaseProposals(ProposedShow proposedShow, ShowPlanningContextDTO context) {
    List<BriefcaseCashInPreviewDTO> proposals = context.getBriefcaseProposals();
    if (proposals == null || proposals.isEmpty()) {
      return;
    }
    List<ProposedSegment> segments = proposedShow.getSegments();
    List<ProposedSegment> briefcaseRows = new ArrayList<>();
    for (BriefcaseCashInPreviewDTO proposal : proposals) {
      ProposedSegment row = new ProposedSegment();
      row.setType("One on One");
      row.setSummary(
          proposal.getSummary() != null && !proposal.getSummary().isBlank()
              ? proposal.getSummary()
              : "NPC briefcase cash-in — "
                  + proposal.getHolderName()
                  + " challenges for "
                  + proposal.getTitleName());
      row.setNotes(
          "NPC briefcase cash-in ("
              + proposal.getHolderName()
              + " vs "
              + String.join(" & ", proposal.getChampionNames())
              + " for the "
              + proposal.getTitleName()
              + "). Keep this row to approve; delete this row to decline.");
      row.setSource(ProposedSegment.SOURCE_BRIEFCASE);
      row.setBriefcaseOpportunityId(proposal.getOpportunityId());
      // Display-only team layout: champions then holder. Approval books from the advisor's
      // data, not the row's names.
      row.setTeams(new ArrayList<>(proposal.getTeams()));
      boolean championOnCard =
          segments.stream()
              .anyMatch(candidate ->
                  !isPromoRow(candidate)
                      && candidate.getTeams() != null
                      && candidate.getTeams().stream()
                          .flatMap(List::stream)
                          .anyMatch(proposal.getChampionNames()::contains));
      // The advisor's mode (RUN_IN when the rivalry is hot) wins; otherwise the champion-on-card
      // check picks AMBUSH vs PLANNED (ATW-2b9u / ATW-qsm9).
      BriefcaseCashInMode mode =
          "RUN_IN".equals(proposal.getMode())
              ? BriefcaseCashInMode.RUN_IN
              : championOnCard ? BriefcaseCashInMode.AMBUSH : BriefcaseCashInMode.PLANNED;
      row.setBriefcaseMode(mode);
      if (mode == BriefcaseCashInMode.RUN_IN) {
        // A RUN_IN row arms the half-HP trigger at the title match (ATW-qsm9): the case is only
        // spent when the trigger actually fires during the match — deleting the row declines.
        row.setSummary(
            row.getSummary()
                + " (run-in: the case is spent only if a wrestler hits half HP during the"
                + " title match)");
      } else if (championOnCard) {
        row.setSummary(
            row.getSummary() + " (ambush: right after the champion's match on this card)");
      }
      briefcaseRows.add(row);
    }
    // Briefcase rows land ahead of the card, like beats and tournament slots.
    briefcaseRows.addAll(segments);
    proposedShow.setSegments(briefcaseRows);
    log.info(
        "Applied {} briefcase cash-in row(s) deterministically; card now has {} segments",
        briefcaseRows.size() - segments.size(),
        briefcaseRows.size());
  }

  /** A row is a promo when its type says so (no segment-type lookup needed for preview). */
  private boolean isPromoRow(ProposedSegment row) {
    return row.getType() != null && row.getType().toLowerCase(Locale.ROOT).contains("promo");
  }

  /**
   * Match and promo slots the deterministic passes will fill without AI help: one per scripted beat
   * (a beat whose type is a promo claims a promo slot, anything else a match slot), plus one per
   * real-participant tournament preview row (always match slots; placeholder rows are additive and
   * claim nothing). Mirrors the prompt's accounting in {@link ShowPlanningPromptBuilder}.
   *
   * @return {{ claimedMatches, claimedPromos }}
   */
  private int[] preClaimedSlotCount(ShowPlanningContextDTO context) {
    int matches = 0;
    int promos = 0;
    if (context.getUpcomingScriptedBeats() != null) {
      for (FeudScriptBeatDTO beat : context.getUpcomingScriptedBeats()) {
        if (beat.getSegmentType() == null || beat.getSegmentType().isBlank()) {
          continue;
        }
        if (isPromoType(beat.getSegmentType())) {
          promos++;
        } else {
          matches++;
        }
      }
    }
    if (context.getTournamentSlots() != null) {
      matches +=
          (int)
              context.getTournamentSlots().stream()
                  .filter(s ->
                      s.getTeams() != null
                          && s.getTeams().stream()
                              .flatMap(List::stream)
                              .anyMatch(n ->
                                  n != null && !n.isBlank() && !"Tournament bracket".equals(n)))
                  .count();
    }
    return new int[] {matches, promos};
  }

  /** Promo by well-known code when resolvable, else the lowercase-name heuristic. */
  private boolean isPromoType(String typeName) {
    return segmentTypeService
        .findByName(typeName)
        .map(type -> WellKnownSegmentType.PROMO.matches(type))
        .orElseGet(() -> typeName.toLowerCase().contains("promo"));
  }

  /**
   * Applies deterministic default stipulations where the AI (or a scripted beat) left the rules
   * empty: matches get the "Normal" rule, promos get the "Promo" rule. The prompt asks the AI to
   * omit rules on promos, so relying on it would leave the field nondeterministic — every segment
   * should carry its default rule by the time it reaches the planning grid.
   */
  private void applyDefaultRules(ProposedShow proposedShow) {
    for (ProposedSegment segment : proposedShow.getSegments()) {
      if (segment.getRules() != null && !segment.getRules().isEmpty()) {
        continue;
      }
      // isMatchSegment false ⇒ promo (or unresolvable type falls back to non-promo "Normal",
      // matching the intergender-check idiom where only explicit promos skip match semantics).
      boolean promo = !isMatchSegment(segment);
      String defaultRule = promo ? "Promo" : "Normal";
      segmentRuleService
          .findByName(defaultRule)
          .ifPresentOrElse(
              rule -> segment.setRules(List.of(rule.getName())),
              () ->
                  log.debug(
                      "No '{}' segment rule found; segment '{}' left without rules",
                      defaultRule,
                      segment.getType()));
    }
  }

  /**
   * Deterministically enforces the booker-mandated scripted beats on the AI-proposed card: any AI
   * match segment covering a beat's participants is removed and replaced by a locally-built segment
   * from the beat (exact match type, stipulation, winner control). The AI still books the rest of
   * the card around the slots. Prompt-side instructions remain as a hint, but this pass no longer
   * trusts the AI to honor them.
   */
  private void applyScriptedBeats(ProposedShow proposedShow, ShowPlanningContextDTO context) {
    List<FeudScriptBeatDTO> beats = context.getUpcomingScriptedBeats();
    if (beats == null || beats.isEmpty()) {
      return;
    }
    List<ProposedSegment> segments = proposedShow.getSegments();

    // Drop AI segments that cover a scripted slot (by rivalry id or participant overlap), so the
    // beat segment replaces them rather than duplicating the arc on the card. Match segments are
    // evicted on ANY participant overlap (the beat claims its wrestlers' slot); other segments
    // (promos) only when they cover the beat's full participant set or rivalry — a promo
    // mentioning one arc wrestler stays legitimate (ATW-978m).
    for (FeudScriptBeatDTO beat : beats) {
      Set<Long> beatIds = participantIdsOf(beat);
      Set<String> beatNames = participantNamesOf(beat);
      if (beatIds.isEmpty() && beatNames.isEmpty() && beat.getRivalryId() == null) {
        continue;
      }
      segments.removeIf(segment -> isBeatSlotCovered(segment, beat, beatIds, beatNames));
    }

    // Insert locally-built beat segments ahead of the AI's card.
    List<ProposedSegment> beatSegments = new ArrayList<>();
    for (FeudScriptBeatDTO beat : beats) {
      ProposedSegment beatSegment = buildBeatSegment(beat);
      if (beatSegment != null) {
        // Give the scripted slot a summary in the same shape the AI's segments carry, sourced
        // from the arc context so the planning grid reads like the rest of the card.
        beatSegment.setSummary(summarizeBeat(beat));
        beatSegment.setSource("Scripted beat");
        beatSegments.add(beatSegment);
      }
    }
    beatSegments.addAll(segments);
    proposedShow.setSegments(beatSegments);
    log.info(
        "Applied {} scripted beat(s) deterministically; card now has {} segments",
        beatSegments.size() - segments.size(),
        beatSegments.size());
  }

  /** Builds a ProposedSegment straight from the beat definition; null when unusable. */
  private ProposedSegment buildBeatSegment(FeudScriptBeatDTO beat) {
    if (beat.getSegmentType() == null || beat.getSegmentType().isBlank()) {
      return null;
    }
    ProposedSegment segment = new ProposedSegment();
    segment.setType(beat.getSegmentType());
    if (beat.getSegmentRule() != null && !beat.getSegmentRule().isBlank()) {
      segment.setRules(List.of(beat.getSegmentRule()));
    }
    segment.setRivalryId(beat.getRivalryId());
    segment.setTeams(beat.getTeamNameLists());
    segment.setTeamIds(beat.getTeamIdLists());
    if ("BOOKER_PICKS".equals(beat.getWinnerControl())
        && beat.getPlannedWinnerName() != null
        && !beat.getPlannedWinnerName().isBlank()) {
      segment.setWinners(List.of(beat.getPlannedWinnerName()));
    }
    if (beat.getNotes() != null && !beat.getNotes().isBlank()) {
      segment.setNotes(beat.getNotes());
    }
    if (beat.isTitleSegment() && beat.getTitles() != null && !beat.getTitles().isEmpty()) {
      // setTitles only attaches titles (a contender match carries titles too) — a
      // title-carrying beat is on the line, so set the flag explicitly.
      segment.setIsTitleSegment(true);
      segment.setTitles(new HashSet<>(beat.getTitles()));
    }
    if (beat.getContenderTitleId() != null && !beat.isTitleSegment()) {
      // The contender title itself is resolved (by id) when the proposal is approved.
      segment.setIsContenderMatch(true);
      segment.setContenderTitleId(beat.getContenderTitleId());
    }
    return segment;
  }

  /**
   * Deterministically places the show-attached tournament slots (ATW-xbn4) on the AI-proposed card,
   * mirroring the scripted-beat pass: each preview becomes a card row ahead of the AI's segments —
   * participants resolve from the bracket at approval, the row's type/rule/title flags tell the
   * booker (and the approval flow) what the slot is. AI rows that collide with a tournament slot
   * (same segment type, both match segments) are evicted so the tournament owns its slot instead of
   * double-booking the type. Deleting the row on the planning grid means "don't book it here."
   */
  private void applyTournamentSlots(ProposedShow proposedShow, ShowPlanningContextDTO context) {
    List<TournamentSlotPreviewDTO> slots = context.getTournamentSlots();
    if (slots == null || slots.isEmpty()) {
      return;
    }
    List<ProposedSegment> segments = proposedShow.getSegments();
    int before = segments.size();

    // No eviction pass (unlike beats): tournament participants come from the bracket and are
    // unknown at planning time, and type-matching would nuke legitimate AI rows on weekly shows
    // (round matches ride the generic One-on-One type). Both stay on the card — the booker sees
    // the tournament rows and deletes either kind before approving.
    List<ProposedSegment> slotRows = new ArrayList<>();
    for (TournamentSlotPreviewDTO slot : slots) {
      if (slot.getTypeName() == null || slot.getTypeName().isBlank()) {
        continue;
      }
      int matchCount = roundMatchCountOf(slot.getShape());
      // Multi-match previews expand into that many single rows — each books one bracket match,
      // and removing one row removes exactly one match.
      for (int i = 0; i < matchCount; i++) {
        ProposedSegment segment = new ProposedSegment();
        segment.setType(slot.getTypeName());
        if (slot.getRuleName() != null && !slot.getRuleName().isBlank()) {
          segment.setRules(List.of(slot.getRuleName()));
        }
        segment.setSummary(summarizeTournamentSlot(slot));
        segment.setNotes(
            slot.getTournamentName()
                + " — "
                + slot.getShape()
                + " on this show. Participants come from the tournament bracket at approval;"
                + " delete this row to skip this slot on this show.");
        segment.setSource("Tournament");
        // Real match-up when the bracket can supply one (seeded brackets preview actual
        // pairings); placeholder teams otherwise — participants always re-derive from the
        // bracket at approval, so the card's names are informational.
        if (slot.getTeams() != null && !slot.getTeams().isEmpty()) {
          segment.setTeams(slot.getTeams());
          // Winner names are unknowable at preview time — leave winners empty (AI_PICKS
          // semantics); the bracket result mirrors the booked segment's actual winners.
        }
        // The Title entity wins (selector pre-selection); titleName stays the fallback for
        // hand-built contexts. setTitles only attaches titles (a contender match carries titles
        // too) — a tournament slot's title is on the line, so the flag is set explicitly (the
        // same contract the scripted-beat path relies on).
        if (slot.getTitle() != null) {
          segment.setIsTitleSegment(true);
          segment.setTitles(Set.of(slot.getTitle()));
        } else if (slot.getTitleName() != null && !slot.getTitleName().isBlank()) {
          segment.setIsTitleSegment(true);
        }
        slotRows.add(segment);
      }
    }
    // Tournament slots land ahead of the AI's card, like beats.
    slotRows.addAll(segments);
    proposedShow.setSegments(slotRows);
    log.info(
        "Applied {} tournament slot row(s) deterministically; card now has {} segments",
        segments.size() - before,
        segments.size());
  }

  /** Grid-facing summary for a tournament slot: tournament name plus the slot's shape. */
  private String summarizeTournamentSlot(TournamentSlotPreviewDTO slot) {
    StringBuilder sb = new StringBuilder();
    sb.append("Tournament: ").append(slot.getTournamentName());
    sb.append(" — ").append(slot.getShape());
    if (slot.getTitleName() != null && !slot.getTitleName().isBlank()) {
      sb.append(" (").append(slot.getTitleName()).append(" on the line)");
    }
    return sb.toString();
  }

  /** "N round matches" → N; any other shape ("Payoff final", "Champion showcase") → 1. */
  private int roundMatchCountOf(String shape) {
    if (shape == null) {
      return 1;
    }
    // Possessive quantifier: shape comes from tournament/AI data, so \d++ (no backtracking)
    // keeps matching linear — a long digit run can't blow up the scan (CodeQL ReDoS).
    var matcher = ROUND_MATCHES_PATTERN.matcher(shape);
    return matcher.find() ? Math.max(1, Integer.parseInt(matcher.group(1))) : 1;
  }

  /** Grid-facing summary for a scripted slot: arc name plus planned-winner intent. */
  private String summarizeBeat(FeudScriptBeatDTO beat) {
    StringBuilder sb = new StringBuilder();
    sb.append("Scripted beat: ").append(beat.getScriptName());
    if (beat.getSegmentType() != null && !beat.getSegmentType().isBlank()) {
      sb.append(" (").append(beat.getSegmentType()).append(")");
    }
    if ("BOOKER_PICKS".equals(beat.getWinnerControl())
        && beat.getPlannedWinnerName() != null
        && !beat.getPlannedWinnerName().isBlank()) {
      sb.append(" — planned winner: ").append(beat.getPlannedWinnerName());
    }
    return sb.toString();
  }

  private boolean isMatchSegment(ProposedSegment segment) {
    if (segment.getType() == null) {
      return false;
    }
    return segmentTypeService
        .findByName(segment.getType())
        .map(type -> !WellKnownSegmentType.PROMO.matches(type))
        .orElseGet(() -> !segment.getType().toLowerCase().contains("promo"));
  }

  private boolean coversAnyParticipant(ProposedSegment segment, Set<Long> beatIds) {
    return segment.getTeamIds() != null
        && segment.getTeamIds().stream().flatMap(List::stream).anyMatch(beatIds::contains);
  }

  /**
   * True when an AI segment occupies a scripted beat's slot. Signals, in order: the segment carries
   * the beat's rivalry id (any segment kind — that rivalry is arc-reserved); a match segment
   * overlaps the beat's participants by id (a wrestler cannot be double-booked into two matches —
   * established ATW-iukb behavior); or the segment covers the beat's full participant set
   * case-insensitively by name — AI proposals often carry names only, with teamIds reconciled later
   * at approval. Scoped to the beat's own rivalry and participant set: an AI promo sharing one
   * wrestler with the beat is legitimate (participation goal) and must survive.
   */
  private boolean isBeatSlotCovered(
      ProposedSegment segment, FeudScriptBeatDTO beat, Set<Long> beatIds, Set<String> beatNames) {
    if (beat.getRivalryId() != null && beat.getRivalryId().equals(segment.getRivalryId())) {
      return true;
    }
    if (isMatchSegment(segment) && coversAnyParticipant(segment, beatIds)) {
      return true;
    }
    return coversAllParticipantsByName(segment, beatNames);
  }

  /** Case-insensitive full-coverage check of the beat's participant names on a segment. */
  private boolean coversAllParticipantsByName(ProposedSegment segment, Set<String> beatNames) {
    if (beatNames.isEmpty() || segment.getTeams() == null) {
      return false;
    }
    Set<String> segmentNames =
        segment.getTeams().stream()
            .flatMap(List::stream)
            .filter(name -> name != null)
            .map(name -> name.trim().toLowerCase())
            .collect(Collectors.toSet());
    return segmentNames.containsAll(beatNames);
  }

  private Set<Long> participantIdsOf(FeudScriptBeatDTO beat) {
    Set<Long> ids = new HashSet<>();
    if (beat.getParticipantIdLists() != null) {
      beat.getParticipantIdLists().stream().flatMap(List::stream).forEach(ids::add);
    }
    return ids;
  }

  /** Beat participant names in canonical lowercase form, for name-only AI duplicates. */
  private Set<String> participantNamesOf(FeudScriptBeatDTO beat) {
    Set<String> names = new HashSet<>();
    if (beat.getTeamNameLists() != null) {
      beat.getTeamNameLists().stream()
          .flatMap(List::stream)
          .filter(name -> name != null && !name.isBlank())
          .forEach(name -> names.add(name.trim().toLowerCase()));
    }
    return names;
  }

  /** Parses the AI's optional declared-result value; anything unknown defaults to WINNERS. */
  private SegmentResult parseDeclaredResult(final String declaredResult) {
    if (declaredResult == null || declaredResult.isBlank()) {
      return SegmentResult.WINNERS;
    }
    try {
      return SegmentResult.valueOf(declaredResult.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      log.warn("AI proposed unknown result '{}', defaulting to WINNERS", declaredResult);
      return SegmentResult.WINNERS;
    }
  }

  private ProposedShow planShowWithAi(@NonNull final ShowPlanningContextDTO context) {
    if (narrationServiceFactory.getBestAvailableService() == null) {
      log.warn("No AI service available for show planning.");
      return new ProposedShow();
    }

    String prompt = promptBuilder.build(context);
    log.debug("Sending prompt to AI: {}", prompt);

    String aiResponse = narrationServiceFactory.generateText(prompt);
    log.debug("Received response from AI: {}", aiResponse);

    if (aiResponse == null || aiResponse.trim().isEmpty()) {
      log.warn("AI returned an empty or null response for show planning.");
      return new ProposedShow();
    }

    try {
      // Attempt to extract JSON array from the response, as AI might include conversational text
      String jsonString = extractJsonArray(aiResponse);
      if (jsonString == null) {
        log.error("Could not extract JSON array from AI response. Length: {}", aiResponse.length());
        log.debug("Raw response: {}", aiResponse);
        throw new ShowPlanningException("Could not extract JSON array from AI response");
      }

      log.debug("Extracted JSON (length {}): {}", jsonString.length(), jsonString);

      List<AiGeneratedSegmentDTO> aiSegments =
          objectMapper.readValue(
              jsonString,
              objectMapper
                  .getTypeFactory()
                  .constructCollectionType(List.class, AiGeneratedSegmentDTO.class));
      log.info("Successfully parsed {} segments from AI response", aiSegments.size());

      List<ProposedSegment> proposedSegments =
          aiSegments.stream()
              .map(dto -> {
                ProposedSegment segment = new ProposedSegment();
                segment.setType(dto.getType());
                segment.setNarration(dto.getDescription());
                segment.setSummary(dto.getOutcome());
                segment.setNotes(dto.getNotes());
                segment.setRivalryId(dto.getRivalryId());
                segment.setResult(parseDeclaredResult(dto.getResult()));
                if (dto.getRules() != null && !dto.getRules().isEmpty()) {
                  segment.setRules(dto.getRules());
                }
                if (dto.getTeams() != null && !dto.getTeams().isEmpty()) {
                  segment.setTeams(dto.getTeams());
                } else if (dto.getParticipants() != null && !dto.getParticipants().isEmpty()) {
                  segment.setTeams(
                      dto.getParticipants().stream().map(List::of).collect(Collectors.toList()));
                }
                if (dto.getTeamIds() != null && !dto.getTeamIds().isEmpty()) {
                  segment.setTeamIds(dto.getTeamIds());
                } else if (dto.getParticipantIds() != null && !dto.getParticipantIds().isEmpty()) {
                  segment.setTeamIds(
                      dto.getParticipantIds().stream().map(List::of).collect(Collectors.toList()));
                }
                return segment;
              })
              .collect(Collectors.toList());

      ProposedShow proposedShow = new ProposedShow();
      proposedShow.setSegments(proposedSegments);
      return proposedShow;
    } catch (JsonProcessingException e) {
      log.error(
          "Failed to parse AI response into ProposedShow object. AI Response length: {}",
          aiResponse.length());
      log.error("Full AI response that failed to parse:\n{}", aiResponse);
      throw new ShowPlanningException("Failed to parse AI response", e);
    } catch (Exception e) {
      log.error("An unexpected error occurred during show planning: {}", e.getMessage(), e);
      throw new ShowPlanningException("An unexpected error occurred during show planning", e);
    }
  }

  /**
   * Extracts a JSON array from a given string. This is useful when the AI might include
   * conversational text around the JSON output.
   *
   * @param input The string potentially containing a JSON array.
   * @return The extracted JSON array string, or null if not found.
   */
  private String extractJsonArray(final String input) {
    if (input == null || input.trim().isEmpty()) {
      return null;
    }

    String cleaned = input.trim();

    // Remove markdown code blocks if present
    if (cleaned.startsWith("```")) {
      // Find the first newline or the end of the first line
      int firstNewline = cleaned.indexOf('\n');
      if (firstNewline != -1) {
        cleaned = cleaned.substring(firstNewline).trim();
      } else {
        cleaned = cleaned.substring(3).trim();
      }

      if (cleaned.endsWith("```")) {
        cleaned = cleaned.substring(0, cleaned.length() - 3).trim();
      }
    }

    // Search for the array start and end in the cleaned string
    int startIndex = cleaned.indexOf('[');
    int endIndex = cleaned.lastIndexOf(']');

    if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
      return cleaned.substring(startIndex, endIndex + 1);
    }

    return null;
  }
}
