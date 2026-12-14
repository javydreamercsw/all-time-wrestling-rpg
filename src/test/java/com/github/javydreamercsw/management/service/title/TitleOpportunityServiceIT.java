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
package com.github.javydreamercsw.management.service.title;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.base.domain.wrestler.WrestlerTier;
import com.github.javydreamercsw.management.ManagementIntegrationTest;
import com.github.javydreamercsw.management.domain.AdjudicationStatus;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentParticipant;
import com.github.javydreamercsw.management.domain.show.segment.SegmentRepository;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentTypeRepository;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.show.type.ShowCategory;
import com.github.javydreamercsw.management.domain.show.type.ShowType;
import com.github.javydreamercsw.management.domain.show.type.ShowTypeRepository;
import com.github.javydreamercsw.management.domain.title.ChampionshipType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.title.TitleOpportunity;
import com.github.javydreamercsw.management.domain.title.TitleOpportunityRepository;
import com.github.javydreamercsw.management.domain.title.TitleOpportunityStatus;
import com.github.javydreamercsw.management.domain.title.TitleRepository;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.universe.UniverseRepository;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.service.show.ShowService;
import com.github.javydreamercsw.management.service.show.planning.ProposedSegment;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class TitleOpportunityServiceIT extends ManagementIntegrationTest {

  @Autowired private PlatformTransactionManager transactionManager;
  @PersistenceContext private EntityManager entityManager;
  @Autowired private TitleOpportunityService titleOpportunityService;
  @Autowired private ShowService showService;
  @Autowired private ShowPlanningService showPlanningService;
  @Autowired private ShowTypeRepository showTypeRepository;
  @Autowired private SegmentTypeRepository segmentTypeRepository;
  @Autowired private UniverseRepository universeRepository;
  @Autowired private WrestlerRepository wrestlerRepository;
  @Autowired private SegmentRepository segmentRepository;
  @Autowired private TitleRepository titleRepository;
  @Autowired private TitleOpportunityRepository opportunityRepository;

  private Universe universe;
  private Wrestler champion;
  private Wrestler challenger;
  private Wrestler holder;
  private Title title;
  private TitleOpportunity opportunity;
  private Show show;
  private SegmentType singlesType;

  @BeforeEach
  void setUpFixture() {
    universe =
        universeRepository.findAll().stream()
            .filter(u -> "Default Universe".equals(u.getName()))
            .findFirst()
            .orElseThrow();
    champion = seedNpc("Run-in IT Champion");
    challenger = seedNpc("Run-in IT Challenger");
    holder = seedNpc("Run-in IT Holder");

    title = new Title();
    title.setName("Run-in IT Title " + System.nanoTime());
    title.setIsActive(true);
    title.setUniverse(universe);
    title.setChampionshipType(ChampionshipType.SINGLE);
    title.setTier(WrestlerTier.ICON);
    title.awardTitleTo(List.of(champion), Instant.now());
    title = titleRepository.saveAndFlush(title);

    opportunity = new TitleOpportunity();
    opportunity.setName("Run-in IT Briefcase " + System.nanoTime());
    opportunity.setStatus(TitleOpportunityStatus.HELD);
    opportunity.setWrestler(holder);
    opportunity.setUniverse(universe);
    opportunity.setEarnedAt(LocalDate.now().minusDays(30));
    opportunity.setExpiryDate(LocalDate.now().plusDays(30));
    opportunity = opportunityRepository.saveAndFlush(opportunity);

    ShowType weeklyType =
        showTypeRepository.findAll().stream()
            .filter(t -> t.getCategory() == ShowCategory.WEEKLY)
            .findFirst()
            .orElseThrow();
    show =
        showService.createShow(
            "Run-in IT Show " + System.nanoTime(),
            "Run-in integration fixture",
            weeklyType.getId(),
            LocalDate.now().plusDays(7),
            null,
            null,
            universe.getId(),
            null,
            null,
            null);
    singlesType =
        segmentTypeRepository.findByCode(WellKnownSegmentType.ONE_ON_ONE.getCode()).orElseThrow();
  }

  @Test
  void bookRunIn_persistsInterruptedNoContestAndPendingReplacement() {
    Segment interrupted = interruptedWithUnsavedReportedStats();

    Segment replacement =
        titleOpportunityService.bookRunIn(
            opportunity.getId(), title.getId(), show.getId(), interrupted);
    segmentRepository.flush();

    Segment savedInterrupted = segmentRepository.findById(interrupted.getId()).orElseThrow();
    assertThat(savedInterrupted.getResult()).isEqualTo(SegmentResult.NO_CONTEST);
    assertThat(savedInterrupted.getAdjudicationStatus()).isEqualTo(AdjudicationStatus.ADJUDICATED);
    assertThat(savedInterrupted.getWinners()).isEmpty();
    assertThat(savedInterrupted.getNotes()).isEqualTo("Unsaved booker interruption notes");
    assertThat(savedInterrupted.getParticipants())
        .extracting(SegmentParticipant::getFinalHealth)
        .containsExactlyInAnyOrder(4, 8);
    assertThat(savedInterrupted.getParticipants())
        .extracting(SegmentParticipant::getFinalMomentum)
        .containsExactlyInAnyOrder(6, 9);
    assertThat(savedInterrupted.getParticipants())
        .extracting(SegmentParticipant::getFinalStamina)
        .containsExactlyInAnyOrder(7, 10);

    Segment savedReplacement = segmentRepository.findById(replacement.getId()).orElseThrow();
    assertThat(savedReplacement.getAdjudicationStatus()).isEqualTo(AdjudicationStatus.PENDING);
    assertThat(savedReplacement.getIsTitleSegment()).isTrue();
    assertThat(WellKnownSegmentType.FREE_FOR_ALL.matches(savedReplacement.getSegmentType()))
        .isTrue();
    assertThat(savedReplacement.getTitles())
        .extracting(Title::getId)
        .containsExactly(title.getId());
    assertThat(savedReplacement.getWrestlers())
        .extracting(Wrestler::getId)
        .contains(champion.getId(), challenger.getId(), holder.getId());
    assertThat(opportunityRepository.findById(opportunity.getId()).orElseThrow().getStatus())
        .isEqualTo(TitleOpportunityStatus.CASHED_IN);
  }

  @Test
  void bookRunIn_rollbackLeavesNoReplacementBehind() {
    Segment interrupted = interruptedWithUnsavedReportedStats();

    new TransactionTemplate(transactionManager)
        .executeWithoutResult(status -> {
          titleOpportunityService.bookRunIn(
              opportunity.getId(), title.getId(), show.getId(), interrupted);
          status.setRollbackOnly();
        });

    List<Segment> savedCard = segmentRepository.findByShowOrderBySegmentOrderAsc(show);
    assertThat(savedCard).hasSize(1);
    assertThat(savedCard.getFirst().getResult()).isEqualTo(SegmentResult.WINNERS);
    assertThat(savedCard.getFirst().getWinners()).containsExactly(champion);
    assertThat(savedCard.getFirst().getAdjudicationStatus()).isEqualTo(AdjudicationStatus.PENDING);
    assertThat(opportunityRepository.findById(opportunity.getId()).orElseThrow().getStatus())
        .isEqualTo(TitleOpportunityStatus.HELD);
  }

  @Test
  void bookRunIn_rejectsAlreadyAdjudicatedMatchWithoutSpendingCase() {
    Segment interrupted = interruptedWithUnsavedReportedStats();
    interrupted.setAdjudicationStatus(AdjudicationStatus.ADJUDICATED);
    Segment adjudicated = segmentRepository.saveAndFlush(interrupted);
    entityManager.clear();

    assertThrows(
        IllegalStateException.class,
        () ->
            titleOpportunityService.bookRunIn(
                opportunity.getId(), title.getId(), show.getId(), adjudicated));

    assertThat(segmentRepository.findByShowOrderBySegmentOrderAsc(show)).hasSize(1);
    assertThat(opportunityRepository.findById(opportunity.getId()).orElseThrow().getStatus())
        .isEqualTo(TitleOpportunityStatus.HELD);
  }

  private Segment interruptedWithUnsavedReportedStats() {
    ProposedSegment singles = new ProposedSegment();
    singles.setType(singlesType.getName());
    singles.setTeams(List.of(List.of(champion.getName()), List.of(challenger.getName())));
    showPlanningService.approveSegments(show, List.of(singles));

    Segment interrupted = segmentRepository.findByShowOrderBySegmentOrderAsc(show).getFirst();
    interrupted.setIsTitleSegment(true);
    interrupted.getTitles().add(title);
    interrupted.setWinners(List.of(champion));
    interrupted = segmentRepository.saveAndFlush(interrupted);
    entityManager.clear();

    interrupted.setNotes("Unsaved booker interruption notes");
    for (SegmentParticipant participant : interrupted.getParticipants()) {
      boolean isChampion = participant.getWrestler().getId().equals(champion.getId());
      participant.setFinalHealth(isChampion ? 4 : 8);
      participant.setFinalMomentum(isChampion ? 6 : 9);
      participant.setFinalStamina(isChampion ? 7 : 10);
    }
    return interrupted;
  }

  private Wrestler seedNpc(String name) {
    Wrestler wrestler = new Wrestler();
    wrestler.setName(name + " " + System.nanoTime());
    wrestler.setActive(true);
    wrestler.setIsPlayer(false);
    wrestler.setGender(Gender.MALE);
    wrestler = wrestlerRepository.saveAndFlush(wrestler);
    WrestlerState state = new WrestlerState();
    state.setWrestler(wrestler);
    state.setFans(1_000_000L);
    state.setUniverse(universe);
    wrestler.getWrestlerStates().add(state);
    return wrestlerRepository.saveAndFlush(wrestler);
  }
}
