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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.base.domain.wrestler.TierBoundary;
import com.github.javydreamercsw.base.domain.wrestler.WrestlerTier;
import com.github.javydreamercsw.base.image.DefaultImageService;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.title.ChampionshipType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.title.TitleReign;
import com.github.javydreamercsw.management.domain.title.TitleReignRepository;
import com.github.javydreamercsw.management.domain.title.TitleRepository;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.universe.UniverseRepository;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.expansion.ExpansionService;
import com.github.javydreamercsw.management.service.ranking.TierBoundaryService;
import com.github.javydreamercsw.management.service.title.TitleService.ChallengeResult;
import com.github.javydreamercsw.management.service.title.TitleService.TitleStats;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.universe.UniverseSettingsService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TitleServiceTest {

  @Mock private TierBoundaryService tierBoundaryService;
  @Mock private TitleRepository titleRepository;
  @Mock private TitleReignRepository titleReignRepository;
  @Mock private WrestlerRepository wrestlerRepository;
  @Mock private WrestlerService wrestlerService;
  @Mock private UniverseRepository universeRepository;
  @Mock private DefaultImageService imageService;
  @Mock private Clock clock;
  @Mock private ExpansionService expansionService;
  @Mock private UniverseContextService universeContextService;
  @Mock private UniverseSettingsService universeSettingsService;
  @Mock private GameSettingService gameSettingService;

  @InjectMocks private TitleService titleService;

  private Wrestler wrestler;
  private Title title;
  private Universe universe;
  private WrestlerState wrestlerState;

  @BeforeEach
  void setUp() {
    Instant fixedInstant = Instant.parse("2026-01-01T00:00:00Z");
    when(clock.instant()).thenReturn(fixedInstant);
    when(clock.getZone()).thenReturn(ZoneOffset.UTC);

    universe = new Universe();
    universe.setId(10L);

    wrestler = new Wrestler();
    wrestler.setId(1L);
    wrestler.setName("Test Wrestler");
    wrestler.setGender(Gender.MALE);

    title = new Title();
    title.setId(100L);
    title.setName("World Title");
    title.setDescription("The top prize");
    title.setTier(WrestlerTier.MAIN_EVENTER);
    title.setIsActive(true);
    title.setUniverse(universe);
    title.setCreationDate(fixedInstant);

    wrestlerState = WrestlerState.builder().tier(WrestlerTier.MAIN_EVENTER).fans(200_000L).build();

    when(universeContextService.getCurrentUniverse()).thenReturn(Optional.empty());
    when(expansionService.getEnabledExpansionCodes()).thenReturn(List.of("BASE_GAME"));
    when(titleRepository.save(any(Title.class))).thenAnswer(inv -> inv.getArgument(0));
    when(wrestlerService.getOrCreateState(anyLong(), anyLong())).thenReturn(wrestlerState);
    when(gameSettingService.getCurrentGameDate())
        .thenReturn(fixedInstant.atZone(ZoneOffset.UTC).toLocalDate());
  }

  // =====================================================================
  // isWrestlerEligible
  // =====================================================================

  @Test
  void isWrestlerEligible_wrongGender_returnsFalse() {
    title.setGender(Gender.FEMALE);
    wrestler.setGender(Gender.MALE);

    boolean result = titleService.isWrestlerEligible(wrestler, title);

    assertThat(result).isFalse();
  }

  @Test
  void isWrestlerEligible_nullUniverse_returnsFalse() {
    title.setUniverse(null);
    title.setGender(null);

    boolean result = titleService.isWrestlerEligible(wrestler, title);

    assertThat(result).isFalse();
  }

  @Test
  void isWrestlerEligible_wrestlerTierTooLow_returnsFalse() {
    title.setGender(null);
    title.setTier(WrestlerTier.ICON);
    WrestlerState lowState = WrestlerState.builder().tier(WrestlerTier.ROOKIE).fans(100L).build();
    when(wrestlerService.getOrCreateState(wrestler.getId(), universe.getId())).thenReturn(lowState);

    boolean result = titleService.isWrestlerEligible(wrestler, title);

    assertThat(result).isFalse();
  }

  @Test
  void isWrestlerEligible_wrestlerTierExactMatch_returnsTrue() {
    title.setGender(null);
    title.setTier(WrestlerTier.MAIN_EVENTER);
    // wrestlerState already has MAIN_EVENTER in setUp

    boolean result = titleService.isWrestlerEligible(wrestler, title);

    assertThat(result).isTrue();
  }

  @Test
  void isWrestlerEligible_wrestlerTierHigher_returnsTrue() {
    title.setGender(null);
    title.setTier(WrestlerTier.MIDCARDER); // wrestler is MAIN_EVENTER (higher)

    boolean result = titleService.isWrestlerEligible(wrestler, title);

    assertThat(result).isTrue();
  }

  @Test
  void isWrestlerEligible_genderMatches_returnsTrue() {
    title.setGender(Gender.MALE);
    wrestler.setGender(Gender.MALE);
    title.setTier(WrestlerTier.ROOKIE); // wrestler tier is higher

    boolean result = titleService.isWrestlerEligible(wrestler, title);

    assertThat(result).isTrue();
  }

  // =====================================================================
  // titleNameExists
  // =====================================================================

  @Test
  void titleNameExists_found_returnsTrue() {
    when(titleRepository.findByName("World Title")).thenReturn(Optional.of(title));

    assertThat(titleService.titleNameExists("World Title")).isTrue();
  }

  @Test
  void titleNameExists_notFound_returnsFalse() {
    when(titleRepository.findByName("Unknown")).thenReturn(Optional.empty());

    assertThat(titleService.titleNameExists("Unknown")).isFalse();
  }

  // =====================================================================
  // createTitle
  // =====================================================================

  @Test
  void createTitle_withoutGender_savesTitle() {
    when(universeRepository.findById(10L)).thenReturn(Optional.of(universe));

    Title result =
        titleService.createTitle(
            "World Title", "Top prize", WrestlerTier.MAIN_EVENTER, ChampionshipType.SINGLE, 10L);

    assertThat(result.getName()).isEqualTo("World Title");
    assertThat(result.getDescription()).isEqualTo("Top prize");
    assertThat(result.getTier()).isEqualTo(WrestlerTier.MAIN_EVENTER);
    assertThat(result.getGender()).isNull();
    assertThat(result.getUniverse()).isEqualTo(universe);
    verify(titleRepository).save(any(Title.class));
  }

  @Test
  void createTitle_withGender_savesTitle() {
    when(universeRepository.findById(10L)).thenReturn(Optional.of(universe));

    Title result =
        titleService.createTitle(
            "Women's Title",
            "Women's prize",
            WrestlerTier.MIDCARDER,
            ChampionshipType.SINGLE,
            Gender.FEMALE,
            10L);

    assertThat(result.getName()).isEqualTo("Women's Title");
    assertThat(result.getGender()).isEqualTo(Gender.FEMALE);
    verify(titleRepository).save(any(Title.class));
  }

  @Test
  void createTitle_universeNotFound_throwsException() {
    when(universeRepository.findById(99L)).thenReturn(Optional.empty());

    Assertions.assertThatThrownBy(() ->
            titleService.createTitle(
                "Title", "Desc", WrestlerTier.ROOKIE, ChampionshipType.SINGLE, 99L))
        .isInstanceOf(NoSuchElementException.class);
  }

  // =====================================================================
  // getTitleById
  // =====================================================================

  @Test
  void getTitleById_found_returnsTitle() {
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    Optional<Title> result = titleService.getTitleById(100L);

    assertThat(result).isPresent().contains(title);
  }

  @Test
  void getTitleById_notFound_returnsEmpty() {
    when(titleRepository.findById(999L)).thenReturn(Optional.empty());

    Optional<Title> result = titleService.getTitleById(999L);

    assertThat(result).isEmpty();
  }

  // =====================================================================
  // findByName
  // =====================================================================

  @Test
  void findByName_found_returnsTitle() {
    when(titleRepository.findByName("World Title")).thenReturn(Optional.of(title));

    Optional<Title> result = titleService.findByName("World Title");

    assertThat(result).isPresent().contains(title);
  }

  @Test
  void findByName_notFound_returnsEmpty() {
    when(titleRepository.findByName("Unknown")).thenReturn(Optional.empty());

    Optional<Title> result = titleService.findByName("Unknown");

    assertThat(result).isEmpty();
  }

  // =====================================================================
  // save / saveAll / findAll / getAllTitles / getActiveTitles / getVacantTitles
  // =====================================================================

  @Test
  void save_delegatesToRepository() {
    titleService.save(title);

    verify(titleRepository).save(title);
  }

  @Test
  void save_newTitle_stampsCustom() {
    Title newTitle = new Title();
    newTitle.setName("Custom Belt");
    newTitle.setExpansionCode("BASE_GAME");
    when(titleRepository.save(newTitle)).thenReturn(newTitle);

    titleService.save(newTitle);

    assertThat(newTitle.getExpansionCode()).isEqualTo("CUSTOM");
  }

  @Test
  void save_newTitleWithExplicitCustomCode_keepsIt() {
    Title newTitle = new Title();
    newTitle.setName("Already Custom");
    newTitle.setExpansionCode("CUSTOM");
    when(titleRepository.save(newTitle)).thenReturn(newTitle);

    titleService.save(newTitle);

    assertThat(newTitle.getExpansionCode()).isEqualTo("CUSTOM");
  }

  @Test
  void save_existingTitle_preservesExpansionCode() {
    title.setExpansionCode("RUMBLE");

    titleService.save(title);

    assertThat(title.getExpansionCode()).isEqualTo("RUMBLE");
  }

  @Test
  void saveAll_delegatesToRepository() {
    List<Title> titles = List.of(title);
    when(titleRepository.saveAll(titles)).thenReturn(titles);

    List<Title> result = titleService.saveAll(titles);

    assertThat(result).containsExactly(title);
    verify(titleRepository).saveAll(titles);
  }

  @Test
  void findAll_returnsAllTitles() {
    when(titleRepository.findAll()).thenReturn(List.of(title));

    List<Title> result = titleService.findAll();

    assertThat(result).containsExactly(title);
  }

  @Test
  void findAll_includesTitleWithMatchingExpansionCode() {
    title.setExpansionCode("BASE_GAME");
    when(titleRepository.findAll()).thenReturn(List.of(title));
    when(expansionService.getEnabledExpansionCodes()).thenReturn(List.of("BASE_GAME"));

    assertThat(titleService.findAll()).containsExactly(title);
  }

  @Test
  void findAll_excludesTitleWhoseExpansionCodeIsDisabled() {
    title.setExpansionCode("PREMIUM_PACK");
    when(titleRepository.findAll()).thenReturn(List.of(title));
    when(expansionService.getEnabledExpansionCodes()).thenReturn(List.of("BASE_GAME"));

    assertThat(titleService.findAll()).isEmpty();
  }

  @Test
  void findAllByExpansionCode_delegatesToRepository() {
    Title customTitle = new Title();
    customTitle.setName("Custom Belt");
    customTitle.setExpansionCode("CUSTOM");
    when(titleRepository.findByExpansionCodeOrderByNameAsc("CUSTOM"))
        .thenReturn(List.of(customTitle));

    List<Title> result = titleService.findAllByExpansionCode("CUSTOM");

    assertThat(result).containsExactly(customTitle);
  }

  @Test
  void findAll_includesTitleWhenEnabledCodesEmptyDefensiveFallback() {
    // Regression: when expansions.json is unreadable the enabled-codes set is empty.
    // All titles must still appear rather than being silently hidden (ATW-ncn6).
    title.setExpansionCode("BASE_GAME");
    when(titleRepository.findAll()).thenReturn(List.of(title));
    when(expansionService.getEnabledExpansionCodes()).thenReturn(List.of());

    assertThat(titleService.findAll())
        .as("titles must not be hidden when expansion registry is empty")
        .containsExactly(title);
  }

  @Test
  void getAllTitles_returnsPage() {
    Page<Title> page = new PageImpl<>(List.of(title));
    when(titleRepository.findAll(any(Pageable.class))).thenReturn(page);

    Page<Title> result = titleService.getAllTitles(PageRequest.of(0, 10));

    assertThat(result.getContent()).containsExactly(title);
  }

  @Test
  void getActiveTitles_returnsActiveTitles() {
    when(titleRepository.findByIsActiveTrue()).thenReturn(List.of(title));

    List<Title> result = titleService.getActiveTitles();

    assertThat(result).containsExactly(title);
  }

  @Test
  void getVacantTitles_onlyReturnsVacantActiveTitles() {
    Title vacantTitle = new Title();
    vacantTitle.setId(200L);
    vacantTitle.setName("Vacant Title");
    vacantTitle.setIsActive(true);
    // No champion set — isVacant() returns true

    Title champTitle = new Title();
    champTitle.setId(201L);
    champTitle.setName("Held Title");
    champTitle.setIsActive(true);
    champTitle.getCurrentChampions().add(wrestler);

    when(titleRepository.findByIsActiveTrue()).thenReturn(List.of(vacantTitle, champTitle));

    List<Title> result = titleService.getVacantTitles();

    assertThat(result).containsExactly(vacantTitle);
  }

  // =====================================================================
  // getTitlesByTier
  // =====================================================================

  @Test
  void getTitlesByTier_delegatesToRepository() {
    when(titleRepository.findByIsActiveTrueAndTier(WrestlerTier.MAIN_EVENTER))
        .thenReturn(List.of(title));

    List<Title> result = titleService.getTitlesByTier(WrestlerTier.MAIN_EVENTER);

    assertThat(result).containsExactly(title);
  }

  // =====================================================================
  // setSoleChallenger (ATW-0qd1)
  // =====================================================================

  @Test
  void setSoleChallenger_replacesPreviousContender() {
    Wrestler previous = new Wrestler();
    previous.setId(2L);
    previous.setName("Previous Contender");
    title.addChallenger(previous);
    title.setGender(null);

    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    TitleService.ChallengeResult result = titleService.setSoleChallenger(100L, 1L);

    assertThat(result.success()).isTrue();
    assertThat(title.getChallengers()).containsExactly(wrestler);
    verify(titleRepository).save(title);
  }

  @Test
  void setSoleChallenger_ineligibleWrestler_leavesChallengersUntouched() {
    Wrestler previous = new Wrestler();
    previous.setId(2L);
    previous.setName("Previous Contender");
    title.addChallenger(previous);
    title.setGender(Gender.FEMALE); // fixture wrestler is MALE — ineligible

    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    TitleService.ChallengeResult result = titleService.setSoleChallenger(100L, 1L);

    assertThat(result.success()).isFalse();
    assertThat(title.getChallengers()).containsExactly(previous);
  }

  // =====================================================================
  // grantEarnedChallengerStatus (ATW-9ub4) — earned shots bypass the tier gate
  // =====================================================================

  @Test
  void grantEarnedChallengerStatus_belowTierWrestler_succeedsAsSoleContender() {
    // The Rumble winner is a MIDCARDER; the title is MAIN_EVENTER. The normal tier gate would
    // reject them — the earned path exists precisely for this.
    title.setGender(null);
    wrestlerState.setTier(WrestlerTier.MIDCARDER);
    Wrestler previous = new Wrestler();
    previous.setId(2L);
    previous.setName("Previous Contender");
    title.addChallenger(previous);

    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    TitleService.ChallengeResult result = titleService.grantEarnedChallengerStatus(100L, 1L, true);

    assertThat(result.success()).isTrue();
    assertThat(title.getChallengers()).containsExactly(wrestler);
    verify(titleRepository).save(title);
  }

  @Test
  void grantEarnedChallengerStatus_appendMode_keepsExistingContender() {
    Wrestler previous = new Wrestler();
    previous.setId(2L);
    previous.setName("Previous Contender");
    title.addChallenger(previous);
    title.setGender(null);

    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    TitleService.ChallengeResult result = titleService.grantEarnedChallengerStatus(100L, 1L, false);

    assertThat(result.success()).isTrue();
    assertThat(title.getChallengers()).containsExactlyInAnyOrder(previous, wrestler);
  }

  @Test
  void grantEarnedChallengerStatus_genderMismatch_stillRejected() {
    title.setGender(Gender.FEMALE); // fixture wrestler is MALE

    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    TitleService.ChallengeResult result = titleService.grantEarnedChallengerStatus(100L, 1L, true);

    assertThat(result.success()).isFalse();
    assertThat(title.getChallengers()).isEmpty();
  }

  @Test
  void grantEarnedChallengerStatus_currentChampion_rejected() {
    title.setGender(null);
    title.awardTitleTo(List.of(wrestler), Instant.now(clock));

    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    TitleService.ChallengeResult result = titleService.grantEarnedChallengerStatus(100L, 1L, true);

    assertThat(result.success()).isFalse();
  }

  @Test
  void grantEarnedChallengerStatus_inactiveWrestler_rejected() {
    title.setGender(null);
    wrestler.setActive(false);

    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    TitleService.ChallengeResult result = titleService.grantEarnedChallengerStatus(100L, 1L, true);

    assertThat(result.success()).isFalse();
    assertThat(title.getChallengers()).isEmpty();
  }

  // =====================================================================
  // awardTitleTo
  // =====================================================================

  @Test
  void awardTitleTo_callsTitleMethodAndSaves() {
    List<Wrestler> champions = List.of(wrestler);

    titleService.awardTitleTo(title, champions);

    assertThat(title.getCurrentChampions()).contains(wrestler);
    verify(titleRepository).save(title);
  }

  @Test
  void awardTitleTo_removesNewChampionFromChallengers() {
    // ATW-0qd1: a challenger who wins the belt must not stay listed as their own challenger.
    title.addChallenger(wrestler);

    titleService.awardTitleTo(title, List.of(wrestler));

    assertThat(title.getCurrentChampions()).contains(wrestler);
    assertThat(title.getChallengers()).doesNotContain(wrestler);
  }

  @Test
  void awardTitleTo_withSegment_usesShowInGameDateNotClock() {
    // Regression: title reign dates must reflect the show's in-game (kayfabe) date, not the
    // real-world wall-clock time the adjudication happened to run.
    List<Wrestler> champions = List.of(wrestler);

    Show show = new Show();
    show.setShowDate(LocalDate.of(2020, 6, 15));

    Segment segment = new Segment();
    segment.setShow(show);

    titleService.awardTitleTo(title, champions, segment);

    Instant expectedDate = LocalDate.of(2020, 6, 15).atStartOfDay(ZoneOffset.UTC).toInstant();
    assertThat(title.getCurrentReign()).isPresent();
    assertThat(title.getCurrentReign().get().getStartDate()).isEqualTo(expectedDate);
  }

  @Test
  void awardTitleTo_withSegmentButNoShowDate_fallsBackToClock() {
    List<Wrestler> champions = List.of(wrestler);

    Show show = new Show();
    // showDate intentionally left null

    Segment segment = new Segment();
    segment.setShow(show);

    titleService.awardTitleTo(title, champions, segment);

    assertThat(title.getCurrentReign()).isPresent();
    assertThat(title.getCurrentReign().get().getStartDate())
        .isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
  }

  // =====================================================================
  // vacateTitle
  // =====================================================================

  @Test
  void vacateTitle_titleFound_vacatesAndSaves() {
    title.getCurrentChampions().add(wrestler);
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    Optional<Title> result = titleService.vacateTitle(100L);

    assertThat(result).isPresent();
    assertThat(result.get().getCurrentChampions()).isEmpty();
    verify(titleRepository).save(title);
  }

  @Test
  void vacateTitle_titleNotFound_returnsEmpty() {
    when(titleRepository.findById(999L)).thenReturn(Optional.empty());

    Optional<Title> result = titleService.vacateTitle(999L);

    assertThat(result).isEmpty();
    verify(titleRepository, never()).save(any());
  }

  // =====================================================================
  // updateTitle
  // =====================================================================

  @Test
  void updateTitle_titleNotFound_returnsEmpty() {
    when(titleRepository.findById(999L)).thenReturn(Optional.empty());

    Optional<Title> result = titleService.updateTitle(999L, "New Name", "New Desc", true);

    assertThat(result).isEmpty();
  }

  @Test
  void updateTitle_nullFields_skipsUpdates() {
    String originalName = title.getName();
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    Optional<Title> result = titleService.updateTitle(100L, null, null, null);

    assertThat(result).isPresent();
    assertThat(result.get().getName()).isEqualTo(originalName);
  }

  @Test
  void updateTitle_allFieldsSet_updatesTitle() {
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    Optional<Title> result =
        titleService.updateTitle(100L, "New Name", "New Desc", false, Gender.FEMALE);

    assertThat(result).isPresent();
    assertThat(result.get().getName()).isEqualTo("New Name");
    assertThat(result.get().getDescription()).isEqualTo("New Desc");
    assertThat(result.get().getIsActive()).isFalse();
    assertThat(result.get().getGender()).isEqualTo(Gender.FEMALE);
    verify(titleRepository).save(title);
  }

  @Test
  void updateTitle_blankName_skipsNameUpdate() {
    String originalName = title.getName();
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    Optional<Title> result = titleService.updateTitle(100L, "   ", "New Desc", null);

    assertThat(result.get().getName()).isEqualTo(originalName);
    assertThat(result.get().getDescription()).isEqualTo("New Desc");
  }

  // =====================================================================
  // deleteTitle
  // =====================================================================

  @Test
  void deleteTitle_titleNotFound_returnsFalse() {
    when(titleRepository.findById(999L)).thenReturn(Optional.empty());

    boolean result = titleService.deleteTitle(999L);

    assertThat(result).isFalse();
    verify(titleRepository, never()).delete((Title) any());
  }

  @Test
  void deleteTitle_activeTitle_returnsFalse() {
    title.setIsActive(true); // active → cannot delete
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    boolean result = titleService.deleteTitle(100L);

    assertThat(result).isFalse();
    verify(titleRepository, never()).delete((Title) any());
  }

  @Test
  void deleteTitle_inactiveButNotVacant_returnsFalse() {
    title.setIsActive(false);
    title.getCurrentChampions().add(wrestler); // not vacant
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    boolean result = titleService.deleteTitle(100L);

    assertThat(result).isFalse();
    verify(titleRepository, never()).delete((Title) any());
  }

  @Test
  void deleteTitle_inactiveAndVacant_deletesAndReturnsTrue() {
    title.setIsActive(false);
    // champion list is empty by default → isVacant() = true
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    boolean result = titleService.deleteTitle(100L);

    assertThat(result).isTrue();
    verify(titleRepository).delete((Title) title);
  }

  // =====================================================================
  // getChallengeCost
  // =====================================================================

  @Test
  void getChallengeCost_withTierBoundary_returnsFromBoundary() {
    TierBoundary boundary = new TierBoundary();
    boundary.setChallengeCost(50_000L);
    when(tierBoundaryService.findByTierAndGender(WrestlerTier.MAIN_EVENTER, Gender.MALE))
        .thenReturn(Optional.of(boundary));

    Long cost = titleService.getChallengeCost(title);

    assertThat(cost).isEqualTo(50_000L);
  }

  @Test
  void getChallengeCost_withoutTierBoundary_fallsBackToEnum() {
    when(tierBoundaryService.findByTierAndGender(any(), any())).thenReturn(Optional.empty());

    Long cost = titleService.getChallengeCost(title);

    assertThat(cost).isEqualTo(WrestlerTier.MAIN_EVENTER.getChallengeCost());
  }

  @Test
  void getChallengeCost_nullGender_usesMaleAsDefault() {
    title.setGender(null);
    TierBoundary boundary = new TierBoundary();
    boundary.setChallengeCost(75_000L);
    when(tierBoundaryService.findByTierAndGender(WrestlerTier.MAIN_EVENTER, Gender.MALE))
        .thenReturn(Optional.of(boundary));

    Long cost = titleService.getChallengeCost(title);

    assertThat(cost).isEqualTo(75_000L);
  }

  // =====================================================================
  // getContenderEntryFee
  // =====================================================================

  @Test
  void getContenderEntryFee_withTierBoundary_returnsFromBoundary() {
    TierBoundary boundary = new TierBoundary();
    boundary.setContenderEntryFee(20_000L);
    when(tierBoundaryService.findByTierAndGender(WrestlerTier.MAIN_EVENTER, Gender.MALE))
        .thenReturn(Optional.of(boundary));

    Long fee = titleService.getContenderEntryFee(title);

    assertThat(fee).isEqualTo(20_000L);
  }

  @Test
  void getContenderEntryFee_withoutTierBoundary_fallsBackToEnum() {
    when(tierBoundaryService.findByTierAndGender(any(), any())).thenReturn(Optional.empty());

    Long fee = titleService.getContenderEntryFee(title);

    assertThat(fee).isEqualTo(WrestlerTier.MAIN_EVENTER.getContenderEntryFee());
  }

  // =====================================================================
  // challengeForTitle
  // =====================================================================

  @Test
  void challengeForTitle_wrestlerNotFound_returnsFailure() {
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.empty());
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    ChallengeResult result = titleService.challengeForTitle(1L, 100L, 10L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("challenger not found");
  }

  @Test
  void challengeForTitle_titleNotFound_returnsFailure() {
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(titleRepository.findById(100L)).thenReturn(Optional.empty());

    ChallengeResult result = titleService.challengeForTitle(1L, 100L, 10L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("title not found");
  }

  @Test
  void challengeForTitle_inactiveTitle_returnsFailure() {
    title.setIsActive(false);
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    ChallengeResult result = titleService.challengeForTitle(1L, 100L, 10L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("not active");
  }

  @Test
  void challengeForTitle_wrestlerAlreadyChampion_returnsFailure() {
    title.getCurrentChampions().add(wrestler);
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    ChallengeResult result = titleService.challengeForTitle(1L, 100L, 10L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("already a champion");
  }

  @Test
  void challengeForTitle_notEligible_returnsFailure() {
    title.setTier(WrestlerTier.ICON);
    WrestlerState lowState = WrestlerState.builder().tier(WrestlerTier.ROOKIE).fans(100L).build();
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerService.getOrCreateState(wrestler.getId(), universe.getId())).thenReturn(lowState);

    ChallengeResult result = titleService.challengeForTitle(1L, 100L, universe.getId());

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("not eligible");
  }

  @Test
  void challengeForTitle_cannotAffordFee_returnsFailure() {
    WrestlerState brokeState =
        WrestlerState.builder().tier(WrestlerTier.MAIN_EVENTER).fans(0L).build();
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerService.getOrCreateState(wrestler.getId(), universe.getId()))
        .thenReturn(brokeState);
    when(tierBoundaryService.findByTierAndGender(any(), any())).thenReturn(Optional.empty());

    ChallengeResult result = titleService.challengeForTitle(1L, 100L, universe.getId());

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("cannot afford");
  }

  @Test
  void challengeForTitle_allChecksPass_addsChallengerAndReturnsSuccess() {
    wrestlerState = WrestlerState.builder().tier(WrestlerTier.MAIN_EVENTER).fans(500_000L).build();
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerService.getOrCreateState(wrestler.getId(), universe.getId()))
        .thenReturn(wrestlerState);
    when(tierBoundaryService.findByTierAndGender(any(), any())).thenReturn(Optional.empty());

    ChallengeResult result = titleService.challengeForTitle(1L, 100L, universe.getId());

    assertThat(result.success()).isTrue();
    assertThat(result.message()).containsIgnoringCase("challenge successful");
    assertThat(title.getChallengers()).contains(wrestler);
    verify(wrestlerService).spendFans(eq(1L), eq(universe.getId()), anyLong());
    verify(titleRepository).save(title);
  }

  // =====================================================================
  // addChallengerToTitle
  // =====================================================================

  @Test
  void addChallengerToTitle_titleNotFound_returnsFailure() {
    when(titleRepository.findById(100L)).thenReturn(Optional.empty());
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    ChallengeResult result = titleService.addChallengerToTitle(100L, 1L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("title not found");
  }

  @Test
  void addChallengerToTitle_wrestlerNotFound_returnsFailure() {
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.empty());

    ChallengeResult result = titleService.addChallengerToTitle(100L, 1L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("wrestler not found");
  }

  @Test
  void addChallengerToTitle_notEligible_returnsFailure() {
    title.setTier(WrestlerTier.ICON);
    WrestlerState lowState = WrestlerState.builder().tier(WrestlerTier.ROOKIE).fans(0L).build();
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(wrestlerService.getOrCreateState(wrestler.getId(), universe.getId())).thenReturn(lowState);

    ChallengeResult result = titleService.addChallengerToTitle(100L, 1L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("not eligible");
  }

  @Test
  void addChallengerToTitle_eligible_addsChallengerAndReturnsSuccess() {
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    // wrestlerState in setUp already has MAIN_EVENTER

    ChallengeResult result = titleService.addChallengerToTitle(100L, 1L);

    assertThat(result.success()).isTrue();
    assertThat(title.getChallengers()).contains(wrestler);
    verify(titleRepository).save(title);
  }

  // =====================================================================
  // removeChallengerFromTitle
  // =====================================================================

  @Test
  void removeChallengerFromTitle_titleNotFound_returnsFailure() {
    when(titleRepository.findById(100L)).thenReturn(Optional.empty());
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    ChallengeResult result = titleService.removeChallengerFromTitle(100L, 1L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("title not found");
  }

  @Test
  void removeChallengerFromTitle_wrestlerNotFound_returnsFailure() {
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.empty());

    ChallengeResult result = titleService.removeChallengerFromTitle(100L, 1L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("wrestler not found");
  }

  @Test
  void removeChallengerFromTitle_notAChallenger_returnsFailure() {
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    ChallengeResult result = titleService.removeChallengerFromTitle(100L, 1L);

    assertThat(result.success()).isFalse();
    assertThat(result.message()).containsIgnoringCase("not a challenger");
  }

  @Test
  void removeChallengerFromTitle_isChallenger_removesAndReturnsSuccess() {
    title.getChallengers().add(wrestler);
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    ChallengeResult result = titleService.removeChallengerFromTitle(100L, 1L);

    assertThat(result.success()).isTrue();
    assertThat(title.getChallengers()).doesNotContain(wrestler);
    verify(titleRepository).save(title);
  }

  // =====================================================================
  // getTitlesHeldBy
  // =====================================================================

  @Test
  void getTitlesHeldBy_wrestlerNotFound_returnsEmptyList() {
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.empty());

    List<Title> result = titleService.getTitlesHeldBy(1L);

    assertThat(result).isEmpty();
  }

  @Test
  void getTitlesHeldBy_wrestlerFound_delegatesToRepository() {
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(titleRepository.findTitlesHeldByWrestler(wrestler)).thenReturn(List.of(title));

    List<Title> result = titleService.getTitlesHeldBy(1L);

    assertThat(result).containsExactly(title);
  }

  // =====================================================================
  // getTitleStats
  // =====================================================================

  @Test
  void getTitleStats_titleNotFound_returnsNull() {
    when(titleRepository.findById(999L)).thenReturn(Optional.empty());

    TitleStats result = titleService.getTitleStats(999L);

    assertThat(result).isNull();
  }

  @Test
  void getTitleStats_titleFound_returnsCorrectStats() {
    when(titleRepository.findById(100L)).thenReturn(Optional.of(title));

    TitleStats result = titleService.getTitleStats(100L);

    assertThat(result).isNotNull();
    assertThat(result.titleName()).isEqualTo("World Title");
    assertThat(result.totalReigns()).isEqualTo(0);
    assertThat(result.currentChampionsCount()).isEqualTo(0);
  }

  // =====================================================================
  // count
  // =====================================================================

  @Test
  void count_delegatesToRepository() {
    when(titleRepository.count()).thenReturn(7L);

    assertThat(titleService.count()).isEqualTo(7L);
  }

  // =====================================================================
  // findAll(Set<String>) — async-safe overload
  // =====================================================================
  // Regression coverage for ATW-aq20: findAll() is @Cacheable with no explicit key, so a caller
  // on a thread with no universe context (e.g. EditSegmentDialog.PreloadedData#load running on an
  // async pre-fetch thread) must not populate that shared cache entry with the wrong universe's
  // filtered list. Callers outside the UI thread should use this uncached, explicit-codes
  // overload instead (mirrors the SegmentTypeService/SegmentRuleService fix for ATW-8djt and the
  // NpcService fix for ATW-uwqv).

  @Test
  void findAllWithCodes_doesNotConsultUniverseContext() {
    title.setExpansionCode("BASE_GAME");
    when(titleRepository.findAll()).thenReturn(List.of(title));

    List<Title> result = titleService.findAll(Set.of("BASE_GAME"));

    assertThat(result).containsExactly(title);
    verify(universeContextService, never()).getCurrentUniverse();
  }

  @Test
  void findAllWithCodes_emptyCodesIncludesAllTitlesDefensiveFallback() {
    // Unlike NpcService, TitleService treats an empty enabled-codes set as a defensive
    // fallback (e.g. expansions.json unreadable) and still returns every title rather than
    // hiding them all (ATW-ncn6) — this overload must preserve that behavior.
    title.setExpansionCode("BASE_GAME");
    when(titleRepository.findAll()).thenReturn(List.of(title));

    List<Title> result = titleService.findAll(Set.of());

    assertThat(result).containsExactly(title);
  }

  @Test
  void findAllWithCodes_nullExpansionCodeAlwaysIncluded() {
    title.setExpansionCode(null);
    when(titleRepository.findAll()).thenReturn(List.of(title));

    List<Title> result = titleService.findAll(Set.of("SOME_OTHER_EXPANSION"));

    assertThat(result).containsExactly(title);
  }

  @Test
  void findAllWithCodes_excludesTitleWhoseExpansionCodeIsDisabled() {
    title.setExpansionCode("RUMBLE");
    when(titleRepository.findAll()).thenReturn(List.of(title));

    List<Title> result = titleService.findAll(Set.of("BASE_GAME"));

    assertThat(result).isEmpty();
  }

  @Test
  void findAll_delegatesToCodesOverloadUsingCurrentContext() {
    title.setExpansionCode("BASE_GAME");
    when(titleRepository.findAll()).thenReturn(List.of(title));
    when(expansionService.getEnabledExpansionCodes()).thenReturn(List.of("BASE_GAME"));

    List<Title> result = titleService.findAll();

    assertThat(result).containsExactly(title);
  }

  @Test
  void findAll_usesUniverseSpecificExpansionCodes() {
    when(universeContextService.getCurrentUniverse()).thenReturn(Optional.of(universe));
    when(universeSettingsService.getEnabledExpansionCodesForUniverse(universe))
        .thenReturn(Set.of("UNIVERSE_CODE"));

    Title universeTitle = new Title();
    universeTitle.setId(300L);
    universeTitle.setName("Universe Title");
    universeTitle.setExpansionCode("UNIVERSE_CODE");
    universeTitle.setIsActive(true);

    Title excludedTitle = new Title();
    excludedTitle.setId(301L);
    excludedTitle.setName("Excluded Title");
    excludedTitle.setExpansionCode("BASE_GAME");
    excludedTitle.setIsActive(true);

    when(titleRepository.findAll()).thenReturn(List.of(universeTitle, excludedTitle));

    List<Title> result = titleService.findAll();

    assertThat(result).containsExactly(universeTitle);
    verify(universeSettingsService).getEnabledExpansionCodesForUniverse(universe);
  }

  // =====================================================================
  // findReignsByChampion
  // =====================================================================

  @Test
  void findReignsByChampion_delegatesToRepository() {
    TitleReign reign = new TitleReign();
    when(titleReignRepository.findByChampionsContaining(wrestler)).thenReturn(List.of(reign));

    List<TitleReign> result = titleService.findReignsByChampion(wrestler);

    assertThat(result).containsExactly(reign);
    verify(titleReignRepository).findByChampionsContaining(wrestler);
  }

  @Test
  void findReignsByChampion_returnsEmptyListWhenNoReigns() {
    when(titleReignRepository.findByChampionsContaining(wrestler)).thenReturn(List.of());

    List<TitleReign> result = titleService.findReignsByChampion(wrestler);

    assertThat(result).isEmpty();
  }

  // =====================================================================
  // recordSuccessfulDefense
  // =====================================================================

  @Test
  void recordSuccessfulDefense_incrementsExistingCounter() {
    TitleReign reign = new TitleReign();
    reign.setConsecutiveWeeklyDefenses(2);
    when(titleReignRepository.findByTitleAndEndDateIsNull(title)).thenReturn(List.of(reign));
    when(titleReignRepository.save(any(TitleReign.class))).thenAnswer(inv -> inv.getArgument(0));

    titleService.recordSuccessfulDefense(title);

    assertThat(reign.getConsecutiveWeeklyDefenses()).isEqualTo(3);
  }

  @Test
  void recordSuccessfulDefense_handlesNullCounter() {
    TitleReign reign = new TitleReign();
    reign.setConsecutiveWeeklyDefenses(null);
    when(titleReignRepository.findByTitleAndEndDateIsNull(title)).thenReturn(List.of(reign));
    when(titleReignRepository.save(any(TitleReign.class))).thenAnswer(inv -> inv.getArgument(0));

    titleService.recordSuccessfulDefense(title);

    assertThat(reign.getConsecutiveWeeklyDefenses()).isEqualTo(1);
  }

  @Test
  void recordSuccessfulDefense_withNoActiveReign_doesNothing() {
    when(titleReignRepository.findByTitleAndEndDateIsNull(title)).thenReturn(List.of());

    titleService.recordSuccessfulDefense(title);

    verify(titleReignRepository, never()).save(any());
  }

  @Test
  void recordSuccessfulDefense_withMultipleActiveReigns_incrementsAll() {
    TitleReign reign1 = new TitleReign();
    reign1.setConsecutiveWeeklyDefenses(1);
    TitleReign reign2 = new TitleReign();
    reign2.setConsecutiveWeeklyDefenses(3);
    when(titleReignRepository.findByTitleAndEndDateIsNull(title))
        .thenReturn(List.of(reign1, reign2));
    when(titleReignRepository.save(any(TitleReign.class))).thenAnswer(inv -> inv.getArgument(0));

    titleService.recordSuccessfulDefense(title);

    assertThat(reign1.getConsecutiveWeeklyDefenses()).isEqualTo(2);
    assertThat(reign2.getConsecutiveWeeklyDefenses()).isEqualTo(4);
  }

  // =====================================================================
  // removeChallengers
  // =====================================================================

  @Test
  void removeChallengers_defeatedChallengerRemovedAndSaved() {
    // After a successful defense the challenger no longer holds #1 contender status.
    Wrestler challenger = new Wrestler();
    challenger.setId(2L);
    challenger.setName("Challenger");
    title.addChallenger(challenger);

    titleService.removeChallengers(title, List.of(challenger));

    assertThat(title.getChallengers()).isEmpty();
    verify(titleRepository).save(title);
  }

  @Test
  void removeChallengers_wrestlerNotOnList_doesNotSave() {
    Wrestler notAChallenger = new Wrestler();
    notAChallenger.setId(3L);
    notAChallenger.setName("Not A Challenger");

    titleService.removeChallengers(title, List.of(notAChallenger));

    verify(titleRepository, never()).save(any());
  }

  // =====================================================================
  // helpers
  // =====================================================================

  /**
   * Convenience wrapper to keep verify calls tidy with argument matchers that need static import.
   */
  private static <T> T eq(final T value) {
    return ArgumentMatchers.eq(value);
  }

  @Test
  void findAllUnfiltered_requiresAuthentication() {
    // beads ATW-w0bq: defense-in-depth pin — the unfiltered loader must carry the same
    // @PreAuthorize("isAuthenticated()") as every other public read in this service.
    try {
      var annotation =
          TitleService.class.getMethod("findAllUnfiltered").getAnnotation(PreAuthorize.class);
      assertNotNull(annotation, "findAllUnfiltered must be @PreAuthorize-annotated");
      assertEquals("isAuthenticated()", annotation.value());
    } catch (NoSuchMethodException e) {
      throw new AssertionError("findAllUnfiltered method not found", e);
    }
  }

  @Test
  void passiveTitleEffectsApplyHeldTitleScriptsToStartingStats() {
    Title wow = new Title();
    wow.setEffectScript("gainHitPoints(2)");
    Title extreme = new Title();
    extreme.setEffectScript("addMatchRule('No DQ')");
    when(titleRepository.findTitlesHeldByWrestler(wrestler)).thenReturn(List.of(wow, extreme));
    StartingStats stats = new StartingStats(13, 10, 0, 5);

    titleService.applyPassiveTitleEffects(wrestler, stats);

    assertEquals(15, stats.getHealth());
  }

  @Test
  void passiveTitleEffectsLeaveStatsAloneWhenNoTitleHeld() {
    when(titleRepository.findTitlesHeldByWrestler(wrestler)).thenReturn(List.of());
    StartingStats stats = new StartingStats(13, 10, 0, 5);

    titleService.applyPassiveTitleEffects(wrestler, stats);
    titleService.applyPassiveTitleEffects(null, stats);

    assertEquals(13, stats.getHealth());
  }
}
