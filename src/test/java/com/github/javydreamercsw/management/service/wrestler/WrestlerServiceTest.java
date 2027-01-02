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
package com.github.javydreamercsw.management.service.wrestler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.base.domain.wrestler.TierBoundary;
import com.github.javydreamercsw.base.domain.wrestler.TierBoundaryRepository;
import com.github.javydreamercsw.base.domain.wrestler.WrestlerTier;
import com.github.javydreamercsw.base.image.DefaultImageService;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.management.domain.campaign.AlignmentType;
import com.github.javydreamercsw.management.domain.campaign.WrestlerAlignment;
import com.github.javydreamercsw.management.domain.campaign.WrestlerAlignmentRepository;
import com.github.javydreamercsw.management.domain.injury.Injury;
import com.github.javydreamercsw.management.domain.injury.InjurySeverity;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.universe.UniverseRepository;
import com.github.javydreamercsw.management.domain.universe.UniverseWrestlerExclusionRepository;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerStateRepository;
import com.github.javydreamercsw.management.event.dto.WrestlerBumpEvent;
import com.github.javydreamercsw.management.event.dto.WrestlerBumpHealedEvent;
import com.github.javydreamercsw.management.service.expansion.ExpansionService;
import com.github.javydreamercsw.management.service.injury.InjuryService;
import com.github.javydreamercsw.management.service.legacy.LegacyService;
import com.github.javydreamercsw.management.service.ranking.TierRecalculationService;
import com.github.javydreamercsw.management.service.segment.SegmentService;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.universe.UniverseSettingsService;
import com.github.javydreamercsw.utils.DiceBag;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WrestlerServiceTest {

  @Mock private WrestlerRepository wrestlerRepository;
  @Mock private WrestlerStateRepository wrestlerStateRepository;
  @Mock private UniverseRepository universeRepository;
  @Mock private ApplicationEventPublisher eventPublisher;
  @Mock private TierBoundaryRepository tierBoundaryRepository;
  @Mock private TierRecalculationService tierRecalculationService;
  @Mock private ExpansionService expansionService;
  @Mock private InjuryService injuryService;

  @Mock private WrestlerAlignmentRepository wrestlerAlignmentRepository;

  @Mock private DefaultImageService imageService;
  @Mock private LegacyService legacyService;
  @Mock private SegmentService segmentService;
  @Mock private TitleService titleService;
  @Mock private SecurityUtils securityUtils;
  @Mock private UniverseWrestlerExclusionRepository wrestlerExclusionRepository;
  @Mock private UniverseSettingsService universeSettingsService;

  @Mock private AccountRepository accountRepository;

  @InjectMocks private WrestlerService wrestlerService;

  private Wrestler wrestler;
  private WrestlerState wrestlerState;
  private List<Wrestler> wrestlers;
  private List<WrestlerState> wrestlerStates;

  @Mock private DiceBag diceBag;

  @BeforeEach
  public void setUp() {
    when(expansionService.getEnabledExpansionCodes())
        .thenReturn(Collections.singletonList("BASE_GAME"));

    // Default: no wrestlers excluded from any universe
    lenient()
        .when(wrestlerExclusionRepository.findExcludedWrestlerIdsByUniverseId(anyLong()))
        .thenReturn(Set.of());

    Universe universe = Universe.builder().name("Default Universe").build();
    universe.setId(1L);
    lenient().when(universeRepository.findById(1L)).thenReturn(Optional.of(universe));
    // Default: all expansions enabled for the universe (test wrestlers use BASE_GAME)
    lenient()
        .when(universeSettingsService.getEnabledExpansionCodesForUniverse(any()))
        .thenReturn(Set.of("BASE_GAME"));
    lenient()
        .when(injuryService.getActiveInjuriesForWrestler(anyLong(), anyLong()))
        .thenReturn(new ArrayList<>());

    wrestler = new Wrestler();
    wrestler.setId(1L);
    wrestler.setName("Test Wrestler");
    wrestler.setGender(Gender.MALE);
    wrestler.setActive(true);
    wrestler.setExpansionCode("BASE_GAME");

    wrestlerState =
        WrestlerState.builder()
            .wrestler(wrestler)
            .universe(universe)
            .fans(0L)
            .tier(WrestlerTier.ROOKIE)
            .bumps(0)
            .physicalCondition(100)
            .build();

    lenient()
        .when(wrestlerStateRepository.findByWrestlerIdAndUniverseId(eq(1L), anyLong()))
        .thenReturn(Optional.of(wrestlerState));
    lenient()
        .when(wrestlerStateRepository.save(any(WrestlerState.class)))
        .thenReturn(wrestlerState);

    initWrestlers(universe);
  }

  @ParameterizedTest
  @CsvSource({"MINOR,true", "MODERATE,false", "SEVERE,false", "CRITICAL,false"})
  void isAvailableForBooking_onlyMinorInjuriesRemainBookable(
      InjurySeverity severity, boolean expectedAvailable) {
    Injury injury = new Injury();
    injury.setSeverity(severity);
    when(injuryService.getActiveInjuriesForWrestler(1L, 1L)).thenReturn(List.of(injury));

    assertEquals(expectedAvailable, wrestlerService.isAvailableForBooking(1L, 1L, 50));
  }

  @Test
  void isAvailableForBooking_minorInjuryStillRequiresRestThreshold() {
    WrestlerState tiredState = new WrestlerState();
    tiredState.setPhysicalCondition(40);
    when(wrestlerStateRepository.findByWrestlerIdAndUniverseId(1L, 1L))
        .thenReturn(Optional.of(tiredState));
    Injury injury = new Injury();
    injury.setSeverity(InjurySeverity.MINOR);
    when(injuryService.getActiveInjuriesForWrestler(1L, 1L)).thenReturn(List.of(injury));

    assertFalse(wrestlerService.isAvailableForBooking(1L, 1L, 50));
  }

  private void initWrestlers(final Universe universe) {
    wrestlers = new ArrayList<>();
    wrestlerStates = new ArrayList<>();

    createAndAddWrestler(
        1L,
        "Active Player",
        true,
        true,
        WrestlerTier.MAIN_EVENTER,
        1000L,
        Gender.MALE,
        universe,
        AlignmentType.FACE);
    createAndAddWrestler(
        2L,
        "Active NPC",
        true,
        false,
        WrestlerTier.MAIN_EVENTER,
        900L,
        Gender.FEMALE,
        universe,
        AlignmentType.HEEL);
    createAndAddWrestler(
        3L,
        "Inactive Player",
        false,
        true,
        WrestlerTier.MIDCARDER,
        800L,
        Gender.MALE,
        universe,
        null);
    createAndAddWrestler(
        4L,
        "Inactive NPC",
        false,
        false,
        WrestlerTier.MIDCARDER,
        700L,
        Gender.FEMALE,
        universe,
        null);
    createAndAddWrestler(
        5L,
        "Active Midcarder",
        true,
        false,
        WrestlerTier.MIDCARDER,
        600L,
        Gender.MALE,
        universe,
        AlignmentType.FACE);

    lenient()
        .when(wrestlerStateRepository.findByWrestlerIsPlayerTrueAndUniverseId(anyLong()))
        .thenAnswer(invocation -> {
          Long universeId = invocation.getArgument(0);
          return wrestlerStates.stream()
              .filter(s -> s.getUniverse().getId().equals(universeId) || universeId == 1L)
              .filter(s -> s.getWrestler().getIsPlayer())
              .toList();
        });

    lenient()
        .when(wrestlerStateRepository.findByUniverseIdAndTier(anyLong(), any(WrestlerTier.class)))
        .thenAnswer(invocation -> {
          Long universeId = invocation.getArgument(0);
          WrestlerTier tier = invocation.getArgument(1);
          return wrestlerStates.stream()
              .filter(s -> s.getUniverse().getId().equals(universeId) || universeId == 1L)
              .filter(s -> s.getTier() == tier)
              .toList();
        });
  }

  private void createAndAddWrestler(
      final Long id,
      final String name,
      final boolean active,
      final boolean isPlayer,
      final WrestlerTier tier,
      final long fans,
      final Gender gender,
      final Universe universe,
      final AlignmentType alignment) {
    Wrestler w =
        Wrestler.builder()
            .id(id)
            .name(name)
            .active(active)
            .isPlayer(isPlayer)
            .gender(gender)
            .expansionCode("BASE_GAME")
            .build();
    if (alignment != null) {
      w.setAlignment(WrestlerAlignment.builder().alignmentType(alignment).build());
    }

    WrestlerState s =
        WrestlerState.builder()
            .wrestler(w)
            .universe(universe)
            .fans(fans)
            .tier(tier)
            .bumps(0)
            .build();

    w.getWrestlerStates().add(s); // Link state to wrestler

    wrestlers.add(w);
    wrestlerStates.add(s);
    lenient()
        .when(wrestlerStateRepository.findByWrestlerIdAndUniverseId(eq(id), anyLong()))
        .thenReturn(Optional.of(s));
  }

  @Test
  void testFindAllFiltered() {
    // Given
    when(wrestlerRepository.findAllByActiveTrue())
        .thenReturn(wrestlers.stream().filter(Wrestler::getActive).toList());

    // Test 1: Filter by Alignment (FACE)
    List<Wrestler> faceWrestlers =
        wrestlerService.findAllFiltered(AlignmentType.FACE, null, 1L, (String) null, null);
    assertEquals(2, faceWrestlers.size());

    // Test 2: Filter by Gender (FEMALE)
    List<Wrestler> femaleWrestlers =
        wrestlerService.findAllFiltered(null, Gender.FEMALE, 1L, (String) null, null);
    assertEquals(1, femaleWrestlers.size());
    assertEquals("Active NPC", femaleWrestlers.get(0).getName());
  }

  @Test
  void testFindAllFiltered_excludedWrestlersAreHidden() {
    when(wrestlerRepository.findAllByActiveTrue())
        .thenReturn(wrestlers.stream().filter(Wrestler::getActive).toList());

    // Exclude wrestler with id=1 ("Active Player") from universe 1
    when(wrestlerExclusionRepository.findExcludedWrestlerIdsByUniverseId(1L))
        .thenReturn(Set.of(1L));

    List<Wrestler> result = wrestlerService.findAllFiltered(null, null, 1L, (String) null, null);

    // Active wrestlers: ids 1, 2, 5 — with id=1 excluded → 2 and 5 remain
    assertEquals(2, result.size());
    result.forEach(
        w -> assertEquals(false, w.getId().equals(1L), "Excluded wrestler must not appear"));
  }

  @Test
  void testFindAllFiltered_includedWrestlersBypassesExclusion() {
    when(wrestlerRepository.findAllByActiveTrue())
        .thenReturn(wrestlers.stream().filter(Wrestler::getActive).toList());

    // Exclude wrestler with id=1 from universe 1
    when(wrestlerExclusionRepository.findExcludedWrestlerIdsByUniverseId(1L))
        .thenReturn(Set.of(1L));

    // But force-include that same wrestler (already assigned to a segment)
    Wrestler excludedButIncluded =
        wrestlers.stream().filter(w -> w.getId().equals(1L)).findFirst().orElseThrow();
    List<Wrestler> result =
        wrestlerService.findAllFiltered(null, null, 1L, (String) null, Set.of(excludedButIncluded));

    // The excluded wrestler is force-included — all 3 active appear
    assertEquals(3, result.size());
  }

  @Test
  void testAddBump_PublishesEvent() {
    // Given
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    // When
    wrestlerService.addBump(1L, 1L);

    // Then
    verify(eventPublisher, atLeastOnce()).publishEvent(any(WrestlerBumpEvent.class));
  }

  @Test
  void performNpcRecovery_twoSuccessesWithInjury_healsInjuryNotBumps() {
    // Given — resilience dice {4,5,2} → 2 successes; active injury takes priority over bumps
    Injury injury = new Injury();
    injury.setId(77L);
    when(injuryService.getActiveInjuriesForWrestler(1L, 1L))
        .thenReturn(new ArrayList<>(List.of(injury)));
    when(diceBag.getLastRoll()).thenReturn(new int[] {4, 5, 2});

    // When
    WrestlerService.NpcRecoveryResult result = wrestlerService.performNpcRecovery(1L, 1L, diceBag);

    // Then
    verify(injuryService).healInjuryFree(77L);
    assertEquals(2, result.successes());
    assertTrue(result.injuryHealed());
    assertEquals(0, result.bumpsHealed());
  }

  @Test
  void performNpcRecovery_oneSuccess_removesOneBump() {
    // Given — single die rolls 6 → 1 success; no injuries → 1 bump removed
    when(injuryService.getActiveInjuriesForWrestler(1L, 1L)).thenReturn(new ArrayList<>());
    when(diceBag.getLastRoll()).thenReturn(new int[] {6});
    wrestlerState.setBumps(2);
    when(wrestlerStateRepository.findByWrestlerIdAndUniverseId(1L, 1L))
        .thenReturn(Optional.of(wrestlerState));
    when(wrestlerStateRepository.save(any(WrestlerState.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    // When
    WrestlerService.NpcRecoveryResult result = wrestlerService.performNpcRecovery(1L, 1L, diceBag);

    // Then
    assertEquals(1, result.successes());
    assertFalse(result.injuryHealed());
    assertEquals(1, result.bumpsHealed());
    assertEquals(1, wrestlerState.getBumps());
    verify(eventPublisher, atLeastOnce()).publishEvent(any(WrestlerBumpHealedEvent.class));
  }

  @Test
  void performNpcRecovery_twoSuccessesNoInjuries_removesTwoBumps() {
    // Given — dice {4,4,1} → 2 successes; no injuries → up to 2 bumps removed
    when(injuryService.getActiveInjuriesForWrestler(1L, 1L)).thenReturn(new ArrayList<>());
    when(diceBag.getLastRoll()).thenReturn(new int[] {4, 4, 1});
    wrestlerState.setBumps(3);
    when(wrestlerStateRepository.findByWrestlerIdAndUniverseId(1L, 1L))
        .thenReturn(Optional.of(wrestlerState));
    when(wrestlerStateRepository.save(any(WrestlerState.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    // When
    WrestlerService.NpcRecoveryResult result = wrestlerService.performNpcRecovery(1L, 1L, diceBag);

    // Then
    assertEquals(2, result.successes());
    assertEquals(2, result.bumpsHealed());
    assertEquals(1, wrestlerState.getBumps());
  }

  @Test
  void performNpcRecovery_zeroSuccesses_nothingHealed() {
    // Given — dice {1,2} → 0 successes; injury and bumps untouched
    Injury injury = new Injury();
    injury.setId(78L);
    when(injuryService.getActiveInjuriesForWrestler(1L, 1L))
        .thenReturn(new ArrayList<>(List.of(injury)));
    when(diceBag.getLastRoll()).thenReturn(new int[] {1, 2});
    wrestlerState.setBumps(2);
    when(wrestlerStateRepository.findByWrestlerIdAndUniverseId(1L, 1L))
        .thenReturn(Optional.of(wrestlerState));

    // When
    WrestlerService.NpcRecoveryResult result = wrestlerService.performNpcRecovery(1L, 1L, diceBag);

    // Then
    assertEquals(0, result.successes());
    assertFalse(result.injuryHealed());
    assertEquals(0, result.bumpsHealed());
    assertEquals(2, wrestlerState.getBumps());
    verify(injuryService, never()).healInjuryFree(anyLong());
    verify(eventPublisher, never()).publishEvent(any(WrestlerBumpHealedEvent.class));
  }

  @Test
  void performNpcRecovery_oneSuccessNoBumpsButInjury_healsNothing() {
    // Given — 1 success; bumps 0; injury needs 2+ successes → nothing heals
    Injury injury = new Injury();
    injury.setId(79L);
    when(injuryService.getActiveInjuriesForWrestler(1L, 1L))
        .thenReturn(new ArrayList<>(List.of(injury)));
    when(diceBag.getLastRoll()).thenReturn(new int[] {5});
    wrestlerState.setBumps(0);
    when(wrestlerStateRepository.findByWrestlerIdAndUniverseId(1L, 1L))
        .thenReturn(Optional.of(wrestlerState));

    // When
    WrestlerService.NpcRecoveryResult result = wrestlerService.performNpcRecovery(1L, 1L, diceBag);

    // Then
    assertEquals(1, result.successes());
    assertFalse(result.injuryHealed());
    assertEquals(0, result.bumpsHealed());
    verify(injuryService, never()).healInjuryFree(anyLong());
  }

  @Test
  void testRecalibrateFanCounts() {
    // Given
    WrestlerTier tier = WrestlerTier.CONTENDER;
    wrestlerState.setTier(tier);
    wrestlerState.setFans(500_000L);

    TierBoundary boundary = new TierBoundary();
    boundary.setTier(tier);
    boundary.setMinFans(40000L);
    boundary.setGender(Gender.MALE);

    when(wrestlerRepository.findAll()).thenReturn(Collections.singletonList(wrestler));
    when(tierBoundaryRepository.findAll()).thenReturn(Collections.singletonList(boundary));
    when(wrestlerStateRepository.findByWrestlerIdAndUniverseId(anyLong(), eq(1L)))
        .thenReturn(Optional.of(wrestlerState));

    // When
    wrestlerService.recalibrateFanCounts(1L);

    // Then
    assertEquals(40000L, wrestlerState.getFans());
    verify(wrestlerStateRepository).save(wrestlerState);
  }

  @Test
  void testGetPlayerWrestlers() {
    // Given
    when(wrestlerRepository.findAll()).thenReturn(wrestlers);

    // When
    List<Wrestler> result = wrestlerService.getPlayerWrestlers(1L);

    // Then
    assertEquals(2, result.size());
    assertEquals("Active Player", result.get(0).getName());
    assertEquals("Inactive Player", result.get(1).getName());
  }

  @Test
  void testGetWrestlersByTier() {
    // Given
    when(wrestlerRepository.findAll()).thenReturn(wrestlers);
    // Stub getOrCreateState logic (which uses findByWrestlerIdAndUniverseId)
    when(wrestlerStateRepository.findByWrestlerIdAndUniverseId(anyLong(), eq(1L)))
        .thenAnswer(invocation -> {
          Long id = invocation.getArgument(0);
          WrestlerState s = new WrestlerState();
          s.setTier(id <= 2 ? WrestlerTier.MAIN_EVENTER : WrestlerTier.ROOKIE);
          return Optional.of(s);
        });

    // When
    List<Wrestler> result = wrestlerService.getWrestlersByTier(WrestlerTier.MAIN_EVENTER, 1L);

    // Then
    assertEquals(2, result.size());
  }

  @Test
  void searchWrestlersDelegatesToRepository() {
    Pageable pageable = PageRequest.of(0, 10);
    wrestlerService.searchWrestlers("rey", pageable);
    verify(wrestlerRepository).findByNameContainingIgnoreCase("rey", pageable);
  }

  @Test
  void findPageFilteredWithSearchTermBuildsLikePredicate() {
    Pageable pageable = PageRequest.of(0, 10);
    Page<Wrestler> expected = Page.empty();
    when(wrestlerRepository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(expected);

    Page<Wrestler> result =
        wrestlerService.findPageFiltered(List.of("BASE_GAME"), null, "rey", pageable);

    assertEquals(expected, result);
    verify(wrestlerRepository).findAll(any(Specification.class), any(Pageable.class));
  }

  @Test
  void findPageFilteredWithExcludedIdsBuildsNotInPredicate() {
    Pageable pageable = PageRequest.of(0, 10);
    when(wrestlerRepository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(Page.empty());

    wrestlerService.findPageFiltered(null, Set.of(5L, 7L), null, pageable);

    verify(wrestlerRepository).findAll(any(Specification.class), any(Pageable.class));
  }

  @Test
  void countFilteredUsesSameSpecification() {
    when(wrestlerRepository.count(any(Specification.class))).thenReturn(3L);

    long count = wrestlerService.countFiltered(List.of("BASE_GAME"), null, null);

    assertEquals(3L, count);
    verify(wrestlerRepository).count(any(Specification.class));
  }

  @Test
  void findPageFilteredThreeArgOverloadDefaultsToNullSearch() {
    Pageable pageable = PageRequest.of(0, 10);
    when(wrestlerRepository.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(Page.empty());

    wrestlerService.findPageFiltered(List.of("BASE_GAME"), null, pageable);

    verify(wrestlerRepository).findAll(any(Specification.class), any(Pageable.class));
  }

  @Test
  void countFilteredThreeArgOverloadDefaultsToNullSearch() {
    when(wrestlerRepository.count(any(Specification.class))).thenReturn(7L);

    long count = wrestlerService.countFiltered(List.of("BASE_GAME"), Set.of(9L));

    assertEquals(7L, count);
    verify(wrestlerRepository).count(any(Specification.class));
  }

  @Test
  void countFilteredWithSearchTermBuildsLikePredicate() {
    when(wrestlerRepository.count(any(Specification.class))).thenReturn(2L);

    long count = wrestlerService.countFiltered(List.of("BASE_GAME"), null, "rey");

    assertEquals(2L, count);
    verify(wrestlerRepository).count(any(Specification.class));
  }

  @Test
  void setAccountForWrestler_reassignment_sweepsOldAccountPointer() {
    // Wrestler 1 currently belongs to account 2, which still lists it as its active wrestler.
    Account previousOwner = new Account("oldOwner", "$2a$10$encodedPassword", "old@test.com");
    previousOwner.setId(2L);
    previousOwner.setActiveWrestlerId(1L);
    Account newOwner = new Account("newOwner", "$2a$10$encodedPassword", "new@test.com");
    newOwner.setId(3L);
    wrestler.setAccount(previousOwner);
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(accountRepository.findById(2L)).thenReturn(Optional.of(previousOwner));
    when(accountRepository.findById(3L)).thenReturn(Optional.of(newOwner));

    wrestlerService.setAccountForWrestler(1L, 3L);

    // The old account's pointer is swept; the wrestler now belongs to the new owner.
    assertNull(previousOwner.getActiveWrestlerId());
    verify(accountRepository).save(previousOwner);
    assertEquals(newOwner, wrestler.getAccount());
    verify(wrestlerRepository).save(wrestler);
  }

  @Test
  void setAccountForWrestler_firstAssignment_noSweep() {
    // Wrestler has no account yet — just set the back-link, no old account to clear.
    Account newOwner = new Account("newOwner", "$2a$10$encodedPassword", "new@test.com");
    newOwner.setId(3L);
    wrestler.setAccount(null);
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));
    when(accountRepository.findById(3L)).thenReturn(Optional.of(newOwner));

    wrestlerService.setAccountForWrestler(1L, 3L);

    verify(accountRepository, never()).save(any(Account.class));
    assertEquals(newOwner, wrestler.getAccount());
  }

  @Test
  void setAccountForWrestler_nullAccountId_unlinksAndSweepsOldPointer() {
    // Unassigning (accountId = null) clears the back-link AND the old account's stale
    // active pointer — the invariant is the same as a reassignment.
    Account oldOwner = new Account("oldOwner", "$2a$10$encodedPassword", "old@test.com");
    oldOwner.setId(2L);
    oldOwner.setActiveWrestlerId(1L);
    wrestler.setAccount(oldOwner);
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(wrestler));

    wrestlerService.setAccountForWrestler(1L, null);

    assertNull(wrestler.getAccount());
    assertNull(oldOwner.getActiveWrestlerId());
    verify(accountRepository).save(oldOwner);
  }

  @Test
  void isHeel_returnsTrue_whenHeelAlignmentRowExists() {
    when(wrestlerAlignmentRepository.existsByWrestlerAndAlignmentTypeAndCampaignIsNull(
            wrestler, AlignmentType.HEEL))
        .thenReturn(true);
    assertTrue(wrestlerService.isHeel(wrestler));
  }

  @Test
  void isHeel_returnsFalse_whenNoHeelAlignmentRow() {
    when(wrestlerAlignmentRepository.existsByWrestlerAndAlignmentTypeAndCampaignIsNull(
            wrestler, AlignmentType.HEEL))
        .thenReturn(false);
    assertFalse(wrestlerService.isHeel(wrestler));
  }

  @Test
  void isHeel_returnsTrue_whenHasBothHeelAndNeutralRows() {
    // Regression: duplicate global alignment rows (HEEL + NEUTRAL, both campaign_id=NULL).
    // getAlignment().findFirst() was nondeterministic on LinkedHashSet and could return NEUTRAL
    // before HEEL. existsByWrestler...CampaignIsNull returns true if ANY HEEL row exists.
    when(wrestlerAlignmentRepository.existsByWrestlerAndAlignmentTypeAndCampaignIsNull(
            wrestler, AlignmentType.HEEL))
        .thenReturn(true);
    assertTrue(
        wrestlerService.isHeel(wrestler),
        "wrestler with both HEEL and NEUTRAL alignment rows must be treated as a heel");
  }
}
