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

import com.github.javydreamercsw.base.ai.SegmentNarrationController;
import com.github.javydreamercsw.base.ai.SegmentNarrationServiceFactory;
import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.base.image.ImageCategory;
import com.github.javydreamercsw.base.security.GeneralSecurityUtils;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.base.ui.component.ViewToolbar;
import com.github.javydreamercsw.base.ui.service.NotificationService;
import com.github.javydreamercsw.management.domain.AdjudicationStatus;
import com.github.javydreamercsw.management.domain.campaign.AlignmentType;
import com.github.javydreamercsw.management.domain.commentator.CommentaryTeamRepository;
import com.github.javydreamercsw.management.domain.feud.FeudScriptBeat;
import com.github.javydreamercsw.management.domain.league.LeagueRepository;
import com.github.javydreamercsw.management.domain.league.MatchFulfillmentRepository;
import com.github.javydreamercsw.management.domain.npc.Npc;
import com.github.javydreamercsw.management.domain.rivalry.Rivalry;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.export.ShowExportService;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentRepository;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplate;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.tournament.Tournament;
import com.github.javydreamercsw.management.domain.tournament.TournamentMatchRepository;
import com.github.javydreamercsw.management.domain.tournament.TournamentStatus;
import com.github.javydreamercsw.management.domain.universe.UniverseRepository;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.event.AdjudicationCompletedEvent;
import com.github.javydreamercsw.management.event.inbox.AdjudicationProgressBroadcaster;
import com.github.javydreamercsw.management.service.GameClock;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.drama.DramaEventService;
import com.github.javydreamercsw.management.service.expansion.ExpansionService;
import com.github.javydreamercsw.management.service.feud.FeudScriptService;
import com.github.javydreamercsw.management.service.npc.NpcService;
import com.github.javydreamercsw.management.service.relationship.WrestlerRelationshipService;
import com.github.javydreamercsw.management.service.ringside.RingsideActionService;
import com.github.javydreamercsw.management.service.rivalry.RivalryService;
import com.github.javydreamercsw.management.service.season.SeasonService;
import com.github.javydreamercsw.management.service.segment.NarrationParserService;
import com.github.javydreamercsw.management.service.segment.SegmentRuleService;
import com.github.javydreamercsw.management.service.segment.SegmentService;
import com.github.javydreamercsw.management.service.segment.type.SegmentTypeService;
import com.github.javydreamercsw.management.service.show.ShowContextFacade;
import com.github.javydreamercsw.management.service.show.ShowFacade;
import com.github.javydreamercsw.management.service.show.ShowService;
import com.github.javydreamercsw.management.service.show.planning.ShowPlanningService;
import com.github.javydreamercsw.management.service.show.template.ShowTemplateService;
import com.github.javydreamercsw.management.service.show.type.ShowTypeService;
import com.github.javydreamercsw.management.service.team.TeamService;
import com.github.javydreamercsw.management.service.title.ContenderSelectionService;
import com.github.javydreamercsw.management.service.title.TitleOpportunityService;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.tournament.TournamentService;
import com.github.javydreamercsw.management.service.tournament.TrophyReignService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.world.ArenaService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerFacade;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerStatsService;
import com.github.javydreamercsw.management.ui.ViewContext;
import com.github.javydreamercsw.management.ui.component.AdjudicationProgressOverlay;
import com.github.javydreamercsw.management.ui.component.CommentaryComponent;
import com.github.javydreamercsw.management.ui.component.GenerationFeedbackEditor;
import com.github.javydreamercsw.management.ui.component.entrance.EntranceOverlayComponent;
import com.github.javydreamercsw.management.ui.view.match.QrCodeDialog;
import com.github.javydreamercsw.management.ui.view.segment.NarrationDialog;
import com.github.javydreamercsw.management.util.StarRenderer;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.grid.dnd.GridDropMode;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.*;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.theme.lumo.LumoUtility;
import jakarta.annotation.security.PermitAll;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationListener;

/** Detail view for displaying comprehensive information about a specific show. */
@Route("show-detail")
@PageTitle("Show Details")
@PermitAll
@Slf4j
public class ShowDetailView extends Main
    implements HasUrlParameter<Long>, ApplicationListener<ApplicationEvent>, BeforeLeaveObserver {

  private final ShowService showService;
  private final SegmentService segmentService;
  private final SegmentRepository segmentRepository;
  private final SegmentTypeService segmentTypeService;
  private final SegmentRuleService segmentRuleService;
  private final NpcService npcService;
  private final ContenderSelectionService contenderSelectionService;
  private final WrestlerService wrestlerService;
  private final WrestlerStatsService wrestlerStatsService;
  private final TitleOpportunityService titleOpportunityService;
  private final TitleService titleService;
  private final ShowTypeService showTypeService;
  private final SeasonService seasonService;
  private final ShowTemplateService showTemplateService;
  private final RivalryService rivalryService;
  private final ShowPlanningService showPlanningService;
  private final SegmentNarrationServiceFactory segmentNarrationServiceFactory;
  private final SegmentNarrationController segmentNarrationController;
  private final AdjudicationProgressBroadcaster adjudicationProgressBroadcaster;
  private final MatchFulfillmentRepository matchFulfillmentRepository;
  private final UniverseRepository universeRepository;
  private final UniverseContextService universeContextService;
  private final CommentaryTeamRepository commentaryTeamRepository;
  private final RingsideActionService ringsideActionService;
  private final ArenaService arenaService;
  private final WrestlerRelationshipService relationshipService;
  private final ExpansionService expansionService;
  private final TeamService teamService;
  private final GameSettingService gameSettingService;
  private final GameClock gameClock;
  private final ViewContext viewContext;
  private final TournamentService tournamentService;
  private final TrophyReignService trophyReignService;

  private Button backButton;
  private Registration backButtonListener;
  private H2 showTitle;
  private VerticalLayout contentLayout;
  private Long currentShowId;
  private Show currentShow;
  private Grid<Segment> segmentsGrid;
  private Button adjudicateButton;
  private Button addSegmentButton;
  private Button saveOrderButton;
  private Span noSegmentsMessage;
  private Segment draggedSegment;
  private ProgressBar segmentsProgressBar;

  /** In-memory ordered list; mutations here are instant — persisted only on "Save Order". */
  private List<Segment> segmentOrder = new ArrayList<>();

  private boolean orderDirty = false;

  /** Floating progress card for adjudication/retry runs; fed by the progress broadcaster. */
  private AdjudicationProgressOverlay adjudicationOverlay;

  private Registration adjudicationProgressRegistration;
  private ShowService.AdjudicationResult lastAdjudicationResult;

  private final NotificationService notificationService;
  private final ShowExportService exportService;
  private final LeagueRepository leagueRepository;
  private final SecurityUtils securityUtils;
  private final NarrationParserService narrationParserService;
  private final DramaEventService dramaEventService;
  private final FeudScriptService feudScriptService;
  private final TournamentMatchRepository tournamentMatchRepository;

  @Autowired
  public ShowDetailView(
      final ShowFacade showFacade,
      final ShowContextFacade showContextFacade,
      final WrestlerFacade wrestlerFacade,
      final ViewContext viewContext,
      final SegmentRepository segmentRepository,
      final TitleService titleService,
      final RivalryService rivalryService,
      final SegmentNarrationController segmentNarrationController,
      final AdjudicationProgressBroadcaster adjudicationProgressBroadcaster,
      final MatchFulfillmentRepository matchFulfillmentRepository,
      final UniverseRepository universeRepository,
      final CommentaryTeamRepository commentaryTeamRepository,
      final RingsideActionService ringsideActionService,
      final ShowExportService exportService,
      final LeagueRepository leagueRepository,
      final TournamentMatchRepository tournamentMatchRepository) {
    this.showService = showFacade.getShowService();
    this.segmentService = showFacade.getSegmentService();
    this.segmentRepository = segmentRepository;
    this.segmentTypeService = showFacade.getSegmentTypeService();
    this.segmentRuleService = showFacade.getSegmentRuleService();
    this.npcService = showFacade.getNpcService();
    this.contenderSelectionService = showFacade.getContenderSelectionService();
    this.wrestlerService = wrestlerFacade.getWrestlerService();
    this.wrestlerStatsService = wrestlerFacade.getWrestlerStatsService();
    this.titleOpportunityService = wrestlerFacade.getTitleOpportunityService();
    this.titleService = titleService;
    this.showTypeService = showContextFacade.getShowTypeService();
    this.seasonService = showContextFacade.getSeasonService();
    this.showTemplateService = showContextFacade.getShowTemplateService();
    this.rivalryService = rivalryService;
    this.showPlanningService = showContextFacade.getShowPlanningService();
    this.segmentNarrationServiceFactory = showFacade.getNarrationFactory();
    this.segmentNarrationController = segmentNarrationController;
    this.adjudicationProgressBroadcaster = adjudicationProgressBroadcaster;
    this.matchFulfillmentRepository = matchFulfillmentRepository;
    this.universeRepository = universeRepository;
    this.universeContextService = viewContext.getUniverseContextService();
    this.commentaryTeamRepository = commentaryTeamRepository;
    this.ringsideActionService = ringsideActionService;
    this.arenaService = showContextFacade.getArenaService();
    this.relationshipService = wrestlerFacade.getWrestlerRelationshipService();
    this.teamService = wrestlerFacade.getTeamService();
    this.notificationService = viewContext.getNotificationService();
    this.exportService = exportService;
    this.leagueRepository = leagueRepository;
    this.securityUtils = viewContext.getSecurityUtils();
    this.narrationParserService = showFacade.getNarrationParserService();
    this.dramaEventService = showFacade.getDramaEventService();
    this.feudScriptService = showFacade.getFeudScriptService();
    this.tournamentMatchRepository = tournamentMatchRepository;
    this.expansionService = viewContext.getExpansionService();
    this.gameSettingService = viewContext.getGameSettingService();
    this.gameClock = viewContext.getGameClock();
    this.viewContext = viewContext;
    this.tournamentService = showContextFacade.getTournamentService();
    this.trophyReignService = showContextFacade.getTrophyReignService();
    initializeComponents();
  }

  private void initializeComponents() {
    setSizeFull();
    addClassNames(
        LumoUtility.BoxSizing.BORDER,
        LumoUtility.Display.FLEX,
        LumoUtility.FlexDirection.COLUMN,
        LumoUtility.Padding.MEDIUM,
        LumoUtility.Gap.MEDIUM);

    backButton = new Button("Back", new Icon(VaadinIcon.ARROW_LEFT));
    backButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

    showTitle = new H2("Show Details");
    showTitle.addClassNames(LumoUtility.Margin.NONE);

    HorizontalLayout headerLayout = new HorizontalLayout(backButton, showTitle);
    headerLayout.setAlignItems(HorizontalLayout.Alignment.CENTER);
    headerLayout.setSpacing(true);

    contentLayout = new VerticalLayout();
    contentLayout.setSizeFull();
    contentLayout.setSpacing(true);
    contentLayout.setPadding(false);

    add(new ViewToolbar("Show Details", ViewToolbar.group(headerLayout)));
    add(contentLayout);

    // Floating progress card — created once; events reach it via the broadcaster registration
    // in onAttach. Null-safe for Karibu-constructed views where the broadcaster may be absent.
    adjudicationOverlay = new AdjudicationProgressOverlay();
    add(adjudicationOverlay);
  }

  @Override
  protected void onAttach(AttachEvent attachEvent) {
    super.onAttach(attachEvent);
    if (adjudicationProgressBroadcaster != null) {
      adjudicationProgressRegistration =
          adjudicationProgressBroadcaster.register(event -> {
            UI ui = getUI().orElse(null);
            if (ui == null || !ui.isAttached()) {
              return;
            }
            ui.access(() -> adjudicationOverlay.onProgress(event));
          });
    }
  }

  @Override
  protected void onDetach(DetachEvent detachEvent) {
    if (adjudicationProgressRegistration != null) {
      adjudicationProgressRegistration.remove();
      adjudicationProgressRegistration = null;
    }
    super.onDetach(detachEvent);
  }

  @Override
  public void setParameter(final BeforeEvent event, final Long showId) {
    String referrer =
        event
            .getLocation()
            .getQueryParameters()
            .getParameters()
            .getOrDefault("ref", List.of("shows"))
            .get(0);

    updateBackButton(referrer);
    this.currentShowId = showId;
    if (showId != null) {
      loadShow(showId);
    } else {
      showNotFound();
    }
  }

  private void updateBackButton(@NonNull final String referrer) {
    String navigationTarget =
        switch (referrer) {
          case "calendar" -> "show-calendar";
          case "booker" -> "booker";
          default -> "show-list";
        };

    backButton.setText("Back to " + referrer);
    if (backButtonListener != null) {
      backButtonListener.remove();
    }
    backButtonListener =
        backButton.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate(navigationTarget)));
  }

  private void loadShow(@NonNull final Long showId) {
    Optional<Show> showOpt = showService.getShowById(showId);
    if (showOpt.isPresent()) {
      currentShow = showOpt.get();
      displayShow(currentShow);
    } else {
      showNotFound();
    }
  }

  private void displayShow(@NonNull final Show show) {
    contentLayout.removeAll();
    showTitle.setText(show.getName());

    // Show header with basic info (Always visible)
    Div headerCard = createHeaderCard(show);
    contentLayout.add(headerCard);

    // Collapsible Show Details and Description
    VerticalLayout infoCollapseLayout = new VerticalLayout();
    infoCollapseLayout.setPadding(false);
    infoCollapseLayout.setSpacing(true);

    // Show details card
    Div detailsCard = createDetailsCard(show);
    infoCollapseLayout.add(detailsCard);

    // Show description card
    if (show.getDescription() != null && !show.getDescription().trim().isEmpty()) {
      Div descriptionCard = createDescriptionCard(show);
      infoCollapseLayout.add(descriptionCard);
    }

    Details infoDetails = new Details("Show Information & Description", infoCollapseLayout);
    infoDetails.setId("show-info-details");
    infoDetails.setOpened(false); // Collapsed by default to maximize segment space
    infoDetails.setWidthFull();
    infoDetails.addClassNames(
        LumoUtility.Background.BASE,
        LumoUtility.Padding.SMALL,
        LumoUtility.Border.ALL,
        LumoUtility.BorderRadius.MEDIUM);
    contentLayout.add(infoDetails);

    // Show segments card
    Div segmentsCard = createSegmentsCard(show);
    contentLayout.add(segmentsCard);
    contentLayout.setFlexGrow(1, segmentsCard);
  }

  private Div createHeaderCard(@NonNull final Show show) {
    Div card = new Div();
    card.addClassNames(
        LumoUtility.Padding.LARGE,
        LumoUtility.Border.ALL,
        LumoUtility.BorderRadius.MEDIUM,
        LumoUtility.Background.BASE);

    H3 title = new H3(show.getName());
    title.addClassNames(LumoUtility.Margin.NONE, LumoUtility.TextColor.PRIMARY);

    Button editNameButton = new Button(new Icon(VaadinIcon.EDIT));
    editNameButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    editNameButton.setTooltipText("Edit Show Name");
    editNameButton.addClickListener(e -> new EditShowNameDialog(showService, show).open());
    editNameButton.setVisible(!securityUtils.isViewer());

    Span typeBadge = new Span(show.getType().getName());
    typeBadge.addClassNames(
        LumoUtility.Padding.Horizontal.SMALL,
        LumoUtility.Padding.Vertical.XSMALL,
        LumoUtility.BorderRadius.SMALL,
        LumoUtility.FontSize.SMALL,
        LumoUtility.FontWeight.SEMIBOLD);

    Image showImage = new Image();
    if (show.getTemplate() != null) {
      showImage.setSrc(showTemplateService.resolveShowTemplateImage(show.getTemplate()));
    } else {
      showImage.setSrc("images/generic-show.png");
    }
    showImage.setHeight("100px");
    showImage.setWidth("100px");
    showImage.addClassNames(LumoUtility.BorderRadius.MEDIUM, LumoUtility.Margin.Right.MEDIUM);

    VerticalLayout titleInfo = new VerticalLayout(title, typeBadge);
    titleInfo.setSpacing(false);
    titleInfo.setPadding(false);

    if (show.getQualityScore() != null) {
      Span qualityBadge =
          new Span(renderStars(show.getQualityScore()) + " " + show.getQualityScore() + "★");
      qualityBadge.addClassNames(
          LumoUtility.FontSize.MEDIUM,
          LumoUtility.FontWeight.SEMIBOLD,
          LumoUtility.Margin.Top.XSMALL);
      qualityBadge.getStyle().set("color", "var(--lumo-warning-color)");
      qualityBadge.setTitle("Show quality rating");
      titleInfo.add(qualityBadge);
    }

    HorizontalLayout titleLayout = new HorizontalLayout(showImage, titleInfo, editNameButton);
    titleLayout.setAlignItems(HorizontalLayout.Alignment.CENTER);
    titleLayout.setSpacing(true);

    card.add(titleLayout);
    return card;
  }

  private Div createDetailsCard(@NonNull final Show show) {
    Div card = new Div();
    card.addClassNames(
        LumoUtility.Padding.LARGE,
        LumoUtility.Border.ALL,
        LumoUtility.BorderRadius.MEDIUM,
        LumoUtility.Background.BASE);

    H3 detailsTitle = new H3("Show Information");
    detailsTitle.addClassNames(LumoUtility.Margin.Bottom.MEDIUM);

    VerticalLayout detailsLayout = new VerticalLayout();
    detailsLayout.setSpacing(false);
    detailsLayout.setPadding(false);

    detailsLayout.add(
        createDetailRow(
            "Show Date:",
            show.getShowDate() != null
                ? show.getShowDate().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"))
                : "Not scheduled"));
    detailsLayout.add(
        createDetailRow(
            "Type:", show.getType() != null ? show.getType().getName() : "No type assigned"));
    detailsLayout.add(
        createDetailRow(
            "Season:",
            show.getSeason() != null ? show.getSeason().getName() : "No season assigned"));
    detailsLayout.add(
        createDetailRow(
            "Universe:",
            show.getUniverse() != null ? show.getUniverse().getName() : "No universe assigned"));
    // Arena
    HorizontalLayout arenaLayout =
        createDetailRow(
            "Arena:",
            show.getArena() != null
                ? show.getArena().getName()
                    + " ("
                    + show.getArena().getLocation().getName()
                    + ", Capacity: "
                    + show.getArena().getCapacity()
                    + ", Bias: "
                    + show.getArena().getAlignmentBias().getDisplayName()
                    + ")"
                : "No arena assigned");
    detailsLayout.add(arenaLayout);

    // Event Results (only shown once show is finalized)
    if (show.getAttendance() != null && show.getAttendance() > 0) {
      String attendanceText = "%,d".formatted(show.getAttendance());
      if (show.getArena() != null && show.getArena().getCapacity() != null) {
        int fillPct = (int) ((double) show.getAttendance() / show.getArena().getCapacity() * 100);
        attendanceText += " / %,d (%d%%)".formatted(show.getArena().getCapacity(), fillPct);
      }
      detailsLayout.add(createDetailRow("Attendance:", attendanceText));
      if (show.getGateRevenue() != null) {
        detailsLayout.add(
            createDetailRow("Gate Revenue:", "$" + "%,.2f".formatted(show.getGateRevenue())));
      }
      if (show.getQualityScore() != null) {
        detailsLayout.add(
            createDetailRow(
                "Show Quality:",
                renderStars(show.getQualityScore()) + " " + show.getQualityScore() + "★"));
      }
    }

    // Show ID
    assert show.getId() != null;
    HorizontalLayout idLayout = createDetailRow("Show ID:", show.getId().toString());
    detailsLayout.add(idLayout);

    // Show status/flags
    if (show.isPremiumLiveEvent()) {
      HorizontalLayout pleLayout = createDetailRow("Event Type:", "Premium Live Event");
      detailsLayout.add(pleLayout);
    } else if (show.isWeeklyShow()) {
      HorizontalLayout weeklyLayout = createDetailRow("Event Type:", "Weekly Show");
      detailsLayout.add(weeklyLayout);
    }

    // Tournaments attached to this show (payoff host binding or the template's AUTO_ATTACH
    // pairing) — surfaced so the card shows what the tournament booking path will bring.
    addTournamentRows(show, detailsLayout);

    // Creation date
    if (show.getCreationDate() != null) {
      HorizontalLayout createdLayout =
          createDetailRow(
              "Created:",
              show.getCreationDate()
                  .atZone(ZoneId.systemDefault())
                  .format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a")));
      detailsLayout.add(createdLayout);
    }

    HorizontalLayout detailsHeader = new HorizontalLayout(detailsTitle);
    detailsHeader.setAlignItems(FlexComponent.Alignment.CENTER);
    detailsHeader.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
    detailsHeader.setWidthFull();

    Button planShowButton = new Button("Plan Show", new Icon(VaadinIcon.CALENDAR_CLOCK));
    planShowButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    planShowButton.setTooltipText("Plan this show");
    planShowButton.setId("plan-show-button");
    planShowButton.addClickListener(
        e -> getUI().ifPresent(ui -> ui.navigate(ShowPlanningView.class, show.getId())));
    planShowButton.setVisible(!securityUtils.isViewer());

    Button editDetailsButton =
        new Button(
            new Icon(VaadinIcon.EDIT),
            e ->
                new EditShowDetailsDialog(
                        showService,
                        showTypeService,
                        seasonService,
                        showTemplateService,
                        universeRepository,
                        commentaryTeamRepository,
                        arenaService,
                        leagueRepository,
                        show)
                    .open());
    editDetailsButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    editDetailsButton.setVisible(!securityUtils.isViewer());

    Button exportCardButton = new Button("Export Card", new Icon(VaadinIcon.DOWNLOAD));
    exportCardButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    exportCardButton.setTooltipText("Export this show card");
    exportCardButton.setId("export-show-card-button");
    exportCardButton.addClickListener(
        e -> new ShowExportDialog(exportService, notificationService, show).open());

    HorizontalLayout header =
        new HorizontalLayout(detailsTitle, planShowButton, exportCardButton, editDetailsButton);
    header.setWidthFull();
    header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

    card.add(header, detailsLayout);
    return card;
  }

  /**
   * Adds one row per tournament attached to this show, or nothing when none. Two attachment paths
   * feed the row set: the one-time host-show binding ({@code Tournament#payoffShow}, ATW-xbn4) and
   * the show template's tournament AUTO_ATTACH assignments (ATW-oahn/ATW-etws). Each row links to
   * the tournament's detail view.
   */
  private void addTournamentRows(@NonNull final Show show, final VerticalLayout detailsLayout) {
    // Payoff-host binding: tournaments that book their payoff on this show.
    List<Tournament> attached = new ArrayList<>(tournamentService.findByPayoffShowId(show.getId()));

    // Template-driven: tournaments referenced by (or specified on) this show's template.
    if (show.getTemplate() != null && show.getTemplate().getId() != null) {
      showTemplateService
          .getTemplateWithAssignments(show.getTemplate().getId())
          .map(ShowTemplate::getTournamentAssignments)
          .ifPresent(assignments ->
              assignments.forEach(a -> {
                Tournament t = a.getTournament();
                if (t != null && attached.stream().noneMatch(e -> e.equals(t))) {
                  attached.add(t);
                }
              }));
    }

    if (attached.isEmpty()) {
      return;
    }

    HorizontalLayout tournamentValues = new HorizontalLayout();
    tournamentValues.setSpacing(true);
    attached.forEach(t ->
        tournamentValues.add(createTournamentLink(t, t.getStatus() == TournamentStatus.COMPLETE)));

    detailsLayout.add(createDetailRow("Tournaments:", tournamentValues));
  }

  private Span createTournamentLink(@NonNull final Tournament tournament, final boolean complete) {
    Span link = new Span(tournament.getName() + (complete ? " (complete)" : ""));
    link.addClassNames(LumoUtility.TextColor.PRIMARY, LumoUtility.FontWeight.SEMIBOLD);
    link.getStyle().set("cursor", "pointer");
    link.getElement().setAttribute("title", "View tournament");
    link.addClickListener(
        e -> getUI().ifPresent(ui -> ui.navigate("tournament-detail/" + tournament.getId())));
    return link;
  }

  private HorizontalLayout createDetailRow(
      @NonNull final String label, @NonNull final String value) {
    return createDetailRow(label, new Span(value));
  }

  private HorizontalLayout createDetailRow(
      @NonNull final String label, @NonNull final Component value) {
    Span labelSpan = new Span(label);
    labelSpan.addClassNames(LumoUtility.FontWeight.SEMIBOLD, LumoUtility.TextColor.SECONDARY);
    HorizontalLayout layout = new HorizontalLayout(labelSpan, value);
    layout.setSpacing(true);
    return layout;
  }

  private String renderStars(final double score) {
    return StarRenderer.renderStars(score);
  }

  private Div createDescriptionCard(@NonNull final Show show) {
    Div card = new Div();
    card.addClassNames(
        LumoUtility.Padding.LARGE,
        LumoUtility.Border.ALL,
        LumoUtility.BorderRadius.MEDIUM,
        LumoUtility.Background.BASE);
    H3 title = new H3("Description");
    card.add(title, new Paragraph(show.getDescription()));
    return card;
  }

  private void showNotFound() {
    contentLayout.removeAll();
    contentLayout.add(new H3("Show Not Found"));
  }

  private Div createSegmentsCard(@NonNull final Show show) {
    Div card = new Div();
    card.addClassNames(
        LumoUtility.Padding.LARGE,
        LumoUtility.Border.ALL,
        LumoUtility.BorderRadius.MEDIUM,
        LumoUtility.Background.BASE);
    card.setSizeFull();

    H3 segmentsTitle = new H3("Segments");
    segmentsTitle.addClassNames(LumoUtility.Margin.NONE);

    HorizontalLayout header = new HorizontalLayout();
    header.setWidthFull();
    header.setJustifyContentMode(HorizontalLayout.JustifyContentMode.BETWEEN);
    header.setAlignItems(HorizontalLayout.Alignment.CENTER);

    List<Segment> segments = segmentRepository.findByShowOrderBySegmentOrderAsc(show);
    log.debug("Found {} segments for show: {}", segments.size(), show.getName());

    if (securityUtils.isViewer()) {
      header.add(segmentsTitle);
      card.add(header, buildViewerFeed(show, segments));
      return card;
    }

    // Non-viewer: full editing UI with grid
    adjudicateButton = new Button("Adjudicate Fans", new Icon(VaadinIcon.GROUP));
    adjudicateButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    adjudicateButton.setId("adjudicate-show-btn");
    adjudicateButton.addClickListener(e -> confirmThenAdjudicate(show));

    boolean hasPendingSegments =
        segmentRepository.findByShow(show).stream()
            .anyMatch(segment -> segment.getAdjudicationStatus() == AdjudicationStatus.PENDING);
    adjudicateButton.setEnabled(hasPendingSegments);

    addSegmentButton =
        new Button("Add Segment", new Icon(VaadinIcon.PLUS), e -> openAddSegmentDialog(show));
    addSegmentButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    addSegmentButton.setId("add-segment-btn");

    List<Segment> existingSegments = segmentRepository.findByShow(show);
    boolean allAdjudicated =
        !existingSegments.isEmpty()
            && existingSegments.stream()
                .allMatch(
                    segment -> segment.getAdjudicationStatus() == AdjudicationStatus.ADJUDICATED);
    addSegmentButton.setEnabled(!allAdjudicated);

    saveOrderButton = new Button("Save Order", new Icon(VaadinIcon.CHECK));
    saveOrderButton.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
    saveOrderButton.setId("save-order-btn");
    saveOrderButton.setVisible(false);
    saveOrderButton.addClickListener(e -> persistSegmentOrder());

    header.add(
        segmentsTitle, new HorizontalLayout(saveOrderButton, adjudicateButton, addSegmentButton));

    segmentOrder = new ArrayList<>(segments);
    orderDirty = false;

    VerticalLayout segmentsLayout = new VerticalLayout();
    segmentsLayout.setSpacing(false);
    segmentsLayout.setPadding(false);
    segmentsLayout.setSizeFull();
    segmentsLayout.addClassNames(LumoUtility.Width.FULL);

    segmentsGrid = createSegmentsGrid(segments);
    segmentsGrid.setSizeFull();
    // Columns merged (15 -> 11 cells); the grid now fits ~900px, still inside the
    // touch-scroll wrapper for narrower viewports.
    segmentsGrid.setMinWidth("860px");
    segmentsGrid.setId("segments-grid");

    segmentsProgressBar = new ProgressBar();
    segmentsProgressBar.setIndeterminate(true);
    segmentsProgressBar.setWidthFull();
    segmentsProgressBar.setVisible(false);
    segmentsProgressBar.setId("segments-progress-bar");
    segmentsLayout.add(segmentsProgressBar);

    Div gridWrapper = new Div(segmentsGrid);
    // .grid-scroll-container adds touch momentum scrolling on top of the overflow behavior
    gridWrapper.addClassNames("grid-scroll-container", LumoUtility.Width.FULL);
    gridWrapper.setSizeFull();
    gridWrapper.setId("segments-grid-wrapper");
    segmentsLayout.add(gridWrapper);
    segmentsLayout.setFlexGrow(1, gridWrapper);

    noSegmentsMessage = new Span("No segments scheduled for this show yet.");
    noSegmentsMessage.addClassNames(LumoUtility.TextColor.SECONDARY);
    noSegmentsMessage.setId("no-segments-message");
    segmentsLayout.add(noSegmentsMessage);

    if (segments.isEmpty()) {
      segmentsGrid.setVisible(false);
      noSegmentsMessage.setVisible(true);
    } else {
      segmentsGrid.setVisible(true);
      noSegmentsMessage.setVisible(false);
    }

    card.add(header, segmentsLayout);
    return card;
  }

  private VerticalLayout buildViewerFeed(
      @NonNull final Show show, @NonNull final List<Segment> segments) {
    VerticalLayout feed = new VerticalLayout();
    feed.setSpacing(true);
    feed.setPadding(false);
    feed.setWidthFull();
    feed.setId("viewer-segment-feed");

    if (segments.isEmpty()) {
      Span empty = new Span("No segments scheduled for this show yet.");
      empty.addClassNames(LumoUtility.TextColor.SECONDARY);
      empty.setId("no-segments-message");
      feed.add(empty);
      return feed;
    }

    // Build champion names for all title segments upfront (avoids lazy-load at render time)
    Set<Long> titleIds =
        segments.stream()
            .filter(s -> Boolean.TRUE.equals(s.getIsTitleSegment()))
            .flatMap(s -> s.getTitles().stream())
            .map(Title::getId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    Map<Long, String> championNames =
        titleIds.isEmpty() ? Map.of() : titleService.getCurrentChampionNamesByTitleIds(titleIds);

    Map<String, String> alignments = new HashMap<>();
    if (show.getCommentaryTeam() != null) {
      show.getCommentaryTeam()
          .getCommentators()
          .forEach(c -> {
            if (c.getNpc().getAlignment() != null) {
              alignments.put(c.getNpc().getName(), c.getNpc().getAlignment().name());
            }
          });
    }

    Long mainEventId = null;
    for (int i = segments.size() - 1; i >= 0; i--) {
      Segment s = segments.get(i);
      if (s.getSegmentType() == null || !WellKnownSegmentType.PROMO.matches(s.getSegmentType())) {
        mainEventId = s.getId();
        break;
      }
    }
    final Long mainId = mainEventId;
    for (Segment segment : segments) {
      feed.add(
          createViewerSegmentCard(
              segment,
              segment.getId() != null && segment.getId().equals(mainId),
              alignments,
              championNames));
    }
    return feed;
  }

  private Div createViewerSegmentCard(
      @NonNull final Segment segment,
      final boolean isMainEvent,
      @NonNull final Map<String, String> alignments,
      @NonNull final Map<Long, String> championNames) {
    Div card = new Div();
    if (segment.involvesPlayerWrestler()) {
      // Same player convention as WrestlerSummaryCard: primary tint + border.
      card.addClassNames(
          LumoUtility.Padding.MEDIUM,
          LumoUtility.Border.ALL,
          LumoUtility.BorderColor.PRIMARY,
          LumoUtility.BorderRadius.MEDIUM,
          LumoUtility.Background.PRIMARY_10);
      card.setId("player-segment-card-" + segment.getId());
    } else {
      card.addClassNames(
          LumoUtility.Padding.MEDIUM,
          LumoUtility.Border.ALL,
          LumoUtility.BorderRadius.MEDIUM,
          LumoUtility.Background.CONTRAST_5);
    }

    // Badge row: type + main-event + title on the left, date on the right
    HorizontalLayout badgeRow = new HorizontalLayout();
    badgeRow.setAlignItems(FlexComponent.Alignment.CENTER);
    badgeRow.setWidthFull();
    badgeRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

    HorizontalLayout leftBadges = new HorizontalLayout();
    leftBadges.setSpacing(true);
    leftBadges.setAlignItems(FlexComponent.Alignment.CENTER);

    if (segment.getSegmentType() != null) {
      Span typeBadge = new Span(segment.getSegmentType().getName());
      typeBadge
          .getStyle()
          .set("background", "var(--lumo-primary-color-10pct)")
          .set("color", "var(--lumo-primary-text-color)")
          .set("border-radius", "4px")
          .set("padding", "2px 8px")
          .set("font-size", "var(--lumo-font-size-s)")
          .set("font-weight", "bold");
      leftBadges.add(typeBadge);
    }

    if (segment.involvesPlayerWrestler()) {
      Span playerBadge = new Span("🎮 Player");
      playerBadge.setId("player-segment-badge-" + segment.getId());
      playerBadge
          .getStyle()
          .set("background", "var(--lumo-primary-color)")
          .set("color", "var(--lumo-primary-contrast-color)")
          .set("border-radius", "4px")
          .set("padding", "2px 8px")
          .set("font-size", "var(--lumo-font-size-s)")
          .set("font-weight", "bold");
      leftBadges.add(playerBadge);
    }

    if (isMainEvent) {
      Span mainBadge = new Span("★ Main Event");
      mainBadge
          .getStyle()
          .set("background-color", "var(--lumo-warning-color-10pct)")
          .set("color", "var(--lumo-warning-color)")
          .set("border-radius", "4px")
          .set("padding", "2px 8px")
          .set("font-weight", "bold")
          .set("font-size", "var(--lumo-font-size-s)");
      leftBadges.add(mainBadge);
    }

    if (Boolean.TRUE.equals(segment.getIsTitleSegment()) && !segment.getTitles().isEmpty()) {
      for (Title title : segment.getTitles()) {
        String champion =
            title.getId() != null ? championNames.getOrDefault(title.getId(), "Vacant") : "Vacant";
        Span titleBadge = new Span("🏆 " + title.getName() + " (c: " + champion + ")");
        titleBadge
            .getStyle()
            .set("background", "var(--lumo-warning-color-10pct)")
            .set("color", "var(--lumo-warning-color)")
            .set("border-radius", "4px")
            .set("padding", "2px 8px")
            .set("font-size", "var(--lumo-font-size-s)")
            .set("font-weight", "bold");
        leftBadges.add(titleBadge);
      }
    }

    if (segment.isContenderMatch()) {
      Span contenderBadge = new Span("⭐ #1 Contender Match");
      contenderBadge.setId("contender-match-badge");
      contenderBadge
          .getStyle()
          .set("background", "var(--lumo-warning-color)")
          .set("color", "var(--lumo-warning-contrast-color)")
          .set("border-radius", "4px")
          .set("padding", "2px 8px")
          .set("font-size", "var(--lumo-font-size-s)")
          .set("font-weight", "bold");
      leftBadges.add(contenderBadge);
    }

    Span dateLabel =
        new Span(
            segment
                .getSegmentDate()
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("MMM d, yyyy")));
    dateLabel.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.SECONDARY);

    badgeRow.add(leftBadges, dateLabel);
    card.add(badgeRow);

    // Participants
    List<String> wrestlerNames = segment.getWrestlers().stream().map(Wrestler::getName).toList();
    if (!wrestlerNames.isEmpty()) {
      Span participants = new Span(String.join(" vs ", wrestlerNames));
      participants.addClassNames(LumoUtility.FontSize.XLARGE, LumoUtility.FontWeight.SEMIBOLD);
      participants.getStyle().set("display", "block").set("margin-top", "var(--lumo-space-s)");
      card.add(participants);
    }

    // Stipulations
    List<String> ruleNames = segment.getSegmentRules().stream().map(SegmentRule::getName).toList();
    if (!ruleNames.isEmpty()) {
      Span rules = new Span("Stipulation: " + String.join(", ", ruleNames));
      rules.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.SECONDARY);
      rules.getStyle().set("display", "block");
      card.add(rules);
    }

    // Narration (prefer full narration rendered as structured commentary, fall back to summary)
    if (segment.getNarration() != null && !segment.getNarration().isBlank()) {
      CommentaryComponent commentary = new CommentaryComponent();
      commentary.setCommentary(narrationParserService.parse(segment.getNarration()), alignments);
      Details narrationDetails = new Details("Read narration", commentary);
      narrationDetails.setOpened(false);
      narrationDetails.setWidthFull();
      narrationDetails.getStyle().set("margin-top", "var(--lumo-space-s)");
      card.add(narrationDetails);
    } else if (segment.getSummary() != null && !segment.getSummary().isBlank()) {
      Paragraph summary = new Paragraph(segment.getSummary());
      summary.addClassNames(LumoUtility.TextColor.SECONDARY);
      summary.getStyle().set("margin-top", "var(--lumo-space-s)");
      card.add(summary);
    }

    // Winners
    List<String> winnerNames = segment.getWinners().stream().map(Wrestler::getName).toList();
    if (!winnerNames.isEmpty()) {
      Span winners = new Span("🏆 " + String.join(", ", winnerNames) + " wins");
      winners.addClassNames(LumoUtility.FontWeight.SEMIBOLD);
      winners
          .getStyle()
          .set("display", "block")
          .set("color", "var(--lumo-success-text-color)")
          .set("margin-top", "var(--lumo-space-xs)");
      card.add(winners);
    } else if (segment.getResult() == SegmentResult.DRAW) {
      Span draw = new Span("🤝 Draw");
      draw.addClassNames(LumoUtility.FontWeight.SEMIBOLD);
      draw.getStyle()
          .set("display", "block")
          .set("color", "var(--lumo-tertiary-text-color)")
          .set("margin-top", "var(--lumo-space-xs)");
      card.add(draw);
    } else if (segment.getResult() == SegmentResult.NO_CONTEST) {
      Span noContest = new Span("🚫 No Contest");
      noContest.addClassNames(LumoUtility.FontWeight.SEMIBOLD);
      noContest
          .getStyle()
          .set("display", "block")
          .set("color", "var(--lumo-error-text-color)")
          .set("margin-top", "var(--lumo-space-xs)");
      card.add(noContest);
    }

    // League status
    matchFulfillmentRepository
        .findBySegment(segment)
        .ifPresent(f -> {
          Span leagueStatus = new Span("League: " + f.getStatus());
          leagueStatus.addClassNames(LumoUtility.FontSize.SMALL, LumoUtility.TextColor.SECONDARY);
          leagueStatus.getStyle().set("display", "block");
          card.add(leagueStatus);
        });

    return card;
  }

  private Grid<Segment> createSegmentsGrid(@NonNull final List<Segment> segments) {
    Grid<Segment> grid = new Grid<>(Segment.class, false);
    grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
    grid.setItems(segments);
    // Player-involved rows get a primary accent via ::part() CSS ("player-segment"),
    // the same shadow-DOM styling route as the PLE rows on Show List.
    grid.setPartNameGenerator(
        segment -> segment.involvesPlayerWrestler() ? "player-segment" : null);

    grid.setRowsDraggable(true);
    grid.setDropMode(GridDropMode.BETWEEN);
    grid.addDragStartListener(
        e -> e.getDraggedItems().stream().findFirst().ifPresent(s -> draggedSegment = s));
    grid.addDragEndListener(e -> draggedSegment = null);
    grid.addDropListener(e -> {
      if (draggedSegment == null) {
        return;
      }
      e.getDropTargetItem()
          .ifPresent(target -> {
            if (!draggedSegment.getId().equals(target.getId())) {
              moveSegmentToPosition(draggedSegment, target);
            }
          });
    });

    // Source badge — shows where the segment came from: a story-arc beat, a tournament slot
    // (fed from the bracket), or nothing for AI-proposed/manual segments.
    grid.addComponentColumn(
            segment -> {
              Span badge = new Span();
              var beat = feudScriptService.findBeatForSegment(segment);
              if (beat.isPresent()) {
                String arcName = beat.get().getScript().getName();
                badge.setText("🎭 " + arcName);
                badge.getElement().getThemeList().add("badge");
                badge.getElement().getThemeList().add("contrast");
                badge.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.FontWeight.SEMIBOLD);
                badge
                    .getElement()
                    .setAttribute(
                        "title",
                        "Story Arc beat #"
                            + beat.get().getBeatOrder()
                            + " — "
                            + beat.get().getScript().getName());
                return (Component) badge;
              }
              // Tournament-fed segment: it belongs to a bracket match booked on this show.
              var tournamentMatch = tournamentMatchRepository.findBySegmentId(segment.getId());
              if (tournamentMatch.isPresent()) {
                badge.setText("🏆 " + tournamentMatch.get().getRound().getTournament().getName());
                badge.getElement().getThemeList().add("badge");
                badge.getElement().getThemeList().add("success");
                badge.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.FontWeight.SEMIBOLD);
                badge
                    .getElement()
                    .setAttribute(
                        "title",
                        "Tournament match — "
                            + tournamentMatch.get().getRound().getRoundName()
                            + " of "
                            + tournamentMatch.get().getRound().getTournament().getName());
                return (Component) badge;
              }
              return (Component) badge;
            })
        .setHeader("Source")
        .setAutoWidth(true)
        .setFlexGrow(0)
        // Solid left edge for player rows — a column-scoped part so the bar paints
        // only on the first cell instead of striping every column boundary.
        .setPartNameGenerator(
            segment -> segment.involvesPlayerWrestler() ? "player-segment-edge" : null);

    // Date + segment type merged — one identity column instead of two thin ones
    grid.addComponentColumn(
            segment -> {
              VerticalLayout cell = new VerticalLayout();
              cell.setPadding(false);
              cell.setSpacing(false);
              Span typeSpan = new Span();
              String typeName =
                  segment.getSegmentType() != null ? segment.getSegmentType().getName() : "N/A";
              // 🎮 leads the text so column truncation can't hide it
              boolean playerSegment = segment.involvesPlayerWrestler();
              typeSpan.setText(playerSegment ? "🎮 " + typeName : typeName);
              if (playerSegment) {
                typeSpan.setId("player-segment-badge-" + segment.getId());
                Tooltip.forComponent(typeSpan).setText("Involves a player-controlled wrestler");
              }
              if (segment.isContenderMatch()) {
                Span star = new Span(" ⭐");
                star.setId("contender-match-badge-" + segment.getId());
                star.getStyle().set("color", "var(--lumo-warning-color)");
                Tooltip.forComponent(star)
                    .setText("#1 Contender Match — the winner becomes the next challenger");
                typeSpan.add(star);
              }
              typeSpan.addClassNames(LumoUtility.FontWeight.SEMIBOLD);
              Span dateSpan =
                  new Span(
                      segment
                          .getSegmentDate()
                          .atZone(ZoneId.systemDefault())
                          .format(DateTimeFormatter.ofPattern("MMM d, yyyy")));
              dateSpan.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.TextColor.SECONDARY);
              cell.add(typeSpan, dateSpan);
              return (Component) cell;
            })
        .setHeader("Segment")
        .setSortable(false)
        .setFlexGrow(2);

    // Segment type column — carries a gold star when this is a #1 contender match
    // Per-segment quality score column — shown as stars matching the show header
    grid.addComponentColumn(
            segment -> {
              if (segment.getSegmentRating() == null) {
                return new Span("-");
              }
              int raw = segment.getSegmentRating();
              double stars = Math.round(Math.max(1.0, Math.min(5.0, raw / 20.0)) * 2.0) / 2.0;
              Span badge = new Span(renderStars(stars));
              badge.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.FontWeight.SEMIBOLD);
              badge.getStyle().set("color", "var(--lumo-warning-color)");
              Tooltip.forComponent(badge).setText(raw + "/100");
              return badge;
            })
        .setHeader("Score")
        .setSortable(false)
        .setAutoWidth(true)
        .setFlexGrow(0);

    // Stakes column — rules and titles merged; both were thin "N/A"-heavy columns
    grid.addComponentColumn(
            segment -> {
              VerticalLayout cell = new VerticalLayout();
              cell.setPadding(false);
              cell.setSpacing(false);
              List<String> ruleNames =
                  segment.getSegmentRules().stream().map(SegmentRule::getName).toList();
              if (!ruleNames.isEmpty()) {
                Span rules = new Span(String.join(", ", ruleNames));
                rules.addClassNames(LumoUtility.FontSize.SMALL);
                cell.add(rules);
              }
              if (segment.getIsTitleSegment() && !segment.getTitles().isEmpty()) {
                Span titles =
                    new Span(
                        segment.getTitles().stream()
                            .map(Title::getName)
                            .collect(Collectors.joining(", ")));
                titles.addClassNames(
                    LumoUtility.FontSize.SMALL,
                    LumoUtility.TextColor.PRIMARY,
                    LumoUtility.FontWeight.SEMIBOLD);
                cell.add(titles);
              }
              if (cell.getComponentCount() == 0) {
                Span none = new Span("—");
                none.addClassNames(LumoUtility.TextColor.SECONDARY);
                cell.add(none);
              }
              return (Component) cell;
            })
        .setHeader("Stakes")
        .setSortable(false)
        .setFlexGrow(2);

    // Summary column with the narration beneath — the full narration text stays
    // reachable in the grid (tests assert on it); the dialog remains the editor.
    grid.addComponentColumn(
            segment -> {
              VerticalLayout cell = new VerticalLayout();
              cell.setPadding(false);
              cell.setSpacing(false);
              Span summary = new Span(segment.getSummary() != null ? segment.getSummary() : "—");
              summary.addClassNames(LumoUtility.FontSize.SMALL);
              cell.add(summary);
              if (segment.getNarration() != null && !segment.getNarration().isBlank()) {
                Span narration = new Span(segment.getNarration());
                narration.addClassNames(
                    LumoUtility.FontSize.XSMALL, LumoUtility.TextColor.SECONDARY);
                cell.add(narration);
              }
              return (Component) cell;
            })
        .setHeader("Summary")
        .setSortable(true)
        .setFlexGrow(4);

    // Participants column
    grid.addColumn(
            segment -> {
              List<String> wrestlerNames =
                  segment.getWrestlers().stream().map(Wrestler::getName).toList();
              return String.join(", ", wrestlerNames);
            })
        .setHeader("Participants")
        .setSortable(false)
        .setFlexGrow(4);

    // Narration status column (ATW-v0vh): a warning icon for segments whose last narration
    // attempt failed — persisted on the segment, so it survives reloads. Per-row retry is the
    // existing Narrate action (NarrationDialog clears the mark on success).
    grid.addComponentColumn(
            segment -> {
              if (segment.getNarrationLastError() == null) {
                return new Span("");
              }
              Icon failedIcon = new Icon(VaadinIcon.WARNING);
              failedIcon.setColor("var(--lumo-error-text-color)");
              failedIcon.setId("narration-failed-" + segment.getId());
              Tooltip.forComponent(failedIcon).setText(segment.getNarrationLastError());
              return failedIcon;
            })
        .setHeader("Narration")
        .setSortable(false)
        .setAutoWidth(true)
        .setFlexGrow(0);

    // Winner column — shows the declared outcome (draw / no contest) when booked
    grid.addComponentColumn(
            segment -> {
              Span cell = new Span();
              List<String> winnerNames =
                  segment.getWinners().stream().map(Wrestler::getName).toList();
              if (!winnerNames.isEmpty()) {
                cell.setText(String.join(", ", winnerNames));
              } else if (segment.getResult() == SegmentResult.DRAW) {
                cell.setText("🤝 Draw");
                cell.getStyle().set("color", "var(--lumo-tertiary-text-color)");
              } else if (segment.getResult() == SegmentResult.NO_CONTEST) {
                cell.setText("🚫 No Contest");
                cell.getStyle().set("color", "var(--lumo-error-text-color)");
              }
              return (Component) cell;
            })
        .setHeader("Winner(s)")
        .setSortable(false)
        .setFlexGrow(2);

    // League Status column
    grid.addColumn(segment ->
            matchFulfillmentRepository
                .findBySegment(segment)
                .map(f -> f.getStatus().toString())
                .orElse("N/A"))
        .setHeader("League")
        .setAutoWidth(true)
        .setFlexGrow(0);

    // Control columns size to their content (ATW-gusw): pure flex-grow lets the wide
    // data columns squeeze them below content width on small screens, clipping the
    // move up/down arrows and action buttons.
    grid.addComponentColumn(this::createActionButtons).setHeader("Actions").setAutoWidth(true);

    grid.addComponentColumn(this::createOrderButtons)
        .setHeader("Order")
        .setAutoWidth(true)
        .setKey("order");

    grid.addComponentColumn(
            segment -> {
              // Main event = last non-Promo segment in current in-memory order
              Long mainEventId = null;
              for (int i = segmentOrder.size() - 1; i >= 0; i--) {
                Segment s = segmentOrder.get(i);
                if (s.getSegmentType() == null
                    || !WellKnownSegmentType.PROMO.matches(s.getSegmentType())) {
                  mainEventId = s.getId();
                  break;
                }
              }
              if (mainEventId != null && mainEventId.equals(segment.getId())) {
                Span badge = new Span("★ Main Event");
                badge
                    .getStyle()
                    .set("background-color", "var(--lumo-warning-color-10pct)")
                    .set("color", "var(--lumo-warning-color)")
                    .set("border-radius", "4px")
                    .set("padding", "2px 6px")
                    .set("font-weight", "bold")
                    .set("font-size", "var(--lumo-font-size-s)");
                return badge;
              }
              return new Span();
            })
        .setHeader("Main Event")
        .setAutoWidth(true)
        .setFlexGrow(1);
    return grid;
  }

  private Component createOrderButtons(@NonNull Segment segment) {
    int currentIndex = segmentOrder.indexOf(segment);
    boolean isFirst = currentIndex == 0;
    boolean isLast = currentIndex == segmentOrder.size() - 1;

    Button topButton = new Button(new Icon(VaadinIcon.ANGLE_DOUBLE_UP));
    topButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    topButton.setTooltipText("Move to Top");
    topButton.setId("move-segment-top-button-" + segment.getId());
    topButton.addClickListener(e -> moveSegmentInMemory(segment, -currentIndex));
    topButton.setEnabled(!isFirst);

    Button upButton = new Button(new Icon(VaadinIcon.ARROW_UP));
    upButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    upButton.setTooltipText("Move Up");
    upButton.setId("move-segment-up-button-" + segment.getId());
    upButton.addClickListener(e -> moveSegmentInMemory(segment, -1));
    upButton.setEnabled(!isFirst);

    Button downButton = new Button(new Icon(VaadinIcon.ARROW_DOWN));
    downButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    downButton.setTooltipText("Move Down");
    downButton.setId("move-segment-down-button-" + segment.getId());
    downButton.addClickListener(e -> moveSegmentInMemory(segment, 1));
    downButton.setEnabled(!isLast);

    Button bottomButton = new Button(new Icon(VaadinIcon.ANGLE_DOUBLE_DOWN));
    bottomButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    bottomButton.setTooltipText("Move to Bottom");
    bottomButton.setId("move-segment-bottom-button-" + segment.getId());
    bottomButton.addClickListener(
        e -> moveSegmentInMemory(segment, segmentOrder.size() - 1 - currentIndex));
    bottomButton.setEnabled(!isLast);

    return new HorizontalLayout(topButton, upButton, downButton, bottomButton);
  }

  /** Moves a segment in the in-memory list by {@code delta} positions and refreshes the grid. */
  protected void moveSegmentInMemory(@NonNull Segment segment, int delta) {
    int idx = segmentOrder.indexOf(segment);
    int newIdx = Math.max(0, Math.min(segmentOrder.size() - 1, idx + delta));
    if (idx == newIdx) {
      return;
    }
    segmentOrder.remove(idx);
    segmentOrder.add(newIdx, segment);
    markOrderDirty();
    segmentsGrid.setItems(new ArrayList<>(segmentOrder));
  }

  /** Moves a dragged segment to just before {@code target} in the in-memory list. */
  private void moveSegmentToPosition(@NonNull Segment dragged, @NonNull Segment target) {
    segmentOrder.remove(dragged);
    int targetIndex = segmentOrder.indexOf(target);
    segmentOrder.add(targetIndex, dragged);
    markOrderDirty();
    segmentsGrid.setItems(new ArrayList<>(segmentOrder));
  }

  private void markOrderDirty() {
    orderDirty = true;
    if (saveOrderButton != null) {
      saveOrderButton.setVisible(true);
    }
  }

  private void persistSegmentOrder() {
    if (!orderDirty) {
      return;
    }
    showSegmentsProgress(true);
    if (saveOrderButton != null) {
      saveOrderButton.setEnabled(false);
    }
    UI ui = UI.getCurrent();
    List<Segment> snapshot = new ArrayList<>(segmentOrder);
    GeneralSecurityUtils.runAsAdminAsync(
            () -> {
              // Find the last non-Promo segment index
              int mainEventIdx = -1;
              for (int i = snapshot.size() - 1; i >= 0; i--) {
                Segment s = snapshot.get(i);
                if (s.getSegmentType() == null
                    || !WellKnownSegmentType.PROMO.matches(s.getSegmentType())) {
                  mainEventIdx = i;
                  break;
                }
              }
              List<Segment> changed = new ArrayList<>();
              for (int i = 0; i < snapshot.size(); i++) {
                Segment s = snapshot.get(i);
                int newOrder = i + 1;
                boolean shouldBeMain = i == mainEventIdx;
                boolean orderChanged = !Integer.valueOf(newOrder).equals(s.getSegmentOrder());
                boolean mainChanged = s.isMainEvent() != shouldBeMain;
                if (orderChanged || mainChanged) {
                  s.setSegmentOrder(newOrder);
                  s.setMainEvent(shouldBeMain);
                  changed.add(s);
                }
              }
              if (!changed.isEmpty()) {
                segmentRepository.saveAll(changed);
              }
            })
        .thenRun(() -> {
          if (ui != null) {
            ui.access(() -> {
              orderDirty = false;
              if (saveOrderButton != null) {
                saveOrderButton.setVisible(false);
                saveOrderButton.setEnabled(true);
              }
              showSegmentsProgress(false);
              notificationService.showSuccess("Segment order saved.");
              segmentsGrid.setItems(new ArrayList<>(segmentOrder));
            });
          }
        })
        .exceptionally(ex -> {
          log.error("Error persisting segment order", ex);
          if (ui != null) {
            ui.access(() -> {
              if (saveOrderButton != null) {
                saveOrderButton.setEnabled(true);
              }
              showSegmentsProgress(false);
              notificationService.showError("Failed to save order: " + ex.getMessage());
            });
          }
          return null;
        });
  }

  @Override
  public void beforeLeave(BeforeLeaveEvent event) {
    if (orderDirty) {
      BeforeLeaveEvent.ContinueNavigationAction action = event.postpone();
      Dialog confirm = new Dialog();
      confirm.setHeaderTitle("Unsaved Order");
      confirm.add(new Paragraph("You have unsaved segment order changes. Leave without saving?"));
      Button leave =
          new Button(
              "Leave",
              e -> {
                confirm.close();
                action.proceed();
              });
      leave.addThemeVariants(ButtonVariant.LUMO_ERROR);
      Button stay = new Button("Stay", e -> confirm.close());
      confirm.getFooter().add(stay, leave);
      confirm.open();
    }
  }

  private Component createActionButtons(@NonNull Segment segment) {
    Button summaryButton = new Button("Summarize", new Icon(VaadinIcon.ACADEMY_CAP));
    summaryButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    summaryButton.setTooltipText("Generate AI Summary");
    summaryButton.setId("generate-summary-button-" + segment.getId());
    summaryButton.addClickListener(e -> generateSummary(segment));
    summaryButton.setEnabled(segment.getNarration() != null && !segment.getNarration().isEmpty());

    Button narrateButton = new Button("Narrate", new Icon(VaadinIcon.MICROPHONE));
    narrateButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    narrateButton.setTooltipText("Generate AI Narration");
    narrateButton.setId("generate-narration-button-" + segment.getId());
    narrateButton.addClickListener(e -> openNarrationDialog(segment));

    Button editButton = new Button("Edit", new Icon(VaadinIcon.EDIT));
    editButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    editButton.setTooltipText("Edit Segment");
    editButton.setId("edit-segment-button-" + segment.getId());
    editButton.addClickListener(e -> openEditSegmentDialog(segment));

    Button deleteButton = new Button("Delete", new Icon(VaadinIcon.TRASH));
    deleteButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_ERROR);
    deleteButton.setTooltipText("Delete Segment");
    deleteButton.setId("delete-segment-button-" + segment.getId());
    deleteButton.addClickListener(e -> deleteSegment(segment));

    SegmentType segmentType = segment.getSegmentType();
    boolean isMatch = segmentType != null && !WellKnownSegmentType.PROMO.matches(segmentType);
    Button qrButton = new Button(new Icon(VaadinIcon.QRCODE));
    qrButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    qrButton.setTooltipText("Share Match QR Code");
    qrButton.setId("share-qr-button-" + segment.getId());
    qrButton.setVisible(isMatch);
    qrButton.addClickListener(e -> new QrCodeDialog(segment.getId()).open());

    Button infoButton = new Button(new Icon(VaadinIcon.INFO_CIRCLE));
    infoButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    infoButton.setTooltipText("How to Play");
    infoButton.setId("match-info-button-" + segment.getId());
    boolean hasTypeGuide =
        segment.getSegmentType() != null && segment.getSegmentType().getGuide() != null;
    boolean hasRuleGuide = segment.getSegmentRules().stream().anyMatch(r -> r.getGuide() != null);
    infoButton.setVisible(hasTypeGuide || hasRuleGuide);
    infoButton.addClickListener(e ->
        new MatchInfoDialog(segment.getSegmentType(), segment.getSegmentRules().stream().toList())
            .open());

    Button previewButton = new Button("Preview", new Icon(VaadinIcon.FILM));
    previewButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    previewButton.setTooltipText("Preview Entrances");
    previewButton.setId("preview-entrance-button-" + segment.getId());
    previewButton.setVisible(isMatch);
    previewButton.addClickListener(e -> previewEntrances(segment));

    return new VerticalLayout(
        summaryButton,
        narrateButton,
        editButton,
        deleteButton,
        qrButton,
        infoButton,
        previewButton);
  }

  private void previewEntrances(@NonNull final Segment segment) {
    final UI ui = UI.getCurrent();
    final Long segmentId = segment.getId();
    GeneralSecurityUtils.runAsAdminAsync(
            () -> segmentService.findByIdWithDetails(segmentId).orElse(null))
        .thenAccept(loaded -> {
          if (loaded == null || ui == null) {
            return;
          }
          List<List<Wrestler>> entranceGroups =
              loaded.getWrestlersByTeam().entrySet().stream()
                  .sorted(Map.Entry.comparingByKey())
                  .map(Map.Entry::getValue)
                  .collect(Collectors.toList());
          if (entranceGroups.isEmpty()) {
            return;
          }
          Map<Long, Boolean> heelMap = new HashMap<>();
          for (List<Wrestler> g : entranceGroups) {
            for (Wrestler w : g) {
              heelMap.put(w.getId(), wrestlerService.isHeel(w));
            }
          }
          var narrationSvc = segmentNarrationServiceFactory.getBestAvailableService();
          var matchCard = buildPreviewMatchCard(loaded, entranceGroups);
          String opening = buildEntranceOpening(loaded);
          ui.access(() ->
              new EntranceOverlayComponent(
                      entranceGroups,
                      () -> {},
                      narrationSvc,
                      null,
                      null,
                      matchCard,
                      opening,
                      w -> {
                        var img = wrestlerService.resolveWrestlerImage(w);
                        return img.isFallback() ? null : img.url();
                      },
                      w -> heelMap.getOrDefault(w.getId(), false),
                      viewContext.getEntranceAnnouncerService())
                  .open());
        })
        .exceptionally(ex -> {
          log.error("Failed to load entrance preview for segment {}", segmentId, ex);
          return null;
        });
  }

  private EntranceOverlayComponent.MatchCardContext buildPreviewMatchCard(
      final Segment seg, final List<List<Wrestler>> entranceGroups) {
    String showName = seg.getShow() != null ? seg.getShow().getName() : "";
    String showDay = "";
    String arenaName = "";
    if (seg.getShow() != null) {
      if (seg.getShow().getShowDate() != null) {
        LocalDate d = seg.getShow().getShowDate();
        showDay =
            d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                + ", "
                + String.format(
                    "%02d/%02d/%04d", d.getMonthValue(), d.getDayOfMonth(), d.getYear());
      }
      if (seg.getShow().getArena() != null) {
        arenaName = seg.getShow().getArena().getName();
      }
    }
    String matchTypeBanner;
    var contestedTitles = seg.getTitles();
    if (contestedTitles != null && !contestedTitles.isEmpty()) {
      String titleNames =
          contestedTitles.stream()
              .filter(t -> t != null && t.getName() != null)
              .map(Title::getName)
              .distinct()
              .collect(Collectors.joining(" & "));
      matchTypeBanner = titleNames.isBlank() ? "Title Match" : titleNames + " Match";
    } else if (seg.getSegmentType() == null) {
      matchTypeBanner = "Match";
    } else if (WellKnownSegmentType.ONE_ON_ONE.matches(seg.getSegmentType())) {
      matchTypeBanner = "One Fall Match";
    } else if (WellKnownSegmentType.TAG_TEAM.matches(seg.getSegmentType())) {
      matchTypeBanner = "Tag Team Match";
    } else if (WellKnownSegmentType.TRIOS.matches(seg.getSegmentType())) {
      matchTypeBanner = "Trios Match";
    } else {
      String typeName =
          seg.getSegmentType().getName() != null ? seg.getSegmentType().getName().trim() : "";
      matchTypeBanner = typeName.isBlank() ? "Match" : typeName + " Match";
    }
    List<EntranceOverlayComponent.MatchCardContext.Participant> participants = new ArrayList<>();
    for (int i = 0; i < Math.min(2, entranceGroups.size()); i++) {
      List<Wrestler> group = entranceGroups.get(i);
      String displayName =
          group.stream()
              .map(w -> w.getName() != null ? w.getName() : "Unknown")
              .collect(Collectors.joining(" & "));
      String imageUrl = null;
      if (!group.isEmpty()) {
        var img = wrestlerService.resolveWrestlerImage(group.get(0));
        imageUrl = img.isFallback() ? null : img.url();
      }
      participants.add(
          new EntranceOverlayComponent.MatchCardContext.Participant(displayName, null, imageUrl));
    }
    String showBackdropUrl = null;
    if (seg.getShow() != null) {
      if (seg.getShow().getTemplate() != null) {
        String templateImageUrl = seg.getShow().getTemplate().getImageUrl();
        if (templateImageUrl != null && !templateImageUrl.isBlank()) {
          showBackdropUrl = templateImageUrl;
        } else if (seg.getShow().getTemplate().getName() != null) {
          var showImg =
              wrestlerService.resolveImage(
                  seg.getShow().getTemplate().getName(), ImageCategory.SHOW);
          if (!showImg.isFallback()) {
            showBackdropUrl = showImg.url();
          }
        }
      }
      if (showBackdropUrl == null
          && seg.getShow().getArena() != null
          && seg.getShow().getArena().getName() != null) {
        var venueImg =
            wrestlerService.resolveImage(seg.getShow().getArena().getName(), ImageCategory.VENUE);
        if (!venueImg.isFallback()) {
          showBackdropUrl = venueImg.url();
        }
      }
    }
    return new EntranceOverlayComponent.MatchCardContext(
        showName, showDay, arenaName, matchTypeBanner, participants, showBackdropUrl, null);
  }

  private String buildEntranceOpening(final Segment seg) {
    if (seg.getSegmentType() == null) {
      return "The following contest is scheduled for one fall!";
    }
    if (WellKnownSegmentType.ONE_ON_ONE.matches(seg.getSegmentType())
        || WellKnownSegmentType.TAG_TEAM.matches(seg.getSegmentType())
        || WellKnownSegmentType.TRIOS.matches(seg.getSegmentType())) {
      return "The following contest is scheduled for one fall!";
    }
    String name = seg.getSegmentType().getName();
    if (name == null || name.isBlank()) {
      return "The following contest is scheduled for one fall!";
    }
    boolean startsWithVowel = "aeiouAEIOU".indexOf(name.charAt(0)) >= 0;
    return "The following contest is " + (startsWithVowel ? "an " : "a ") + name + "!";
  }

  /** Opens the narration dialog with preloaded context (extracted for testability). */
  private void openNarrationDialog(@NonNull Segment segment) {
    final UI ui = UI.getCurrent();
    GeneralSecurityUtils.runAsAdminAsync(() ->
            NarrationDialog.PreloadedData.load(
                segmentService, npcService, wrestlerStatsService, universeContextService, segment))
        .thenAccept(preloaded ->
            ui.access(() ->
                new NarrationDialog(
                        preloaded,
                        wrestlerService,
                        showService,
                        segmentService,
                        updatedSegment -> refreshSegmentsGrid(),
                        rivalryService,
                        segmentNarrationController,
                        segmentNarrationServiceFactory,
                        ringsideActionService,
                        relationshipService,
                        universeContextService,
                        notificationService,
                        wrestlerStatsService,
                        dramaEventService,
                        titleOpportunityService,
                        trophyReignService,
                        viewContext)
                    .open()))
        .exceptionally(ex -> {
          log.error("Error loading narration dialog data", ex);
          ui.access(() -> notificationService.showError("Failed to open narration dialog."));
          return null;
        });
  }

  private void generateSummary(@NonNull Segment segment) {
    if (segmentNarrationServiceFactory.getAvailableServicesInPriorityOrder().isEmpty()) {
      viewContext.showAiSetupNotification("No AI providers are currently enabled or reachable.");
      return;
    }

    final UI ui = UI.getCurrent();
    GeneralSecurityUtils.runAsAdminAsync(
            () -> segmentNarrationServiceFactory.summarizeNarration(segment.getNarration()))
        .thenAccept(summary ->
            ui.access(() -> {
              segment.setSummary(summary);
              segmentService.updateSegment(segment);
              notificationService.showSuccess("Summary generated successfully!");
              refreshSegmentsGrid();
              ui.push();
            }))
        .exceptionally(ex -> {
          log.error("Error generating summary", ex);
          ui.access(() -> {
            notificationService.showAIServiceError(ex.getCause() != null ? ex.getCause() : ex);
            ui.push();
          });
          return null;
        });
  }

  private void openAddSegmentDialog(@NonNull final Show show) {
    Dialog dialog = new Dialog();
    dialog.setHeaderTitle("Add Segment to " + show.getName());
    dialog.setWidth("min(600px, 95vw)");
    dialog.setMaxWidth("90vw");
    dialog.setId("add-segment-dialog");

    // --- Rivalry suggestions banner ---
    VerticalLayout rivalryBanner = new VerticalLayout();
    rivalryBanner.setSpacing(false);
    rivalryBanner.setPadding(false);
    rivalryBanner.setId("add-segment-rivalry-banner");
    rivalryBanner.setVisible(false);

    List<Rivalry> unbookedRivalries = showPlanningService.getUnbookedRivalriesByHeat(List.of());
    if (!unbookedRivalries.isEmpty()) {
      Span rivalryHint = new Span("Suggested feuds (by heat):");
      rivalryHint.addClassNames(LumoUtility.FontWeight.SEMIBOLD, LumoUtility.FontSize.SMALL);
      rivalryBanner.add(rivalryHint);
      for (Rivalry r : unbookedRivalries) {
        Button suggest =
            new Button(
                r.getWrestler1().getName()
                    + " vs "
                    + r.getWrestler2().getName()
                    + "  (heat="
                    + r.getHeat()
                    + ")");
        suggest.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        suggest.setId("suggest-rivalry-" + r.getId());
        rivalryBanner.add(suggest);
      }
      rivalryBanner.setVisible(true);
    }

    // Advisory banner shown when selected participants have a hot rivalry without a stipulation
    Span stipulationAdvisory = new Span();
    stipulationAdvisory.setId("add-segment-stipulation-advisory");
    stipulationAdvisory.addClassNames(LumoUtility.TextColor.ERROR, LumoUtility.FontSize.SMALL);
    stipulationAdvisory.setVisible(false);

    // Form layout
    FormLayout formLayout = new FormLayout();
    formLayout.setResponsiveSteps(
        new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("500px", 2));

    // Segment type selection
    ComboBox<SegmentType> segmentTypeCombo = new ComboBox<>("Segment Type");
    segmentTypeCombo.setItems(
        segmentTypeService.findAll().stream()
            .sorted(Comparator.comparing(SegmentType::getName))
            .collect(Collectors.toList()));
    segmentTypeCombo.setItemLabelGenerator(SegmentType::getName);
    segmentTypeCombo.setWidthFull();
    segmentTypeCombo.setRequired(true);
    segmentTypeCombo.setId("segment-type-combo-box");

    // Segment rules selection (multi-select)
    MultiSelectComboBox<SegmentRule> rulesCombo = new MultiSelectComboBox<>("Segment Rules");
    rulesCombo.setItems(
        segmentRuleService.findAll().stream()
            .sorted(Comparator.comparing(SegmentRule::getName))
            .collect(Collectors.toList()));
    rulesCombo.setItemLabelGenerator(SegmentRule::getName);
    rulesCombo.setWidthFull();
    rulesCombo.setId("segment-rules-combo-box");
    formLayout.setColspan(rulesCombo, 2);

    // Referee selection
    ComboBox<Npc> refereeCombo = new ComboBox<>("Referee");
    refereeCombo.setItems(
        npcService.findAllByType("Referee").stream()
            .sorted(Comparator.comparing(Npc::getName))
            .collect(Collectors.toList()));
    refereeCombo.setItemLabelGenerator(Npc::getName);
    refereeCombo.setWidthFull();
    refereeCombo.setId("add-referee-combo-box");

    // Alignment and Gender Filters
    ComboBox<AlignmentType> alignmentFilter = new ComboBox<>("Alignment Filter");
    alignmentFilter.setItems(AlignmentType.values());
    alignmentFilter.setClearButtonVisible(true);
    alignmentFilter.setPlaceholder("All alignments");
    alignmentFilter.setWidthFull();
    alignmentFilter.setId("add-alignment-filter-combo-box");

    ComboBox<Gender> genderFilter = new ComboBox<>("Gender Filter");
    genderFilter.setItems(Gender.values());
    genderFilter.setClearButtonVisible(true);
    genderFilter.setPlaceholder("All genders");
    genderFilter.setWidthFull();
    Gender defaultGender =
        show.getTemplate() != null ? show.getTemplate().getGenderConstraint() : null;
    genderFilter.setValue(defaultGender);
    genderFilter.setId("add-gender-filter-combo-box");

    Checkbox intergenderCheckbox = new Checkbox("Allow intergender participants");
    intergenderCheckbox.setValue(gameSettingService.isIntergenderMatchesEnabled());
    intergenderCheckbox.setHelperText(
        "When off, match participants are limited to one gender. Promos are unaffected.");
    intergenderCheckbox.setId("add-intergender-checkbox");

    // Winner combo (defined first so team lambdas can capture it)
    MultiSelectComboBox<Wrestler> winnerCombo = new MultiSelectComboBox<>("Winners (Optional)");
    winnerCombo.setItemLabelGenerator(Wrestler::getName);
    winnerCombo.setWidthFull();
    winnerCombo.setClearButtonVisible(true);
    winnerCombo.setId("winner-combo-box");

    // Teams layout — one row per team
    List<MultiSelectComboBox<Wrestler>> addTeamCombos = new ArrayList<>();
    VerticalLayout addTeamsLayout = new VerticalLayout();
    addTeamsLayout.setSpacing(true);
    addTeamsLayout.setPadding(false);

    Runnable refreshAddWinners =
        () -> {
          Set<Wrestler> allSelected =
              addTeamCombos.stream()
                  .flatMap(c -> c.getValue().stream())
                  .collect(Collectors.toSet());
          Set<Wrestler> currentWinners = new HashSet<>(winnerCombo.getValue());
          winnerCombo.setItems(
              allSelected.stream()
                  .sorted(Comparator.comparing(Wrestler::getName))
                  .collect(Collectors.toList()));
          winnerCombo.setValue(
              currentWinners.stream().filter(allSelected::contains).collect(Collectors.toSet()));
        };

    // Hard intergender enforcement: for non-promo segments with intergender disallowed,
    // every dropdown is locked to the gender of the first selected wrestler.
    Supplier<Gender> enforcedGender =
        () -> {
          if (intergenderCheckbox.getValue()) {
            return null;
          }
          if (segmentTypeCombo.getValue() != null
              && WellKnownSegmentType.PROMO.matches(segmentTypeCombo.getValue())) {
            return null;
          }
          return addTeamCombos.stream()
              .flatMap(c -> c.getValue().stream())
              .map(Wrestler::getGender)
              .filter(Objects::nonNull)
              .findFirst()
              .orElse(null);
        };

    Function<Set<Wrestler>, List<Wrestler>> filteredWrestlers =
        forceInclude -> {
          Gender enforced = enforcedGender.get();
          return wrestlerService.findAllFiltered(
              alignmentFilter.getValue(),
              enforced != null ? enforced : genderFilter.getValue(),
              universeContextService.getCurrentUniverseId(),
              forceInclude);
        };

    // Re-entrancy guard: setItems() makes Vaadin re-set the combo value internally, which fires
    // value-change events. Without the guard those events re-trigger this refresh and recurse
    // until StackOverflowError.
    boolean[] refreshingTeamItems = {false};
    Runnable refreshAddTeamItems =
        () -> {
          if (refreshingTeamItems[0]) {
            return;
          }
          refreshingTeamItems[0] = true;
          try {
            for (MultiSelectComboBox<Wrestler> combo : addTeamCombos) {
              Set<Wrestler> current = combo.getValue();
              List<Wrestler> items = filteredWrestlers.apply(current);
              // Remap selections onto the freshly loaded instances — Vaadin's KeyMapper is
              // identity-based, so re-setting stale instances would silently deselect them.
              Map<Long, Wrestler> itemsById =
                  items.stream().collect(Collectors.toMap(Wrestler::getId, w -> w, (a, b) -> a));
              Set<Wrestler> canonical =
                  current.stream()
                      .map(w -> itemsById.getOrDefault(w.getId(), w))
                      .collect(Collectors.toSet());
              combo.setItems(items);
              combo.setValue(canonical);
            }
          } finally {
            refreshingTeamItems[0] = false;
          }
        };

    Consumer<Set<Wrestler>> addAddTeamRow =
        initialWrestlers -> {
          int teamNumber = addTeamCombos.size() + 1;
          MultiSelectComboBox<Wrestler> teamCombo = new MultiSelectComboBox<>("Team " + teamNumber);
          teamCombo.setItemLabelGenerator(Wrestler::getName);
          teamCombo.setWidthFull();
          teamCombo.setId("add-team-combo-" + teamNumber);
          teamCombo.setItems(filteredWrestlers.apply(initialWrestlers));
          if (!initialWrestlers.isEmpty()) {
            teamCombo.setValue(initialWrestlers);
          }
          teamCombo.addValueChangeListener(e -> {
            refreshAddWinners.run();
            // Only user-originated selections re-lock the gender filter; the internal
            // value-change events fired by setItems() during a refresh must not recurse.
            if (e.isFromClient() && !intergenderCheckbox.getValue()) {
              refreshAddTeamItems.run();
            }
          });
          addTeamCombos.add(teamCombo);

          Button removeTeamButton = new Button(new Icon(VaadinIcon.MINUS));
          removeTeamButton.addThemeVariants(
              ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY_INLINE);
          removeTeamButton.setTooltipText("Remove Team");
          HorizontalLayout teamRow = new HorizontalLayout(teamCombo, removeTeamButton);
          teamRow.setFlexGrow(1, teamCombo);
          teamRow.setAlignItems(HorizontalLayout.Alignment.END);
          teamRow.setWidthFull();
          removeTeamButton.addClickListener(e -> {
            addTeamsLayout.remove(teamRow);
            addTeamCombos.remove(teamCombo);
            for (int i = 0; i < addTeamCombos.size(); i++) {
              addTeamCombos.get(i).setLabel("Team " + (i + 1));
            }
            refreshAddWinners.run();
          });
          addTeamsLayout.add(teamRow);
          refreshAddWinners.run();
        };

    // Start with two empty teams
    addAddTeamRow.accept(new HashSet<>());
    addAddTeamRow.accept(new HashSet<>());

    // Wire suggest-rivalry buttons: pre-fill team combos and evaluate advisory
    for (Rivalry r : unbookedRivalries) {
      rivalryBanner
          .getChildren()
          .filter(c -> c.getId().map(id -> id.equals("suggest-rivalry-" + r.getId())).orElse(false))
          .findFirst()
          .ifPresent(c -> {
            ((Button) c)
                .addClickListener(ev -> {
                  if (addTeamCombos.size() >= 2) {
                    addTeamCombos.get(0).setValue(Set.of(r.getWrestler1()));
                    addTeamCombos.get(1).setValue(Set.of(r.getWrestler2()));
                  }
                  refreshAddWinners.run();
                });
          });
    }

    // Evaluate stipulation advisory whenever participants change
    Runnable checkStipulationAdvisory =
        () -> {
          List<String> selectedNames =
              addTeamCombos.stream()
                  .flatMap(c -> c.getValue().stream())
                  .map(Wrestler::getName)
                  .toList();
          boolean hotRivalryNeedsStipulation =
              rivalryService.getActiveRivalries().stream()
                  .filter(r -> r.getHeat() >= 75)
                  .anyMatch(r ->
                      selectedNames.contains(r.getWrestler1().getName())
                          && selectedNames.contains(r.getWrestler2().getName()));
          if (hotRivalryNeedsStipulation && rulesCombo.getValue().isEmpty()) {
            stipulationAdvisory.setText(
                "These wrestlers have a high-heat rivalry (heat ≥30)."
                    + " Consider adding a stipulation rule.");
            stipulationAdvisory.setVisible(true);
          } else {
            stipulationAdvisory.setVisible(false);
          }
        };

    for (MultiSelectComboBox<Wrestler> tc : addTeamCombos) {
      tc.addValueChangeListener(e -> checkStipulationAdvisory.run());
    }
    rulesCombo.addValueChangeListener(e -> checkStipulationAdvisory.run());

    alignmentFilter.addValueChangeListener(e -> refreshAddTeamItems.run());
    genderFilter.addValueChangeListener(e -> refreshAddTeamItems.run());
    intergenderCheckbox.addValueChangeListener(e -> refreshAddTeamItems.run());
    // Promo vs match changes whether the intergender restriction applies.
    segmentTypeCombo.addValueChangeListener(e -> refreshAddTeamItems.run());

    Button addTeamButton = new Button("Add Team", new Icon(VaadinIcon.PLUS));
    addTeamButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    addTeamButton.setId("add-add-team-button");
    addTeamButton.addClickListener(e -> addAddTeamRow.accept(new HashSet<>()));

    VerticalLayout addTeamsSection = new VerticalLayout(addTeamsLayout, addTeamButton);
    addTeamsSection.setSpacing(false);
    addTeamsSection.setPadding(false);
    formLayout.setColspan(addTeamsSection, 2);

    // Add title selection for new segments
    MultiSelectComboBox<Title> titleMultiSelectComboBox = new MultiSelectComboBox<>("Titles");
    titleMultiSelectComboBox.setItems(
        titleService.findAll().stream()
            .sorted(Comparator.comparing(Title::getName))
            .collect(Collectors.toList()));
    titleMultiSelectComboBox.setItemLabelGenerator(Title::getName);
    titleMultiSelectComboBox.setWidthFull();
    titleMultiSelectComboBox.setVisible(false);
    titleMultiSelectComboBox.setId("title-multi-select-combo-box");

    // Add checkbox to indicate if it's a title segment
    Checkbox isTitleSegmentCheckbox = new Checkbox("Is Title Segment");
    isTitleSegmentCheckbox.setId("is-title-segment-checkbox");

    // #1 contender match: the winner becomes the next challenger for the selected title(s)
    Checkbox isContenderMatchCheckbox = new Checkbox("This is a #1 Contender Match");
    isContenderMatchCheckbox.setId("is-contender-match-checkbox");

    Runnable refreshTitleComboVisibility =
        () -> {
          boolean visible =
              isTitleSegmentCheckbox.getValue() || isContenderMatchCheckbox.getValue();
          titleMultiSelectComboBox.setVisible(visible);
          if (!visible) {
            titleMultiSelectComboBox.clear();
          }
        };
    isTitleSegmentCheckbox.addValueChangeListener(event -> refreshTitleComboVisibility.run());
    isContenderMatchCheckbox.addValueChangeListener(event -> refreshTitleComboVisibility.run());

    // Narration
    TextArea summaryArea = new TextArea("Summary");
    summaryArea.setWidthFull();
    summaryArea.setId("summary-text-area");
    formLayout.setColspan(summaryArea, 2);

    // Narration
    TextArea narrationArea = new TextArea("Narration");
    narrationArea.setWidthFull();
    narrationArea.setId("narration-text-area");
    formLayout.setColspan(narrationArea, 2);

    // Notes
    GenerationFeedbackEditor notesArea =
        new GenerationFeedbackEditor("Notes/Feedback", List.of(), List.of());
    notesArea.setWidthFull();
    notesArea.setId("notes-text-area");
    formLayout.setColspan(notesArea, 2);

    formLayout.add(
        segmentTypeCombo,
        rulesCombo,
        refereeCombo,
        alignmentFilter,
        genderFilter,
        intergenderCheckbox,
        addTeamsSection,
        winnerCombo,
        isTitleSegmentCheckbox,
        isContenderMatchCheckbox,
        titleMultiSelectComboBox,
        summaryArea,
        narrationArea,
        notesArea);

    // Buttons
    Button saveButton =
        new Button(
            "Add Segment",
            e -> {
              Map<Integer, List<Wrestler>> teamMap = new LinkedHashMap<>();
              for (int i = 0; i < addTeamCombos.size(); i++) {
                teamMap.put(i + 1, new ArrayList<>(addTeamCombos.get(i).getValue()));
              }
              Set<Wrestler> winners = winnerCombo.getValue();
              // Create a new segment object to pass to validation
              Segment newSegment = new Segment();
              newSegment.setNarration(narrationArea.getValue());
              newSegment.setSummary(summaryArea.getValue());
              newSegment.setNotes(notesArea.getValue());
              newSegment.setSegmentOrder(segmentRepository.findByShow(show).size() + 1);
              newSegment.setShow(show);
              // Kayfabe: new segments sit on the show's in-game date, not the wall clock
              // (ATW-07hw).
              newSegment.setSegmentDate(gameClock.gameNowOn(show.getShowDate()));
              // Set isTitleSegment based on checkbox
              boolean isTitleSegment = isTitleSegmentCheckbox.getValue();
              boolean isContenderMatch = isContenderMatchCheckbox.getValue();
              newSegment.setIsTitleSegment(isTitleSegment);
              newSegment.setContenderMatch(isContenderMatch);
              newSegment.setIsNpcGenerated(false);
              newSegment.syncParticipants(teamMap);
              newSegment.syncSegmentRules(new ArrayList<>(rulesCombo.getValue()));
              newSegment.setSegmentType(segmentTypeCombo.getValue());
              newSegment.setWinners(new ArrayList<>(winners));
              newSegment.setReferee(refereeCombo.getValue());

              // Title matches and contender matches both need the selected titles
              if (isTitleSegment || isContenderMatch) {
                newSegment.setTitles(titleMultiSelectComboBox.getValue());
              }

              if (validateAndSaveSegment(
                  show,
                  segmentTypeCombo.getValue(),
                  teamMap,
                  winners,
                  rulesCombo.getValue(),
                  newSegment)) {
                dialog.close();
                refreshSegmentsGrid();
              }
            });
    saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    saveButton.setId("add-segment-save-button");

    Button cancelButton = new Button("Cancel", e -> dialog.close());
    cancelButton.setId("add-segment-cancel-button");

    HorizontalLayout buttonLayout = new HorizontalLayout(saveButton, cancelButton);
    buttonLayout.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
    buttonLayout.setWidthFull();

    VerticalLayout dialogLayout =
        new VerticalLayout(rivalryBanner, stipulationAdvisory, formLayout, buttonLayout);
    dialogLayout.setSpacing(true);
    dialogLayout.setPadding(false);
    dialogLayout.setId("add-segment-dialog-layout");

    dialog.add(dialogLayout);
    dialog.open();
  }

  private void openEditSegmentDialog(@NonNull Segment segment) {
    final UI ui = UI.getCurrent();
    Gender defaultGender =
        currentShow.getTemplate() != null ? currentShow.getTemplate().getGenderConstraint() : null;
    Long universeId = universeContextService.getCurrentUniverseId();

    GeneralSecurityUtils.runAsAdminAsync(
            () -> {
              Segment seg = segmentRepository.findByIdWithDetails(segment.getId()).orElse(segment);
              EditSegmentDialog.PreloadedData preloaded =
                  EditSegmentDialog.PreloadedData.load(
                      segmentTypeService,
                      segmentRuleService,
                      npcService,
                      titleService,
                      wrestlerService,
                      expansionService,
                      teamService,
                      universeId);
              return new Object[] {seg, preloaded};
            })
        .thenAccept(result ->
            ui.access(() -> {
              Segment seg = (Segment) result[0];
              EditSegmentDialog.PreloadedData preloaded =
                  (EditSegmentDialog.PreloadedData) result[1];
              // Tournament-bound segments stay resolvable: non-admin bookers can't
              // book a draw/no-contest on them from the edit dialog. Admins may
              // always edit (owner decision).
              boolean tournamentBound =
                  tournamentMatchRepository.findBySegmentId(seg.getId()).isPresent()
                      && !securityUtils.isAdmin();
              EditSegmentDialog.SegmentDialogData initial =
                  EditSegmentDialog.SegmentDialogData.from(seg, tournamentBound);

              EditSegmentDialog[] dialogHolder = new EditSegmentDialog[1];
              dialogHolder[0] =
                  new EditSegmentDialog(
                      preloaded,
                      initial,
                      wrestlerService,
                      defaultGender,
                      gameSettingService.isIntergenderMatchesEnabled(),
                      universeId,
                      saveData -> {
                        // Non-DB field assignments
                        seg.setNarration(saveData.narration());
                        seg.setSummary(saveData.summary());
                        seg.setNotes(saveData.notes());
                        seg.setReferee(saveData.referee());
                        seg.setIsTitleSegment(saveData.isTitleSegment());
                        seg.setContenderMatch(saveData.isContenderMatch());
                        if (saveData.isTitleSegment() || saveData.isContenderMatch()) {
                          seg.setTitles(saveData.titles());
                        }
                        // Inline validation (no DB)
                        Set<Wrestler> wrestlers =
                            saveData.teams().values().stream()
                                .flatMap(List::stream)
                                .collect(Collectors.toSet());
                        if (saveData.segmentType() == null) {
                          notificationService.showError("Please select a segment type");
                          return;
                        }
                        if (!WellKnownSegmentType.PROMO.matches(saveData.segmentType())) {
                          if (wrestlers.isEmpty()) {
                            notificationService.showError("Please select at least one wrestler");
                            return;
                          }
                          if (wrestlers.size() < 2) {
                            notificationService.showError(
                                "Please select at least two wrestlers for a match");
                            return;
                          }
                        }
                        if (saveData.winners() != null) {
                          for (Wrestler winner : saveData.winners()) {
                            if (!wrestlers.contains(winner)) {
                              notificationService.showError(
                                  "Winner must be one of the selected wrestlers");
                              return;
                            }
                          }
                        }
                        // In-memory sync (no DB)
                        seg.syncParticipants(saveData.teams());
                        // Same ranking advisory the add path shows — the edit dialog
                        // saves via raw SegmentService, so without this a booker could
                        // swap an unranked wrestler into a #1 contender match silently.
                        warnIfContenderMatchMissingRanking(seg, wrestlers);
                        if (saveData.finalHealthValues() != null
                            && !saveData.finalHealthValues().isEmpty()) {
                          for (var p : seg.getParticipants()) {
                            Integer health =
                                saveData.finalHealthValues().get(p.getWrestler().getId());
                            if (health != null) {
                              p.setFinalHealth(health);
                            }
                          }
                        }
                        seg.syncSegmentRules(new ArrayList<>(saveData.rules()));
                        seg.setAdjudicationStatus(AdjudicationStatus.PENDING);
                        seg.setSegmentType(saveData.segmentType());
                        // Declared result first: DRAW/NO_CONTEST clear any winner flags.
                        seg.declareResult(
                            saveData.result() != null ? saveData.result() : SegmentResult.WINNERS);
                        if (saveData.winners() != null
                            && seg.getResult() == SegmentResult.WINNERS) {
                          seg.setWinners(new ArrayList<>(saveData.winners()));
                        }
                        // Async DB write
                        dialogHolder[0].getSaveButton().setEnabled(false);
                        Optional<?>[] linkedBeatHolder = new Optional[] {Optional.empty()};
                        GeneralSecurityUtils.runAsAdminAsync(
                                () -> {
                                  segmentService.updateSegment(seg);
                                  linkedBeatHolder[0] =
                                      feudScriptService.autoCompleteBeatForSegment(seg);
                                })
                            .thenRun(() ->
                                ui.access(() -> {
                                  notificationService.showSuccess("Segment updated successfully!");
                                  linkedBeatHolder[0].ifPresent(b -> {
                                    FeudScriptBeat beat = (FeudScriptBeat) b;
                                    Notification.show(
                                            "Story arc beat #"
                                                + beat.getBeatOrder()
                                                + " of \""
                                                + beat.getScript().getName()
                                                + "\" auto-completed!",
                                            4000,
                                            Notification.Position.BOTTOM_END)
                                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                                  });
                                  dialogHolder[0].close();
                                  refreshSegmentsGrid();
                                }))
                            .exceptionally(ex -> {
                              log.error("Error saving segment", ex);
                              ui.access(() -> {
                                dialogHolder[0].getSaveButton().setEnabled(true);
                                notificationService.showError(
                                    "Error saving segment: " + ex.getMessage());
                              });
                              return null;
                            });
                      });
              dialogHolder[0].setHeaderTitle("Edit Segment for " + currentShow.getName());
              dialogHolder[0].open();
            }))
        .exceptionally(ex -> {
          log.error("Error loading segment edit data", ex);
          ui.access(() ->
              notificationService.showError("Failed to load segment data: " + ex.getMessage()));
          return null;
        });
  }

  private void deleteSegment(@NonNull Segment segment) {
    Dialog confirmDialog = new Dialog();
    confirmDialog.setHeaderTitle("Delete Segment");

    Optional<FeudScriptBeat> linkedBeat = feudScriptService.findBeatForSegment(segment);
    if (linkedBeat.isPresent()) {
      FeudScriptBeat beat = linkedBeat.get();
      confirmDialog.add(
          new Paragraph(
              "⚠️ This segment is part of story arc \""
                  + beat.getScript().getName()
                  + "\" (beat #"
                  + beat.getBeatOrder()
                  + "). Deleting it will leave the arc beat unresolved."));
      confirmDialog.add(new Paragraph("Are you sure you want to delete it?"));
    } else {
      confirmDialog.add(new Paragraph("Are you sure you want to delete this segment?"));
    }

    Button deleteButton =
        new Button(
            "Delete",
            event -> {
              try {
                assert segment.getId() != null;
                segmentService.deleteSegment(segment.getId());
                notificationService.showSuccess("Segment deleted successfully!");
                confirmDialog.close();
                refreshSegmentsGrid();
              } catch (Exception e) {
                notificationService.showError("Error deleting segment: " + e.getMessage());
              }
            });
    deleteButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);

    Button cancelButton = new Button("Cancel", event -> confirmDialog.close());

    confirmDialog.getFooter().add(cancelButton, deleteButton);
    confirmDialog.open();
  }

  /**
   * Ranking-criteria advisory (ATW-9ub4): a booker MAY book anyone into a #1 contender match, but
   * participants who fail the title's ranking criteria (ranked, or already a designated challenger)
   * get a warning — the booker decides whether to proceed. Non-blocking by design; shared by both
   * segment save paths (add-segment dialog and edit-segment dialog).
   */
  private void warnOnRankingCriteria(Collection<Title> titles, Collection<Wrestler> wrestlers) {
    for (Title title : titles) {
      List<Wrestler> missing =
          contenderSelectionService.contendersMissingRankingCriteria(
              title, new ArrayList<>(wrestlers));
      if (!missing.isEmpty()) {
        notificationService.showWarning(
            "Ranking warning: "
                + missing.stream().map(Wrestler::getName).collect(Collectors.joining(", "))
                + " do not meet ranking criteria for a #1 contender match for '"
                + title.getName()
                + "'");
      }
    }
  }

  /**
   * Edit-path advisory seam: the edit-segment dialog's save callback delegates here so both save
   * paths share the ranking check. Package-private for unit testing (the callback itself sits
   * inside an async dialog flow).
   */
  void warnIfContenderMatchMissingRanking(Segment seg, Collection<Wrestler> wrestlers) {
    if (Boolean.TRUE.equals(seg.isContenderMatch())) {
      warnOnRankingCriteria(seg.getTitles(), wrestlers);
    }
  }

  private boolean validateAndSaveSegment(
      @NonNull final Show show,
      final SegmentType segmentType,
      final Map<Integer, List<Wrestler>> teamWrestlers,
      final Set<Wrestler> winners,
      final Set<SegmentRule> rules,
      final Segment segmentToUpdate) {
    Set<Wrestler> wrestlers =
        teamWrestlers.values().stream().flatMap(List::stream).collect(Collectors.toSet());
    log.debug("Validating and saving segment: {}", segmentToUpdate);
    // Validation
    if (segmentType == null) {
      log.debug("Validation failed: Segment type is null.");
      notificationService.showError("Please select a segment type");
      return false;
    }

    if (!WellKnownSegmentType.PROMO.matches(segmentType)) {
      if (wrestlers.isEmpty()) {
        log.debug("Validation failed: Wrestlers are null or empty for non-promo segment.");
        notificationService.showError("Please select at least one wrestler");
        return false;
      }

      if (wrestlers.size() < 2) {
        log.debug("Validation failed: Less than two wrestlers for a non-promo match.");
        notificationService.showError("Please select at least two wrestlers for a match");
        return false;
      }
    }

    if (winners != null) {
      for (Wrestler winner : winners) {
        if (!wrestlers.contains(winner)) {
          log.debug("Validation failed: Winner is not among selected wrestlers.");
          notificationService.showError("Winner must be one of the selected wrestlers");
          return false;
        }
      }
    }

    // Ranking-criteria advisory — see warnOnRankingCriteria.
    if (segmentToUpdate != null && Boolean.TRUE.equals(segmentToUpdate.isContenderMatch())) {
      warnOnRankingCriteria(segmentToUpdate.getTitles(), wrestlers);
    }

    try {
      Segment segment;
      if (segmentToUpdate != null && segmentToUpdate.getId() != null) {
        segment = segmentToUpdate;
        segment.syncParticipants(teamWrestlers);
        segment.syncSegmentRules(new ArrayList<>(rules));
        segment.setAdjudicationStatus(AdjudicationStatus.PENDING);
        log.info("Updating existing segment: {}", segment.getId());
      } else {
        // Use the passed object if present (for new segments with data), or create new
        segment = segmentToUpdate != null ? segmentToUpdate : new Segment();

        if (segment.getShow() == null) {
          segment.setShow(show);
        }
        if (segment.getSegmentDate() == null) {
          segment.setSegmentDate(gameClock.gameNowOn(show.getShowDate()));
        }
        if (segment.getIsTitleSegment() == null) {
          segment.setIsTitleSegment(false);
        }
        if (segment.getIsNpcGenerated() == null) {
          segment.setIsNpcGenerated(false);
        }

        segment.syncParticipants(teamWrestlers);
        segment.syncSegmentRules(new ArrayList<>(rules));
        log.info("Creating new segment for show: {}", show.getName());
      }

      segment.setSegmentType(segmentType);

      if (winners != null) {
        segment.setWinners(new ArrayList<>(winners));
      }

      // Save or update the segment
      if (segment.getId() != null) {
        segmentService.updateSegment(segment);
        notificationService.showSuccess("Segment updated successfully!");
        // A manually edited segment can resolve a pending arc beat (title stakes copied onto
        // the segment before adjudication runs).
        feudScriptService.autoCompleteBeatForSegment(segment);
      } else {
        segmentService.saveSegment(segment);
        notificationService.showSuccess("Segment added successfully!");
        // Manual segments can complete a beat too — previously only the edit path did.
        feudScriptService.autoCompleteBeatForSegment(segment);
      }
      log.info("Segment saved successfully: {}", segment.getId());
      return true;
    } catch (Exception e) {
      log.error("Error saving segment: {}", e.getMessage(), e);
      notificationService.showError("Error saving segment: " + e.getMessage());
      return false;
    }
  }

  /**
   * Pre-flight for adjudication: asks the service what would happen, shows one dialog with the
   * to-narrate list (info), the missing-winner list (warning), and the player-controlled segment
   * Exclude/Include choice (exclude is the default), and only then starts the async adjudication. A
   * pre-flight failure never blocks — adjudication proceeds directly, still excluding player
   * segments (the safe default).
   */
  private void confirmThenAdjudicate(@NonNull final Show show) {
    // Guard against double-click during the pre-flight .join() opening two dialogs
    // (ATW-b08p): disable on entry; the pre-flight's early paths re-adjudicate directly (their
    // callee disables the button again), and the dialog's "Go Back" re-enables it. The button
    // can be absent in reconstructed views (tests) — the guard is then a no-op.
    if (adjudicateButton != null) {
      adjudicateButton.setEnabled(false);
    }
    ShowService.AdjudicationPreFlight preFlight;
    try {
      preFlight =
          GeneralSecurityUtils.runAsAdminAsync(
                  () -> showService.getAdjudicationPreFlight(show.getId()))
              .join();
    } catch (Exception e) {
      log.warn("Adjudication pre-flight failed — adjudicating without the advisory", e);
      adjudicateShow(show, false);
      return;
    }
    if (preFlight.missingWinnerWarnings().isEmpty()
        && preFlight.toNarrate().isEmpty()
        && preFlight.playerSegments().isEmpty()) {
      adjudicateShow(show, false);
      return;
    }
    new AdjudicationPreFlightDialog(
            preFlight,
            new AdjudicationPreFlightDialog.Callbacks() {
              @Override
              public void onConfirm(boolean includePlayerSegments) {
                adjudicateShow(show, includePlayerSegments);
              }

              @Override
              public void onCancel() {
                if (adjudicateButton != null) {
                  adjudicateButton.setEnabled(true);
                }
              }
            })
        .open();
  }

  /**
   * Starts the async adjudication run for the show with the chosen player-segment handling. The
   * floating overlay shows per-segment progress (fed by {@link AdjudicationProgressBroadcaster});
   * the terminal result arrives on the CompletableFuture, not the events.
   */
  private void adjudicateShow(@NonNull final Show show, final boolean includePlayerSegments) {
    if (adjudicateButton != null) {
      adjudicateButton.setEnabled(false);
    }
    if (addSegmentButton != null) {
      addSegmentButton.setEnabled(false);
    }
    UI ui = UI.getCurrent();
    if (adjudicationOverlay != null) {
      adjudicationOverlay.show();
    }
    GeneralSecurityUtils.runAsAdminAsync(
            () -> showService.adjudicateShow(show.getId(), includePlayerSegments))
        .thenAccept(result ->
            ui.access(() -> {
              lastAdjudicationResult = result;
              if (adjudicationProgressBroadcaster != null) {
                adjudicationProgressBroadcaster.clear(show.getId());
              }
              notificationService.showSuccess("Fan adjudication completed!");
              refreshSegmentsGrid();
              if (adjudicationOverlay != null) {
                adjudicationOverlay.onCompleted(
                    result, this::retryFailedNarration, () -> adjudicationOverlay.hide());
              }
            }))
        .exceptionally(ex -> {
          log.error("Error adjudicating show", ex);
          ui.access(() -> {
            if (adjudicationProgressBroadcaster != null) {
              adjudicationProgressBroadcaster.clear(show.getId());
            }
            notificationService.showError("Adjudication failed: " + ex.getMessage());
            if (adjudicationOverlay != null) {
              adjudicationOverlay.onRunFailed(ex.getMessage(), () -> adjudicationOverlay.hide());
            }
          });
          return null;
        });
  }

  /** Overlay "Retry failed" action: narration-only rerun for the last result's failed ids. */
  private void retryFailedNarration() {
    if (lastAdjudicationResult == null
        || lastAdjudicationResult.failedSegmentIds().isEmpty()
        || currentShowId == null) {
      return;
    }
    List<Long> failedIds = List.copyOf(lastAdjudicationResult.failedSegmentIds());
    UI ui = UI.getCurrent();
    GeneralSecurityUtils.runAsAdminAsync(() -> showService.retryNarration(currentShowId, failedIds))
        .thenAccept(result ->
            ui.access(() -> {
              lastAdjudicationResult = result;
              if (adjudicationProgressBroadcaster != null) {
                adjudicationProgressBroadcaster.clear(currentShowId);
              }
              refreshSegmentsGrid();
              if (adjudicationOverlay != null) {
                adjudicationOverlay.onCompleted(
                    result, this::retryFailedNarration, () -> adjudicationOverlay.hide());
              }
              notificationService.showSuccess(
                  "Narration retry finished: "
                      + result.narratedCount()
                      + " succeeded"
                      + (result.failedSegmentIds().isEmpty()
                          ? ""
                          : " — " + result.failedSegmentIds().size() + " still failing"));
            }))
        .exceptionally(ex -> {
          log.error("Error retrying narration", ex);
          ui.access(() -> {
            if (adjudicationProgressBroadcaster != null) {
              adjudicationProgressBroadcaster.clear(currentShowId);
            }
            if (adjudicationOverlay != null) {
              adjudicationOverlay.onRunFailed(ex.getMessage(), () -> adjudicationOverlay.hide());
            }
          });
          return null;
        });
  }

  private void showSegmentsProgress(final boolean visible) {
    if (segmentsProgressBar != null) {
      segmentsProgressBar.setVisible(visible);
    }
    if (segmentsGrid != null) {
      segmentsGrid.setEnabled(!visible);
    }
    if (adjudicateButton != null) {
      adjudicateButton.setEnabled(!visible);
    }
    if (addSegmentButton != null && visible) {
      addSegmentButton.setEnabled(false);
    }
  }

  private void refreshSegmentsGrid() {
    if (currentShow == null || segmentsGrid == null) {
      return;
    }
    showSegmentsProgress(true);
    UI ui = UI.getCurrent();
    Show show = currentShow;
    GeneralSecurityUtils.runAsAdminAsync(
            () -> segmentRepository.findByShowOrderBySegmentOrderAsc(show))
        .thenAccept(updatedSegments ->
            ui.access(() -> {
              showSegmentsProgress(false);
              segmentOrder = new ArrayList<>(updatedSegments);
              orderDirty = false;
              if (saveOrderButton != null) {
                saveOrderButton.setVisible(false);
              }
              segmentsGrid.setItems(updatedSegments);
              boolean hasSegments = !updatedSegments.isEmpty();
              segmentsGrid.setVisible(hasSegments);
              if (noSegmentsMessage != null) {
                noSegmentsMessage.setVisible(!hasSegments);
              }
              boolean hasPending =
                  updatedSegments.stream()
                      .anyMatch(s -> s.getAdjudicationStatus() == AdjudicationStatus.PENDING);
              boolean allAdjudicated =
                  hasSegments
                      && updatedSegments.stream()
                          .allMatch(
                              s -> s.getAdjudicationStatus() == AdjudicationStatus.ADJUDICATED);
              if (adjudicateButton != null) {
                adjudicateButton.setEnabled(hasPending);
              }
              if (addSegmentButton != null) {
                addSegmentButton.setEnabled(!allAdjudicated);
              }
            }))
        .exceptionally(ex -> {
          log.error("Error refreshing segments grid", ex);
          ui.access(() -> showSegmentsProgress(false));
          return null;
        });
  }

  @Override
  public void onApplicationEvent(@NonNull final ApplicationEvent event) {
    if (event instanceof AdjudicationCompletedEvent e
        && e.getShow().getId().equals(currentShowId)) {
      getUI().ifPresent(ui -> ui.access(this::refreshSegmentsGrid));
    }
  }
}
