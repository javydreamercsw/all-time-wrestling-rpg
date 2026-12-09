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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.base.domain.wrestler.WrestlerTier;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentParticipant;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.type.PromoType;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.dto.ranking.RankedWrestlerDTO;
import com.github.javydreamercsw.management.service.ranking.RankingService;
import com.github.javydreamercsw.management.service.show.ShowService;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningChampionship;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ShowPlanningDtoMapperTest {

  @InjectMocks private ShowPlanningDtoMapper mapper;

  @Mock private ShowService showService;
  @Mock private RankingService rankingService;
  @Mock private Segment segment;
  @Mock private Show show;
  @Mock private SegmentType segmentType;
  @Mock private Wrestler wrestler1;
  @Mock private Wrestler wrestler2;
  @Mock private SegmentParticipant participant1;
  @Mock private SegmentParticipant participant2;
  @Mock private SegmentRule segmentRule;

  @BeforeEach
  public void setUp() {
    when(segment.getShow()).thenReturn(show);
    when(show.getId()).thenReturn(1L);
    when(show.getName()).thenReturn("Test Show");
    when(segment.getSegmentDate()).thenReturn(Instant.now());
  }

  @Test
  void toDto_promoSegmentWithWinners_mapsCorrectly() {
    // Given
    when(wrestler1.getName()).thenReturn("Wrestler One");
    when(wrestler2.getName()).thenReturn("Wrestler Two");
    when(participant1.getWrestler()).thenReturn(wrestler1);
    when(participant2.getWrestler()).thenReturn(wrestler2);
    when(segment.getSegmentType()).thenReturn(segmentType);
    when(segmentType.getName()).thenReturn("Promo");
    when(segmentType.getCode()).thenReturn(WellKnownSegmentType.PROMO.getCode());
    when(segment.getSegmentRules()).thenReturn(Set.of(segmentRule));
    when(segmentRule.getName()).thenReturn(PromoType.CONFRONTATION_PROMO.getDisplayName());
    when(segment.getParticipants()).thenReturn(Set.of(participant1, participant2));
    when(participant1.getIsWinner()).thenReturn(true);
    when(participant2.getIsWinner()).thenReturn(false);
    when(segment.getSummary()).thenReturn("Promo summary");
    when(show.getShowDate()).thenReturn(LocalDate.now());

    // When
    ShowPlanningSegmentDTO dto = mapper.toDto(segment);

    // Then
    assertEquals(PromoType.CONFRONTATION_PROMO.getDisplayName(), dto.getName());
    assertEquals(1, dto.getWinners().size());
    assertTrue(dto.getWinners().contains("Wrestler One"));
    assertEquals("Promo summary", dto.getSummary());
  }

  @Test
  void toDto_promoSegmentWithoutWinners_mapsCorrectly() {
    // Given
    when(wrestler1.getName()).thenReturn("Wrestler One");
    when(participant1.getWrestler()).thenReturn(wrestler1);
    when(segment.getSegmentType()).thenReturn(segmentType);
    when(segmentType.getName()).thenReturn("Promo");
    when(segmentType.getCode()).thenReturn(WellKnownSegmentType.PROMO.getCode());
    when(segment.getSegmentRules()).thenReturn(Set.of(segmentRule));
    when(segmentRule.getName()).thenReturn(PromoType.SOLO_PROMO.getDisplayName());
    when(segment.getParticipants()).thenReturn(Set.of(participant1));
    when(participant1.getIsWinner()).thenReturn(false);
    when(segment.getSummary()).thenReturn("Solo promo summary");
    when(show.getShowDate()).thenReturn(LocalDate.now());

    // When
    ShowPlanningSegmentDTO dto = mapper.toDto(segment);

    // Then
    assertEquals(PromoType.SOLO_PROMO.getDisplayName(), dto.getName());
    assertTrue(dto.getWinners().isEmpty());
    assertEquals("Solo promo summary", dto.getSummary());
  }

  @Test
  void toDto_nonPromoSegmentWithWinners_mapsCorrectly() {
    // Given
    when(wrestler1.getName()).thenReturn("Wrestler One");
    when(wrestler2.getName()).thenReturn("Wrestler Two");
    when(participant1.getWrestler()).thenReturn(wrestler1);
    when(participant2.getWrestler()).thenReturn(wrestler2);
    when(segment.getSegmentType()).thenReturn(segmentType);
    when(segmentType.getName()).thenReturn("Match");
    when(segment.getSegmentRulesAsString()).thenReturn("Standard Match Rules");
    when(segment.getParticipants()).thenReturn(Set.of(participant1, participant2));
    when(participant1.getIsWinner()).thenReturn(true); // Added this line
    when(participant2.getIsWinner()).thenReturn(false);
    when(segment.getSummary()).thenReturn("Match summary");
    when(show.getShowDate()).thenReturn(LocalDate.now());

    // When
    ShowPlanningSegmentDTO dto = mapper.toDto(segment);

    // Then
    assertEquals("Standard Match Rules", dto.getName());
    assertEquals(1, dto.getWinners().size());
    assertTrue(dto.getWinners().contains("Wrestler One"));
    assertEquals("Match summary", dto.getSummary());
  }

  @Test
  void toDto_nonPromoSegmentWithoutWinners_mapsCorrectly() {
    // Given
    when(wrestler1.getName()).thenReturn("Wrestler One");
    when(wrestler2.getName()).thenReturn("Wrestler Two");
    when(participant1.getWrestler()).thenReturn(wrestler1);
    when(participant2.getWrestler()).thenReturn(wrestler2);
    when(segment.getSegmentType()).thenReturn(segmentType);
    when(segmentType.getName()).thenReturn("Match");
    when(segment.getSegmentRulesAsString()).thenReturn("Standard Match Rules");
    when(segment.getParticipants()).thenReturn(Set.of(participant1, participant2));
    when(participant1.getIsWinner()).thenReturn(false);
    when(participant2.getIsWinner()).thenReturn(false);
    when(segment.getSummary()).thenReturn("Match summary");
    when(show.getShowDate()).thenReturn(LocalDate.now());

    // When
    ShowPlanningSegmentDTO dto = mapper.toDto(segment);

    // Then
    assertEquals("Standard Match Rules", dto.getName());
    assertTrue(dto.getWinners().isEmpty());
    assertEquals("Match summary", dto.getSummary());
  }

  @Test
  void toRosterEntryDto_mapsNameAndGender() {
    // Given
    Wrestler wrestler = Wrestler.builder().build();
    wrestler.setName("John Doe");
    wrestler.setGender(Gender.MALE);

    // When
    ShowPlanningRosterEntryDTO dto = mapper.toRosterEntryDto(wrestler);

    // Then
    assertNotNull(dto);
    assertEquals("John Doe", dto.getName());
    assertEquals("MALE", dto.getGender());
  }

  @Test
  void toRosterEntryDto_withDefaultState_mapsTierAndFans() {
    // Given
    Wrestler wrestler = Wrestler.builder().build();
    wrestler.setName("Main Eventer");
    wrestler.setGender(Gender.FEMALE);
    WrestlerState state = WrestlerState.builder().tier(WrestlerTier.MAIN_EVENTER).build();
    state.setFans(5000L);
    wrestler.getWrestlerStates().add(state);

    // When
    ShowPlanningRosterEntryDTO dto = mapper.toRosterEntryDto(wrestler);

    // Then
    assertNotNull(dto);
    assertEquals("Main Eventer", dto.getName());
    assertEquals("FEMALE", dto.getGender());
    assertEquals(WrestlerTier.MAIN_EVENTER, dto.getTier());
    assertEquals(5000L, dto.getFans());
  }

  @Test
  void toRosterEntryDto_nullGender_defaultsMale() {
    // Given
    Wrestler wrestler = Wrestler.builder().build();
    wrestler.setName("Unknown");
    wrestler.setGender(null);

    // When
    ShowPlanningRosterEntryDTO dto = mapper.toRosterEntryDto(wrestler);

    // Then
    assertEquals("MALE", dto.getGender());
  }

  @Test
  void toChampionshipDto_cooldownContender_usesNextEligibleRankedWrestler() {
    Title title = new Title();
    title.setId(6L);
    title.setName("ATW Women");
    Wrestler champion = Wrestler.builder().build();
    champion.setName("Jessie McKay");
    ShowPlanningChampionship championship = new ShowPlanningChampionship();
    championship.setTitle(title);
    championship.getChampions().add(champion);
    RankedWrestlerDTO coolingDown =
        RankedWrestlerDTO.builder().name("Tormenta").onCooldown(true).build();
    RankedWrestlerDTO eligible =
        RankedWrestlerDTO.builder().name("Taya Valkyrie").onCooldown(false).build();
    Mockito.doReturn(List.of(coolingDown, eligible)).when(rankingService).getRankedContenders(6L);

    ShowPlanningChampionshipDTO dto = mapper.toDto(championship);

    assertEquals(List.of("Taya Valkyrie"), dto.getRankedContenderNames());
  }

  @Test
  void toChampionshipDto_rankingServiceUnavailable_returnsEmptyRankedNames() {
    // The ATW-wbch field bug: challenger picks ignored rankings. The mapper pulls the real
    // top-5 from RankingService; when the ranking service throws (transient DB issues), the
    // empty-list catch keeps planning alive instead of crashing the context build.
    Title title = new Title();
    title.setId(42L);
    title.setName("ATW Intertemporal");

    Wrestler champion = Wrestler.builder().build();
    champion.setName("Junkyard Dog");
    Wrestler contender = Wrestler.builder().build();
    contender.setName("Kamala");

    ShowPlanningChampionship championship = new ShowPlanningChampionship();
    championship.setTitle(title);
    championship.getChampions().add(champion);
    championship.getContenders().add(contender);

    // Degrade the unavailable ranking dependency; planning continues with an empty ranked list.
    ReflectionTestUtils.setField(mapper, "rankingService", null);
    ShowPlanningChampionshipDTO dto = mapper.toDto(championship);

    assertEquals("ATW Intertemporal", dto.getChampionshipName());
    assertEquals(42L, dto.getTitleId());
    assertEquals("Junkyard Dog", dto.getChampionName());
    assertEquals("Kamala", dto.getContenderName());
    assertTrue(
        dto.getRankedContenderNames().isEmpty(),
        "A failing ranking service degrades to an empty ranked list");
  }
}
