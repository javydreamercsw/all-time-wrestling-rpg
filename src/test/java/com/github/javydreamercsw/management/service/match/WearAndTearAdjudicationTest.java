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
package com.github.javydreamercsw.management.service.match;

import static org.mockito.Mockito.*;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.management.domain.league.LeagueRepository;
import com.github.javydreamercsw.management.domain.league.LeagueRosterRepository;
import com.github.javydreamercsw.management.domain.league.MatchFulfillmentRepository;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentParticipant;
import com.github.javydreamercsw.management.domain.show.segment.rule.BumpAddition;
import com.github.javydreamercsw.management.domain.show.segment.rule.BumpSource;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.campaign.WrestlerStatusService;
import com.github.javydreamercsw.management.service.faction.FactionService;
import com.github.javydreamercsw.management.service.feud.FeudResolutionService;
import com.github.javydreamercsw.management.service.feud.MultiWrestlerFeudService;
import com.github.javydreamercsw.management.service.legacy.LegacyService;
import com.github.javydreamercsw.management.service.relationship.WrestlerRelationshipService;
import com.github.javydreamercsw.management.service.ringside.RingsideActionService;
import com.github.javydreamercsw.management.service.ringside.RingsideAiService;
import com.github.javydreamercsw.management.service.rivalry.RivalryService;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.world.ArenaService;
import com.github.javydreamercsw.management.service.world.LocationService;
import com.github.javydreamercsw.management.service.wrestler.RetirementService;
import com.github.javydreamercsw.management.service.wrestler.StartingStatsService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WearAndTearAdjudicationTest {

  @Mock private RivalryService rivalryService;
  @Mock private WrestlerService wrestlerService;
  @Mock private FeudResolutionService feudResolutionService;
  @Mock private MultiWrestlerFeudService feudService;
  @Mock private Random random;
  @Mock private Segment segment;
  @Mock private Wrestler wrestler;
  @Mock private WrestlerState wrestlerState;
  @Mock private SegmentType segmentType;
  @Mock private Show show;
  @Mock private TitleService titleService;
  @Mock private MatchFulfillmentRepository matchFulfillmentRepository;
  @Mock private LeagueRepository leagueRepository;
  @Mock private RetirementService retirementService;
  @Mock private Universe universe;
  @Mock private LeagueRosterRepository leagueRosterRepository;
  @Mock private LegacyService legacyService;
  @Mock private FactionService factionService;
  @Mock private RingsideActionService ringsideActionService;
  @Mock private RingsideAiService ringsideAiService;
  @Mock private GameSettingService gameSettingService;
  @Mock private WrestlerRelationshipService relationshipService;
  @Mock private WrestlerStatusService wrestlerStatusService;
  @Mock private LocationService locationService;
  @Mock private ArenaService arenaService;
  @Mock private UniverseContextService universeContextService;

  private SegmentAdjudicationService segmentAdjudicationService;

  @BeforeEach
  public void setUp() {
    segmentAdjudicationService =
        new SegmentAdjudicationService(
            new SegmentAdjudicationService.Dependencies(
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

    when(universe.getId()).thenReturn(1L);
    when(show.getUniverse()).thenReturn(universe);
    when(gameSettingService.isWearAndTearEnabled()).thenReturn(true);
    when(wrestler.getId()).thenReturn(1L);
    when(wrestlerService.getOrCreateState(eq(1L), anyLong())).thenReturn(wrestlerState);
    when(wrestlerState.getPhysicalCondition()).thenReturn(100);
    when(segment.getWrestlers()).thenReturn(List.of(wrestler));
    when(segment.getWinners()).thenReturn(List.of(wrestler));
    when(segment.getSegmentType()).thenReturn(segmentType);
    when(segmentType.getName()).thenReturn("One on One");
    when(segmentType.getCode()).thenReturn(WellKnownSegmentType.ONE_ON_ONE.getCode());
    when(segment.getShow()).thenReturn(show);
    when(show.isPremiumLiveEvent()).thenReturn(false);
    when(matchFulfillmentRepository.findBySegment(segment)).thenReturn(Optional.empty());
    when(segment.getSegmentRules()).thenReturn(Set.of());
  }

  @Test
  void testApplyWearAndTear_StandardMatch() {
    when(random.nextInt(3)).thenReturn(1); // baseLoss = 1 + 1 = 2
    when(segment.isMainEvent()).thenReturn(false);

    segmentAdjudicationService.adjudicateMatch(segment);

    verify(wrestlerState).setPhysicalCondition(98);
    verify(retirementService).checkRetirement(eq(wrestler), anyLong());
  }

  @Test
  void testApplyWearAndTear_ExtremeMainEvent() {
    when(random.nextInt(3)).thenReturn(2); // baseLoss = 1 + 2 = 3
    when(segment.isMainEvent()).thenReturn(true); // +1

    SegmentRule extremeRule = mock(SegmentRule.class);
    when(extremeRule.getName()).thenReturn("Extreme");
    when(extremeRule.getBumpAddition()).thenReturn(BumpAddition.NONE);
    when(segment.getSegmentRules()).thenReturn(Set.of(extremeRule)); // x2

    // (3 * 2) + 1 = 7
    segmentAdjudicationService.adjudicateMatch(segment);

    verify(wrestlerState).setPhysicalCondition(93);
  }

  @Test
  void testApplyWearAndTear_PromoSkips() {
    when(segmentType.getName()).thenReturn("Promo");
    when(segmentType.getCode()).thenReturn(WellKnownSegmentType.PROMO.getCode());

    segmentAdjudicationService.adjudicateMatch(segment);

    verify(wrestlerState, never()).setPhysicalCondition(anyInt());
  }

  @Test
  void testApplyWearAndTear_ConditionBumpRollFires() {
    // condition=50 → newCondition=48 after baseLoss=2 → bumpChance=27
    when(wrestlerState.getPhysicalCondition()).thenReturn(50);
    when(random.nextInt(3)).thenReturn(1); // baseLoss = 2
    when(random.nextInt(100)).thenReturn(10); // 10 < 27, roll succeeds
    when(segment.isMainEvent()).thenReturn(false);

    segmentAdjudicationService.adjudicateMatch(segment);

    verify(wrestlerService).addBump(eq(1L), anyLong(), eq(BumpSource.WEAR_AND_TEAR));
  }

  @Test
  void testApplyWearAndTear_ConditionBumpRollMisses() {
    // condition=50 → newCondition=48 → bumpChance=27
    when(wrestlerState.getPhysicalCondition()).thenReturn(50);
    when(random.nextInt(3)).thenReturn(1); // baseLoss = 2
    when(random.nextInt(100)).thenReturn(30); // 30 >= 27, roll misses
    when(segment.isMainEvent()).thenReturn(false);

    segmentAdjudicationService.adjudicateMatch(segment);

    verify(wrestlerService, never()).addBump(anyLong(), anyLong(), any());
  }

  @Test
  void testApplyWearAndTear_NoRollAbove75() {
    // condition=80 → newCondition=78 → bumpChance=0
    when(wrestlerState.getPhysicalCondition()).thenReturn(80);
    when(random.nextInt(3)).thenReturn(1); // baseLoss = 2
    when(segment.isMainEvent()).thenReturn(false);

    segmentAdjudicationService.adjudicateMatch(segment);

    verify(wrestlerService, never()).addBump(anyLong(), anyLong(), any());
  }

  @Test
  void testReportedHealthLossUsesResolvedStartingHealth() {
    // A champion with a +2 title bonus starts at 15; ending at 10 is a 33% loss (-> 3 points),
    // where the raw 13 would have given 23% (-> 2 points).
    StartingStatsService startingStatsService = mock(StartingStatsService.class);
    when(startingStatsService.resolve(wrestler)).thenReturn(new StartingStats(15, 10, 0, 5));
    segmentAdjudicationService.setStartingStatsService(startingStatsService);
    when(wrestler.getAccount()).thenReturn(mock(Account.class));
    SegmentParticipant participant = mock(SegmentParticipant.class);
    when(participant.getWrestler()).thenReturn(wrestler);
    when(participant.getFinalHealth()).thenReturn(10);
    when(segment.getParticipants()).thenReturn(Set.of(participant));
    when(segment.isMainEvent()).thenReturn(false);

    segmentAdjudicationService.adjudicateMatch(segment);

    verify(wrestlerState).setPhysicalCondition(97);
  }
}
