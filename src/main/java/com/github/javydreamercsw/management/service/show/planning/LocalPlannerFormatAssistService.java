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
package com.github.javydreamercsw.management.service.show.planning;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javydreamercsw.base.ai.SegmentNarrationService;
import com.github.javydreamercsw.base.ai.SegmentNarrationServiceFactory;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.service.segment.type.SegmentTypeService;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningContextDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningRivalryDTO;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.jackson.Jacksonized;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Optional format-flavor enrichment of the local planner's card (ATW-iipg): when a local Ollama
 * provider is configured and reachable, ONE cheap constrained call suggests, per slot, a match
 * format (swapping One on One for another catalog type of the same participant count) and — for
 * rivalry-backed promo slots — whether the slot plays as a regular promo or a confrontation.
 *
 * <p>Strict contract: the response is an index-aligned JSON array of {@code {"format": ...,
 * "confrontation": true|false}} objects; every suggestion is validated against the live
 * segment-type catalog (same participant count, gender rules untouched) and the non-overlap rules
 * the deterministic planner already guarantees. One retry on invalid output, then the card keeps
 * the deterministic rotation. Never throws; never blocks longer than one AI call.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LocalPlannerFormatAssistService {

  private final SegmentNarrationServiceFactory narrationServiceFactory;
  private final SegmentTypeService segmentTypeService;
  private final ObjectMapper objectMapper;

  /** One validated suggestion per slot, index-aligned with the planner's output. */
  record SlotSuggestion(String format, boolean confrontation) {}

  /**
   * Enriches the planned rows in place. Applies only to rows the local planner built ({@code source
   * == LocalShowPlanner.SOURCE_LOCAL_PLANNER}); deterministic rows are never touched.
   */
  void enrich(List<ProposedSegment> plannedRows, ShowPlanningContextDTO context) {
    if (plannedRows == null || plannedRows.isEmpty()) {
      return;
    }
    SegmentNarrationService ollama = narrationServiceFactory.getServiceByProvider("Ollama");
    if (ollama == null) {
      log.debug("Format assist skipped: no Ollama provider configured/reachable");
      return;
    }
    try {
      applySuggestions(plannedRows, context, ollama, false);
    } catch (Exception firstAttempt) {
      log.debug("Format assist first attempt failed, retrying once: {}", firstAttempt.getMessage());
      try {
        applySuggestions(plannedRows, context, ollama, true);
      } catch (Exception secondAttempt) {
        log.info(
            "Format assist unavailable — card keeps the deterministic rotation: {}",
            secondAttempt.getMessage());
      }
    }
  }

  private void applySuggestions(
      List<ProposedSegment> plannedRows,
      ShowPlanningContextDTO context,
      SegmentNarrationService ollama,
      boolean isRetry)
      throws Exception {
    String prompt = buildPrompt(plannedRows, context);
    String response = ollama.generateText(prompt);
    if (response == null || response.trim().isEmpty()) {
      throw new IllegalStateException("Ollama returned an empty format-assist response");
    }
    String jsonArray = extractJsonArray(response);
    if (jsonArray == null) {
      throw new IllegalStateException("Ollama format-assist response contained no JSON array");
    }
    List<FormatAssistEntry> entries =
        objectMapper.readValue(
            jsonArray,
            objectMapper
                .getTypeFactory()
                .constructCollectionType(List.class, FormatAssistEntry.class));
    if (entries.size() != plannedRows.size()) {
      throw new IllegalStateException(
          "Format-assist response covered "
              + entries.size()
              + " of "
              + plannedRows.size()
              + " slots");
    }
    applyValidated(entries, plannedRows, context);
  }

  /**
   * Validates each entry against the catalog and applies what survives. Per-slot validation: a bad
   * suggestion for slot 3 never blocks a good one for slot 4.
   */
  private void applyValidated(
      List<FormatAssistEntry> entries,
      List<ProposedSegment> plannedRows,
      ShowPlanningContextDTO context) {
    List<SegmentType> catalog = segmentTypeService.findAll();
    int applied = 0;
    for (int i = 0; i < plannedRows.size(); i++) {
      ProposedSegment row = plannedRows.get(i);
      FormatAssistEntry entry = entries.get(i);
      if (entry == null) {
        continue;
      }
      // Match-row format swap: same participant count keeps teams/gender semantics intact.
      if (!isPromoRow(row)
          && entry.getFormat() != null
          && !entry.getFormat().isBlank()
          && !entry.getFormat().equalsIgnoreCase(row.getType())) {
        int teamSize =
            row.getTeams() == null || row.getTeams().isEmpty() ? 1 : row.getTeams().get(0).size();
        int participantCount = teamSize * Math.max(1, row.getTeams().size());
        Optional<SegmentType> match =
            catalog.stream()
                .filter(t ->
                    t.getName() != null && t.getName().equalsIgnoreCase(entry.getFormat().trim()))
                .filter(t -> participantCountOf(t) == participantCount)
                .findFirst();
        if (match.isPresent()) {
          String oldType = row.getType();
          row.setType(match.get().getName());
          row.setSummary(swapFormatInSummary(row.getSummary(), oldType, match.get().getName()));
          applied++;
          continue;
        }
        log.debug(
            "Format assist suggestion '{}' rejected for slot {} (no catalog type with {}"
                + " participants)",
            entry.getFormat(),
            i,
            participantCount);
        continue;
      }
      // Rivalry-backed promo rows may flip to confrontation flavor (participants unchanged).
      if (isPromoRow(row)
          && Boolean.TRUE.equals(entry.getConfrontation())
          && rivalryOf(context, row) != null) {
        String rivals = String.join(" vs ", rivalryOf(context, row).getParticipants());
        row.setSummary("Confrontation: " + rivals + " — face-to-face, no match booked.");
        applied++;
      }
    }
    log.info("Format assist applied {} suggestion(s)", applied);
  }

  /** The rivalry a row advances; null when the row isn't rivalry-backed. */
  private ShowPlanningRivalryDTO rivalryOf(ShowPlanningContextDTO context, ProposedSegment row) {
    if (row.getRivalryId() == null || context.getCurrentRivalries() == null) {
      return null;
    }
    return context.getCurrentRivalries().stream()
        .filter(r -> row.getRivalryId().equals(r.getId()))
        .findFirst()
        .orElse(null);
  }

  /** Participant count a catalog type books, from its seeded name (Trios=3, Tag=4, solo=2). */
  private int participantCountOf(SegmentType type) {
    String name = type.getName() == null ? "" : type.getName().toLowerCase(Locale.ROOT);
    if (name.contains("trios") || name.contains("six-man") || name.contains("six man")) {
      return 6;
    }
    if (name.contains("tag") || name.contains("tag team")) {
      return 4;
    }
    if (name.contains("handicap")
        || name.contains("rumble")
        || name.contains("free-for-all")
        || name.contains("free for all")) {
      return -1; // variable/many-person formats: never a valid swap target for a 1v1/2v2 slot
    }
    return 2;
  }

  private String swapFormatInSummary(String summary, String oldType, String newType) {
    if (summary == null) {
      return null;
    }
    return summary.replace(oldType, newType);
  }

  /** Constrained prompt: per-slot flavor only; participants and slot order are fixed. */
  private String buildPrompt(List<ProposedSegment> plannedRows, ShowPlanningContextDTO context) {
    List<SegmentType> catalog = segmentTypeService.findAll();
    Set<String> typeNames = new HashSet<>();
    catalog.forEach(t -> {
      if (t.getName() != null) {
        typeNames.add(t.getName());
      }
    });

    StringBuilder sb = new StringBuilder();
    sb.append(
        "You are a wrestling booker's assistant. For each numbered slot below, choose the format"
            + " flavor. Respond with ONLY a JSON array, one object per slot, in order:\n");
    sb.append("[{\"format\": \"<segment type name>\", \"confrontation\": true|false}]\n");
    sb.append(
        "Rules: \"format\" must be one of the allowed types listed (exactly as written) and only"
            + " for match slots; keep the same number of wrestlers on each side. \"confrontation\""
            + " applies only to rivalry promo slots: true means the promo plays as a face-to-face"
            + " confrontation instead of a talking segment.\n");
    sb.append("Allowed match types: ").append(String.join(", ", typeNames)).append("\n\n");
    for (ShowPlanningRivalryDTO rivalry :
        context.getCurrentRivalries() == null
            ? List.<ShowPlanningRivalryDTO>of()
            : context.getCurrentRivalries()) {
      sb.append("Rivalry: ")
          .append(rivalry.getName())
          .append(" (heat ")
          .append(rivalry.getHeat())
          .append(")\n");
    }
    sb.append("\nSlots:\n");
    for (int i = 0; i < plannedRows.size(); i++) {
      ProposedSegment row = plannedRows.get(i);
      sb.append(i + 1).append(". ");
      if (isPromoRow(row)) {
        sb.append("PROMO slot");
        ShowPlanningRivalryDTO rivalry = rivalryOf(context, row);
        if (rivalry != null) {
          sb.append(" for rivalry '").append(rivalry.getName()).append("'");
        }
      } else {
        sb.append("MATCH slot, current format '").append(row.getType()).append("', teams ");
        if (row.getTeams() != null) {
          row.getTeams().forEach(team -> sb.append(String.join(" & ", team)).append(" vs "));
        }
        if (sb.substring(sb.length() - 4).equals(" vs ")) {
          sb.setLength(sb.length() - 4);
        }
      }
      if (row.getSummary() != null) {
        sb.append(" — ").append(row.getSummary());
      }
      sb.append("\n");
    }
    return sb.toString();
  }

  /** Extracts the outermost JSON array from a response that may carry prose or fences. */
  private String extractJsonArray(String response) {
    int start = response.indexOf('[');
    int end = response.lastIndexOf(']');
    if (start < 0 || end <= start) {
      return null;
    }
    return response.substring(start, end + 1);
  }

  /** Response shape per slot. {@code @Jacksonized} gives Jackson builder-based deserialization. */
  @Builder
  @Jacksonized
  static class FormatAssistEntry {
    @Getter(AccessLevel.PACKAGE)
    private final String format;

    @Getter(AccessLevel.PACKAGE)
    private final Boolean confrontation;
  }

  private boolean isPromoRow(ProposedSegment row) {
    return row.getType() != null && row.getType().toLowerCase(Locale.ROOT).contains("promo");
  }
}
