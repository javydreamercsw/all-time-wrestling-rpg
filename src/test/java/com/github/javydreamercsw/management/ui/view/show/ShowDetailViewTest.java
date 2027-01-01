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

import static com.github.mvysny.kaributesting.v10.LocatorJ._find;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.ai.SegmentNarrationConfig;
import com.github.javydreamercsw.base.ai.SegmentNarrationController;
import com.github.javydreamercsw.base.ai.SegmentNarrationServiceFactory;
import com.github.javydreamercsw.base.audio.EntranceAnnouncerService;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.base.ui.service.NotificationService;
import com.github.javydreamercsw.management.domain.AdjudicationStatus;
import com.github.javydreamercsw.management.domain.commentator.CommentaryTeamRepository;
import com.github.javydreamercsw.management.domain.feud.FeudScript;
import com.github.javydreamercsw.management.domain.feud.FeudScriptBeat;
import com.github.javydreamercsw.management.domain.league.LeagueRepository;
import com.github.javydreamercsw.management.domain.league.MatchFulfillmentRepository;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.export.ShowExportService;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentRepository;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplate;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplateSegmentAssignment;
import com.github.javydreamercsw.management.domain.show.type.ShowType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.tournament.Tournament;
import com.github.javydreamercsw.management.domain.tournament.TournamentMatch;
import com.github.javydreamercsw.management.domain.tournament.TournamentMatchRepository;
import com.github.javydreamercsw.management.domain.tournament.TournamentRound;
import com.github.javydreamercsw.management.domain.universe.UniverseRepository;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.event.inbox.AdjudicationProgressBroadcaster;
import com.github.javydreamercsw.management.service.GameClock;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.ai.AiOnboardingService;
import com.github.javydreamercsw.management.service.drama.DramaEventService;
import com.github.javydreamercsw.management.service.expansion.ExpansionService;
import com.github.javydreamercsw.management.service.feud.FeudScriptService;
import com.github.javydreamercsw.management.service.injury.InjuryService;
import com.github.javydreamercsw.management.service.npc.NpcService;
import com.github.javydreamercsw.management.service.relationship.WrestlerRelationshipService;
import com.github.javydreamercsw.management.service.ringside.RingsideActionService;
import com.github.javydreamercsw.management.service.rivalry.RivalryService;
import com.github.javydreamercsw.management.service.season.SeasonAwardsService;
import com.github.javydreamercsw.management.service.season.SeasonService;
import com.github.javydreamercsw.management.service.segment.NarrationParserService;
import com.github.javydreamercsw.management.service.segment.SegmentRuleService;
import com.github.javydreamercsw.management.service.segment.SegmentService;
import com.github.javydreamercsw.management.service.segment.type.SegmentTypeService;
import com.github.javydreamercsw.management.service.show.ShowContextFacade;
import com.github.javydreamercsw.management.service.show.ShowFacade;
import com.github.javydreamercsw.management.service.show.ShowService;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningAiService;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningService;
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
import com.github.javydreamercsw.management.ui.view.segment.NarrationDialog;
import com.github.mvysny.kaributesting.v10.LocatorJ;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.listbox.ListBox;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.theme.lumo.LumoUtility;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.core.env.Environment;
import org.springframework.test.util.ReflectionTestUtils;

class ShowDetailViewTest extends AbstractViewTest {

  @Mock private ShowService showService;
  @Mock private SegmentService segmentService;
  @Mock private SegmentRepository segmentRepository;
  @Mock private SegmentTypeService segmentTypeService;
  @Mock private WrestlerRepository wrestlerRepository;
  @Mock private NpcService npcService;
  @Mock private WrestlerService wrestlerService;
  @Mock private WrestlerStatsService wrestlerStatsService;
  @Mock private TitleService titleService;
  @Mock private SegmentRuleService segmentRuleService;
  @Mock private ShowTypeService showTypeService;
  @Mock private SeasonService seasonService;
  @Mock private ShowTemplateService showTemplateService;
  @Mock private RivalryService rivalryService;
  @Mock private ShowPlanningService showPlanningService;
  @Mock private SegmentNarrationConfig segmentNarrationConfig;
  @Mock private SegmentNarrationServiceFactory segmentNarrationServiceFactory;
  @Mock private Environment env;
  @Mock private SegmentNarrationController segmentNarrationController;
  @Mock private AdjudicationProgressBroadcaster adjudicationProgressBroadcaster;
  @Mock private MatchFulfillmentRepository matchFulfillmentRepository;
  @Mock private UniverseRepository universeRepository;
  @Mock private UniverseContextService universeContextService;
  @Mock private CommentaryTeamRepository commentaryTeamRepository;
  @Mock private RingsideActionService ringsideActionService;
  @Mock private ArenaService arenaService;
  @Mock private NotificationService notificationService;
  @Mock private WrestlerRelationshipService relationshipService;
  @Mock private SecurityUtils securityUtils;
  @Mock private NarrationParserService narrationParserService;
  @Mock private ExpansionService expansionService;
  @Mock private ShowPlanningAiService showPlanningAiService;
  @Mock private TeamService teamService;
  @Mock private FeudScriptService feudScriptService;
  @Mock private TournamentMatchRepository tournamentMatchRepository;
  @Mock private TournamentService tournamentService;
  @Mock private TournamentTemplateBookingService tournamentTemplateBookingService;
  @Mock private ContenderSelectionService contenderSelectionService;

  @BeforeEach
  public void setUp() {
    // mocks initialized by AbstractViewTest.setupKaribu()
  }

  @Test
  void testEditSegmentResetsAdjudicationStatus() {
    try (MockedStatic<Notification> mocked = Mockito.mockStatic(Notification.class)) {
      mocked
          .when(() -> Notification.show(anyString(), anyInt(), any(Notification.Position.class)))
          .thenReturn(mock(Notification.class));

      ShowType showType = new ShowType();
      showType.setName("Test Show Type");
      showType.setDescription("Test Description");

      Show show = new Show();
      show.setName("Test Show");
      show.setDescription("Test Description");
      show.setType(showType);

      SegmentType segmentType = new SegmentType();
      segmentType.setName("Test Segment Type");

      Segment segment = new Segment();
      segment.setId(10L);
      segment.setShow(show);
      segment.setAdjudicationStatus(AdjudicationStatus.ADJUDICATED);
      segment.setSegmentType(segmentType);
      when(segmentService.updateSegment(any(Segment.class))).thenReturn(segment);

      Wrestler wrestler1 = new Wrestler();
      wrestler1.setId(1L);
      wrestler1.setName("Wrestler 1");

      Wrestler wrestler2 = new Wrestler();
      wrestler2.setId(2L);
      wrestler2.setName("Wrestler 2");

      Set<Wrestler> wrestlers = new HashSet<>(Arrays.asList(wrestler1, wrestler2));

      ShowDetailView showDetailView = buildView(mock(SecurityUtils.class));
      Map<Integer, List<Wrestler>> teamMap = new LinkedHashMap<>();
      teamMap.put(1, List.of(wrestler1));
      teamMap.put(2, List.of(wrestler2));
      ReflectionTestUtils.invokeMethod(
          showDetailView,
          "validateAndSaveSegment",
          show,
          segmentType,
          teamMap,
          Collections.emptySet(),
          Collections.emptySet(),
          segment);

      assertEquals(AdjudicationStatus.PENDING, segment.getAdjudicationStatus());
    }
  }

  @Test
  void testContenderMatchSaveShowsRankingWarning() {
    try (MockedStatic<Notification> mocked = Mockito.mockStatic(Notification.class)) {
      mocked
          .when(() -> Notification.show(anyString(), anyInt(), any(Notification.Position.class)))
          .thenReturn(mock(Notification.class));

      ShowType showType = new ShowType();
      showType.setName("Test Show Type");
      showType.setDescription("Test Description");

      Show show = new Show();
      show.setName("Test Show");
      show.setDescription("Test Description");
      show.setType(showType);

      SegmentType segmentType = new SegmentType();
      segmentType.setName("Test Segment Type");

      Segment segment = new Segment();
      segment.setId(10L);
      segment.setShow(show);
      segment.setAdjudicationStatus(AdjudicationStatus.ADJUDICATED);
      segment.setSegmentType(segmentType);
      segment.setContenderMatch(true);
      when(segmentService.updateSegment(any(Segment.class))).thenReturn(segment);

      Wrestler wrestler1 = new Wrestler();
      wrestler1.setId(1L);
      wrestler1.setName("Wrestler 1");

      Wrestler wrestler2 = new Wrestler();
      wrestler2.setId(2L);
      wrestler2.setName("Wrestler 2");

      Title world = new Title();
      world.setId(7L);
      world.setName("ATW World");
      segment.getTitles().add(world);

      when(contenderSelectionService.contendersMissingRankingCriteria(
              eq(world), any(Collection.class)))
          .thenReturn(List.of(wrestler1));

      ShowDetailView showDetailView = buildView(mock(SecurityUtils.class));
      Map<Integer, List<Wrestler>> teamMap = new LinkedHashMap<>();
      teamMap.put(1, List.of(wrestler1));
      teamMap.put(2, List.of(wrestler2));
      ReflectionTestUtils.invokeMethod(
          showDetailView,
          "validateAndSaveSegment",
          show,
          segmentType,
          teamMap,
          Collections.emptySet(),
          Collections.emptySet(),
          segment);

      verify(notificationService).showWarning(contains("Ranking warning"));
      verify(contenderSelectionService)
          .contendersMissingRankingCriteria(eq(world), any(Collection.class));
    }
  }

  @Test
  void testEditDialogContenderMatchWarnsOnRankingCriteria() {
    // The edit-segment dialog's save callback delegates to warnIfContenderMatchMissingRanking —
    // the raw-SegmentService save path must show the same ranking advisory as the add path.
    ShowDetailView showDetailView = buildView(mock(SecurityUtils.class));

    Segment contenderMatch = new Segment();
    contenderMatch.setContenderMatch(true);
    Title world = new Title();
    world.setId(7L);
    world.setName("ATW World");
    contenderMatch.getTitles().add(world);
    Wrestler unranked = new Wrestler();
    unranked.setId(3L);
    unranked.setName("Unranked Jobber");
    when(contenderSelectionService.contendersMissingRankingCriteria(eq(world), any()))
        .thenReturn(List.of(unranked));

    ReflectionTestUtils.invokeMethod(
        showDetailView, "warnIfContenderMatchMissingRanking", contenderMatch, List.of(unranked));
    verify(notificationService).showWarning(contains("Ranking warning"));

    // A non-contender segment never consults the gate.
    Mockito.clearInvocations(contenderSelectionService, notificationService);
    Segment plainSegment = new Segment();
    plainSegment.setContenderMatch(false);
    ReflectionTestUtils.invokeMethod(
        showDetailView, "warnIfContenderMatchMissingRanking", plainSegment, List.of(unranked));
    verify(contenderSelectionService, Mockito.never())
        .contendersMissingRankingCriteria(any(), any());
    verify(notificationService, Mockito.never()).showWarning(anyString());
  }

  @Test
  void testSegmentReordering() {
    try (MockedStatic<Notification> mocked = Mockito.mockStatic(Notification.class)) {
      mocked
          .when(() -> Notification.show(anyString(), anyInt(), any(Notification.Position.class)))
          .thenReturn(mock(Notification.class));

      ShowType showType = new ShowType();
      showType.setName("Test Show Type");
      showType.setDescription("Test Description");

      Show show = new Show();
      show.setId(1L);
      show.setName("Test Show");
      show.setDescription("Test Description");
      show.setType(showType);

      SegmentType segmentType = new SegmentType();
      segmentType.setName("Test Segment Type");

      Segment segment1 = new Segment();
      segment1.setId(10L);
      segment1.setShow(show);
      segment1.setSegmentOrder(1);
      segment1.setSegmentType(segmentType);
      when(segmentRepository.save(any(Segment.class)))
          .thenAnswer(invocation -> invocation.getArgument(0));
      when(segmentRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

      Segment segment2 = new Segment();
      segment2.setId(11L);
      segment2.setShow(show);
      segment2.setSegmentOrder(2);
      segment2.setSegmentType(segmentType);

      List<Segment> initialSegments = new ArrayList<>(Arrays.asList(segment1, segment2));

      when(showService.getShowById(any())).thenReturn(Optional.of(show));
      when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
          .thenReturn(initialSegments);
      when(segmentRepository.findByShow(any(Show.class))).thenReturn(initialSegments);

      ShowDetailView showDetailView = buildView(mock(SecurityUtils.class));
      BeforeEvent beforeEvent = Mockito.mock(BeforeEvent.class);
      Mockito.when(beforeEvent.getLocation()).thenReturn(new Location(""));
      showDetailView.setParameter(beforeEvent, show.getId());

      ReflectionTestUtils.setField(showDetailView, "currentShow", show);
      ReflectionTestUtils.setField(showDetailView, "segmentsGrid", mock(Grid.class));
      ReflectionTestUtils.setField(
          showDetailView, "segmentOrder", new ArrayList<>(Arrays.asList(segment1, segment2)));

      // Reordering is instant — no DB call, just rearranges in-memory list
      showDetailView.moveSegmentInMemory(segment1, 1);

      @SuppressWarnings("unchecked")
      List<Segment> order =
          (List<Segment>) ReflectionTestUtils.getField(showDetailView, "segmentOrder");
      assertSame(segment2, order.get(0), "segment2 should now be first");
      assertSame(segment1, order.get(1), "segment1 should now be second");

      // Persisting writes the new order to the DB
      ReflectionTestUtils.invokeMethod(showDetailView, "persistSegmentOrder");

      @SuppressWarnings("unchecked")
      ArgumentCaptor<List<Segment>> captor = ArgumentCaptor.forClass(List.class);
      Mockito.verify(segmentRepository, Mockito.timeout(2000)).saveAll(captor.capture());
      List<Segment> saved = captor.getValue();
      assertSame(segment2, saved.get(0));
      assertSame(segment1, saved.get(1));
      assertEquals(1, saved.get(0).getSegmentOrder());
      assertEquals(2, saved.get(1).getSegmentOrder());
    }
  }

  @Test
  void viewerRole_adjudicateAndAddSegmentButtonsHidden() {
    when(securityUtils.isViewer()).thenReturn(true);

    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setType(showType);

    when(showService.getShowById(any())).thenReturn(Optional.of(show));
    when(segmentRepository.findByShow(any(Show.class))).thenReturn(Collections.emptyList());
    when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(Collections.emptyList());

    ShowDetailView view = buildView(securityUtils);
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    assertThat(ReflectionTestUtils.getField(view, "adjudicateButton"))
        .as("adjudicateButton must not be created for VIEWER")
        .isNull();
    assertThat(ReflectionTestUtils.getField(view, "addSegmentButton"))
        .as("addSegmentButton must not be created for VIEWER")
        .isNull();
  }

  @Test
  void nonViewerRole_adjudicateAndAddSegmentButtonsVisible() {
    when(securityUtils.isViewer()).thenReturn(false);

    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setType(showType);

    when(showService.getShowById(any())).thenReturn(Optional.of(show));
    when(segmentRepository.findByShow(any(Show.class))).thenReturn(Collections.emptyList());
    when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(Collections.emptyList());

    ShowDetailView view = buildView(securityUtils);
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    Button adjudicate = (Button) ReflectionTestUtils.getField(view, "adjudicateButton");
    Button addSegment = (Button) ReflectionTestUtils.getField(view, "addSegmentButton");
    assertThat(adjudicate.isVisible()).isTrue();
    assertThat(addSegment.isVisible()).isTrue();
  }

  @Test
  void deleteSegment_arcLinked_dialogMentionsArcName() {
    Segment segment = new Segment();
    segment.setId(77L);

    FeudScript script = new FeudScript();
    script.setName("The Bloodline Saga");

    FeudScriptBeat beat = new FeudScriptBeat();
    beat.setScript(script);
    beat.setBeatOrder(2);
    beat.setActualSegment(segment);

    Mockito.when(feudScriptService.findBeatForSegment(segment)).thenReturn(Optional.of(beat));

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    ReflectionTestUtils.invokeMethod(view, "deleteSegment", segment);

    Dialog dialog = LocatorJ._get(Dialog.class);
    String dialogText =
        dialog
            .getChildren()
            .filter(c -> c instanceof Paragraph)
            .map(c -> ((Paragraph) c).getText())
            .collect(Collectors.joining(" "));
    assertThat(dialogText).contains("The Bloodline Saga");
    assertThat(dialogText).contains("beat #2");
  }

  @Test
  void confirmDialog_showsNarrationListAndWarnings_adjudicateAnywayButton() {
    // 2.13.0: pre-flight returns both lists — the dialog shows the narration list (info)
    // and the missing-winner warning, and the confirm button becomes "Adjudicate Anyway".
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(50L);
    show.setName("Pre-flight Show");
    show.setType(showType);

    Mockito.when(showService.getShowById(50L)).thenReturn(Optional.of(show));
    Mockito.when(showService.getAdjudicationPreFlight(50L))
        .thenReturn(
            new ShowService.AdjudicationPreFlight(
                List.of("Match 1 — Wrestler A vs Wrestler B (no winner)"),
                List.of("Match 1 — Wrestler A vs Wrestler B"),
                true,
                List.of(),
                List.of(),
                1));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    ReflectionTestUtils.setField(view, "currentShow", show);

    ReflectionTestUtils.invokeMethod(view, "confirmThenAdjudicate", show);

    AdjudicationPreFlightDialog dialog = LocatorJ._get(AdjudicationPreFlightDialog.class);
    // The custom dialog exposes its actions as footer Buttons (not ConfirmDialog properties).
    assertThat(findButtonText(dialog, "Adjudicate Anyway")).isNotNull();
    assertThat(findButtonText(dialog, "Go Back")).isNotNull();
    StringBuilder dialogText = new StringBuilder();
    collectComponentText(dialog, dialogText);
    assertThat(dialogText.toString()).contains("AI narration will be generated for 1 segment(s)");
    assertThat(dialogText.toString()).contains("no winner selected");
    // The lists must scroll, not overlap: each ListBox clips its items with overflow-y auto
    // (a bare maxHeight lets long lists paint over the content below — seen in the sandbox).
    ListBox<String> narrateList = findListBox(dialog);
    assertThat(narrateList).isNotNull();
    assertThat(narrateList.getElement().getStyle().get("overflowY")).isEqualTo("auto");
  }

  /**
   * Finds a button by exact text anywhere in the current UI (dialog slots included); null when
   * absent.
   */
  private static Button findButtonText(Component root, String text) {
    return LocatorJ._find(Button.class).stream()
        .filter(b -> text.equals(b.getText()))
        .findFirst()
        .orElse(null);
  }

  @SuppressWarnings("unchecked")
  private static RadioButtonGroup<String> findRadioGroupById(Component root, String id) {
    if (root instanceof RadioButtonGroup<?> rg && id.equals(rg.getId().orElse(null))) {
      return (RadioButtonGroup<String>) rg;
    }
    for (Component child : root.getChildren().toList()) {
      RadioButtonGroup<String> found = findRadioGroupById(child, id);
      if (found != null) {
        return found;
      }
    }
    return null;
  }

  private static Div findDivById(Component root, String id) {
    if (root instanceof Div div && id.equals(div.getId().orElse(null))) {
      return div;
    }
    for (Component child : root.getChildren().toList()) {
      Div found = findDivById(child, id);
      if (found != null) {
        return found;
      }
    }
    return null;
  }

  private static ListBox<String> findListBox(Component root) {
    if (root instanceof ListBox<?>) {
      @SuppressWarnings("unchecked")
      ListBox<String> box = (ListBox<String>) root;
      return box;
    }
    for (Component child : root.getChildren().toList()) {
      ListBox<String> found = findListBox(child);
      if (found != null) {
        return found;
      }
    }
    return null;
  }

  private static void collectComponentText(Component component, StringBuilder sb) {
    String own = component.getElement().getText();
    if (own != null && !own.isBlank()) {
      sb.append(own).append(' ');
    }
    component.getChildren().forEach(child -> collectComponentText(child, sb));
  }

  @Test
  void confirmDialog_cancelDoesNotAdjudicate() {
    // 2.13.0 review fix: the cancel path was untested — "Go Back" must not start adjudication.
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(51L);
    show.setName("Cancel Show");
    show.setType(showType);

    Mockito.when(showService.getShowById(51L)).thenReturn(Optional.of(show));
    Mockito.when(showService.getAdjudicationPreFlight(51L))
        .thenReturn(
            new ShowService.AdjudicationPreFlight(
                List.of("Match 1 — no winner"), List.of("Match 1"), true, List.of(), List.of(), 1));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    ReflectionTestUtils.setField(view, "currentShow", show);

    ReflectionTestUtils.invokeMethod(view, "confirmThenAdjudicate", show);

    // The dialog is open and wired for cancellation; no adjudication has started.
    AdjudicationPreFlightDialog dialog = LocatorJ._get(AdjudicationPreFlightDialog.class);
    assertThat(dialog.isOpened()).isTrue();
    // Vaadin has no server-side accessor for the footer button wiring; the cancel path is
    // verified by the absence of any adjudication call before a confirm event (the E2E
    // covers the full browser cancel/confirm interaction).
    Mockito.verify(showService, Mockito.never()).adjudicateShow(Mockito.anyLong());
  }

  @Test
  void confirmDialog_doubleClickOpensOnlyOneDialog() {
    // ATW-b08p: a double-click on Adjudicate during the pre-flight .join() used to open two
    // ConfirmDialogs. confirmThenAdjudicate now disables the button on entry, so the second
    // click cannot re-enter.
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(52L);
    show.setName("Double Click Show");
    show.setType(showType);

    Mockito.when(showService.getShowById(52L)).thenReturn(Optional.of(show));
    Mockito.when(showService.getAdjudicationPreFlight(52L))
        .thenReturn(
            new ShowService.AdjudicationPreFlight(
                List.of("Match 1 — no winner"), List.of("Match 1"), true, List.of(), List.of(), 1));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    ReflectionTestUtils.setField(view, "currentShow", show);

    // First click opens the dialog and disables the Adjudicate button.
    ReflectionTestUtils.invokeMethod(view, "confirmThenAdjudicate", show);
    assertThat(
            LocatorJ._find(AdjudicationPreFlightDialog.class).stream()
                .filter(Dialog::isOpened)
                .count())
        .isEqualTo(1);

    // Go Back re-enables the button (its cancel listener) without starting adjudication; a
    // second click then opens a fresh dialog — still exactly one at a time.
    LocatorJ._get(AdjudicationPreFlightDialog.class).setOpened(false);
    Mockito.verify(showService, Mockito.never()).adjudicateShow(Mockito.anyLong());

    ReflectionTestUtils.invokeMethod(view, "confirmThenAdjudicate", show);
    assertThat(
            LocatorJ._find(AdjudicationPreFlightDialog.class).stream()
                .filter(Dialog::isOpened)
                .count())
        .isEqualTo(1);
    Mockito.verify(showService, Mockito.never()).adjudicateShow(Mockito.anyLong());
  }

  @Test
  void confirmDialog_noNarrationProvider_showsSkipNoteAndPlainConfirm() {
    // ATW-ktta: with no AI provider configured the dialog must not promise narration —
    // it says segments use their booked descriptions, and proceeding is a normal path
    // (plain "Adjudicate", not "Adjudicate Anyway").
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(52L);
    show.setName("No Provider Show");
    show.setType(showType);

    Mockito.when(showService.getShowById(52L)).thenReturn(Optional.of(show));
    Mockito.when(showService.getAdjudicationPreFlight(52L))
        .thenReturn(
            new ShowService.AdjudicationPreFlight(
                List.of(),
                List.of("Match 1 — Wrestler A vs Wrestler B"),
                false,
                List.of(),
                List.of(),
                1));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    ReflectionTestUtils.setField(view, "currentShow", show);

    ReflectionTestUtils.invokeMethod(view, "confirmThenAdjudicate", show);

    AdjudicationPreFlightDialog dialog = LocatorJ._get(AdjudicationPreFlightDialog.class);
    assertThat(findButtonText(dialog, "Adjudicate")).isNotNull();
    StringBuilder dialogText = new StringBuilder();
    collectComponentText(dialog, dialogText);
    String text = dialogText.toString();
    assertThat(text).contains("No AI narration provider is configured");
    assertThat(text).contains("booked descriptions");
    assertThat(text).doesNotContain("AI narration will be generated");
    assertThat(findButtonText(dialog, "Adjudicate Anyway")).isNull();
  }

  @Test
  void confirmDialog_playerSegmentWithNoWinner_noDrawWarningByDefault_warnOnInclude() {
    // Bug fix: a player-controlled segment with no winner used to appear in both the red "draw"
    // warning AND the player section — contradicting the Exclude default. After the fix, the draw
    // warning is hidden by default and only shown when the user explicitly switches to Include.
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(55L);
    show.setName("Player No Winner Show");
    show.setType(showType);

    Mockito.when(showService.getShowById(55L)).thenReturn(Optional.of(show));
    Mockito.when(showService.getAdjudicationPreFlight(55L))
        .thenReturn(
            new ShowService.AdjudicationPreFlight(
                List.of(),
                List.of("Segment 6: NPC Match (AI narration will be generated)"),
                true,
                List.of("Segment 7: André vs Bobby — involves player-controlled wrestler(s)"),
                List.of("Segment 7: André vs Bobby — no winner selected"),
                2));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    ReflectionTestUtils.setField(view, "currentShow", show);

    ReflectionTestUtils.invokeMethod(view, "confirmThenAdjudicate", show);

    AdjudicationPreFlightDialog dialog = LocatorJ._get(AdjudicationPreFlightDialog.class);
    // No non-player warnings — button must say "Adjudicate" (not "Adjudicate Anyway").
    assertThat(findButtonText(dialog, "Adjudicate Anyway")).isNull();
    assertThat(findButtonText(dialog, "Adjudicate")).isNotNull();
    // Player warning section is hidden by default.
    Div playerWarningSection = findDivById(dialog, "player-warning-section");
    assertThat(playerWarningSection).isNotNull();
    assertThat(playerWarningSection.isVisible()).isFalse();

    // Switching to Include reveals the player draw warning and upgrades the button.
    @SuppressWarnings("unchecked")
    RadioButtonGroup<String> choice = findRadioGroupById(dialog, "player-segment-choice");
    assertThat(choice).isNotNull();
    choice.setValue("Include (their outcomes count)");

    assertThat(playerWarningSection.isVisible()).isTrue();
    assertThat(findButtonText(dialog, "Adjudicate Anyway")).isNotNull();
  }

  @Test
  void confirmDialog_allPendingArePlayerSegments_confirmDisabledOnOpen() {
    // Bug fix: when every pending segment is player-controlled and Exclude is the default, the
    // confirm button was enabled on open (the disabled state was only applied on radio change).
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(56L);
    show.setName("All Player Show");
    show.setType(showType);

    Mockito.when(showService.getShowById(56L)).thenReturn(Optional.of(show));
    Mockito.when(showService.getAdjudicationPreFlight(56L))
        .thenReturn(
            new ShowService.AdjudicationPreFlight(
                List.of(),
                List.of(),
                true,
                List.of("Segment 1: Player Match — involves player-controlled wrestler(s)"),
                List.of(),
                1));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    ReflectionTestUtils.setField(view, "currentShow", show);

    ReflectionTestUtils.invokeMethod(view, "confirmThenAdjudicate", show);

    AdjudicationPreFlightDialog dialog = LocatorJ._get(AdjudicationPreFlightDialog.class);
    Button confirmBtn = findButtonText(dialog, "Adjudicate");
    assertThat(confirmBtn).isNotNull();
    assertThat(confirmBtn.isEnabled()).isFalse();
  }

  @Test
  void narrateButton_opensNarrationDialog_withFactoryWired() {
    // ATW-ktta: the Narrate action must open NarrationDialog through the async
    // PreloadedData.load path with the factory injected — a regression here used to
    // surface only as a silent "Failed to open narration dialog" at runtime.
    when(securityUtils.isViewer()).thenReturn(false);
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(53L);
    show.setName("Narrate Flow Show");
    show.setType(showType);

    SegmentType singlesType = new SegmentType();
    singlesType.setName("Singles");
    singlesType.setCode(WellKnownSegmentType.ONE_ON_ONE.getCode());

    Segment segment = new Segment();
    segment.setId(60L);
    segment.setShow(show);
    segment.setSegmentType(singlesType);
    segment.setSegmentDate(Instant.parse("2026-09-03T00:00:00Z"));
    segment.setNarration("Existing narration");

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(segment));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of(segment));
    Mockito.when(segmentService.findByIdWithDetails(60L)).thenReturn(Optional.of(segment));
    Mockito.when(feudScriptService.findBeatForSegment(Mockito.any(Segment.class)))
        .thenReturn(Optional.empty());
    Mockito.when(tournamentMatchRepository.findBySegmentId(Mockito.anyLong()))
        .thenReturn(Optional.empty());
    // PreloadedData.load NPC pools — empty is fine, the dialog just renders empty selects.
    Mockito.when(npcService.findAllByTypeUnfiltered(Mockito.anyString())).thenReturn(List.of());
    Mockito.when(npcService.findAllUnfiltered()).thenReturn(List.of());
    Mockito.when(wrestlerStatsService.findAllAsDTO(Mockito.anyLong())).thenReturn(List.of());
    Mockito.when(wrestlerStatsService.findAllBySegment(Mockito.any(), Mockito.anyLong()))
        .thenReturn(List.of());

    ShowDetailView view = buildView(securityUtils);
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 53L);

    // The Narrate button lives inside a grid component renderer that Karibu does not
    // materialize — drive the click handler's target directly (same pattern as the
    // generateSummary test below).
    ReflectionTestUtils.invokeMethod(view, "openNarrationDialog", segment);

    // The load path is async (runAsAdminAsync -> ui.access): under full-suite load the
    // dialog attach lags the calling thread, so wait for it instead of asserting cold.
    NarrationDialog dialog = awaitDialog(NarrationDialog.class);
    assertThat(dialog).isNotNull();
    assertThat(dialog.isOpened()).isTrue();
  }

  private static <T extends Component> T awaitDialog(Class<T> type) {
    long deadline = System.currentTimeMillis() + 5000;
    while (System.currentTimeMillis() < deadline) {
      try {
        T found = LocatorJ._get(type);
        if (found != null) {
          return found;
        }
      } catch (AssertionError expectedWhilePending) {
        // Dialog not attached yet — keep polling until the deadline.
      }
      try {
        Thread.sleep(50);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        break;
      }
    }
    return LocatorJ._get(type); // One final lookup so the failure shows the tree.
  }

  @Test
  void deleteSegment_notArcLinked_genericConfirmDialog() {
    Segment segment = new Segment();
    segment.setId(88L);

    Mockito.when(feudScriptService.findBeatForSegment(segment)).thenReturn(Optional.empty());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    ReflectionTestUtils.invokeMethod(view, "deleteSegment", segment);

    Dialog dialog = LocatorJ._get(Dialog.class);
    String dialogText =
        dialog
            .getChildren()
            .filter(c -> c instanceof Paragraph)
            .map(c -> ((Paragraph) c).getText())
            .collect(Collectors.joining(" "));
    assertThat(dialogText).doesNotContain("Story Arc");
    assertThat(dialogText).contains("Are you sure");
  }

  private AiOnboardingService aiOnboardingServiceWithGate() {
    AiOnboardingService ai = mock(AiOnboardingService.class);
    Mockito.when(ai.evaluateGate()).thenReturn(AiOnboardingService.GateState.CAN_CONFIGURE);
    return ai;
  }

  private ShowDetailView buildView(final SecurityUtils su) {
    ShowFacade showFacade =
        new ShowFacade(
            showService,
            segmentService,
            segmentTypeService,
            segmentRuleService,
            segmentNarrationServiceFactory,
            narrationParserService,
            npcService,
            mock(DramaEventService.class),
            feudScriptService,
            contenderSelectionService);
    ShowContextFacade showContextFacade =
        new ShowContextFacade(
            showTypeService,
            seasonService,
            mock(SeasonAwardsService.class),
            showTemplateService,
            showPlanningService,
            showPlanningAiService,
            arenaService,
            tournamentService,
            tournamentTemplateBookingService,
            mock(TrophyReignService.class));
    WrestlerFacade wrestlerFacade =
        new WrestlerFacade(
            wrestlerService,
            wrestlerStatsService,
            relationshipService,
            teamService,
            mock(InjuryService.class),
            mock(TitleService.class),
            mock(TitleOpportunityService.class),
            mock(WrestlerStateHistoryService.class),
            mock(AbilityReminderTextService.class),
            mock(StartingStatsService.class));
    ViewContext viewContext =
        new ViewContext(
            notificationService,
            su,
            mock(EntranceAnnouncerService.class),
            universeContextService,
            expansionService,
            mock(GameSettingService.class),
            mock(GameClock.class),
            aiOnboardingServiceWithGate());
    return new ShowDetailView(
        showFacade,
        showContextFacade,
        wrestlerFacade,
        viewContext,
        segmentRepository,
        titleService,
        rivalryService,
        segmentNarrationController,
        adjudicationProgressBroadcaster,
        matchFulfillmentRepository,
        universeRepository,
        commentaryTeamRepository,
        ringsideActionService,
        mock(ShowExportService.class),
        mock(LeagueRepository.class),
        tournamentMatchRepository);
  }

  @Test
  void segmentGrid_mergedTypeDateColumnAndArcBadge() {
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setType(showType);

    Segment withArc = new Segment();
    withArc.setId(10L);
    withArc.setSegmentType(new SegmentType());
    withArc.setSegmentDate(Instant.parse("2026-09-01T00:00:00Z"));

    Segment plain = new Segment();
    plain.setId(11L);
    plain.setSegmentType(new SegmentType());
    plain.setSegmentDate(Instant.parse("2026-09-02T00:00:00Z"));

    FeudScript script = new FeudScript();
    script.setName("The Bloodline Saga");
    FeudScriptBeat beat = new FeudScriptBeat();
    beat.setScript(script);
    beat.setBeatOrder(1);

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(withArc, plain));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of(withArc, plain));
    Mockito.when(feudScriptService.findBeatForSegment(withArc)).thenReturn(Optional.of(beat));
    Mockito.when(feudScriptService.findBeatForSegment(plain)).thenReturn(Optional.empty());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    // Component-column renderers run at row-render time, not on data fetch, so
    // drive the renderer directly: find the Arc column and render both rows.
    Grid<Segment> grid = LocatorJ._get(view, Grid.class, spec -> spec.withId("segments-grid"));
    // Vaadin 25 has no getHeaderText(); find the Arc column by probing each
    // component renderer for the feudScriptService call (exactly one column does).
    ComponentRenderer<?, Segment> arcRenderer = null;
    for (var column : grid.getColumns()) {
      if (column.getRenderer() instanceof ComponentRenderer<?, ?> cr) {
        var probe = (ComponentRenderer<Component, Segment>) cr;
        Component test = probe.createComponent(withArc);
        if (test != null && test.getElement().getText().contains("The Bloodline Saga")) {
          arcRenderer = (ComponentRenderer<?, Segment>) column.getRenderer();
          break;
        }
      }
    }
    Assertions.assertThat(arcRenderer).as("Arc column").isNotNull();
    Component arcBadge = arcRenderer.createComponent(withArc);
    Component plainCell = arcRenderer.createComponent(plain);
    Assertions.assertThat(arcBadge.getElement().getText()).contains("The Bloodline Saga");
    // Plain segment renders an empty placeholder span, not a badge.
    Assertions.assertThat(plainCell.getElement().getText()).isEmpty();
    Mockito.verify(feudScriptService, Mockito.atLeastOnce()).findBeatForSegment(withArc);
    Mockito.verify(feudScriptService, Mockito.atLeastOnce()).findBeatForSegment(plain);
  }

  @Test
  void segmentGrid_tournamentMatchBadge_showsBracketOrigin() {
    // ATW-xbn4: a segment booked from a tournament match carries the tournament badge —
    // the booker sees which bracket fed this match without opening the tournament view.
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Badge Show");
    show.setType(showType);

    Segment tournamentSegment = new Segment();
    tournamentSegment.setId(20L);
    tournamentSegment.setSegmentType(new SegmentType());
    tournamentSegment.setSegmentDate(Instant.parse("2026-09-03T00:00:00Z"));

    Tournament tournament = new Tournament();
    tournament.setId(5L);
    tournament.setName("Crown Cup");
    TournamentRound round = new TournamentRound();
    round.setTournament(tournament);
    round.setRoundName("Semi-Final");
    TournamentMatch match = new TournamentMatch();
    match.setRound(round);

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(tournamentSegment));
    Mockito.when(segmentRepository.findByShow(any(Show.class)))
        .thenReturn(List.of(tournamentSegment));
    Mockito.when(feudScriptService.findBeatForSegment(tournamentSegment))
        .thenReturn(Optional.empty());
    Mockito.when(tournamentMatchRepository.findBySegmentId(20L)).thenReturn(Optional.of(match));

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    // Drive the source column's renderer directly (component renderers run at row render).
    Grid<Segment> grid = LocatorJ._get(view, Grid.class, spec -> spec.withId("segments-grid"));
    ComponentRenderer<?, Segment> tournamentRenderer = null;
    for (var column : grid.getColumns()) {
      if (column.getRenderer() instanceof ComponentRenderer<?, ?> cr) {
        var probe = (ComponentRenderer<Component, Segment>) cr;
        Component test = probe.createComponent(tournamentSegment);
        if (test != null && test.getElement().getText().contains("Crown Cup")) {
          tournamentRenderer = (ComponentRenderer<?, Segment>) column.getRenderer();
          break;
        }
      }
    }
    Assertions.assertThat(tournamentRenderer).as("Tournament source column").isNotNull();
    Component badge = tournamentRenderer.createComponent(tournamentSegment);
    Assertions.assertThat(badge.getElement().getText()).contains("Crown Cup");
    Assertions.assertThat(badge.getElement().getText()).contains("🏆");
    Mockito.verify(tournamentMatchRepository, Mockito.atLeastOnce()).findBySegmentId(20L);
  }

  @Test
  void segmentGrid_winnerColumn_showsDrawAndNoContestBadges() {
    // 2.13.0: a segment booked as a draw or no contest must not render a blank
    // Winner(s) cell — the booker sees the declared outcome right in the grid.
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(31L);
    show.setName("Result Badge Show");
    show.setType(showType);

    SegmentType singlesType = new SegmentType();
    singlesType.setName("Singles");
    singlesType.setCode(WellKnownSegmentType.ONE_ON_ONE.getCode());

    Segment draw = new Segment();
    draw.setId(40L);
    draw.setShow(show);
    draw.setSegmentType(singlesType);
    draw.setSegmentDate(Instant.parse("2026-09-03T00:00:00Z"));
    draw.declareResult(SegmentResult.DRAW);

    Segment noContest = new Segment();
    noContest.setId(41L);
    noContest.setShow(show);
    noContest.setSegmentType(singlesType);
    noContest.setSegmentDate(Instant.parse("2026-09-03T00:00:00Z"));
    noContest.declareResult(SegmentResult.NO_CONTEST);

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(draw, noContest));
    Mockito.when(segmentRepository.findByShow(any(Show.class)))
        .thenReturn(List.of(draw, noContest));
    Mockito.when(feudScriptService.findBeatForSegment(Mockito.any(Segment.class)))
        .thenReturn(Optional.empty());
    Mockito.when(tournamentMatchRepository.findBySegmentId(Mockito.anyLong()))
        .thenReturn(Optional.empty());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 31L);

    // Drive the winner column's renderer directly (component renderers run at
    // row render): probe each column for the declared-outcome text.
    Grid<Segment> grid = LocatorJ._get(view, Grid.class, spec -> spec.withId("segments-grid"));
    ComponentRenderer<?, Segment> winnerRenderer = null;
    for (var column : grid.getColumns()) {
      if (column.getRenderer() instanceof ComponentRenderer<?, ?> cr) {
        var probe = (ComponentRenderer<Component, Segment>) cr;
        Component test = probe.createComponent(draw);
        if (test != null && test.getElement().getText().contains("Draw")) {
          winnerRenderer = (ComponentRenderer<?, Segment>) column.getRenderer();
          break;
        }
      }
    }
    Assertions.assertThat(winnerRenderer).as("Winner(s) column").isNotNull();
    Component drawCell = winnerRenderer.createComponent(draw);
    Component noContestCell = winnerRenderer.createComponent(noContest);
    Assertions.assertThat(drawCell.getElement().getText()).contains("🤝 Draw");
    Assertions.assertThat(noContestCell.getElement().getText()).contains("🚫 No Contest");

    // A segment with winners still shows the winner names, not the badges.
    Segment withWinner = new Segment();
    withWinner.setId(42L);
    withWinner.setShow(show);
    withWinner.setSegmentType(singlesType);
    withWinner.setSegmentDate(Instant.parse("2026-09-03T00:00:00Z"));
    Wrestler champ = new Wrestler();
    champ.setId(7L);
    champ.setName("Champ");
    withWinner.addParticipant(champ);
    withWinner.getParticipants().iterator().next().setIsWinner(true);
    Component winnersCell = winnerRenderer.createComponent(withWinner);
    Assertions.assertThat(winnersCell.getElement().getText()).contains("Champ");
    Assertions.assertThat(winnersCell.getElement().getText()).doesNotContain("Draw");
  }

  @Test
  void segmentGrid_sourceColumn_appearsOnce() {
    // ATW-gusw: the 2.9.0 column merge accidentally added the Source column twice.
    // The duplicate widens the grid past its 860px budget and squeezes the
    // Actions/Order controls below content width on small screens.
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(30L);
    show.setName("Source Dup Show");
    show.setType(showType);

    Segment segment = new Segment();
    segment.setId(21L);
    segment.setSegmentType(new SegmentType());
    segment.setSegmentDate(Instant.parse("2026-09-03T00:00:00Z"));

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(segment));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of(segment));
    Mockito.when(feudScriptService.findBeatForSegment(segment)).thenReturn(Optional.empty());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 30L);

    Grid<Segment> grid = LocatorJ._get(view, Grid.class, spec -> spec.withId("segments-grid"));
    long sourceColumns =
        grid.getColumns().stream().filter(c -> "Source".equals(c.getHeaderText())).count();
    Assertions.assertThat(sourceColumns).as("Source column count").isEqualTo(1);
  }

  @Test
  void segmentGrid_controlColumns_autoWidthToContent() {
    // ATW-gusw: Actions/Order/Main Event must size to their content (auto-width);
    // pure flex-grow lets the wider data columns squeeze them below content width
    // as the viewport shrinks, clipping the move up/down arrows and action buttons.
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(31L);
    show.setName("Auto Width Show");
    show.setType(showType);

    Segment segment = new Segment();
    segment.setId(22L);
    segment.setSegmentType(new SegmentType());
    segment.setSegmentDate(Instant.parse("2026-09-03T00:00:00Z"));

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(segment));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of(segment));
    Mockito.when(feudScriptService.findBeatForSegment(segment)).thenReturn(Optional.empty());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 31L);

    Grid<Segment> grid = LocatorJ._get(view, Grid.class, spec -> spec.withId("segments-grid"));
    for (String header : List.of("Actions", "Order", "Main Event")) {
      Grid.Column<Segment> column =
          grid.getColumns().stream()
              .filter(c -> header.equals(c.getHeaderText()))
              .findFirst()
              .orElse(null);
      Assertions.assertThat(column).as(header + " column").isNotNull();
      Assertions.assertThat(column.isAutoWidth())
          .as(header + " column must use auto-width so its controls are never squeezed")
          .isTrue();
    }
  }

  @Test
  void tournamentIndicator_payoffHostBinding_showsTournamentRow() {
    // ATW-xbn4: a show hosting a one-time tournament's payoff lists it in the details card.
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(452L);
    show.setName("Quantum Quarrel");
    show.setType(showType);

    Tournament hosted = new Tournament();
    hosted.setId(5L);
    hosted.setName("Time Vault");
    Mockito.when(tournamentService.findByPayoffShowId(452L)).thenReturn(List.of(hosted));
    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(Collections.emptyList());
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(Collections.emptyList());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 452L);

    List<String> labels = childTexts(view);
    assertThat(labels).anyMatch(t -> t.contains("Time Vault"));
  }

  @Test
  void tournamentIndicator_templateAutoAttach_showsTournamentRow() {
    // ATW-oahn: a tournament AUTO_ATTACHed to the show's template surfaces on the show card too.
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(453L);
    show.setName("Quantum Quarrel II");
    show.setType(showType);

    ShowTemplate template = new ShowTemplate();
    template.setId(7L);
    show.setTemplate(template);

    ShowTemplateSegmentAssignment assignment = new ShowTemplateSegmentAssignment();
    assignment.setTemplate(template);
    Tournament paired = new Tournament();
    paired.setId(9L);
    paired.setName("Deadly Combat");
    assignment.setTournament(paired);
    template.getSegmentAssignments().add(assignment);

    Mockito.when(showTemplateService.getTemplateWithAssignments(7L))
        .thenReturn(Optional.of(template));
    Mockito.when(showTemplateService.resolveShowTemplateImage(Mockito.any()))
        .thenReturn("images/test-template.png");
    Mockito.when(tournamentService.findByPayoffShowId(453L)).thenReturn(Collections.emptyList());
    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(Collections.emptyList());
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(Collections.emptyList());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 453L);

    List<String> labels = childTexts(view);
    assertThat(labels).anyMatch(t -> t.contains("Deadly Combat"));
  }

  @Test
  void tournamentIndicator_noTournaments_noRow() {
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(454L);
    show.setName("Plain Show");
    show.setType(showType);

    Mockito.when(tournamentService.findByPayoffShowId(454L)).thenReturn(Collections.emptyList());
    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(Collections.emptyList());
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(Collections.emptyList());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 454L);

    List<String> labels = childTexts(view);
    assertThat(labels).noneMatch(t -> t.contains("Tournaments:"));
  }

  /** All descendant text strings — the details card nests rows inside a collapsed Details panel. */
  private static List<String> childTexts(Component root) {
    List<String> texts = new ArrayList<>();
    collectTexts(root, texts);
    return texts;
  }

  private static void collectTexts(Component component, List<String> texts) {
    if (component instanceof Span span && !span.getText().isBlank()) {
      texts.add(span.getText());
    }
    component.getChildren().forEach(child -> collectTexts(child, texts));
  }

  @Test
  void segmentGrid_stakesCellSkipsEmptyRuleAndTitleEntries() {
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Stakes Show");
    show.setType(showType);

    Segment bare = new Segment();
    bare.setId(12L);
    bare.setSegmentType(new SegmentType());
    bare.setSegmentDate(Instant.now());
    bare.setSegmentRules(new HashSet<>());

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(bare));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of(bare));
    Mockito.when(feudScriptService.findBeatForSegment(any())).thenReturn(Optional.empty());

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    // The bare segment renders without rules or titles; no exception and grid populated.
    var grid = LocatorJ._get(view, Grid.class);
    grid.getDataProvider().fetch(new Query<>());
    Assertions.assertThat(grid.getGenericDataView().getItems().count()).isEqualTo(1);
  }

  /** Builds a fully-loaded segment exercising every grid column's branches. */
  private Segment richSegment(
      final long id,
      final String typeName,
      final String ruleName,
      final Title title,
      final Integer rating,
      final String summary,
      final String narration) {
    Segment segment = new Segment();
    segment.setId(id);
    SegmentType type = new SegmentType();
    type.setName(typeName);
    segment.setSegmentType(type);
    segment.setSegmentDate(Instant.parse("2026-09-01T00:00:00Z"));
    if (ruleName != null) {
      SegmentRule rule = new SegmentRule();
      rule.setName(ruleName);
      segment.setSegmentRules(new HashSet<>(Set.of(rule)));
    }
    if (title != null) {
      segment.setIsTitleSegment(true);
      segment.setTitles(Set.of(title));
    }
    segment.setSegmentRating(rating);
    segment.setSummary(summary);
    segment.setNarration(narration);
    return segment;
  }

  /**
   * Renders one segment through every component column and returns the text of each produced cell
   * (value-provider columns are not included).
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private List<String> renderSegmentCells(final ShowDetailView view, final Segment segment) {
    Grid<Segment> grid = LocatorJ._get(view, Grid.class, spec -> spec.withId("segments-grid"));
    List<String> texts = new ArrayList<>();
    for (var column : grid.getColumns()) {
      if (column.getRenderer() instanceof ComponentRenderer<?, ?> cr) {
        Component cell = ((ComponentRenderer) cr).createComponent(segment);
        if (cell != null) {
          texts.add(flattenCellText(cell));
        }
      }
    }
    return texts;
  }

  /** Recursive text collection over a component subtree. */
  private String flattenCellText(final Component root) {
    StringBuilder sb = new StringBuilder();
    appendCellText(root, sb);
    return sb.toString();
  }

  private void appendCellText(final Component component, final StringBuilder sb) {
    sb.append(component.getElement().getText()).append(' ');
    component.getChildren().forEach(child -> appendCellText(child, sb));
  }

  @Test
  void segmentGrid_allCellColumnsRenderLoadedSegment() {
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Rich Show");
    show.setType(showType);

    Title title = new Title();
    title.setId(3L);
    title.setName("World Title");

    Segment rich =
        richSegment(
            20L, "Singles Match", "No DQ", title, 85, "Big match summary", "Crowd goes wild");
    Segment unrated = richSegment(21L, "Promo", null, null, null, null, null);

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(rich, unrated));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of(rich, unrated));
    Mockito.when(feudScriptService.findBeatForSegment(any())).thenReturn(Optional.empty());
    Mockito.when(titleService.getCurrentChampionNamesByTitleIds(any()))
        .thenReturn(Map.of(3L, "Champ"));

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    List<String> richCells = renderSegmentCells(view, rich);
    String richAll = String.join(" | ", richCells);
    // Merged Segment column: type name plus formatted date (local-zone render
    // of the UTC instant can fall on Aug 31).
    Assertions.assertThat(richAll).contains("Singles Match").contains(", 2026");
    // Score column: 85/100 renders as 4.5 stars ("85/100" lives in the tooltip).
    Assertions.assertThat(richAll).contains("★★★★½");
    // Stakes column: rule and title names, with the champion from the service.
    Assertions.assertThat(richAll).contains("No DQ").contains("World Title");
    // Summary column: summary text plus narration underneath.
    Assertions.assertThat(richAll).contains("Big match summary").contains("Crowd goes wild");

    // Unrated segment: Score renders a dash; stakes fall back to the em-dash.
    List<String> bareCells = renderSegmentCells(view, unrated);
    String bareAll = String.join(" | ", bareCells);
    Assertions.assertThat(bareAll).contains("-");
    Assertions.assertThat(bareAll).contains("Promo");
  }

  @Test
  void viewerFeed_rendersMainEventTitleAndContenderBadges() {
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Viewer Show");
    show.setType(showType);

    Title title = new Title();
    title.setId(4L);
    title.setName("Tag Titles");

    // Promo first (so the later match is the main event), then the title match.
    Segment promo = richSegment(30L, "Promo", null, null, null, "Promo summary", null);
    Segment titleMatch = richSegment(31L, "Singles Match", null, title, 70, "Title summary", null);
    titleMatch.setContenderMatch(true);

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(promo, titleMatch));
    Mockito.when(segmentRepository.findByShow(any(Show.class)))
        .thenReturn(List.of(promo, titleMatch));
    Mockito.when(feudScriptService.findBeatForSegment(any())).thenReturn(Optional.empty());
    Mockito.when(titleService.getCurrentChampionNamesByTitleIds(any()))
        .thenReturn(Map.of(4L, "Champ Two"));

    SecurityUtils su = mock(SecurityUtils.class);
    Mockito.when(su.isViewer()).thenReturn(true);
    ShowDetailView view = buildView(su);
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    // The viewer feed replaces the editing grid.
    Component feed = walkForId(view, "viewer-segment-feed");
    String feedText = flattenCellText(feed);
    Assertions.assertThat(feedText).contains("★ Main Event");
    Assertions.assertThat(feedText).contains("Tag Titles").contains("Champ Two");
    Assertions.assertThat(feedText).contains("#1 Contender Match");
    Assertions.assertThat(feedText).contains("Promo summary").contains("Title summary");
  }

  /** Tree-walks for a component by id (the feed may sit inside an INVIS container). */
  private Component walkForId(final Component root, final String id) {
    if (id.equals(root.getId().orElse(""))) {
      return root;
    }
    for (Component child : root.getChildren().toList()) {
      Component found = walkForId(child, id);
      if (found != null) {
        return found;
      }
    }
    return null;
  }

  @Test
  void segmentGrid_contenderStarAndQualityBadgeRender() {
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Star Show");
    show.setType(showType);
    show.setQualityScore(4.5);

    // A contender match produced by a feud script: covers the star in the
    // merged Segment column and the full Arc badge (name + tooltip).
    Segment contender = richSegment(40L, "Singles Match", null, null, 100, "S", null);
    contender.setContenderMatch(true);

    FeudScript script = new FeudScript();
    script.setName("Rise of Dom");
    FeudScriptBeat beat = new FeudScriptBeat();
    beat.setScript(script);
    beat.setBeatOrder(3);

    Mockito.when(showService.getShowById(any())).thenReturn(Optional.of(show));
    Mockito.when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(contender));
    Mockito.when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of(contender));
    Mockito.when(feudScriptService.findBeatForSegment(contender)).thenReturn(Optional.of(beat));

    ShowDetailView view = buildView(mock(SecurityUtils.class));
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    List<String> cells = renderSegmentCells(view, contender);
    String all = String.join(" | ", cells);
    // Contender star rides in the Segment column with its tooltip text.
    Assertions.assertThat(all).contains("⭐");
    // Arc badge carries the script name; beat order lives in the tooltip.
    Assertions.assertThat(all).contains("Rise of Dom");
    // A 100 rating renders as a full 5 stars.
    Assertions.assertThat(all).contains("★★★★★");
  }

  @Test
  void noAi_generateSummary_showsSetUpAiButton_opensOnboardingDialog() {
    when(securityUtils.isViewer()).thenReturn(false);
    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setType(showType);

    Segment segment = new Segment();
    segment.setId(10L);
    segment.setShow(show);
    segment.setNarration("Raw narration text");

    when(showService.getShowById(any())).thenReturn(Optional.of(show));
    when(segmentRepository.findByShow(any(Show.class))).thenReturn(List.of(segment));
    when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(segment));
    when(segmentNarrationServiceFactory.getAvailableServicesInPriorityOrder())
        .thenReturn(List.of());

    ShowDetailView view = buildView(securityUtils);
    UI.getCurrent().add(view);
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    // The Summarize button lives inside a grid component renderer that Karibu does not
    // materialize — drive generateSummary(segment) directly instead.
    ReflectionTestUtils.invokeMethod(view, "generateSummary", segment);

    // The error notification carries the "Set up AI…" entry point (overlay → UI-level lookup)
    Button setUpAi = _get(Button.class, spec -> spec.withText("Set up AI…"));
    setUpAi.click();

    Dialog dialog = _get(Dialog.class, spec -> spec.withId("ai-onboarding-dialog"));
    Assertions.assertThat(dialog.isOpened()).isTrue();
  }

  @Test
  void viewerFeed_playerSegmentGetsTintAndBadge() {
    when(securityUtils.isViewer()).thenReturn(true);

    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setType(showType);

    Segment playerSegment = new Segment();
    playerSegment.setId(10L);
    playerSegment.setSegmentType(new SegmentType());
    playerSegment.setSegmentDate(Instant.parse("2026-09-01T00:00:00Z"));
    Wrestler player = new Wrestler();
    player.setId(1L);
    player.setName("Player One");
    player.setIsPlayer(true);
    playerSegment.addParticipant(player);

    Segment npcSegment = new Segment();
    npcSegment.setId(11L);
    npcSegment.setSegmentType(new SegmentType());
    npcSegment.setSegmentDate(Instant.parse("2026-09-02T00:00:00Z"));
    Wrestler npc = new Wrestler();
    npc.setId(2L);
    npc.setName("NPC One");
    npc.setIsPlayer(false);
    npcSegment.addParticipant(npc);

    when(showService.getShowById(any())).thenReturn(Optional.of(show));
    when(segmentRepository.findByShow(any(Show.class)))
        .thenReturn(List.of(playerSegment, npcSegment));
    when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(playerSegment, npcSegment));

    ShowDetailView view = buildView(securityUtils);
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    // Player card: primary tint + border (WrestlerSummaryCard convention) and the 🎮 badge
    Div playerCard = _get(view, Div.class, spec -> spec.withId("player-segment-card-10"));
    assertThat(playerCard.getClassNames())
        .contains(LumoUtility.Background.PRIMARY_10, LumoUtility.BorderColor.PRIMARY);
    _get(view, Span.class, spec -> spec.withId("player-segment-badge-10"));

    // NPC card keeps the neutral look — no player id/tint class, no badge
    assertThat(_find(view, Div.class, spec -> spec.withId("player-segment-card-11"))).isEmpty();
    assertThat(_find(view, Span.class, spec -> spec.withId("player-segment-badge-11"))).isEmpty();
  }

  @Test
  void segmentGrid_playerSegmentGetsRowPartAndMarker() {
    when(securityUtils.isViewer()).thenReturn(false);

    ShowType showType = new ShowType();
    showType.setName("Test");
    Show show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setType(showType);

    Segment playerSegment = new Segment();
    playerSegment.setId(10L);
    playerSegment.setSegmentType(new SegmentType());
    playerSegment.setSegmentDate(Instant.parse("2026-09-01T00:00:00Z"));
    Wrestler player = new Wrestler();
    player.setId(1L);
    player.setName("Player One");
    player.setIsPlayer(true);
    playerSegment.addParticipant(player);

    Segment npcSegment = new Segment();
    npcSegment.setId(11L);
    npcSegment.setSegmentType(new SegmentType());
    npcSegment.setSegmentDate(Instant.parse("2026-09-02T00:00:00Z"));

    when(showService.getShowById(any())).thenReturn(Optional.of(show));
    when(segmentRepository.findByShow(any(Show.class)))
        .thenReturn(List.of(playerSegment, npcSegment));
    when(segmentRepository.findByShowOrderBySegmentOrderAsc(any(Show.class)))
        .thenReturn(List.of(playerSegment, npcSegment));

    ShowDetailView view = buildView(securityUtils);
    BeforeEvent event = Mockito.mock(BeforeEvent.class);
    Mockito.when(event.getLocation()).thenReturn(new Location(""));
    view.setParameter(event, 1L);

    Grid<Segment> grid = _get(view, Grid.class, spec -> spec.withId("segments-grid"));

    // Row part drives the ::part(player-segment) CSS tint
    assertThat(grid.getPartNameGenerator().apply(playerSegment)).isEqualTo("player-segment");
    assertThat(grid.getPartNameGenerator().apply(npcSegment)).isNull();

    // First-column part drives the ::part(player-segment-edge) left bar
    var sourceColumn = grid.getColumns().get(0);
    assertThat(sourceColumn.getPartNameGenerator().apply(playerSegment))
        .isEqualTo("player-segment-edge");
    assertThat(sourceColumn.getPartNameGenerator().apply(npcSegment)).isNull();

    // 🎮 marker rides in the Segment type cell
    List<String> cells = renderSegmentCells(view, playerSegment);
    assertThat(String.join(" | ", cells)).contains("🎮");

    // No marker for the NPC-only segment
    List<String> npcCells = renderSegmentCells(view, npcSegment);
    assertThat(String.join(" | ", npcCells)).doesNotContain("🎮");
  }
}
