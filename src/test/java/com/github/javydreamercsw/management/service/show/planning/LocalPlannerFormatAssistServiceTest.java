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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javydreamercsw.base.ai.SegmentNarrationService;
import com.github.javydreamercsw.base.ai.SegmentNarrationServiceFactory;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.service.segment.type.SegmentTypeService;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningContextDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningRivalryDTO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pins the strict JSON contract of the Ollama format-assist enrichment (ATW-iipg):
 * catalog-validated format swaps, confrontation flavor only for rivalry promos, single retry then
 * silent fallback to the deterministic rotation.
 */
class LocalPlannerFormatAssistServiceTest {

  private SegmentTypeService segmentTypeService;
  private SegmentNarrationService ollama;
  private LocalPlannerFormatAssistService service;

  @BeforeEach
  void setUp() {
    segmentTypeService = mock(SegmentTypeService.class);
    ollama = mock(SegmentNarrationService.class);
    // Factory returns ONLY Ollama — service under test resolves through getServiceByProvider.
    SegmentNarrationServiceFactory factory = new SegmentNarrationServiceFactory(List.of(ollama));
    service = new LocalPlannerFormatAssistService(factory, segmentTypeService, new ObjectMapper());
    when(segmentTypeService.findAll())
        .thenReturn(
            List.of(
                segmentType("One on One", "one_on_one"),
                segmentType("Tag Team", "tag_team"),
                segmentType("Trios", "trios"),
                segmentType("Promo", "promo")));
    when(ollama.getProviderName()).thenReturn("Ollama");
    when(ollama.isAvailable()).thenReturn(true);
  }

  private static SegmentType segmentType(String name, String code) {
    SegmentType t = new SegmentType();
    t.setName(name);
    t.setCode(code);
    return t;
  }

  private static ProposedSegment singlesMatch(long rivalryId) {
    ProposedSegment row = new ProposedSegment();
    row.setType("One on One");
    row.setTeams(List.of(List.of("A"), List.of("B")));
    row.setRivalryId(rivalryId);
    row.setSummary("A vs B — One on One (heat 70)");
    row.setSource(LocalShowPlanner.SOURCE_LOCAL_PLANNER);
    return row;
  }

  private static ProposedSegment rivalryPromo(long rivalryId, String rivalryName) {
    ProposedSegment row = new ProposedSegment();
    row.setType("Promo");
    row.setTeams(List.of(List.of("A"), List.of("B")));
    row.setRivalryId(rivalryId);
    row.setSummary(rivalryName + " talking segment");
    row.setSource(LocalShowPlanner.SOURCE_LOCAL_PLANNER);
    return row;
  }

  private static ShowPlanningContextDTO contextWith(ShowPlanningRivalryDTO... rivalries) {
    ShowPlanningContextDTO context = new ShowPlanningContextDTO();
    context.setCurrentRivalries(List.of(rivalries));
    return context;
  }

  private static ShowPlanningRivalryDTO rivalry(long id, String name) {
    ShowPlanningRivalryDTO dto = new ShowPlanningRivalryDTO();
    dto.setId(id);
    dto.setName(name);
    dto.setHeat(70);
    dto.setParticipants(List.of("A", "B"));
    return dto;
  }

  @Test
  void enrich_noOllama_leavesCardUntouched() {
    SegmentNarrationServiceFactory noOllama =
        new SegmentNarrationServiceFactory(List.of()); // no providers at all
    LocalPlannerFormatAssistService serviceWithoutOllama =
        new LocalPlannerFormatAssistService(noOllama, segmentTypeService, new ObjectMapper());
    ProposedSegment row = singlesMatch(1L);

    serviceWithoutOllama.enrich(List.of(row), contextWith(rivalry(1L, "Feud")));

    assertEquals("One on One", row.getType());
    verify(ollama, times(0)).generateText(anyString());
  }

  @Test
  void enrich_validSwap_appliesCatalogType() {
    // Tag Team books four; the fixture slot is 2v2, so the swap is participant-count-legal.
    ProposedSegment row = singlesMatch(1L);
    row.setTeams(List.of(List.of("A", "C"), List.of("B", "D")));
    when(ollama.generateText(anyString()))
        .thenReturn("[{\"format\": \"Tag Team\", \"confrontation\": false}]");

    service.enrich(List.of(row), contextWith(rivalry(1L, "Feud")));

    assertEquals("Tag Team", row.getType());
    assertTrue(row.getSummary().contains("Tag Team"));
  }

  @Test
  void enrich_unknownFormat_rejectedAndCardKeepsRotation() {
    ProposedSegment row = singlesMatch(1L);
    when(ollama.generateText(anyString()))
        .thenReturn("[{\"format\": \"Steel Cage Bungee\", \"confrontation\": false}]");

    service.enrich(List.of(row), contextWith(rivalry(1L, "Feud")));

    assertEquals("One on One", row.getType());
  }

  @Test
  void enrich_wrongParticipantCount_rejected() {
    // Trios books six; a singles slot must not accept it.
    ProposedSegment row = singlesMatch(1L);
    when(ollama.generateText(anyString()))
        .thenReturn("[{\"format\": \"Trios\", \"confrontation\": false}]");

    service.enrich(List.of(row), contextWith(rivalry(1L, "Feud")));

    assertEquals("One on One", row.getType());
  }

  @Test
  void enrich_wrongLengthResponse_retriesOnceThenFallsBack() {
    ProposedSegment row = singlesMatch(1L);
    when(ollama.generateText(anyString()))
        .thenReturn("[]") // wrong length on first attempt
        .thenReturn("[]"); // wrong length again on retry

    service.enrich(List.of(row), contextWith(rivalry(1L, "Feud")));

    assertEquals("One on One", row.getType());
    verify(ollama, times(2)).generateText(anyString());
  }

  @Test
  void enrich_invalidThenValidRetry_appliesSecondAttempt() {
    ProposedSegment row = singlesMatch(1L);
    row.setTeams(List.of(List.of("A", "C"), List.of("B", "D")));
    when(ollama.generateText(anyString()))
        .thenReturn("not json at all")
        .thenReturn("[{\"format\": \"Tag Team\", \"confrontation\": false}]");

    service.enrich(List.of(row), contextWith(rivalry(1L, "Feud")));

    assertEquals("Tag Team", row.getType());
    verify(ollama, times(2)).generateText(anyString());
  }

  @Test
  void enrich_confrontationFlavor_appliesOnlyToRivalryPromos() {
    ProposedSegment promo = rivalryPromo(1L, "Feud");
    when(ollama.generateText(anyString()))
        .thenReturn("[{\"format\": \"Promo\", \"confrontation\": true}]");

    service.enrich(List.of(promo), contextWith(rivalry(1L, "Feud")));

    assertTrue(promo.getSummary().startsWith("Confrontation:"));
  }

  @Test
  void enrich_confrontationOnNonRivalryPromo_ignored() {
    ProposedSegment promo = rivalryPromo(0L, "Idle promo");
    promo.setRivalryId(null);
    when(ollama.generateText(anyString()))
        .thenReturn("[{\"format\": \"Promo\", \"confrontation\": true}]");

    service.enrich(List.of(promo), contextWith(rivalry(1L, "Feud")));

    // Untouched: the fixture summary survives verbatim (confrontation needs a rivalry).
    assertEquals("Idle promo talking segment", promo.getSummary());
  }

  @Test
  void enrich_nonPlannerRowFormatSwap_stillValidatedByCatalog() {
    // Defense-in-depth: even if a caller passed a non-planner row, the swap stays catalog-gated —
    // the service has no source-based bypass.
    ProposedSegment scripted = singlesMatch(2L);
    scripted.setSource("Scripted beat");
    scripted.setTeams(List.of(List.of("A", "C"), List.of("B", "D")));
    when(ollama.generateText(anyString()))
        .thenReturn("[{\"format\": \"Tag Team\", \"confrontation\": false}]");

    service.enrich(List.of(scripted), contextWith(rivalry(2L, "Other feud")));

    assertEquals("Tag Team", scripted.getType());
  }
}
