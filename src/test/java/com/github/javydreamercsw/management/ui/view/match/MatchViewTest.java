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

import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._find;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.ai.SegmentNarrationServiceFactory;
import com.github.javydreamercsw.base.ai.service.AiSettingsService;
import com.github.javydreamercsw.base.audio.EntranceAnnouncerService;
import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.base.security.CustomUserDetails;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.base.ui.service.NotificationService;
import com.github.javydreamercsw.management.domain.campaign.Campaign;
import com.github.javydreamercsw.management.domain.campaign.CampaignRepository;
import com.github.javydreamercsw.management.domain.campaign.CampaignState;
import com.github.javydreamercsw.management.domain.campaign.CampaignStatus;
import com.github.javydreamercsw.management.domain.card.Card;
import com.github.javydreamercsw.management.domain.commentator.CommentaryTeamRepository;
import com.github.javydreamercsw.management.domain.deck.Deck;
import com.github.javydreamercsw.management.domain.deck.DeckCard;
import com.github.javydreamercsw.management.domain.league.MatchFulfillmentRepository;
import com.github.javydreamercsw.management.domain.npc.Npc;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentParticipant;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.title.TitleOpportunity;
import com.github.javydreamercsw.management.domain.title.TitleReignRepository;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerAbilityRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.service.GameClock;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.ai.AiOnboardingService;
import com.github.javydreamercsw.management.service.campaign.CampaignEncounterService;
import com.github.javydreamercsw.management.service.campaign.CampaignService;
import com.github.javydreamercsw.management.service.deck.DeckService;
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
import com.github.javydreamercsw.management.service.title.TitleOpportunityService;
import com.github.javydreamercsw.management.service.title.TitleScriptService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.wrestler.AbilityReminderTextService;
import com.github.javydreamercsw.management.service.wrestler.StartingStatsService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerFacade;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerStatsService;
import com.github.javydreamercsw.management.ui.ViewContext;
import com.github.javydreamercsw.management.ui.component.entrance.EntranceOverlayComponent;
import com.github.javydreamercsw.management.ui.view.AbstractViewTest;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.RouteParameters;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MatchViewTest extends AbstractViewTest {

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

  @Mock private RingsideActionService ringsideActionService;
  @Mock private RingsideAiService ringsideAiService;
  @Mock private RingsideActionDataService ringsideActionDataService;
  @Mock private TeamService teamService;
  @Mock private NotificationService notificationService;
  @Mock private TitleScriptService titleScriptService;
  @Mock private StartingStatsService startingStatsService;
  @Mock private WrestlerFacade wrestlerFacade;
  @Mock private InjuryService injuryService;
  @Mock private GameClock gameClock;

  @Mock private UniverseContextService universeContextService;
  @Mock private CampaignEncounterService campaignEncounterService;
  @Mock private DeckService deckService;
  @Mock private WrestlerAbilityRepository wrestlerAbilityRepository;
  @Mock private AbilityReminderTextService abilityReminderTextService;
  @Mock private AiSettingsService aiSettingsService;

  private MatchView matchView;

  private ViewContext viewContext() {
    AiOnboardingService aiOnboardingService = mock(AiOnboardingService.class);
    lenient()
        .when(aiOnboardingService.evaluateGate())
        .thenReturn(AiOnboardingService.GateState.CAN_CONFIGURE);
    return new ViewContext(
        notificationService,
        securityUtils,
        mock(EntranceAnnouncerService.class),
        universeContextService,
        mock(ExpansionService.class),
        mock(GameSettingService.class),
        gameClock,
        aiOnboardingService);
  }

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
    lenient().when(gameClock.gameToday()).thenReturn(LocalDate.of(2026, 10, 8));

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
            viewContext());
    ReflectionTestUtils.setField(matchView, "campaignEncounterService", campaignEncounterService);
    ReflectionTestUtils.setField(matchView, "deckService", deckService);
    ReflectionTestUtils.setField(matchView, "wrestlerAbilityRepository", wrestlerAbilityRepository);
    ReflectionTestUtils.setField(
        matchView, "abilityReminderTextService", abilityReminderTextService);
    ReflectionTestUtils.setField(matchView, "aiSettingsService", aiSettingsService);
    lenient().when(aiSettingsService.isEntranceOverlayEnabled()).thenReturn(false);
    lenient().when(wrestlerAbilityRepository.findByWrestlerId(any())).thenReturn(List.of());
    lenient()
        .when(campaignEncounterService.getCurrentChoiceBonusConditions(ArgumentMatchers.any()))
        .thenReturn(List.of());
    lenient()
        .when(deckService.findByWrestlerWithCards(ArgumentMatchers.any()))
        .thenReturn(List.of());
  }

  @Test
  void testSaveNarrationAndWinners() {
    Segment segment = new Segment();
    segment.setId(1L);
    segment.setNarration("Initial narration");
    Show show = new Show();
    show.setName("Test Show");
    segment.setShow(show);
    SegmentType segmentType = new SegmentType();
    segmentType.setName("Test Match");
    segment.setSegmentType(segmentType);

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Wrestler wrestler1 = new Wrestler();
    wrestler1.setName("Test Wrestler 1");
    wrestler1.setId(1L);
    wrestler1
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(wrestler1).universe(universe).build());

    Wrestler wrestler2 = new Wrestler();
    wrestler2.setName("Test Wrestler 2");
    wrestler2.setId(2L);
    wrestler2
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(wrestler2).universe(universe).build());
    SegmentParticipant participant1 = new SegmentParticipant();
    participant1.setSegment(segment);
    participant1.setWrestler(wrestler1);
    participant1.setIsWinner(false);
    segment.getParticipants().add(participant1);

    SegmentParticipant participant2 = new SegmentParticipant();
    participant2.setSegment(segment);
    participant2.setWrestler(wrestler2);
    participant2.setIsWinner(false);
    segment.getParticipants().add(participant2);

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isBooker()).thenReturn(true);
    when(userDetails.getWrestler()).thenReturn(wrestler1);
    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));
    lenient().when(wrestlerService.findById(1L)).thenReturn(Optional.of(wrestler1));
    lenient().when(wrestlerService.findById(2L)).thenReturn(Optional.of(wrestler2));
    when(wrestlerService.findByIdWithDetails(1L)).thenReturn(Optional.of(wrestler1));
    when(wrestlerService.findByIdWithDetails(2L)).thenReturn(Optional.of(wrestler2));
    lenient()
        .when(wrestlerService.getOrCreateState(anyLong(), eq(1L)))
        .thenAnswer(invocation -> {
          Long wrestlerId = invocation.getArgument(0);
          return (wrestlerId == 1L ? wrestler1 : wrestler2).getState(1L).orElseThrow();
        });

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event); // Simulate navigation

    TextArea narrationArea = _get(TextArea.class, spec -> spec.withId("narration-area"));
    assertEquals("Initial narration", narrationArea.getValue());

    narrationArea.setValue("Updated narration");

    _click(_get(Button.class, spec -> spec.withId("save-narration-button")));

    assertEquals("Updated narration", segment.getNarration());
    // 2.13.0 review fix: hand-typed narration is final — adjudication must not
    // overwrite it, so the save marks the segment as narrated.
    assertTrue(
        segment.isNarrationGenerated(), "saving hand-typed narration must set narrationGenerated");

    MultiSelectComboBox<Wrestler> winnersComboBox =
        _get(MultiSelectComboBox.class, spec -> spec.withId("winners-combobox"));
    assertEquals(2, winnersComboBox.getDataProvider().size(new Query<>()));

    winnersComboBox.setValue(new HashSet<>(List.of(wrestler1)));

    _click(_get(Button.class, spec -> spec.withId("save-winners-button")));

    assertEquals(1, segment.getWinners().size());
    assertEquals(wrestler1, segment.getWinners().get(0));
  }

  @Test
  void bookedDraw_disablesResultEntry() {
    // 2.13.0 (ATW-ktta): a booked DRAW/NO_CONTEST is authoritative — the result radio,
    // winners combo, and save button must all be disabled so nobody re-enters a result.
    Segment segment = new Segment();
    segment.setId(1L);
    segment.declareResult(SegmentResult.DRAW);
    Show show = new Show();
    show.setName("Test Show");
    segment.setShow(show);
    SegmentType segmentType = new SegmentType();
    segmentType.setName("Test Match");
    segment.setSegmentType(segmentType);

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Wrestler wrestler1 = new Wrestler();
    wrestler1.setName("Test Wrestler 1");
    wrestler1.setId(1L);
    wrestler1
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(wrestler1).universe(universe).build());

    SegmentParticipant participant1 = new SegmentParticipant();
    participant1.setSegment(segment);
    participant1.setWrestler(wrestler1);
    participant1.setIsWinner(false);
    segment.getParticipants().add(participant1);

    when(securityUtils.isBooker()).thenReturn(true);
    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));
    lenient().when(wrestlerService.findById(1L)).thenReturn(Optional.of(wrestler1));
    lenient()
        .when(wrestlerService.getOrCreateState(anyLong(), eq(1L)))
        .thenReturn(wrestler1.getState(1L).orElseThrow());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    RadioButtonGroup<SegmentResult> resultRadio =
        _get(RadioButtonGroup.class, spec -> spec.withId("match-result-radio"));
    assertTrue(
        resultRadio.getValue() == SegmentResult.DRAW, "result radio must show the booked DRAW");
    assertFalse(resultRadio.isEnabled(), "booked result radio must be disabled");
    MultiSelectComboBox<Wrestler> winnersComboBox =
        _get(MultiSelectComboBox.class, spec -> spec.withId("winners-combobox"));
    assertFalse(winnersComboBox.isEnabled(), "winners combo must be disabled for booked DRAW");
    Button saveButton = _get(Button.class, spec -> spec.withId("save-winners-button"));
    assertFalse(saveButton.isEnabled(), "save button must be disabled for booked DRAW");
  }

  @Test
  void resultRadioChange_togglesWinnersComboEnabledState() {
    // 2.13.0 (coverage gap): picking Draw/No Contest must disable and clear the
    // winners combo; switching back to Winners re-enables it.
    Segment segment = new Segment();
    segment.setId(1L);
    Show show = new Show();
    show.setName("Test Show");
    segment.setShow(show);
    SegmentType segmentType = new SegmentType();
    segmentType.setName("Test Match");
    segment.setSegmentType(segmentType);

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Wrestler wrestler1 = new Wrestler();
    wrestler1.setName("Test Wrestler 1");
    wrestler1.setId(1L);
    wrestler1
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(wrestler1).universe(universe).build());

    SegmentParticipant participant1 = new SegmentParticipant();
    participant1.setSegment(segment);
    participant1.setWrestler(wrestler1);
    participant1.setIsWinner(false);
    segment.getParticipants().add(participant1);

    when(securityUtils.isBooker()).thenReturn(true);
    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));
    lenient().when(wrestlerService.findById(1L)).thenReturn(Optional.of(wrestler1));
    lenient()
        .when(wrestlerService.getOrCreateState(anyLong(), eq(1L)))
        .thenReturn(wrestler1.getState(1L).orElseThrow());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    RadioButtonGroup<SegmentResult> resultRadio =
        _get(RadioButtonGroup.class, spec -> spec.withId("match-result-radio"));
    MultiSelectComboBox<Wrestler> winnersComboBox =
        _get(MultiSelectComboBox.class, spec -> spec.withId("winners-combobox"));

    // Booked default is WINNERS — combo enabled.
    assertTrue(winnersComboBox.isEnabled(), "combo starts enabled for WINNERS");

    // Pick DRAW: combo disables and clears.
    resultRadio.setValue(SegmentResult.DRAW);
    assertFalse(winnersComboBox.isEnabled(), "combo must disable when Draw is picked");

    // Back to WINNERS: combo re-enables.
    resultRadio.setValue(SegmentResult.WINNERS);
    assertTrue(winnersComboBox.isEnabled(), "combo must re-enable when Winners is picked");
  }

  @Test
  void tagMatchGroupsParticipantsIntoTeamBoxes() {
    Segment segment = new Segment();
    segment.setId(1L);
    Show show = new Show();
    show.setName("Test Show");
    segment.setShow(show);
    SegmentType segmentType = new SegmentType();
    segmentType.setName("Tag Team");
    segment.setSegmentType(segmentType);

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    List<Wrestler> tagWrestlers = new ArrayList<>();
    for (long i = 1; i < 4 + 1; i++) {
      Wrestler w = new Wrestler();
      w.setId(i);
      w.setName("Wrestler " + i);
      w.getWrestlerStates().add(WrestlerState.builder().wrestler(w).universe(universe).build());
      tagWrestlers.add(w);
      SegmentParticipant p = new SegmentParticipant();
      p.setSegment(segment);
      p.setWrestler(w);
      p.setIsWinner(false);
      // Wrestlers 1+2 -> team 1, wrestlers 3+4 -> team 2.
      p.setTeamNumber(i <= 2 ? 1 : 2);
      segment.getParticipants().add(p);
      lenient().when(wrestlerService.findById(i)).thenReturn(Optional.of(w));
      lenient().when(wrestlerService.findByIdWithDetails(i)).thenReturn(Optional.of(w));
    }

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isBooker()).thenReturn(true);
    when(userDetails.getWrestler()).thenReturn(tagWrestlers.get(0));
    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));
    lenient()
        .when(wrestlerService.getOrCreateState(anyLong(), eq(1L)))
        .thenAnswer(invocation -> {
          Long wrestlerId = invocation.getArgument(0);
          return tagWrestlers.get((int) (wrestlerId - 1)).getState(1L).orElseThrow();
        });

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    // Both team boxes render, each labelled and holding its two members.
    assertNotNull(_get(Div.class, spec -> spec.withId("match-team-1")));
    assertNotNull(_get(Div.class, spec -> spec.withId("match-team-2")));
  }

  @Test
  void singlesMatchDoesNotRenderTeamBoxes() {
    Segment segment = new Segment();
    segment.setId(1L);
    Show show = new Show();
    show.setName("Test Show");
    segment.setShow(show);
    SegmentType segmentType = new SegmentType();
    segmentType.setName("Test Match");
    segment.setSegmentType(segmentType);

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    for (long i = 1; i < 2 + 1; i++) {
      Wrestler w = new Wrestler();
      w.setId(i);
      w.setName("Wrestler " + i);
      w.getWrestlerStates().add(WrestlerState.builder().wrestler(w).universe(universe).build());
      SegmentParticipant p = new SegmentParticipant();
      p.setSegment(segment);
      p.setWrestler(w);
      p.setIsWinner(false);
      p.setTeamNumber((int) i); // 1v1: every wrestler on their own team
      segment.getParticipants().add(p);
      lenient().when(wrestlerService.findById(i)).thenReturn(Optional.of(w));
      lenient().when(wrestlerService.findByIdWithDetails(i)).thenReturn(Optional.of(w));
      final Wrestler wrestler = w;
      lenient()
          .when(wrestlerService.getOrCreateState(eq(i), eq(1L)))
          .thenAnswer(invocation -> wrestler.getState(1L).orElseThrow());
    }

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isBooker()).thenReturn(true);
    when(userDetails.getWrestler()).thenReturn(null);
    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    assertTrue(_find(Div.class, spec -> spec.withId("match-team-1")).isEmpty());
    assertTrue(_find(Div.class, spec -> spec.withId("match-team-2")).isEmpty());
  }

  @Test
  void testPlayerRestrictionsForNonCampaignMatch() {
    Segment segment = new Segment();
    segment.setId(1L);
    Show show = new Show();
    show.setName("Test Show");
    segment.setShow(show);
    SegmentType segmentType = new SegmentType();
    segmentType.setName("Test Match");
    segment.setSegmentType(segmentType);

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Account playerAccount = new Account();
    playerAccount.setId(42L);
    playerAccount.setUsername("player1");

    Wrestler wrestler1 = new Wrestler();
    wrestler1.setName("Test Wrestler 1");
    wrestler1.setId(1L);
    wrestler1.setAccount(playerAccount);
    wrestler1
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(wrestler1).universe(universe).build());

    SegmentParticipant participant1 = new SegmentParticipant();
    participant1.setSegment(segment);
    participant1.setWrestler(wrestler1);
    segment.getParticipants().add(participant1);

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(wrestler1);
    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event); // Simulate navigation

    // Verify button text
    Button saveWinnersButton = _get(Button.class, spec -> spec.withId("save-winners-button"));
    assertEquals("Submit Result", saveWinnersButton.getText());

    // Verify AI button hidden
    assertTrue(
        UI.getCurrent()
            .getChildren()
            .noneMatch(c ->
                c instanceof Button
                    && "ai-generate-narration-button".equals(c.getId().orElse(""))));

    // Simulate clicking save winners
    _click(saveWinnersButton);

    // Verify adjudicateMatch was NOT called (neither ID nor entity overload)
    verify(segmentAdjudicationService, never()).adjudicateMatch(any(Long.class));
    // Verify updateSegment WAS called (to save winners)
    verify(segmentService, times(1)).updateSegment(any(Segment.class));
  }

  @Test
  void autoAssignsRefereeWhenNoneSet() {
    Segment segment = buildMinimalMatchSegment(1L, "Singles Match");

    Npc referee = new Npc();
    referee.setName("Earl Hebner");

    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));
    when(npcService.findAllByType("Referee")).thenReturn(List.of(referee));
    when(npcService.pickUnusedReferee(any(), any())).thenReturn(referee);
    when(npcService.getAwareness(referee)).thenReturn(75);
    when(segmentService.updateSegment(any())).thenAnswer(inv -> inv.getArgument(0));
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    assertEquals(referee, segment.getReferee());
    assertEquals(75, segment.getRefereeAwarenessLevel());
    verify(segmentService).updateSegment(segment);
  }

  @Test
  void doesNotOverwriteExistingReferee() {
    Segment segment = buildMinimalMatchSegment(2L, "Tag Team Match");
    Npc existingRef = new Npc();
    existingRef.setName("Existing Ref");
    segment.setReferee(existingRef);

    Npc otherRef = new Npc();
    otherRef.setName("Other Ref");

    when(segmentService.findByIdWithDetails(2L)).thenReturn(Optional.of(segment));
    lenient().when(npcService.findAllByType("Referee")).thenReturn(List.of(otherRef));
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "2"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    assertEquals(existingRef, segment.getReferee());
    verify(npcService, never()).getAwareness(any());
  }

  @Test
  void doesNotAssignRefereeToPromoSegment() {
    Segment segment = buildMinimalMatchSegment(3L, "Promo");

    Npc referee = new Npc();
    referee.setName("Some Ref");

    when(segmentService.findByIdWithDetails(3L)).thenReturn(Optional.of(segment));
    lenient().when(npcService.findAllByType("Referee")).thenReturn(List.of(referee));
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "3"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    assertNull(segment.getReferee());
    verify(npcService, never()).findAllByType(any());
  }

  @Test
  void autoAssignAvoidsRefereeAlreadyUsedOnShow() {
    Show show = new Show();
    show.setName("Shared Show");
    Npc bookedRef = new Npc();
    bookedRef.setId(7L);
    bookedRef.setName("Booked Ref");
    Npc freeRef = new Npc();
    freeRef.setId(8L);
    freeRef.setName("Free Ref");

    Segment segment = buildMinimalMatchSegment(5L, "Singles Match");
    segment.setShow(show);
    Segment sibling = new Segment();
    sibling.setId(9L);
    sibling.setShow(show);
    sibling.setReferee(bookedRef);

    when(segmentService.findByIdWithDetails(5L)).thenReturn(Optional.of(segment));
    when(npcService.findAllByType("Referee")).thenReturn(List.of(bookedRef, freeRef));
    when(segmentService.getSegmentsByShow(show)).thenReturn(List.of(sibling, segment));
    // The avoid-double-booking selection logic lives in NpcService (covered there);
    // here the view just delegates with the sibling referees it collected.
    when(npcService.pickUnusedReferee(any(), any())).thenReturn(freeRef);
    when(npcService.getAwareness(freeRef)).thenReturn(60);
    when(segmentService.updateSegment(any())).thenAnswer(inv -> inv.getArgument(0));
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "5"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    // The referee already working another segment of this show must not be picked again.
    assertEquals(freeRef, segment.getReferee());
    assertEquals(60, segment.getRefereeAwarenessLevel());
    verify(segmentService).updateSegment(segment);
  }

  @Test
  void autoAssignFallsBackToFullPoolWhenAllRefereesBooked() {
    Show show = new Show();
    show.setName("Shared Show");
    Npc onlyRef = new Npc();
    onlyRef.setId(7L);
    onlyRef.setName("Only Ref");

    Segment segment = buildMinimalMatchSegment(6L, "Singles Match");
    segment.setShow(show);
    Segment sibling = new Segment();
    sibling.setId(9L);
    sibling.setShow(show);
    sibling.setReferee(onlyRef);

    when(segmentService.findByIdWithDetails(6L)).thenReturn(Optional.of(segment));
    when(npcService.findAllByType("Referee")).thenReturn(List.of(onlyRef));
    when(segmentService.getSegmentsByShow(show)).thenReturn(List.of(sibling, segment));
    // Full-pool fallback happens inside NpcService.pickUnusedReferee (covered there).
    when(npcService.pickUnusedReferee(any(), any())).thenReturn(onlyRef);
    when(npcService.getAwareness(onlyRef)).thenReturn(60);
    when(segmentService.updateSegment(any())).thenAnswer(inv -> inv.getArgument(0));
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "6"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    // Every active referee is already booked on this show — the match still gets one.
    assertEquals(onlyRef, segment.getReferee());
    verify(segmentService).updateSegment(segment);
  }

  /**
   * Verifies that a PLAYER-role viewer still gets a referee auto-assigned and that {@code
   * segmentService.updateSegment} is called even when the security context only carries {@code
   * ROLE_PLAYER}. In production the call goes through {@link
   * com.github.javydreamercsw.base.security.GeneralSecurityUtils#runAsAdmin} which temporarily
   * elevates the context; in this unit test the service is mocked (no real {@code @PreAuthorize}
   * enforcement), so the test validates the code path and documenting the expected behaviour — the
   * companion integration test {@code MatchViewAutoAssignRefereeIT} exercises the real security
   * gate.
   */
  @Test
  void autoAssignsRefereeForPlayerRoleUser_persistsViaRunAsAdmin() {
    // Establish a PLAYER-only security context for the duration of this test.
    UsernamePasswordAuthenticationToken playerAuth =
        new UsernamePasswordAuthenticationToken(
            "player", "password", List.of(new SimpleGrantedAuthority("ROLE_PLAYER")));
    SecurityContext playerContext = SecurityContextHolder.createEmptyContext();
    playerContext.setAuthentication(playerAuth);
    SecurityContextHolder.setContext(playerContext);

    try {
      Segment segment = buildMinimalMatchSegment(4L, "Singles Match");

      Npc referee = new Npc();
      referee.setName("Mike Chioda");

      when(segmentService.findByIdWithDetails(4L)).thenReturn(Optional.of(segment));
      when(npcService.findAllByType("Referee")).thenReturn(List.of(referee));
      when(npcService.pickUnusedReferee(any(), any())).thenReturn(referee);
      when(npcService.getAwareness(referee)).thenReturn(80);
      // Mock updateSegment to return the same segment (simulates a successful save)
      when(segmentService.updateSegment(any())).thenAnswer(inv -> inv.getArgument(0));
      when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());

      BeforeEnterEvent event = mock(BeforeEnterEvent.class);
      when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "4"));

      UI.getCurrent().add(matchView);
      matchView.beforeEnter(event);

      // Referee must be assigned on the in-memory segment regardless of viewer role.
      assertEquals(referee, segment.getReferee());
      assertEquals(80, segment.getRefereeAwarenessLevel());
      // updateSegment must be called — the auto-assign is a system op, not gated on role.
      verify(segmentService).updateSegment(segment);
    } finally {
      SecurityContextHolder.clearContext();
    }
  }

  /**
   * Verifies that a PLAYER-role user can submit results for a campaign match. The two updateSegment
   * calls (save winners, then mark ADJUDICATED) both go through runAsAdmin() so the @PreAuthorize
   * gate is not a blocker. campaignService.processMatchResult() must be called with the correct
   * campaign and won flag, and the player should be routed back to "campaign".
   */
  @Test
  void playerCanSubmitCampaignMatchResult() {
    Segment segment = buildMinimalMatchSegment(5L, "One on One");
    segment.setId(5L);

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    // Account must be set so the winners card is visible (isParticipatingPlayer check at
    // MatchView line ~646 requires w.getAccount().getId() == currentAccountId).
    // The tutorial fix (CampaignTutorialDefinition.beforeStep) sets this for new campaigns.
    Account playerAccount = new Account();
    playerAccount.setId(42L);
    playerAccount.setUsername("player1");

    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(10L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(playerAccount);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    Wrestler opponent = new Wrestler();
    opponent.setId(11L);
    opponent.setName("Opponent");
    opponent
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(opponent).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(playerWrestler);
    segment.getParticipants().add(p1);

    SegmentParticipant p2 = new SegmentParticipant();
    p2.setSegment(segment);
    p2.setWrestler(opponent);
    segment.getParticipants().add(p2);

    CampaignState state = CampaignState.builder().build();
    state.setCurrentMatch(segment);

    Campaign campaign =
        Campaign.builder()
            .wrestler(playerWrestler)
            .status(CampaignStatus.ACTIVE)
            .state(state)
            .build();

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);
    when(segmentService.findByIdWithDetails(5L)).thenReturn(Optional.of(segment));
    when(segmentService.updateSegment(any())).thenAnswer(inv -> inv.getArgument(0));
    when(wrestlerService.findByIdWithDetails(10L)).thenReturn(Optional.of(playerWrestler));
    when(wrestlerService.findByIdWithDetails(11L)).thenReturn(Optional.of(opponent));
    lenient()
        .when(wrestlerService.getOrCreateState(anyLong(), eq(1L)))
        .thenAnswer(inv -> {
          Long wId = inv.getArgument(0);
          return (wId.equals(10L) ? playerWrestler : opponent).getState(1L).orElseThrow();
        });
    when(matchFulfillmentRepository.findBySegment(segment)).thenReturn(Optional.empty());
    when(campaignRepository.findActiveByWrestler(playerWrestler)).thenReturn(Optional.of(campaign));
    when(campaignRepository.findActiveByWrestler(opponent)).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "5"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    MultiSelectComboBox<Wrestler> winnersComboBox =
        _get(MultiSelectComboBox.class, spec -> spec.withId("winners-combobox"));
    winnersComboBox.setValue(new HashSet<>(List.of(playerWrestler)));

    _click(_get(Button.class, spec -> spec.withId("save-winners-button")));

    // processMatchResult must be called with won=true (player is in the winners set)
    verify(campaignService).processMatchResult(campaign, true);
    // updateSegment called twice: once to save winners, once to mark ADJUDICATED
    verify(segmentService, times(2)).updateSegment(any(Segment.class));
    // adjudicateMatch must NOT be called — that's booker/admin only
    verify(segmentAdjudicationService, never()).adjudicateMatch(any(Long.class));
  }

  @Test
  void ringsideActionsShownForGlobalUniverseMatch() {
    Universe universe = new Universe();
    universe.setId(1L);
    universe.setType(Universe.UniverseType.GLOBAL);

    Show show = new Show();
    show.setName("Global Show");
    show.setUniverse(universe);

    Segment segment = buildMinimalMatchSegment(6L, "One on One");
    segment.setShow(show);

    when(segmentService.findByIdWithDetails(6L)).thenReturn(Optional.of(segment));
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "6"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    // H3 "Ringside Actions" is the DashboardCard header — must be present for GLOBAL universe
    _get(H3.class, spec -> spec.withText("Ringside Actions"));
  }

  @Test
  void ringsideActionsHiddenForCampaignUniverseMatch() {
    Universe universe = new Universe();
    universe.setId(2L);
    universe.setType(Universe.UniverseType.CAMPAIGN);

    Show show = new Show();
    show.setName("Campaign Show");
    show.setUniverse(universe);

    Segment segment = buildMinimalMatchSegment(7L, "One on One");
    segment.setShow(show);

    when(segmentService.findByIdWithDetails(7L)).thenReturn(Optional.of(segment));
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "7"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    // Ringside Actions card must NOT appear for campaign universe matches
    boolean found = !_find(H3.class, spec -> spec.withText("Ringside Actions")).isEmpty();
    assertFalse(found, "Ringside Actions should not be visible in campaign universe matches");
  }

  @Test
  void healthFieldsShownForPlayerWrestlerInNonPromoMatch() {
    Segment segment = buildMinimalMatchSegment(8L, "Test Match");

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Account playerAccount = new Account();
    playerAccount.setId(42L);
    playerAccount.setUsername("player1");

    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(10L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(playerAccount);
    playerWrestler.setStartingHealth(100);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(playerWrestler);
    segment.getParticipants().add(p1);

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);
    when(segmentService.findByIdWithDetails(8L)).thenReturn(Optional.of(segment));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "8"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    assertFalse(
        _find(IntegerField.class, spec -> spec.withId("final-health-10")).isEmpty(),
        "Final health field must appear for player-controlled wrestlers in non-promo matches");
  }

  @Test
  void healthFieldsHiddenForPromoSegment() {
    Segment segment = buildMinimalMatchSegment(9L, "Promo");

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Account playerAccount = new Account();
    playerAccount.setId(42L);
    playerAccount.setUsername("player1");

    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(10L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(playerAccount);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(playerWrestler);
    segment.getParticipants().add(p1);

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);
    when(segmentService.findByIdWithDetails(9L)).thenReturn(Optional.of(segment));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "9"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    assertTrue(
        _find(IntegerField.class, spec -> spec.withId("final-health-10")).isEmpty(),
        "Final health fields must not appear for promo segments");
  }

  @Test
  void healthFieldsHiddenWhenNoPlayerWrestler() {
    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Wrestler npcWrestler = new Wrestler();
    npcWrestler.setId(20L);
    npcWrestler.setName("NPC Wrestler");
    npcWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(npcWrestler).universe(universe).build());

    Segment segment = buildMinimalMatchSegment(10L, "Test Match");
    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(npcWrestler);
    segment.getParticipants().add(p1);

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isBooker()).thenReturn(true);
    when(userDetails.getWrestler()).thenReturn(npcWrestler);
    when(segmentService.findByIdWithDetails(10L)).thenReturn(Optional.of(segment));
    lenient().when(wrestlerService.findByIdWithDetails(20L)).thenReturn(Optional.of(npcWrestler));
    lenient()
        .when(wrestlerService.getOrCreateState(anyLong(), eq(1L)))
        .thenAnswer(inv -> npcWrestler.getState(1L).orElseThrow());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "10"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    assertTrue(
        _find(IntegerField.class, spec -> spec.withId("final-health-20")).isEmpty(),
        "Final health fields must not appear when no player-controlled wrestlers are in the"
            + " segment");
  }

  @Test
  void saveWinnersPersistsFinalHealthToParticipant() {
    Segment segment = buildMinimalMatchSegment(11L, "Test Match");

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Account playerAccount = new Account();
    playerAccount.setId(42L);
    playerAccount.setUsername("player1");

    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(10L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(playerAccount);
    playerWrestler.setStartingHealth(100);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(playerWrestler);
    segment.getParticipants().add(p1);

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);
    when(segmentService.findByIdWithDetails(11L)).thenReturn(Optional.of(segment));
    when(segmentService.updateSegment(any())).thenAnswer(inv -> inv.getArgument(0));
    lenient().when(matchFulfillmentRepository.findBySegment(segment)).thenReturn(Optional.empty());
    lenient().when(campaignRepository.findActiveByWrestler(any())).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "11"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    IntegerField healthField = _get(IntegerField.class, spec -> spec.withId("final-health-10"));
    healthField.setValue(75);

    _click(_get(Button.class, spec -> spec.withId("save-winners-button")));

    assertEquals(
        75, p1.getFinalHealth(), "Final health must be persisted to SegmentParticipant on save");
  }

  @Test
  void staminaFieldsShownForPlayerWrestlerInNonPromoMatch() {
    Segment segment = buildMinimalMatchSegment(12L, "Test Match");

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Account playerAccount = new Account();
    playerAccount.setId(42L);
    playerAccount.setUsername("player1");

    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(10L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(playerAccount);
    playerWrestler.setStartingHealth(100);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(playerWrestler);
    segment.getParticipants().add(p1);

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);
    when(segmentService.findByIdWithDetails(12L)).thenReturn(Optional.of(segment));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "12"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    assertFalse(
        _find(IntegerField.class, spec -> spec.withId("final-stamina-10")).isEmpty(),
        "Final stamina field must appear for player-controlled wrestlers in non-promo matches");
    assertFalse(
        _find(IntegerField.class, spec -> spec.withId("final-momentum-10")).isEmpty(),
        "Final momentum field must still appear alongside the final stamina field");
  }

  @Test
  void saveWinnersPersistsFinalStaminaToParticipant() {
    Segment segment = buildMinimalMatchSegment(13L, "Test Match");

    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");

    Account playerAccount = new Account();
    playerAccount.setId(42L);
    playerAccount.setUsername("player1");

    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(10L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(playerAccount);
    playerWrestler.setStartingHealth(100);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(playerWrestler);
    segment.getParticipants().add(p1);

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);
    when(segmentService.findByIdWithDetails(13L)).thenReturn(Optional.of(segment));
    when(segmentService.updateSegment(any())).thenAnswer(inv -> inv.getArgument(0));
    lenient().when(matchFulfillmentRepository.findBySegment(segment)).thenReturn(Optional.empty());
    lenient().when(campaignRepository.findActiveByWrestler(any())).thenReturn(Optional.empty());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "13"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    IntegerField staminaField = _get(IntegerField.class, spec -> spec.withId("final-stamina-10"));
    staminaField.setValue(60);

    _click(_get(Button.class, spec -> spec.withId("save-winners-button")));

    assertEquals(
        60, p1.getFinalStamina(), "Final stamina must be persisted to SegmentParticipant on save");
  }

  // -------------------------------------------------------------------------
  // Referee stoppage and winning card — campaign match UI (PR #429 features)
  // -------------------------------------------------------------------------

  @Test
  void finishTypeGroup_includesRefereeStoppage_whenNoSegmentRules() {
    Segment segment = buildMinimalMatchSegment(20L, "One on One");

    Universe universe = new Universe();
    universe.setId(1L);
    Account playerAccount = new Account();
    playerAccount.setId(42L);
    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(10L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(playerAccount);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(playerWrestler);
    segment.getParticipants().add(p1);

    CampaignState campaignState = CampaignState.builder().build();
    campaignState.setCurrentMatch(segment);
    Campaign campaign =
        Campaign.builder()
            .wrestler(playerWrestler)
            .status(CampaignStatus.ACTIVE)
            .state(campaignState)
            .build();

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);
    when(segmentService.findByIdWithDetails(20L)).thenReturn(Optional.of(segment));
    when(campaignRepository.findActiveByWrestler(playerWrestler)).thenReturn(Optional.of(campaign));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "20"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    @SuppressWarnings("unchecked")
    RadioButtonGroup<String> group =
        _get(RadioButtonGroup.class, spec -> spec.withId("finish-type-group"));
    List<String> items = group.getListDataView().getItems().toList();
    assertTrue(
        items.contains("REFEREE STOPPAGE"),
        "REFEREE STOPPAGE must appear when the segment has no restricting rules");
  }

  @Test
  void finishTypeGroup_excludesRefereeStoppage_whenRuleDisallowsIt() {
    Segment segment = buildMinimalMatchSegment(21L, "One on One");
    SegmentRule lmsRule = new SegmentRule();
    lmsRule.setName("Last Man Standing");
    lmsRule.setAllowsRefereeStopage(false);
    segment.getSegmentRules().add(lmsRule);

    Universe universe = new Universe();
    universe.setId(1L);
    Account playerAccount = new Account();
    playerAccount.setId(42L);
    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(10L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(playerAccount);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(playerWrestler);
    segment.getParticipants().add(p1);

    CampaignState campaignState = CampaignState.builder().build();
    campaignState.setCurrentMatch(segment);
    Campaign campaign =
        Campaign.builder()
            .wrestler(playerWrestler)
            .status(CampaignStatus.ACTIVE)
            .state(campaignState)
            .build();

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);
    when(segmentService.findByIdWithDetails(21L)).thenReturn(Optional.of(segment));
    when(campaignRepository.findActiveByWrestler(playerWrestler)).thenReturn(Optional.of(campaign));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "21"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    @SuppressWarnings("unchecked")
    RadioButtonGroup<String> group =
        _get(RadioButtonGroup.class, spec -> spec.withId("finish-type-group"));
    List<String> items = group.getListDataView().getItems().toList();
    assertFalse(
        items.contains("REFEREE STOPPAGE"),
        "REFEREE STOPPAGE must be absent when a rule sets allowsRefereeStopage=false");
  }

  @Test
  void winningCardComboBox_populatedFromDeck() {
    Segment segment = buildMinimalMatchSegment(22L, "One on One");

    Universe universe = new Universe();
    universe.setId(1L);
    Account playerAccount = new Account();
    playerAccount.setId(42L);
    Wrestler playerWrestler = new Wrestler();
    playerWrestler.setId(10L);
    playerWrestler.setName("Player Wrestler");
    playerWrestler.setAccount(playerAccount);
    playerWrestler
        .getWrestlerStates()
        .add(WrestlerState.builder().wrestler(playerWrestler).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(playerWrestler);
    segment.getParticipants().add(p1);

    CampaignState campaignState = CampaignState.builder().build();
    campaignState.setCurrentMatch(segment);
    Campaign campaign =
        Campaign.builder()
            .wrestler(playerWrestler)
            .status(CampaignStatus.ACTIVE)
            .state(campaignState)
            .build();

    Card card = mock(Card.class);
    when(card.getName()).thenReturn("Powerslam");
    DeckCard deckCard = mock(DeckCard.class);
    when(deckCard.getCard()).thenReturn(card);
    Deck deck = mock(Deck.class);
    when(deck.getCards()).thenReturn(new HashSet<>(List.of(deckCard)));
    when(deckService.findByWrestlerWithCards(playerWrestler)).thenReturn(List.of(deck));

    CustomUserDetails userDetails = mock(CustomUserDetails.class);
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.of(userDetails));
    when(securityUtils.isPlayer()).thenReturn(true);
    when(securityUtils.isBooker()).thenReturn(false);
    when(securityUtils.isAdmin()).thenReturn(false);
    when(securityUtils.getCurrentAccountId()).thenReturn(Optional.of(42L));
    when(userDetails.getWrestler()).thenReturn(playerWrestler);
    when(segmentService.findByIdWithDetails(22L)).thenReturn(Optional.of(segment));
    when(campaignRepository.findActiveByWrestler(playerWrestler)).thenReturn(Optional.of(campaign));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "22"));

    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    @SuppressWarnings("unchecked")
    ComboBox<String> winningCard = _get(ComboBox.class, spec -> spec.withId("winning-card-field"));
    List<String> items = winningCard.getListDataView().getItems().toList();
    assertTrue(
        items.contains("Powerslam"),
        "Winning card ComboBox must be populated from the wrestler's deck");
  }

  private Segment buildMinimalMatchSegment(final long id, final String typeName) {
    Segment segment = new Segment();
    segment.setId(id);
    Show show = new Show();
    show.setName("Test Show");
    segment.setShow(show);
    SegmentType segmentType = new SegmentType();
    segmentType.setName(typeName);
    segmentType.setCode(typeName.toLowerCase().replace(' ', '_').replace('-', '_'));
    segment.setSegmentType(segmentType);
    return segment;
  }

  // ── Briefcase run-in trigger (ATW-qsm9) ───────────────────────────────────

  @Mock private TitleOpportunityService titleOpportunityService;

  private void injectTitleOpportunityService() {
    ReflectionTestUtils.setField(matchView, "titleOpportunityService", titleOpportunityService);
  }

  @Test
  void runInTrigger_notOffered_whenNoTitleOnTheLine() {
    injectTitleOpportunityService();
    Segment segment = buildMinimalMatchSegment(31L, "One on One");
    // No titles attached: the trigger never offers, even with half-HP reached.
    Wrestler w = new Wrestler();
    w.setId(10L);
    w.setName("Wrestler");
    w.setStartingHealth(20);
    SegmentParticipant p = new SegmentParticipant();
    p.setSegment(segment);
    p.setWrestler(w);
    p.setFinalHealth(5); // half HP reached
    segment.getParticipants().add(p);

    when(securityUtils.isBooker()).thenReturn(true);
    lenient().when(securityUtils.isAdmin()).thenReturn(false);
    lenient().when(titleOpportunityService.findHeldWithHolder()).thenThrow(AssertionError.class);

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "31"));
    when(segmentService.findByIdWithDetails(31L)).thenReturn(Optional.of(segment));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    // Invoke the private trigger directly: a non-title segment must bail out before any
    // HELD-case lookup.
    boolean booked =
        ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);
    assertThat(booked).isFalse();
    verify(titleOpportunityService, never()).findHeldWithHolder();
  }

  @Test
  void runInTrigger_notOffered_whenHealthAboveHalf() {
    injectTitleOpportunityService();
    Segment segment = buildMinimalMatchSegment(32L, "One on One");
    Title worldTitle = new Title();
    worldTitle.setId(11L);
    worldTitle.setName("ATW World");
    segment.setIsTitleSegment(true);
    segment.setTitles(new HashSet<>(List.of(worldTitle)));

    Wrestler w = new Wrestler();
    w.setId(10L);
    w.setName("Wrestler");
    w.setStartingHealth(20);
    SegmentParticipant p = new SegmentParticipant();
    p.setSegment(segment);
    p.setWrestler(w);
    p.setFinalHealth(11); // above half: 11*2 = 22 > 20
    segment.getParticipants().add(p);

    when(securityUtils.isBooker()).thenReturn(true);
    lenient().when(securityUtils.isAdmin()).thenReturn(false);

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "32"));
    when(segmentService.findByIdWithDetails(32L)).thenReturn(Optional.of(segment));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    boolean booked =
        ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);
    assertThat(booked).isFalse();
    verify(titleOpportunityService, never()).findHeldWithHolder();
  }

  @Test
  void runInTrigger_notOffered_forPlayerWithoutBookerRole() {
    injectTitleOpportunityService();
    Segment segment = buildMinimalMatchSegment(33L, "One on One");
    Title worldTitle = new Title();
    worldTitle.setId(11L);
    worldTitle.setName("ATW World");
    segment.setIsTitleSegment(true);
    segment.setTitles(new HashSet<>(List.of(worldTitle)));

    Wrestler w = new Wrestler();
    w.setId(10L);
    w.setName("Wrestler");
    w.setStartingHealth(20);
    SegmentParticipant p = new SegmentParticipant();
    p.setSegment(segment);
    p.setWrestler(w);
    p.setFinalHealth(5); // half HP reached
    segment.getParticipants().add(p);

    when(securityUtils.isBooker()).thenReturn(false);
    lenient().when(securityUtils.isAdmin()).thenReturn(false);

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "33"));
    when(segmentService.findByIdWithDetails(33L)).thenReturn(Optional.of(segment));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    boolean booked =
        ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);
    assertThat(booked).isFalse();
    verify(titleOpportunityService, never()).findHeldWithHolder();
  }

  @Test
  void runInTrigger_notOffered_withoutHeldBriefcase() {
    injectTitleOpportunityService();
    Segment segment = buildMinimalMatchSegment(34L, "One on One");
    Title worldTitle = new Title();
    worldTitle.setId(11L);
    worldTitle.setName("ATW World");
    segment.setIsTitleSegment(true);
    segment.setTitles(new HashSet<>(List.of(worldTitle)));

    Wrestler w = new Wrestler();
    w.setId(10L);
    w.setName("Wrestler");
    w.setStartingHealth(20);
    SegmentParticipant p = new SegmentParticipant();
    p.setSegment(segment);
    p.setWrestler(w);
    p.setFinalHealth(5); // half HP reached
    segment.getParticipants().add(p);

    when(securityUtils.isBooker()).thenReturn(true);
    lenient().when(securityUtils.isAdmin()).thenReturn(false);
    when(titleOpportunityService.findHeldWithHolder()).thenReturn(List.of());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "34"));
    when(segmentService.findByIdWithDetails(34L)).thenReturn(Optional.of(segment));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    boolean booked =
        ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);
    assertThat(booked).isFalse();
    verify(titleOpportunityService).findHeldWithHolder();
  }

  @Test
  void runInTrigger_offersDialog_whenHalfHpAndHeldCase() {
    injectTitleOpportunityService();
    Segment segment = buildMinimalMatchSegment(35L, "One on One");
    Title worldTitle = new Title();
    worldTitle.setId(11L);
    worldTitle.setName("ATW World");
    segment.setIsTitleSegment(true);
    segment.setTitles(new HashSet<>(List.of(worldTitle)));

    Wrestler holder = new Wrestler();
    holder.setId(10L);
    holder.setName("Case Holder");
    holder.setActive(true);
    holder.setStartingHealth(20);
    SegmentParticipant p = new SegmentParticipant();
    p.setSegment(segment);
    p.setWrestler(holder);
    p.setFinalHealth(5); // half HP reached: 5*2 <= 20
    segment.getParticipants().add(p);

    TitleOpportunity opportunity = new TitleOpportunity();
    opportunity.setId(7L);
    opportunity.setName("Time Vault briefcase");
    opportunity.setWrestler(holder);

    when(securityUtils.isBooker()).thenReturn(true);
    lenient().when(securityUtils.isAdmin()).thenReturn(false);
    when(titleOpportunityService.findHeldWithHolder()).thenReturn(List.of(opportunity));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "35"));
    when(segmentService.findByIdWithDetails(35L)).thenReturn(Optional.of(segment));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    boolean booked =
        ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);
    // The dialog is offered (async) — the caller must wait for the explicit choice.
    assertThat(booked).isTrue();
    verify(titleOpportunityService).findHeldWithHolder();
    // The run-in dialog is present on the UI.
    List<ConfirmDialog> dialogs = _find(ConfirmDialog.class);
    assertFalse(
        dialogs.isEmpty(),
        "The briefcase run-in confirm dialog must be offered when a title-match participant"
            + " hits half their starting HP and a HELD case exists");
  }

  @Test
  void runInTrigger_notOffered_whenMaleHolderTargetsWomensTitle() {
    injectTitleOpportunityService();
    Segment segment = buildMinimalMatchSegment(38L, "One on One");
    Title womensTitle = new Title();
    womensTitle.setId(11L);
    womensTitle.setName("WOW Women");
    womensTitle.setGender(Gender.FEMALE);
    segment.setIsTitleSegment(true);
    segment.setTitles(new HashSet<>(List.of(womensTitle)));

    Wrestler shumba = new Wrestler();
    shumba.setId(10L);
    shumba.setName("Mukundi Shumba");
    shumba.setActive(true);
    shumba.setGender(Gender.MALE);
    shumba.setStartingHealth(20);
    SegmentParticipant p = new SegmentParticipant();
    p.setSegment(segment);
    p.setWrestler(shumba);
    p.setFinalHealth(5);
    segment.getParticipants().add(p);

    TitleOpportunity opportunity = new TitleOpportunity();
    opportunity.setId(7L);
    opportunity.setName("Time Vault briefcase");
    opportunity.setWrestler(shumba);

    when(securityUtils.isBooker()).thenReturn(true);
    lenient().when(securityUtils.isAdmin()).thenReturn(false);
    when(titleOpportunityService.findHeldWithHolder()).thenReturn(List.of(opportunity));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "38"));
    when(segmentService.findByIdWithDetails(38L)).thenReturn(Optional.of(segment));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    boolean booked =
        ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);

    assertThat(booked).isFalse();
    assertTrue(
        _find(ConfirmDialog.class).isEmpty(),
        "A male briefcase holder must not be offered a run-in for a female-only title");
  }

  private Segment openMatchWithEligibleRunIn(long segmentId) {
    injectTitleOpportunityService();
    Segment segment = buildMinimalMatchSegment(segmentId, "One on One");
    segment.getShow().setId(5L);
    Title worldTitle = new Title();
    worldTitle.setId(11L);
    worldTitle.setName("ATW World");
    segment.setIsTitleSegment(true);
    segment.setTitles(new HashSet<>(List.of(worldTitle)));

    Wrestler holder = new Wrestler();
    holder.setId(10L);
    holder.setName("Case Holder");
    holder.setActive(true);
    holder.setStartingHealth(20);
    SegmentParticipant p = new SegmentParticipant();
    p.setSegment(segment);
    p.setWrestler(holder);
    p.setFinalHealth(5);
    segment.getParticipants().add(p);

    TitleOpportunity opportunity = new TitleOpportunity();
    opportunity.setId(7L);
    opportunity.setName("Time Vault briefcase");
    opportunity.setWrestler(holder);

    when(securityUtils.isBooker()).thenReturn(true);
    lenient().when(securityUtils.isAdmin()).thenReturn(false);
    lenient().when(titleOpportunityService.findHeldWithHolder()).thenReturn(List.of(opportunity));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters())
        .thenReturn(new RouteParameters("matchId", Long.toString(segmentId)));
    when(segmentService.findByIdWithDetails(segmentId)).thenReturn(Optional.of(segment));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);
    return segment;
  }

  @Test
  void runInDialog_notOfferedForMultiTitleMatch() {
    Segment segment = openMatchWithEligibleRunIn(44L);
    Title secondTitle = new Title();
    secondTitle.setId(12L);
    secondTitle.setName("Second Championship");
    segment.getTitles().add(secondTitle);

    boolean offered =
        ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);

    assertFalse(offered);
    assertTrue(_find(ConfirmDialog.class).isEmpty());
  }

  @Test
  void runInDialog_offersVisibleDeclineButton() {
    openMatchWithEligibleRunIn(39L);

    ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);

    List<ConfirmDialog> dialogs = _find(ConfirmDialog.class);
    assertEquals(1, dialogs.size());
    assertTrue(dialogs.getFirst().getElement().getProperty("cancelButtonVisible", false));
  }

  @Test
  void runInDialog_defersAdjudicationUntilChoice() {
    openMatchWithEligibleRunIn(40L);

    ReflectionTestUtils.invokeMethod(matchView, "saveWinners", (Object[]) null);

    assertEquals(1, _find(ConfirmDialog.class).size());
    verify(segmentAdjudicationService, never()).adjudicateMatch(anyLong());
  }

  @Test
  void runInDialog_declineAdjudicatesOriginalMatchOnce() {
    openMatchWithEligibleRunIn(41L);
    ReflectionTestUtils.invokeMethod(matchView, "saveWinners", (Object[]) null);
    verify(segmentAdjudicationService, never()).adjudicateMatch(anyLong());

    ConfirmDialog dialog = _find(ConfirmDialog.class).getFirst();
    ComponentUtil.fireEvent(dialog, new ConfirmDialog.CancelEvent(dialog, true));

    verify(segmentAdjudicationService).adjudicateMatch(41L);
    verify(titleOpportunityService, never()).bookRunIn(anyLong(), anyLong(), anyLong(), any());
  }

  @Test
  void runInDialog_confirmBooksReplacementWithoutOriginalOutcome() {
    Segment original = openMatchWithEligibleRunIn(42L);
    Segment runIn = new Segment();
    runIn.setId(50L);
    SegmentType freeForAll = new SegmentType();
    freeForAll.setName("Free-for-All");
    runIn.setSegmentType(freeForAll);
    when(titleOpportunityService.bookRunIn(7L, 11L, 5L, original)).thenReturn(runIn);
    ReflectionTestUtils.invokeMethod(matchView, "saveWinners", (Object[]) null);

    ConfirmDialog dialog = _find(ConfirmDialog.class).getFirst();
    ComponentUtil.fireEvent(dialog, new ConfirmDialog.ConfirmEvent(dialog, true));

    verify(titleOpportunityService).bookRunIn(7L, 11L, 5L, original);
    verify(segmentAdjudicationService, never()).adjudicateMatch(anyLong());
    verify(segmentService, never()).updateSegment(original);
  }

  @Test
  void runInDialog_failedBookingLeavesOriginalUnadjudicated() {
    Segment original = openMatchWithEligibleRunIn(43L);
    when(titleOpportunityService.bookRunIn(7L, 11L, 5L, original))
        .thenThrow(new IllegalStateException("Booking rejected"));
    ReflectionTestUtils.invokeMethod(matchView, "saveWinners", (Object[]) null);

    ConfirmDialog dialog = _find(ConfirmDialog.class).getFirst();
    ComponentUtil.fireEvent(dialog, new ConfirmDialog.ConfirmEvent(dialog, true));

    verify(titleOpportunityService).bookRunIn(7L, 11L, 5L, original);
    verify(segmentAdjudicationService, never()).adjudicateMatch(anyLong());
    verify(segmentService, never()).updateSegment(original);

    List<Button> fallbackButtons =
        _find(Button.class, spec -> spec.withText("No run-in — adjudicate original"));
    assertEquals(1, fallbackButtons.size());
    _click(fallbackButtons.getFirst());
    verify(segmentAdjudicationService).adjudicateMatch(43L);
  }

  @Test
  void runInTrigger_offersDialog_whenNpcMatchHasHeldCase() {
    injectTitleOpportunityService();
    Segment segment = buildMinimalMatchSegment(36L, "One on One");
    Title worldTitle = new Title();
    worldTitle.setId(11L);
    worldTitle.setName("ATW World");
    segment.setIsTitleSegment(true);
    segment.setTitles(new HashSet<>(List.of(worldTitle)));

    // NPC-only match: no participant has recorded final health, so the half-HP trigger has no
    // signal to read. The offer must still go out when a HELD case exists.
    Wrestler holder = new Wrestler();
    holder.setId(10L);
    holder.setName("Case Holder");
    holder.setActive(true);
    holder.setStartingHealth(20);
    SegmentParticipant p = new SegmentParticipant();
    p.setSegment(segment);
    p.setWrestler(holder);
    segment.getParticipants().add(p);

    TitleOpportunity opportunity = new TitleOpportunity();
    opportunity.setId(7L);
    opportunity.setName("Time Vault briefcase");
    opportunity.setWrestler(holder);

    when(securityUtils.isBooker()).thenReturn(true);
    lenient().when(securityUtils.isAdmin()).thenReturn(false);
    when(titleOpportunityService.findHeldWithHolder()).thenReturn(List.of(opportunity));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "36"));
    when(segmentService.findByIdWithDetails(36L)).thenReturn(Optional.of(segment));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    boolean booked =
        ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);
    assertThat(booked).isTrue();
    verify(titleOpportunityService).findHeldWithHolder();
    List<ConfirmDialog> dialogs = _find(ConfirmDialog.class);
    assertFalse(
        dialogs.isEmpty(),
        "The briefcase run-in dialog must be offered for an NPC-only title match when no"
            + " health was recorded and a HELD case exists");
  }

  @Test
  void runInTrigger_noDialog_whenNpcMatchHasNoHeldCase() {
    injectTitleOpportunityService();
    Segment segment = buildMinimalMatchSegment(37L, "One on One");
    Title worldTitle = new Title();
    worldTitle.setId(11L);
    worldTitle.setName("ATW World");
    segment.setIsTitleSegment(true);
    segment.setTitles(new HashSet<>(List.of(worldTitle)));

    Wrestler npc = new Wrestler();
    npc.setId(10L);
    npc.setName("NPC");
    npc.setStartingHealth(20);
    SegmentParticipant p = new SegmentParticipant();
    p.setSegment(segment);
    p.setWrestler(npc);
    segment.getParticipants().add(p);

    when(securityUtils.isBooker()).thenReturn(true);
    lenient().when(securityUtils.isAdmin()).thenReturn(false);
    when(titleOpportunityService.findHeldWithHolder()).thenReturn(List.of());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "37"));
    when(segmentService.findByIdWithDetails(37L)).thenReturn(Optional.of(segment));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    boolean booked =
        ReflectionTestUtils.invokeMethod(matchView, "maybeOfferBriefcaseRunIn", (Object[]) null);
    assertThat(booked).isFalse();
    verify(titleOpportunityService).findHeldWithHolder();
    List<ConfirmDialog> dialogs = _find(ConfirmDialog.class);
    assertTrue(
        dialogs.isEmpty(),
        "No run-in dialog may appear when no HELD case exists, regardless of health data");
  }

  @Test
  void noAi_generateNarration_showsSetUpAiButton_opensOnboardingDialog() {
    Segment segment = buildMinimalMatchSegment(1L, "Singles Match");
    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));
    when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());
    when(securityUtils.isBooker()).thenReturn(true);
    when(narrationServiceFactory.getAvailableServicesInPriorityOrder()).thenReturn(List.of());

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    _click(_get(Button.class, spec -> spec.withId("ai-generate-narration-button")));

    // The error notification carries the "Set up AI…" entry point (overlay → UI-level lookup)
    Button setUpAi = _get(Button.class, spec -> spec.withText("Set up AI…"));
    setUpAi.click();

    Dialog dialog = _get(Dialog.class, spec -> spec.withId("ai-onboarding-dialog"));
    Assertions.assertThat(dialog.isOpened()).isTrue();
  }

  @Test
  void entranceOverlay_firesForMatchSegment_whenEnabled() {
    when(aiSettingsService.isEntranceOverlayEnabled()).thenReturn(true);

    Segment segment = buildMatchSegment();
    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    List<EntranceOverlayComponent> overlays = _find(EntranceOverlayComponent.class);
    assertFalse(overlays.isEmpty(), "entrance overlay should open for a match segment");
    assertTrue(overlays.get(0).isOpened());
  }

  @Test
  void entranceOverlay_doesNotFireForPromoSegment() {
    lenient().when(aiSettingsService.isEntranceOverlayEnabled()).thenReturn(true);

    Segment segment = buildMatchSegment();
    SegmentType promoType = new SegmentType();
    promoType.setCode("promo");
    segment.setSegmentType(promoType);
    when(segmentService.findByIdWithDetails(1L)).thenReturn(Optional.of(segment));

    BeforeEnterEvent event = mock(BeforeEnterEvent.class);
    when(event.getRouteParameters()).thenReturn(new RouteParameters("matchId", "1"));
    UI.getCurrent().add(matchView);
    matchView.beforeEnter(event);

    List<EntranceOverlayComponent> overlays = _find(EntranceOverlayComponent.class);
    assertTrue(overlays.isEmpty(), "entrance overlay must not open for a promo segment");
  }

  private Segment buildMatchSegment() {
    Segment segment = new Segment();
    segment.setId(1L);
    Show show = new Show();
    show.setName("Test Show");
    Universe universe = new Universe();
    universe.setId(1L);
    universe.setName("Default");
    show.setUniverse(universe);
    segment.setShow(show);
    SegmentType segmentType = new SegmentType();
    segmentType.setName("One on One");
    segment.setSegmentType(segmentType);

    Wrestler w1 = new Wrestler();
    w1.setName("Test Wrestler 1");
    w1.setId(1L);
    w1.getWrestlerStates().add(WrestlerState.builder().wrestler(w1).universe(universe).build());
    Wrestler w2 = new Wrestler();
    w2.setName("Test Wrestler 2");
    w2.setId(2L);
    w2.getWrestlerStates().add(WrestlerState.builder().wrestler(w2).universe(universe).build());

    SegmentParticipant p1 = new SegmentParticipant();
    p1.setSegment(segment);
    p1.setWrestler(w1);
    segment.getParticipants().add(p1);
    SegmentParticipant p2 = new SegmentParticipant();
    p2.setSegment(segment);
    p2.setWrestler(w2);
    segment.getParticipants().add(p2);

    lenient().when(securityUtils.getAuthenticatedUser()).thenReturn(Optional.empty());
    lenient().when(wrestlerService.findByIdWithDetails(1L)).thenReturn(Optional.of(w1));
    lenient().when(wrestlerService.findByIdWithDetails(2L)).thenReturn(Optional.of(w2));
    lenient()
        .when(wrestlerService.getOrCreateState(anyLong(), eq(1L)))
        .thenAnswer(inv -> {
          Long id = inv.getArgument(0);
          return (id.equals(1L) ? w1 : w2).getState(1L).orElseThrow();
        });
    return segment;
  }
}
