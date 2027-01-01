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
package com.github.javydreamercsw.management.ui.view.show;

import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javydreamercsw.base.ai.SegmentNarrationService;
import com.github.javydreamercsw.base.ai.SegmentNarrationServiceFactory;
import com.github.javydreamercsw.base.audio.EntranceAnnouncerService;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.base.ui.service.NotificationService;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.service.GameClock;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.ai.AiOnboardingService;
import com.github.javydreamercsw.management.service.drama.DramaEventService;
import com.github.javydreamercsw.management.service.expansion.ExpansionService;
import com.github.javydreamercsw.management.service.feud.FeudScriptService;
import com.github.javydreamercsw.management.service.injury.InjuryService;
import com.github.javydreamercsw.management.service.npc.NpcService;
import com.github.javydreamercsw.management.service.relationship.WrestlerRelationshipService;
import com.github.javydreamercsw.management.service.season.SeasonAwardsService;
import com.github.javydreamercsw.management.service.segment.NarrationParserService;
import com.github.javydreamercsw.management.service.segment.SegmentRuleService;
import com.github.javydreamercsw.management.service.segment.SegmentService;
import com.github.javydreamercsw.management.service.segment.type.SegmentTypeService;
import com.github.javydreamercsw.management.service.show.ShowContextFacade;
import com.github.javydreamercsw.management.service.show.ShowFacade;
import com.github.javydreamercsw.management.service.show.ShowService;
import com.github.javydreamercsw.management.service.show.planning.CardValidationResult;
import com.github.javydreamercsw.management.service.show.planning.ProposedSegment;
import com.github.javydreamercsw.management.service.show.planning.ProposedShow;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningAiService;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningService;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningContextDTO;
import com.github.javydreamercsw.management.service.show.template.ShowTemplateService;
import com.github.javydreamercsw.management.service.show.type.ShowTypeService;
import com.github.javydreamercsw.management.service.team.TeamService;
import com.github.javydreamercsw.management.service.title.ContenderSelectionService;
import com.github.javydreamercsw.management.service.title.TitleOpportunityService;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.tournament.TournamentService;
import com.github.javydreamercsw.management.service.tournament.TournamentTemplateBookingService;
import com.github.javydreamercsw.management.service.tournament.TrophyReignService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.world.ArenaService;
import com.github.javydreamercsw.management.service.wrestler.AbilityReminderTextService;
import com.github.javydreamercsw.management.service.wrestler.StartingStatsService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerFacade;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerStateHistoryService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerStatsService;
import com.github.javydreamercsw.management.ui.ViewContext;
import com.github.javydreamercsw.management.ui.view.AbstractViewTest;
import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.QueryParameters;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class ShowPlanningViewTest extends AbstractViewTest {

  @Mock private ShowService showService;
  @Mock private ShowPlanningService showPlanningService;
  @Mock private ShowPlanningAiService showPlanningAiService;
  @Mock private WrestlerRepository wrestlerRepository;
  @Mock private WrestlerService wrestlerService;
  @Mock private ShowTemplateService showTemplateService;
  private ShowPlanningView showPlanningView;
  @Mock private TitleService titleService;
  @Mock private SegmentTypeService segmentTypeService;
  @Mock private SegmentRuleService segmentRuleService;
  @Mock private NpcService npcService;
  @Mock private ObjectMapper objectMapper;
  @Mock private SegmentNarrationServiceFactory aiFactory;
  @Mock private ArenaService arenaService;
  @Mock private NotificationService notificationService;
  @Mock private UniverseContextService universeContextService;
  @Mock private ExpansionService expansionService;
  @Mock private TeamService teamService;
  @Mock private TournamentTemplateBookingService tournamentTemplateBookingService;

  @BeforeEach
  public void setUp() {
    ShowFacade showFacade =
        new ShowFacade(
            showService,
            mock(SegmentService.class),
            segmentTypeService,
            segmentRuleService,
            aiFactory,
            mock(NarrationParserService.class),
            npcService,
            mock(DramaEventService.class),
            mock(FeudScriptService.class),
            mock(ContenderSelectionService.class));
    ShowContextFacade showContextFacade =
        new ShowContextFacade(
            mock(ShowTypeService.class),
            null,
            mock(SeasonAwardsService.class),
            showTemplateService,
            showPlanningService,
            showPlanningAiService,
            arenaService,
            mock(TournamentService.class),
            tournamentTemplateBookingService,
            mock(TrophyReignService.class));
    WrestlerFacade wrestlerFacade =
        new WrestlerFacade(
            wrestlerService,
            mock(WrestlerStatsService.class),
            mock(WrestlerRelationshipService.class),
            teamService,
            mock(InjuryService.class),
            mock(TitleService.class),
            mock(TitleOpportunityService.class),
            mock(WrestlerStateHistoryService.class),
            mock(AbilityReminderTextService.class),
            mock(StartingStatsService.class));
    SecurityUtils securityUtilsMock = mock(SecurityUtils.class);
    Mockito.when(securityUtilsMock.isAdmin()).thenReturn(true);
    AiOnboardingService aiOnboardingServiceMock = mock(AiOnboardingService.class);
    Mockito.when(aiOnboardingServiceMock.evaluateGate())
        .thenReturn(AiOnboardingService.GateState.CAN_CONFIGURE);
    ViewContext viewContext =
        new ViewContext(
            notificationService,
            securityUtilsMock,
            mock(EntranceAnnouncerService.class),
            universeContextService,
            expansionService,
            mock(GameSettingService.class),
            mock(GameClock.class),
            aiOnboardingServiceMock);

    showPlanningView =
        new ShowPlanningView(
            showFacade,
            showContextFacade,
            wrestlerFacade,
            viewContext,
            wrestlerService,
            wrestlerRepository,
            titleService,
            objectMapper);
  }

  /**
   * Selects a show and awaits the value-change listener's auto-triggered context load
   * (ShowPlanningView#pendingAutoLoadForTest) before returning — callers must stub whatever the
   * load needs beforehand, since it now fires synchronously off {@code setValue}. Without this, the
   * background load races the test's own subsequent mock stubbing on the same thread-unsafe mocks
   * (observed: WrongTypeOfReturnValue from Mockito).
   */
  @SuppressWarnings("unchecked")
  private void selectShowAndAwaitAutoLoad(final Show show) {
    ComboBox<Show> showComboBox =
        (ComboBox<Show>) ReflectionTestUtils.getField(showPlanningView, "showComboBox");
    showComboBox.setValue(show);
    CompletableFuture<Void> autoLoad =
        (CompletableFuture<Void>)
            ReflectionTestUtils.getField(showPlanningView, "pendingAutoLoadForTest");
    if (autoLoad != null) {
      autoLoad.join();
    }
    MockVaadin.runUIQueue();
  }

  @Test
  @SuppressWarnings("unchecked")
  void selectShow_proposeButtonDisabledUntilContextLoadSucceeds() {
    // Regression: the button used to enable synchronously on selection, racing the async
    // context load that proposeSegments() also performs — a click could fire before any
    // context existed. It must now only enable once the load has actually completed.
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    ReflectionTestUtils.setField(showPlanningView, "objectMapper", new ObjectMapper());

    ComboBox<Show> showComboBox =
        (ComboBox<Show>) ReflectionTestUtils.getField(showPlanningView, "showComboBox");
    Button proposeButton =
        (Button) ReflectionTestUtils.getField(showPlanningView, "proposeSegmentsButton");

    showComboBox.setValue(show);
    // Immediately after selection — before the background load has had a chance to run — the
    // button must be disabled, not "enabled because a show is selected".
    assertFalse(proposeButton.isEnabled(), "Button must not enable before the context loads");

    CompletableFuture<Void> autoLoad =
        (CompletableFuture<Void>)
            ReflectionTestUtils.getField(showPlanningView, "pendingAutoLoadForTest");
    assertNotNull(autoLoad, "Selecting a show must auto-trigger a context load");
    autoLoad.join();
    MockVaadin.runUIQueue();

    assertTrue(proposeButton.isEnabled(), "Button must enable once the context load succeeds");
  }

  @Test
  @SuppressWarnings("unchecked")
  void selectShow_contextLoadFails_proposeButtonStaysDisabled() {
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showPlanningService.getShowPlanningContext(show))
        .thenThrow(new IllegalStateException("boom"));

    ComboBox<Show> showComboBox =
        (ComboBox<Show>) ReflectionTestUtils.getField(showPlanningView, "showComboBox");
    Button proposeButton =
        (Button) ReflectionTestUtils.getField(showPlanningView, "proposeSegmentsButton");

    showComboBox.setValue(show);
    CompletableFuture<Void> autoLoad =
        (CompletableFuture<Void>)
            ReflectionTestUtils.getField(showPlanningView, "pendingAutoLoadForTest");
    assertNotNull(autoLoad);
    autoLoad.join();
    MockVaadin.runUIQueue();

    assertFalse(proposeButton.isEnabled(), "A failed load must not leave the button clickable");
  }

  @Test
  @SuppressWarnings("unchecked")
  void testLoadContextWithRivalries() throws Exception {
    // Create a mock Show
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    // Mock the ComboBox to return the mock Show
    @SuppressWarnings("unchecked")
    ComboBox<Show> showComboBox = mock(ComboBox.class);
    when(showComboBox.getValue()).thenReturn(show);
    ReflectionTestUtils.setField(showPlanningView, "showComboBox", showComboBox);

    // Create a mock ShowPlanningContext
    ShowPlanningContextDTO context = new ShowPlanningContextDTO();
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(context);

    // Mock the ObjectMapper
    ObjectMapper objectMapper = new ObjectMapper();
    ReflectionTestUtils.setField(showPlanningView, "objectMapper", objectMapper);

    // Call the method to be tested
    ((CompletableFuture<Void>)
            Objects.requireNonNull(
                ReflectionTestUtils.invokeMethod(showPlanningView, "loadContext")))
        .join();
    MockVaadin.runUIQueue();

    // Verify the results
    TextArea contextArea = (TextArea) ReflectionTestUtils.getField(showPlanningView, "contextArea");
    assertEquals(
        objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(context),
        contextArea.getValue());
  }

  @Test
  @SuppressWarnings("unchecked")
  void loadContext_excludedBeatWarnings_renderedInWarningArea() {
    // ATW-978m: withheld beats must surface to the booker, not vanish silently.
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    ShowPlanningContextDTO context = new ShowPlanningContextDTO();
    context.setExcludedBeatWarnings(
        List.of(
            "Beat #1 of arc 'Lashley vs Shelton Arc' was NOT injected because Bobby Lashley is"
                + " unavailable (injury, low condition, or filtered by the show's constraints)"));
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(context);

    ObjectMapper objectMapper = new ObjectMapper();
    ReflectionTestUtils.setField(showPlanningView, "objectMapper", objectMapper);

    // Selecting the show auto-triggers loadContext(); await it instead of racing it.
    selectShowAndAwaitAutoLoad(show);

    VerticalLayout warnings =
        (VerticalLayout) ReflectionTestUtils.getField(showPlanningView, "excludedBeatsWarnings");
    assertNotNull(warnings);
    assertTrue(warnings.isVisible());
    // Header + one warning line
    assertEquals(2, warnings.getComponentCount());
  }

  @Test
  @SuppressWarnings("unchecked")
  void loadContext_noExcludedBeats_warningAreaHidden() {
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    ShowPlanningContextDTO context = new ShowPlanningContextDTO();
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(context);

    ObjectMapper objectMapper = new ObjectMapper();
    ReflectionTestUtils.setField(showPlanningView, "objectMapper", objectMapper);

    selectShowAndAwaitAutoLoad(show);

    VerticalLayout warnings =
        (VerticalLayout) ReflectionTestUtils.getField(showPlanningView, "excludedBeatsWarnings");
    assertNotNull(warnings);
    assertFalse(warnings.isVisible());
  }

  @Test
  @SuppressWarnings("unchecked")
  void loadContextTest() throws Exception {
    // Create a mock Show
    long showId = 1L;
    Show show = new Show();
    show.setId(showId);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    // Create a mock ShowPlanningContext — stub before selecting so the auto-triggered load
    // (fired by setValue below) doesn't race this stubbing call on a background thread.
    ShowPlanningContextDTO context = new ShowPlanningContextDTO();
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(context);

    // Mock the ObjectMapper
    ObjectMapper objectMapper = new ObjectMapper();
    ReflectionTestUtils.setField(showPlanningView, "objectMapper", objectMapper);

    // Selecting the show auto-triggers loadContext(); await it before further stubbing.
    selectShowAndAwaitAutoLoad(show);
    assertNotNull(ReflectionTestUtils.getField(showPlanningView, "showComboBox"));

    ProposedShow proposedShow = new ProposedShow();
    ProposedSegment segment1 = new ProposedSegment();
    segment1.setType("Match");
    segment1.setNarration("A vs B");
    segment1.setTeams(List.of(List.of("A"), List.of("B")));
    ProposedSegment segment2 = new ProposedSegment();
    segment2.setType("Promo");
    segment2.setNarration("C speaks");
    segment2.setTeams(List.of(List.of("C")));
    proposedShow.setSegments(List.of(segment1, segment2));
    when(showPlanningAiService.planShow(any())).thenReturn(proposedShow);

    // Ensure the grid is initialized if not already
    Grid<ProposedSegment> grid =
        (Grid<ProposedSegment>)
            ReflectionTestUtils.getField(showPlanningView, "proposedSegmentsGrid");
    if (grid == null) {
      grid = new Grid<>(ProposedSegment.class);
      ReflectionTestUtils.setField(showPlanningView, "proposedSegmentsGrid", grid);
    }
    // Ensure AI factory returns a non-empty list so proposeSegments() does not return early
    when(aiFactory.getAvailableServicesInPriorityOrder())
        .thenReturn(List.of(mock(SegmentNarrationService.class)));
    ((CompletableFuture<Void>)
            Objects.requireNonNull(
                ReflectionTestUtils.invokeMethod(showPlanningView, "proposeSegments")))
        .join();
    MockVaadin.runUIQueue();

    // Verify the results
    TextArea contextArea = (TextArea) ReflectionTestUtils.getField(showPlanningView, "contextArea");
    assertEquals(
        objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(context),
        contextArea.getValue());

    Grid<ProposedSegment> proposedSegmentsGrid =
        (Grid<ProposedSegment>)
            ReflectionTestUtils.getField(showPlanningView, "proposedSegmentsGrid");
    List<ProposedSegment> items = proposedSegmentsGrid.getGenericDataView().getItems().toList();
    assertEquals(2, items.size());
    assertEquals("Match", items.get(0).getType());
    assertEquals("Promo", items.get(1).getType());
  }

  @Test
  @SuppressWarnings("unchecked")
  void setParameterTest() throws Exception {
    // Create a mock Show
    long showId = 1L;
    Show show = new Show();
    show.setId(showId);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showService.getShowById(showId)).thenReturn(Optional.of(show));

    // Create a mock ShowPlanningContext — stub before setParameter, which selects the show and
    // triggers the auto-load on a background thread.
    ShowPlanningContextDTO context = new ShowPlanningContextDTO();
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(context);

    // Mock the ObjectMapper
    ObjectMapper objectMapper = new ObjectMapper();
    ReflectionTestUtils.setField(showPlanningView, "objectMapper", objectMapper);

    // Call the method to be tested
    showPlanningView.setParameter(mock(BeforeEvent.class), showId);
    CompletableFuture<Void> autoLoad =
        (CompletableFuture<Void>)
            ReflectionTestUtils.getField(showPlanningView, "pendingAutoLoadForTest");
    if (autoLoad != null) {
      autoLoad.join();
    }
    MockVaadin.runUIQueue();

    ProposedShow proposedShow = new ProposedShow();
    ProposedSegment segment1 = new ProposedSegment();
    segment1.setType("Match");
    segment1.setNarration("A vs B");
    segment1.setTeams(List.of(List.of("A"), List.of("B")));
    proposedShow.setSegments(List.of(segment1));
    when(showPlanningAiService.planShow(any())).thenReturn(proposedShow);

    // Ensure the grid is initialized if not already
    Grid<ProposedSegment> grid =
        (Grid<ProposedSegment>)
            ReflectionTestUtils.getField(showPlanningView, "proposedSegmentsGrid");
    if (grid == null) {
      grid = new Grid<>(ProposedSegment.class);
      ReflectionTestUtils.setField(showPlanningView, "proposedSegmentsGrid", grid);
    }
    // Ensure AI factory returns a non-empty list so proposeSegments() does not return early
    when(aiFactory.getAvailableServicesInPriorityOrder())
        .thenReturn(List.of(mock(SegmentNarrationService.class)));
    ((CompletableFuture<Void>)
            Objects.requireNonNull(
                ReflectionTestUtils.invokeMethod(showPlanningView, "proposeSegments")))
        .join();
    MockVaadin.runUIQueue();

    // Verify the results
    ComboBox<Show> showComboBox =
        (ComboBox<Show>) ReflectionTestUtils.getField(showPlanningView, "showComboBox");
    assertEquals(show, showComboBox.getValue());

    TextArea contextArea = (TextArea) ReflectionTestUtils.getField(showPlanningView, "contextArea");
    assertEquals(
        objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(context),
        contextArea.getValue());

    Grid<ProposedSegment> proposedSegmentsGrid =
        (Grid<ProposedSegment>)
            ReflectionTestUtils.getField(showPlanningView, "proposedSegmentsGrid");
    List<ProposedSegment> items = proposedSegmentsGrid.getGenericDataView().getItems().toList();
    assertEquals(1, items.size());
    assertEquals("Match", items.get(0).getType());
  }

  @Test
  @SuppressWarnings("unchecked")
  void setParameter_alreadySelectedShow_reloadsContext() throws Exception {
    // setParameter() must explicitly reload when navigating to the already-selected show's URL:
    // setValue() on an unchanged value fires no ValueChangeEvent, so without the explicit
    // loadContext() there the deep-link refresh would silently do nothing.
    Show show = new Show();
    show.setId(2L);
    show.setName("Already Selected");
    show.setShowDate(LocalDate.now());

    when(showService.getShowById(2L)).thenReturn(Optional.of(show));
    ShowPlanningContextDTO context = new ShowPlanningContextDTO();
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(context);
    ObjectMapper objectMapper = new ObjectMapper();
    ReflectionTestUtils.setField(showPlanningView, "objectMapper", objectMapper);

    // First navigation selects the show and auto-loads.
    showPlanningView.setParameter(mock(BeforeEvent.class), 2L);
    CompletableFuture<Void> firstLoad =
        (CompletableFuture<Void>)
            ReflectionTestUtils.getField(showPlanningView, "pendingAutoLoadForTest");
    if (firstLoad != null) {
      firstLoad.join();
    }
    MockVaadin.runUIQueue();

    // Second navigation to the same show: setValue() is a no-op, so the explicit reload in
    // setParameter must fire its own loadContext() (pendingAutoLoadForTest is reassigned).
    showPlanningView.setParameter(mock(BeforeEvent.class), 2L);
    CompletableFuture<Void> secondLoad =
        (CompletableFuture<Void>)
            ReflectionTestUtils.getField(showPlanningView, "pendingAutoLoadForTest");
    assertNotNull(secondLoad, "Re-navigating to the selected show must trigger a fresh load");
    secondLoad.join();
    MockVaadin.runUIQueue();

    TextArea contextArea = (TextArea) ReflectionTestUtils.getField(showPlanningView, "contextArea");
    assertEquals(
        objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(context),
        contextArea.getValue());
    verify(showPlanningService, Mockito.times(2)).getShowPlanningContext(show);
  }

  @Test
  @SuppressWarnings("unchecked")
  void approvePlanning_withValidCard_callsApproveSegments() {
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    // Stub before selecting: setValue below auto-triggers a background loadContext() call
    // against the same showPlanningService mock used for validateCard() below.
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    selectShowAndAwaitAutoLoad(show);

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Match");
    seg.setTeams(List.of(List.of("A"), List.of("B")));
    ReflectionTestUtils.setField(showPlanningView, "segments", List.of(seg));

    // No errors, no warnings
    when(showPlanningService.validateCard(any(Show.class), any()))
        .thenReturn(new CardValidationResult(List.of(), List.of()));

    ReflectionTestUtils.invokeMethod(showPlanningView, "approvePlanning");

    verify(showPlanningService).approveSegments(eq(show), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void approvePlanning_withHardError_doesNotCallApproveSegments() {
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    selectShowAndAwaitAutoLoad(show);

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Match");
    seg.setTeams(List.of(List.of("A"), List.of("B")));
    ReflectionTestUtils.setField(showPlanningView, "segments", List.of(seg));

    // Hard error — stipulation required
    when(showPlanningService.validateCard(any(Show.class), any()))
        .thenReturn(
            new CardValidationResult(List.of("STIPULATION_REQUIRED: A vs B (heat=35)"), List.of()));

    ReflectionTestUtils.invokeMethod(showPlanningView, "approvePlanning");

    verify(showPlanningService, never()).approveSegments(any(), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void approvePlanning_withWarningsOnly_doesNotImmediatelyCallApproveSegments() {
    // When there are MUST_BOOK warnings, the view should show a confirmation dialog
    // rather than immediately calling approveSegments
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    selectShowAndAwaitAutoLoad(show);

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Match");
    seg.setTeams(List.of(List.of("A"), List.of("B")));
    ReflectionTestUtils.setField(showPlanningView, "segments", List.of(seg));

    // No errors, but warnings — booker must confirm
    when(showPlanningService.validateCard(any(Show.class), any()))
        .thenReturn(
            new CardValidationResult(List.of(), List.of("MUST_BOOK: Alpha vs Beta (heat=15)")));

    ReflectionTestUtils.invokeMethod(showPlanningView, "approvePlanning");

    // approveSegments should NOT be called yet — dialog confirmation is pending
    verify(showPlanningService, never()).approveSegments(any(), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void approvePlanning_tournamentPayoffWarning_showsConfirmDialogFirst() {
    // ATW-xbn4: a hosted tournament whose bracket cannot finish before this card triggers a
    // confirm dialog instead of immediate approval — the booker can go back and pace more.
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    selectShowAndAwaitAutoLoad(show);

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Match");
    seg.setTeams(List.of(List.of("A"), List.of("B")));
    ReflectionTestUtils.setField(showPlanningView, "segments", List.of(seg));

    when(showPlanningService.validateCard(any(Show.class), any()))
        .thenReturn(new CardValidationResult(List.of(), List.of()));
    when(tournamentTemplateBookingService.payoffCatchUpWarnings(show))
        .thenReturn(List.of("Crown Cup cannot finish before its payoff show 'Test Show'"));

    ReflectionTestUtils.invokeMethod(showPlanningView, "approvePlanning");

    // The advisory holds approval — confirmation is pending.
    verify(showPlanningService, never()).approveSegments(any(), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void approvePlanning_injuredParticipant_showsConfirmDialogFirst() {
    // ATW-1nyv: a card that books an unavailable wrestler (active injury / below rest threshold)
    // must surface the confirm dialog before approval — same advisory pattern as the tournament
    // payoff warning. Approval is held until the booker confirms.
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    selectShowAndAwaitAutoLoad(show);

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Match");
    seg.setTeams(List.of(List.of("A"), List.of("B")));
    ReflectionTestUtils.setField(showPlanningView, "segments", List.of(seg));

    when(showPlanningService.validateCard(any(Show.class), any()))
        .thenReturn(new CardValidationResult(List.of(), List.of()));
    when(showPlanningService.injuredParticipantWarnings(eq(show), any()))
        .thenReturn(List.of("1st segment (Singles Match — A — B) books A — active injury"));

    ReflectionTestUtils.invokeMethod(showPlanningView, "approvePlanning");

    // The advisory holds approval — confirmation is pending.
    verify(showPlanningService, never()).approveSegments(any(), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void approvePlanning_injuryPreFlightFails_continuesToTournamentCheck() {
    // The injury pre-flight failing must never block approval — it is advisory only; approval
    // continues into the tournament-payoff check and then approves with no further warnings.
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    selectShowAndAwaitAutoLoad(show);

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Match");
    seg.setTeams(List.of(List.of("A"), List.of("B")));
    ReflectionTestUtils.setField(showPlanningView, "segments", List.of(seg));

    when(showPlanningService.validateCard(any(Show.class), any()))
        .thenReturn(new CardValidationResult(List.of(), List.of()));
    when(showPlanningService.injuredParticipantWarnings(eq(show), any()))
        .thenThrow(new IllegalStateException("boom"));

    ReflectionTestUtils.invokeMethod(showPlanningView, "approvePlanning");

    verify(showPlanningService).approveSegments(eq(show), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void approvePlanning_tournamentPayoffPreFlightFails_approvesAnyway() {
    // The pre-flight itself failing must never block approval — it is advisory only.
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    selectShowAndAwaitAutoLoad(show);

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Match");
    seg.setTeams(List.of(List.of("A"), List.of("B")));
    ReflectionTestUtils.setField(showPlanningView, "segments", List.of(seg));

    when(showPlanningService.validateCard(any(Show.class), any()))
        .thenReturn(new CardValidationResult(List.of(), List.of()));
    when(tournamentTemplateBookingService.payoffCatchUpWarnings(show))
        .thenThrow(new IllegalStateException("boom"));

    ReflectionTestUtils.invokeMethod(showPlanningView, "approvePlanning");

    verify(showPlanningService).approveSegments(eq(show), any());
  }

  @Test
  @SuppressWarnings("unchecked")
  void proposedSegmentsGrid_tournamentRow_rendersSourceBadge() {
    // ATW-xbn4: deterministic rows carry a highlighted source badge — tournament slots included
    // (scripted-beat badge already covered by integration docs tests). The badge column's
    // renderer builds during grid attach, so this guards the view constructing cleanly with
    // tournament rows on the card.
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    selectShowAndAwaitAutoLoad(show);

    ProposedSegment tournamentRow = new ProposedSegment();
    tournamentRow.setType("One on One");
    tournamentRow.setSource("Tournament");
    ProposedSegment aiRow = new ProposedSegment();
    aiRow.setType("Match");
    ReflectionTestUtils.setField(showPlanningView, "segments", List.of(tournamentRow, aiRow));

    Grid<ProposedSegment> grid =
        (Grid<ProposedSegment>)
            ReflectionTestUtils.getField(showPlanningView, "proposedSegmentsGrid");
    MockVaadin.runUIQueue();

    assertFalse(grid.getColumns().isEmpty(), "The card grid must render with its columns");
  }

  @Test
  @SuppressWarnings("unchecked")
  void proposeSegments_segmentWithRules_gridItemHasRules() throws Exception {
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    // Stub before selecting: setValue below auto-triggers a background loadContext() call.
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    ObjectMapper objectMapper = new ObjectMapper();
    ReflectionTestUtils.setField(showPlanningView, "objectMapper", objectMapper);
    selectShowAndAwaitAutoLoad(show);

    ProposedSegment segment = new ProposedSegment();
    segment.setType("One on One");
    segment.setTeams(List.of(List.of("A"), List.of("B")));
    segment.setRules(List.of("Steel Cage"));

    ProposedShow proposedShow = new ProposedShow();
    proposedShow.setSegments(List.of(segment));
    when(showPlanningAiService.planShow(any())).thenReturn(proposedShow);

    when(aiFactory.getAvailableServicesInPriorityOrder())
        .thenReturn(List.of(mock(SegmentNarrationService.class)));

    ((CompletableFuture<Void>)
            ReflectionTestUtils.invokeMethod(showPlanningView, "proposeSegments"))
        .join();
    MockVaadin.runUIQueue();

    Grid<ProposedSegment> grid =
        (Grid<ProposedSegment>)
            ReflectionTestUtils.getField(showPlanningView, "proposedSegmentsGrid");
    List<ProposedSegment> items = grid.getGenericDataView().getItems().toList();

    assertEquals(1, items.size());
    assertEquals(List.of("Steel Cage"), items.get(0).getRules());
  }

  @Test
  void testNavigateToShowDetails() {
    // Create a mock Show
    long showId = 1L;
    Show show = new Show();
    show.setId(showId);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());

    // Selecting the show auto-triggers loadContext(); stub harmlessly and await it before the
    // navigation assertions below (the mock's default null return is otherwise caught internally
    // but leaves a background task racing this test's teardown).
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    selectShowAndAwaitAutoLoad(show);

    // Temporarily swap Karibu UI with a mock to capture navigation calls
    UI karibuUI = UI.getCurrent();
    UI ui = mock(UI.class);
    UI.setCurrent(ui);

    try {
      // Get the button and click it
      Button viewDetailsButton =
          (Button) ReflectionTestUtils.getField(showPlanningView, "viewDetailsButton");
      viewDetailsButton.click();

      // Verify that navigate was called with the correct parameters
      verify(ui).navigate(eq(ShowDetailView.class), eq(showId), any(QueryParameters.class));
    } finally {
      UI.setCurrent(karibuUI);
    }
  }

  @Test
  @SuppressWarnings("unchecked")
  void noAi_showsSetUpAiButton_opensOnboardingDialog() {
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(LocalDate.now());
    when(showPlanningService.getShowPlanningContext(show)).thenReturn(new ShowPlanningContextDTO());
    ReflectionTestUtils.setField(showPlanningView, "objectMapper", new ObjectMapper());
    selectShowAndAwaitAutoLoad(show);

    // AI factory empty → proposeSegments takes the no-AI error branch
    when(aiFactory.getAvailableServicesInPriorityOrder()).thenReturn(List.of());
    ((CompletableFuture<Void>)
            Objects.requireNonNull(
                ReflectionTestUtils.invokeMethod(showPlanningView, "proposeSegments")))
        .join();
    MockVaadin.runUIQueue();

    // The error notification carries the "Set up AI…" entry point (overlay → UI-level lookup)
    Button setUpAi = _get(Button.class, spec -> spec.withText("Set up AI…"));
    setUpAi.click();

    Dialog dialog = _get(Dialog.class, spec -> spec.withId("ai-onboarding-dialog"));
    Assertions.assertThat(dialog.isOpened()).isTrue();
  }
}
