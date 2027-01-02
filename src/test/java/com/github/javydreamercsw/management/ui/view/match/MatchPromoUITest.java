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
package com.github.javydreamercsw.management.ui.view.match;

import static com.github.mvysny.kaributesting.v10.LocatorJ._assertOne;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.ai.SegmentNarrationServiceFactory;
import com.github.javydreamercsw.base.audio.EntranceAnnouncerService;
import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.security.CustomUserDetails;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.base.ui.service.NotificationService;
import com.github.javydreamercsw.management.domain.campaign.Campaign;
import com.github.javydreamercsw.management.domain.campaign.CampaignRepository;
import com.github.javydreamercsw.management.domain.campaign.CampaignState;
import com.github.javydreamercsw.management.domain.commentator.CommentaryTeamRepository;
import com.github.javydreamercsw.management.domain.league.MatchFulfillmentRepository;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.title.TitleReignRepository;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerAbilityRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.service.GameClock;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.ai.AiOnboardingService;
import com.github.javydreamercsw.management.service.campaign.CampaignService;
import com.github.javydreamercsw.management.service.expansion.ExpansionService;
import com.github.javydreamercsw.management.service.injury.InjuryService;
import com.github.javydreamercsw.management.service.league.MatchFulfillmentService;
import com.github.javydreamercsw.management.service.match.SegmentAdjudicationService;
import com.github.javydreamercsw.management.service.npc.NpcService;
import com.github.javydreamercsw.management.service.ringside.RingsideActionDataService;
import com.github.javydreamercsw.management.service.ringside.RingsideActionService;
import com.github.javydreamercsw.management.service.ringside.RingsideAiService;
import com.github.javydreamercsw.management.service.segment.NarrationParserService;
import com.github.javydreamercsw.management.service.segment.PromoService;
import com.github.javydreamercsw.management.service.segment.SegmentService;
import com.github.javydreamercsw.management.service.team.TeamService;
import com.github.javydreamercsw.management.service.title.TitleScriptService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.wrestler.AbilityReminderTextService;
import com.github.javydreamercsw.management.service.wrestler.StartingStatsService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerFacade;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerStatsService;
import com.github.javydreamercsw.management.ui.ViewContext;
import com.github.javydreamercsw.management.ui.view.AbstractViewTest;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.RouteParameters;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MatchPromoUITest extends AbstractViewTest {

  @Mock private SegmentService segmentService;
  @Mock private WrestlerService wrestlerService;
  @Mock private WrestlerStatsService wrestlerStatsService;
  @Mock private SecurityUtils securityUtils;
  @Mock private CampaignService campaignService;
  @Mock private CampaignRepository campaignRepository;
  @Mock private SegmentNarrationServiceFactory narrationServiceFactory;
  @Mock private NpcService npcService;
  @Mock private SegmentAdjudicationService segmentAdjudicationService;
  @Mock private MatchFulfillmentRepository matchFulfillmentRepository;
  @Mock private MatchFulfillmentService matchFulfillmentService;
  @Mock private PromoService promoService;
  @Mock private CommentaryTeamRepository commentaryTeamRepository;
  @Mock private NarrationParserService narrationParserService;
  @Mock private InjuryService injuryService;

  @Mock private UniverseContextService universeContextService;

  @Mock private RingsideActionService ringsideActionService;

  @Mock private RingsideAiService ringsideAiService;

  @Mock private RingsideActionDataService ringsideActionDataService;
  @Mock private TeamService teamService;
  @Mock private NotificationService notificationService;

  @Mock private TitleScriptService titleScriptService;
  @Mock private StartingStatsService startingStatsService;
  @Mock private WrestlerFacade wrestlerFacade;
  @Mock private WrestlerAbilityRepository wrestlerAbilityRepository;
  @Mock private AbilityReminderTextService abilityReminderTextService;

  private MatchView matchView;

  @BeforeEach
  public void setup() {
    lenient().when(wrestlerFacade.getStartingStatsService()).thenReturn(startingStatsService);
    lenient()
        .when(startingStatsService.resolve(any()))
        .thenAnswer(inv -> {
          Wrestler w = inv.getArgument(0);
          return new StartingStats(
              w.getStartingHealth() == null ? 0 : w.getStartingHealth(), 0, 0, 0);
        });
    lenient().when(universeContextService.getCurrentUniverseId()).thenReturn(1L);

    matchView =
        new MatchView(
            segmentService,
            wrestlerService,
            wrestlerStatsService,
            injuryService,
            universeContextService,
            securityUtils,
            campaignService,
            campaignRepository,
            narrationServiceFactory,
            mock(TitleReignRepository.class),
            npcService,
            segmentAdjudicationService,
            matchFulfillmentRepository,
            matchFulfillmentService,
            promoService,
            commentaryTeamRepository,
            narrationParserService,
            ringsideActionService,
            ringsideAiService,
            ringsideActionDataService,
            titleScriptService,
            wrestlerFacade,
            notificationService,
            new ViewContext(
                notificationService,
                securityUtils,
                mock(EntranceAnnouncerService.class),
                universeContextService,
                mock(ExpansionService.class),
                mock(GameSettingService.class),
                mock(GameClock.class),
                mock(AiOnboardingService.class)));
    ReflectionTestUtils.setField(matchView, "wrestlerAbilityRepository", wrestlerAbilityRepository);
    ReflectionTestUtils.setField(
        matchView, "abilityReminderTextService", abilityReminderTextService);
    lenient().when(wrestlerAbilityRepository.findByWrestlerId(anyLong())).thenReturn(List.of());
  }

  @Test
  void testPromoOptionsDisplayedForParticipatingPlayer() {
    // 1. Setup Segment
    Segment segment = new Segment();
    segment.setId(1L);
    Show show = new Show();
    show.setName("Test Show");
    segment.setShow(show);
    SegmentType promoType = new SegmentType();
    promoType.setName("Promo");
    promoType.setCode(WellKnownSegmentType.PROMO.getCode());
    segment.setSegmentType(promoType);

    // 2. Setup User and Wrestler
    Account account = new Account();
    account.setId(100L);

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(1L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(account);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    Wrestler opponent = new Wrestler();
    opponent.setId(2L);
    opponent.setName("Opponent");
    opponent
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(opponent).universe(universe).build());

    segment.addParticipant(playerWrestler);
    segment.addParticipant(opponent);

    // 3. Setup Campaign and State
    Campaign campaign = new Campaign();
    campaign.setId(50L);
    campaign.setWrestler(playerWrestler);

    CampaignState state = new CampaignState();
    state.setCurrentMatch(segment);
    campaign.setState(state);

    // 4. Mock Security and Repositories
    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(100L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);

    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));
    when(wrestlerService.findByIdWithDetails(1L)).thenReturn(Optional.of(playerWrestler));
    when(wrestlerService.getOrCreateState(anyLong(), eq(1L)))
        .thenAnswer(invocation -> {
          Long wrestlerId = invocation.getArgument(0);
          if (wrestlerId == 1L) {
            return playerWrestler.getState(1L).orElseThrow();
          }
          if (wrestlerId == 2L) {
            return opponent.getState(1L).orElseThrow();
          }
          throw new RuntimeException("Unexpected wrestler ID: " + wrestlerId);
        });
    when(campaignRepository.findActiveByWrestler(playerWrestler)).thenReturn(Optional.of(campaign));
    when(matchFulfillmentRepository.findBySegment(segment)).thenReturn(Optional.empty());
    // 5. Navigate to View
    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    // 6. Verify Buttons
    _assertOne(Button.class, spec -> spec.withId("ai-generate-narration-button"));
    _assertOne(Button.class, spec -> spec.withId("go-smart-promo-hooks-button"));
    _assertOne(Button.class, spec -> spec.withId("go-interactive-promo-button"));

    Button autoGenBtn = _get(Button.class, spec -> spec.withId("ai-generate-narration-button"));
    Assertions.assertEquals("Auto-Generate Promo (AI)", autoGenBtn.getText());
  }

  @Test
  void testPromoOptionsDisplayedForPlayerWithoutCampaign() {
    // 1. Setup Segment
    Segment segment = new Segment();
    segment.setId(2L);
    Show show = new Show();
    show.setName("League Show");
    segment.setShow(show);
    SegmentType promoType = new SegmentType();
    promoType.setName("Promo");
    promoType.setCode(WellKnownSegmentType.PROMO.getCode());
    segment.setSegmentType(promoType);

    // 2. Setup User and Wrestler
    Account account = new Account();
    account.setId(101L);

    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(3L);
    playerWrestler.setName("League Player");
    playerWrestler.setAccount(account);
    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    segment.addParticipant(playerWrestler);

    // 4. Mock Security and Repositories
    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(101L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);

    when(segmentService.findByIdWithDetails(2L)).thenReturn(Optional.of(segment));
    when(wrestlerService.findByIdWithDetails(3L)).thenReturn(Optional.of(playerWrestler));
    when(wrestlerService.getOrCreateState(anyLong(), eq(1L)))
        .thenAnswer(invocation -> {
          Long wrestlerId = invocation.getArgument(0);
          if (wrestlerId == 3L) {
            return playerWrestler.getState(1L).orElseThrow();
          }
          throw new RuntimeException("Unexpected wrestler ID: " + wrestlerId);
        });
    // No campaign
    lenient()
        .when(campaignRepository.findActiveByWrestler(playerWrestler))
        .thenReturn(Optional.empty());
    lenient().when(matchFulfillmentRepository.findBySegment(segment)).thenReturn(Optional.empty());

    // 5. Navigate to View
    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "2"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    // 6. Verify Buttons still visible
    _assertOne(Button.class, spec -> spec.withId("go-smart-promo-hooks-button"));
    _assertOne(Button.class, spec -> spec.withId("go-interactive-promo-button"));
  }
}
