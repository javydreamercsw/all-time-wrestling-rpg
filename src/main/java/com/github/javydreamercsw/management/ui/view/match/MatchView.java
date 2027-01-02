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

import com.github.javydreamercsw.base.ai.SegmentNarrationService;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.CampaignContext;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.CommentatorContext;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.NPCContext;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.SegmentNarrationContext;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.SegmentTypeContext;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.VenueContext;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.WrestlerContext;
import com.github.javydreamercsw.base.ai.SegmentNarrationServiceFactory;
import com.github.javydreamercsw.base.ai.service.AiSettingsService;
import com.github.javydreamercsw.base.audio.EntranceAnnouncerService;
import com.github.javydreamercsw.base.image.ImageCategory;
import com.github.javydreamercsw.base.security.CustomUserDetails;
import com.github.javydreamercsw.base.security.GeneralSecurityUtils;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.base.ui.service.NotificationService;
import com.github.javydreamercsw.management.domain.AdjudicationStatus;
import com.github.javydreamercsw.management.domain.campaign.CampaignPhase;
import com.github.javydreamercsw.management.domain.campaign.CampaignRepository;
import com.github.javydreamercsw.management.domain.campaign.CampaignState;
import com.github.javydreamercsw.management.domain.commentator.CommentaryTeam;
import com.github.javydreamercsw.management.domain.commentator.CommentaryTeamRepository;
import com.github.javydreamercsw.management.domain.injury.Injury;
import com.github.javydreamercsw.management.domain.league.MatchFulfillment;
import com.github.javydreamercsw.management.domain.league.MatchFulfillmentRepository;
import com.github.javydreamercsw.management.domain.npc.Npc;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentParticipant;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.type.WellKnownSegmentType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.title.TitleOpportunity;
import com.github.javydreamercsw.management.domain.title.TitleReignRepository;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.world.Arena;
import com.github.javydreamercsw.management.domain.world.Location;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerAbility;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerAbilityRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerDTO;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.dto.segment.NarrationLineDTO;
import com.github.javydreamercsw.management.service.campaign.CampaignEncounterService;
import com.github.javydreamercsw.management.service.campaign.CampaignService;
import com.github.javydreamercsw.management.service.deck.DeckService;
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
import com.github.javydreamercsw.management.service.title.TitleOpportunityService;
import com.github.javydreamercsw.management.service.title.TitleScriptService;
import com.github.javydreamercsw.management.service.tournament.TrophyReignService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.world.ArenaService;
import com.github.javydreamercsw.management.service.wrestler.AbilityReminderTextService;
import com.github.javydreamercsw.management.service.wrestler.StartingStatsService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerFacade;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerStatsService;
import com.github.javydreamercsw.management.ui.ViewContext;
import com.github.javydreamercsw.management.ui.component.AdjudicationTable;
import com.github.javydreamercsw.management.ui.component.CommentaryComponent;
import com.github.javydreamercsw.management.ui.component.DashboardCard;
import com.github.javydreamercsw.management.ui.component.GenerationFeedbackEditor;
import com.github.javydreamercsw.management.ui.component.RingsideActionComponent;
import com.github.javydreamercsw.management.ui.component.WrestlerAbilityPanel;
import com.github.javydreamercsw.management.ui.component.WrestlerSummaryCard;
import com.github.javydreamercsw.management.ui.component.entrance.EntranceOverlayComponent;
import com.github.javydreamercsw.management.ui.view.MainLayout;
import com.github.javydreamercsw.management.ui.view.show.MatchInfoDialog;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.messages.MessageInput;
import com.vaadin.flow.component.messages.MessageList;
import com.vaadin.flow.component.messages.MessageListItem;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.theme.lumo.LumoUtility.Background;
import com.vaadin.flow.theme.lumo.LumoUtility.BorderRadius;
import com.vaadin.flow.theme.lumo.LumoUtility.FontSize;
import com.vaadin.flow.theme.lumo.LumoUtility.FontWeight;
import com.vaadin.flow.theme.lumo.LumoUtility.Margin;
import com.vaadin.flow.theme.lumo.LumoUtility.Padding;
import com.vaadin.flow.theme.lumo.LumoUtility.TextColor;
import jakarta.annotation.security.PermitAll;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

@Route(value = "match/:matchId", layout = MainLayout.class)
@PageTitle("Match | ATW RPG")
@PermitAll
@Slf4j
public class MatchView extends VerticalLayout implements BeforeEnterObserver {

  private final SegmentService segmentService;
  private final WrestlerService wrestlerService;
  private final WrestlerStatsService wrestlerStatsService;
  private final InjuryService injuryService;
  private final UniverseContextService universeContextService;
  private final SecurityUtils securityUtils;
  private final CampaignService campaignService;
  private final CampaignRepository campaignRepository;
  private final SegmentNarrationServiceFactory narrationServiceFactory;
  private final TitleReignRepository titleReignRepository;
  private final NpcService npcService;
  private final SegmentAdjudicationService segmentAdjudicationService;
  private final MatchFulfillmentRepository matchFulfillmentRepository;
  private final MatchFulfillmentService matchFulfillmentService;
  private final PromoService promoService;
  private final CommentaryTeamRepository commentaryTeamRepository;
  private final NarrationParserService narrationParserService;
  private final RingsideActionService ringsideActionService;
  private final RingsideAiService ringsideAiService;
  private final RingsideActionDataService ringsideActionDataService;
  private final NotificationService notificationService;
  private final ViewContext viewContext;
  private final EntranceAnnouncerService entranceAnnouncerService;
  private final TitleScriptService titleScriptService;
  private final StartingStatsService startingStatsService;
  @Autowired private AiSettingsService aiSettingsService;
  @Autowired private ArenaService arenaService;
  @Autowired private CampaignEncounterService campaignEncounterService;
  @Autowired private DeckService deckService;
  @Autowired private WrestlerAbilityRepository wrestlerAbilityRepository;
  @Autowired private AbilityReminderTextService abilityReminderTextService;
  @Autowired private TitleOpportunityService titleOpportunityService;
  @Autowired private TrophyReignService trophyReignService;

  private Segment segment;
  private TextArea narrationArea;
  private Button ttsNarrationButton;
  private boolean narrationTtsActive = false;
  private Map<String, String> commentatorVoices = new HashMap<>();
  private GenerationFeedbackEditor feedbackArea;
  private MultiSelectComboBox<Wrestler> winnersComboBox;
  private RadioButtonGroup<SegmentResult> resultRadio;
  private Map<Long, IntegerField> momentumFields = new HashMap<>();
  private Map<Long, IntegerField> staminaFields = new HashMap<>();
  private Map<Long, IntegerField> healthFields = new HashMap<>();
  private RadioButtonGroup<String> finishTypeGroup;
  private ComboBox<String> winningCardField;
  private Map<String, IntegerField> cardPlayedFields = new HashMap<>();
  private CommentaryComponent commentaryComponent;
  private DashboardCard narrationCard;
  private Button aiGenerateButton;

  @Autowired
  public MatchView(
      final SegmentService segmentService,
      final WrestlerService wrestlerService,
      final WrestlerStatsService wrestlerStatsService,
      final InjuryService injuryService,
      final UniverseContextService universeContextService,
      final SecurityUtils securityUtils,
      final CampaignService campaignService,
      final CampaignRepository campaignRepository,
      final SegmentNarrationServiceFactory narrationServiceFactory,
      final TitleReignRepository titleReignRepository,
      final NpcService npcService,
      final SegmentAdjudicationService segmentAdjudicationService,
      final MatchFulfillmentRepository matchFulfillmentRepository,
      final MatchFulfillmentService matchFulfillmentService,
      final PromoService promoService,
      final CommentaryTeamRepository commentaryTeamRepository,
      final NarrationParserService narrationParserService,
      final RingsideActionService ringsideActionService,
      final RingsideAiService ringsideAiService,
      final RingsideActionDataService ringsideActionDataService,
      final TitleScriptService titleScriptService,
      final WrestlerFacade wrestlerFacade,
      final NotificationService notificationService,
      final ViewContext viewContext) {
    this.segmentService = segmentService;
    this.wrestlerService = wrestlerService;
    this.wrestlerStatsService = wrestlerStatsService;
    this.injuryService = injuryService;
    this.universeContextService = universeContextService;
    this.securityUtils = securityUtils;
    this.campaignService = campaignService;
    this.campaignRepository = campaignRepository;
    this.narrationServiceFactory = narrationServiceFactory;
    this.titleReignRepository = titleReignRepository;
    this.npcService = npcService;
    this.segmentAdjudicationService = segmentAdjudicationService;
    this.matchFulfillmentRepository = matchFulfillmentRepository;
    this.matchFulfillmentService = matchFulfillmentService;
    this.promoService = promoService;
    this.commentaryTeamRepository = commentaryTeamRepository;
    this.narrationParserService = narrationParserService;
    this.ringsideActionService = ringsideActionService;
    this.ringsideAiService = ringsideAiService;
    this.ringsideActionDataService = ringsideActionDataService;
    this.titleScriptService = titleScriptService;
    this.startingStatsService = wrestlerFacade.getStartingStatsService();
    this.notificationService = notificationService;
    this.viewContext = viewContext;
    this.entranceAnnouncerService = viewContext.getEntranceAnnouncerService();
  }

  @Override
  public void beforeEnter(final BeforeEnterEvent event) {
    try {
      removeAll();
      String matchId = event.getRouteParameters().get("matchId").orElse(null);
      log.debug("Entering MatchView for matchId: {}", matchId);
      if (matchId != null) {
        Long id = Long.valueOf(matchId);
        // Try finding as a fulfillment first to get full context
        Optional<MatchFulfillment> fulfillment = matchFulfillmentRepository.findByIdWithDetails(id);
        if (fulfillment.isPresent()) {
          segment = fulfillment.get().getSegment();
          // findByIdWithDetails does not cover the fulfillment path — force-load alignments
          segment = segmentService.findByIdWithDetails(segment.getId()).orElse(segment);
        } else {
          // Fallback to direct segment lookup with all details
          segment = segmentService.findByIdWithDetails(id).orElse(null);
        }

        if (segment != null) {
          List<Wrestler> wrestlers = segment.getWrestlers();
          log.debug(
              "Found segment: {} with {} wrestlers",
              segment.getId(),
              wrestlers != null ? wrestlers.size() : "NULL");
          autoAssignRefereeIfNeeded();
          buildView();
        } else {
          log.warn("Segment not found for id: {}", matchId);
          add(new H2("Match not found."));
        }
      }
    } catch (Exception e) {
      log.error("Error in MatchView.beforeEnter", e);
      add(new H2("Error displaying match details."));
    }
  }

  private void autoAssignRefereeIfNeeded() {
    boolean isPromo =
        segment.getSegmentType() != null
            && WellKnownSegmentType.PROMO.matches(segment.getSegmentType());
    if (isPromo || segment.getReferee() != null) {
      return;
    }
    List<Npc> referees = npcService.findAllByType("Referee");
    if (referees.isEmpty()) {
      return;
    }
    Npc referee = pickUnusedReferee(referees);
    segment.setReferee(referee);
    segment.setRefereeAwarenessLevel(npcService.getAwareness(referee));
    // Persist the referee assignment as a system operation so it succeeds regardless
    // of the viewing user's role. Calling updateSegment() directly would fail with
    // AuthorizationDeniedException for PLAYER-role users on league matches
    // (canUserUpdateSegment returns false when the segment is neither a campaign match
    // nor a universe match). runAsAdmin() temporarily elevates the security context
    // to ADMIN for the duration of the save, then restores the original context.
    //
    // We intentionally do NOT reassign `segment` from the return value: the
    // @Transactional method closes the session on return, leaving Show as an
    // uninitialized lazy proxy. The local reference already has Show eagerly loaded
    // from findByIdWithDetails(), so we continue to use it as-is.
    GeneralSecurityUtils.runAsAdmin(() -> segmentService.updateSegment(segment));
    log.debug("Auto-assigned referee {} to segment {}", referee.getName(), segment.getId());
  }

  /**
   * Picks a referee for this segment, preferring officials not already assigned to another segment
   * of the same show so one official doesn't work two matches on one card. Falls back to the full
   * pool when every active referee is already booked elsewhere.
   */
  private Npc pickUnusedReferee(List<Npc> referees) {
    List<Npc> assignedReferees = new ArrayList<>();
    if (segment.getShow() != null) {
      for (Segment sibling : segmentService.getSegmentsByShow(segment.getShow())) {
        if (sibling.getReferee() != null && !Objects.equals(sibling.getId(), segment.getId())) {
          assignedReferees.add(sibling.getReferee());
        }
      }
    }
    return npcService.pickUnusedReferee(referees, assignedReferees);
  }

  private void buildView() {
    log.debug("Building MatchView for segment: {}", segment.getId());
    setId("match-view-" + segment.getId());
    setAlignItems(Alignment.CENTER);
    getStyle().set("background-color", "var(--lumo-contrast-5pct)");

    Optional<CustomUserDetails> userDetails = securityUtils.getAuthenticatedUser();
    Wrestler playerWrestler =
        userDetails
            .map(CustomUserDetails::getWrestler)
            .flatMap(w -> wrestlerService.findByIdWithDetails(w.getId()))
            .orElse(null);

    buildHeader(playerWrestler);

    boolean isPromo =
        segment.getSegmentType() != null
            && WellKnownSegmentType.PROMO.matches(segment.getSegmentType());

    // Initialize narrationArea
    narrationArea = new TextArea(isPromo ? "Promo Transcript" : "Match Story");
    narrationArea.setWidthFull();
    narrationArea.setMinHeight("200px");
    narrationArea.setPlaceholder("The story will appear here...");
    narrationArea.setValue(segment.getNarration() == null ? "" : segment.getNarration());
    narrationArea.setId("narration-area");

    buildMatchInterface(playerWrestler);
  }

  private void buildHeader(final Wrestler playerWrestler) {
    // Header Section
    VerticalLayout header = new VerticalLayout();
    header.setPadding(false);
    header.setSpacing(false);
    header.setAlignItems(Alignment.CENTER);
    header.addClassNames(Margin.Bottom.LARGE);

    H2 title = new H2("Match Details");
    title.addClassNames(Margin.Top.NONE, Margin.Bottom.XSMALL);
    header.add(title);

    if (segment.getShow() != null) {
      Span showName = new Span(segment.getShow().getName());
      showName.addClassNames(FontSize.LARGE, TextColor.SECONDARY, FontWeight.MEDIUM);
      showName.setId("show-name");
      header.add(showName);
    }

    if (segment.getSegmentType() != null) {
      Span matchType = new Span(segment.getSegmentType().getName());
      matchType.addClassNames(
          FontSize.SMALL,
          FontWeight.BOLD,
          Background.PRIMARY_10,
          TextColor.PRIMARY,
          Padding.Horizontal.SMALL,
          BorderRadius.MEDIUM,
          Margin.Top.SMALL);
      matchType.setId("match-type");
      header.add(matchType);
    }
    Button shareQrButton = new Button("Share QR Code", new Icon(VaadinIcon.QRCODE));
    shareQrButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    shareQrButton.setId("share-qr-button");
    shareQrButton.addClickListener(e -> new QrCodeDialog(segment.getId()).open());
    header.add(shareQrButton);

    boolean hasTypeGuide =
        segment.getSegmentType() != null && segment.getSegmentType().getGuide() != null;
    boolean hasRuleGuide = segment.getSegmentRules().stream().anyMatch(r -> r.getGuide() != null);
    if (hasTypeGuide || hasRuleGuide) {
      Button howToPlayButton = new Button("How to Play", new Icon(VaadinIcon.INFO_CIRCLE));
      howToPlayButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
      howToPlayButton.setId("how-to-play-button");
      howToPlayButton.addClickListener(e ->
          new MatchInfoDialog(segment.getSegmentType(), segment.getSegmentRules().stream().toList())
              .open());
      header.add(howToPlayButton);
    }

    add(header);

    // Navigation / Campaign context
    if (playerWrestler != null) {
      campaignRepository
          .findActiveByWrestler(playerWrestler)
          .ifPresent(campaign -> {
            if (campaign.getState() != null
                && campaign.getState().getCurrentMatch() != null
                && campaign.getState().getCurrentMatch().getId().equals(segment.getId())) {
              Button backToCampaignBtn =
                  new Button("Back to Campaign", e -> UI.getCurrent().navigate("campaign"));
              backToCampaignBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
              backToCampaignBtn.setId("back-to-campaign-button");
              add(backToCampaignBtn);
            }
          });
    }
  }

  private void showInteractivePromoInterface(final Wrestler playerWrestler) {
    DashboardCard promoCard = new DashboardCard("Interactive Promo Chat");
    promoCard.setId("interactive-promo-chat-card");
    VerticalLayout promoLayout = new VerticalLayout();
    promoLayout.setPadding(false);
    promoLayout.setSpacing(true);
    promoLayout.setSizeFull();

    // Chat History
    MessageList messageList = new MessageList();
    messageList.setWidthFull();

    // Populate existing narration if any
    if (segment.getNarration() != null && !segment.getNarration().isBlank()) {
      String[] lines = segment.getNarration().split("\n");
      List<MessageListItem> items = new ArrayList<>();
      for (String line : lines) {
        if (!line.isBlank()) {
          items.add(new MessageListItem(line, Instant.now(), "History"));
        }
      }
      messageList.setItems(items);
    }

    // Input Area
    MessageInput messageInput = new MessageInput();
    messageInput.setWidthFull();
    messageInput.addSubmitListener(e -> {
      String text = e.getValue();
      // Add player message
      MessageListItem playerItem = new MessageListItem(text, Instant.now(), "You");
      playerItem.setUserColorIndex(1);
      List<MessageListItem> items = new ArrayList<>(messageList.getItems());
      items.add(playerItem);
      messageList.setItems(items);

      // Generate Retort — reload opponent with alignments to avoid lazy init in PromoService
      Wrestler opponent =
          segment.getWrestlers().stream()
              .filter(w -> !w.equals(playerWrestler))
              .findFirst()
              .flatMap(w -> wrestlerService.findByIdWithDetails(w.getId()))
              .orElse(null);

      if (opponent != null) {
        String retort = promoService.generateRetort(text, segment, opponent);
        MessageListItem opponentItem =
            new MessageListItem(retort, Instant.now(), opponent.getName());
        opponentItem.setUserColorIndex(2);
        items.add(opponentItem);
        messageList.setItems(items);

        // Save to narration
        String currentNarration = narrationArea.getValue();
        if (currentNarration == null) {
          currentNarration = "";
        }
        currentNarration += "\n\nYou: " + text + "\n" + opponent.getName() + ": " + retort;
        narrationArea.setValue(currentNarration.trim());

        segment.setNarration(narrationArea.getValue());
        // Chat-mode retorts are part of the final promo narration.
        segment.setNarrationGenerated(true);
        segmentService.updateSegment(segment);
        UI.getCurrent().push();
      }
    });

    Button closeChatBtn =
        new Button(
            "Close Chat Mode",
            event -> {
              remove(promoCard);
              narrationCard.setVisible(true);
              updateCommentaryDisplay();
            });
    closeChatBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

    promoLayout.add(messageList, messageInput, closeChatBtn);
    promoCard.add(promoLayout);

    // Insert before narration card or at the end
    add(promoCard);
  }

  private EntranceOverlayComponent.MatchCardContext buildMatchCardContext(
      final Segment seg,
      final List<List<Wrestler>> entranceGroups,
      final List<List<Wrestler>> championGroups) {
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

    // Use segment.getTitles() — the authoritative list of titles on the line — for the banner.
    // Fall back to the segment type when no titles are contested.
    String matchTypeBanner;
    var contestedTitles = seg.getTitles();
    if (contestedTitles != null && !contestedTitles.isEmpty()) {
      String titleNames =
          contestedTitles.stream()
              .filter(t -> t != null && t.getName() != null)
              .map(t -> t.getName())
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

    // Build participant list (up to 2 groups shown on card)
    List<EntranceOverlayComponent.MatchCardContext.Participant> participants = new ArrayList<>();
    for (int i = 0; i < Math.min(2, entranceGroups.size()); i++) {
      List<Wrestler> group = entranceGroups.get(i);
      String displayName =
          group.stream()
              .map(w -> w.getName() != null ? w.getName() : "Unknown")
              .collect(Collectors.joining(" & "));
      String roleLabel =
          group.stream()
              .flatMap(w -> titleReignRepository.findActiveByChampionWithTitle(w).stream())
              .map(r -> r.getTitle().getName())
              .distinct()
              .map(t -> t + " Champion")
              .collect(Collectors.joining(", "));
      String imageUrl = null;
      if (!group.isEmpty()) {
        var img = wrestlerService.resolveWrestlerImage(group.get(0));
        imageUrl = img.isFallback() ? null : img.url();
      }
      participants.add(
          new EntranceOverlayComponent.MatchCardContext.Participant(
              displayName, roleLabel.isBlank() ? null : roleLabel, imageUrl));
    }

    // Resolve show backdrop: imageUrl stored on the template takes precedence (set when the user
    // uploads via the Shows UI). Fall back to filesystem lookup, then arena/venue image.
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

  private void buildMatchInterface(final Wrestler playerWrestler) {
    boolean isPromo =
        segment.getSegmentType() != null
            && WellKnownSegmentType.PROMO.matches(segment.getSegmentType());

    List<Wrestler> wrestlers = segment.getWrestlers();

    // Build commentator voice map while still in the JPA session (beforeEnter context).
    CommentaryTeam showTeam = segment.getShow().getCommentaryTeam();
    if (showTeam == null) {
      showTeam =
          commentaryTeamRepository.findAll().stream()
              .filter(t -> "All-Time Broadcast Team".equalsIgnoreCase(t.getName()))
              .findFirst()
              .orElse(null);
    }
    if (showTeam != null) {
      for (var c : showTeam.getCommentators()) {
        String voice = c.getNpc().getTtsVoice();
        if (voice != null && !voice.isBlank()) {
          commentatorVoices.put(c.getNpc().getName().toLowerCase(), voice);
        }
      }
    }

    if (!isPromo
        && aiSettingsService != null
        && aiSettingsService.isEntranceOverlayEnabled()
        && !wrestlers.isEmpty()) {
      List<List<Wrestler>> baseGroups =
          segment.getWrestlersByTeam().entrySet().stream()
              .sorted(Map.Entry.comparingByKey())
              .map(Map.Entry::getValue)
              .collect(Collectors.toList());
      // Champions enter last: split into challengers + champions, then rejoin
      List<List<Wrestler>> challengers = new ArrayList<>();
      List<List<Wrestler>> championGroups = new ArrayList<>();
      for (List<Wrestler> g : baseGroups) {
        boolean hasChampion =
            g.stream()
                .anyMatch(w -> !titleReignRepository.findActiveByChampionWithTitle(w).isEmpty());
        (hasChampion ? championGroups : challengers).add(g);
      }
      challengers.addAll(championGroups);
      List<List<Wrestler>> entranceGroups = challengers;
      String openingAnnouncement = buildEntranceOpening(segment);
      EntranceOverlayComponent.MatchCardContext matchCardCtx =
          buildMatchCardContext(segment, entranceGroups, championGroups);
      // Pre-resolve heel alignment using a direct repository query rather than the entity's
      // lazy-loaded alignments collection. Some wrestlers have both HEEL and NEUTRAL records
      // (seed re-runs create duplicates); existsByWrestlerAndAlignmentTypeAndCampaignIsNull
      // returns true if ANY HEEL row exists, so duplicate rows never cause a false negative.
      Map<Long, Boolean> heelMap = new HashMap<>();
      for (List<Wrestler> g : entranceGroups) {
        for (Wrestler w : g) {
          heelMap.put(w.getId(), wrestlerService.isHeel(w));
        }
      }
      SegmentNarrationService narrationSvc = narrationServiceFactory.getBestAvailableService();
      new EntranceOverlayComponent(
              entranceGroups,
              () -> {},
              narrationSvc,
              w ->
                  titleReignRepository.findActiveByChampionWithTitle(w).stream()
                      .map(r -> r.getTitle().getName())
                      .collect(Collectors.toList()),
              null,
              matchCardCtx,
              openingAnnouncement,
              w -> {
                var img = wrestlerService.resolveWrestlerImage(w);
                return img.isFallback() ? null : img.url();
              },
              w -> heelMap.getOrDefault(w.getId(), false),
              entranceAnnouncerService)
          .open();
    }

    // Fall back to the show's universe when no universe is selected in the session.
    // findByIdWithDetails() eagerly loads sh.universe so this access is safe.
    Long sessionUniverseId = universeContextService.getCurrentUniverseId();
    final Long universeId =
        sessionUniverseId != null
            ? sessionUniverseId
            : (segment.getShow() != null && segment.getShow().getUniverse() != null
                ? segment.getShow().getUniverse().getId()
                : null);

    // Collect all wrestler IDs owned by the current account so that accounts with multiple
    // wrestlers in the same match have each of their wrestlers marked as "player" cards.
    Long currentAccountId = securityUtils.getCurrentAccountId().orElse(null);
    Set<Long> playerWrestlerIds =
        wrestlers.stream()
            .filter(Objects::nonNull)
            .filter(w ->
                currentAccountId != null
                    && w.getAccount() != null
                    && currentAccountId.equals(w.getAccount().getId()))
            .map(Wrestler::getId)
            .collect(Collectors.toSet());
    boolean isPlayerInMatch = !playerWrestlerIds.isEmpty();

    // Outer row: participants (grow) + side column (fixed 340px), wraps on mobile
    HorizontalLayout mainContent = new HorizontalLayout();
    mainContent.setWidthFull();
    mainContent.setMaxWidth("1200px");
    mainContent
        .getStyle()
        .set("display", "flex")
        .set("flex-wrap", "wrap")
        .set("gap", "var(--lumo-space-m)")
        .set("align-items", "flex-start");

    // Left column: participants + narration, grows to fill remaining width
    VerticalLayout leftCol = new VerticalLayout();
    leftCol.setPadding(false);
    leftCol.setSpacing(false);
    leftCol.getStyle().set("flex", "1 1 500px");

    // Participants — fills the left column; grid auto-tiles wrestler cards
    DashboardCard participantsCard = new DashboardCard("Participants");
    participantsCard.getStyle().set("width", "100%");

    // Opponent penalty: derived from the active wrestler's campaign (primary player wrestler)
    int opponentPenalty = 0;
    if (isPlayerInMatch && playerWrestler != null) {
      var playerCampaignOpt = campaignRepository.findActiveByWrestler(playerWrestler);
      if (playerCampaignOpt.isPresent() && playerCampaignOpt.get().getState() != null) {
        opponentPenalty = playerCampaignOpt.get().getState().getOpponentHealthPenalty();
      }
    }
    final int penalty = opponentPenalty;

    Function<Wrestler, WrestlerSummaryCard> cardFactory =
        w -> {
          boolean isThisWrestlerPlayer = isPlayerInMatch && playerWrestlerIds.contains(w.getId());
          WrestlerSummaryCard card =
              new WrestlerSummaryCard(
                  w,
                  universeId,
                  wrestlerService,
                  injuryService,
                  isThisWrestlerPlayer,
                  isThisWrestlerPlayer ? 0 : penalty,
                  wrestlerStatsService,
                  startingStatsService);
          // Table-side reminders: everyone sees what each wrestler's default abilities do.
          // The player's own abilities get the full interactive panel in the side column.
          List<WrestlerAbility> defaultAbilities =
              wrestlerAbilityRepository.findByWrestlerId(w.getId()).stream()
                  .filter(WrestlerAbility::isDefault)
                  .toList();
          card.showAbilityChips(defaultAbilities, abilityReminderTextService);
          return card;
        };

    // Group participants by team so tag partners are visually together (ordered by team number).
    Map<Long, Integer> teamNumbers = new HashMap<>();
    for (SegmentParticipant p : segment.getParticipants()) {
      if (p.getWrestler() != null) {
        teamNumbers.put(p.getWrestler().getId(), p.getTeamNumber());
      }
    }
    Map<Integer, List<Wrestler>> teams = new TreeMap<>();
    wrestlers.stream()
        .filter(Objects::nonNull)
        .forEach(w ->
            teams
                .computeIfAbsent(teamNumbers.getOrDefault(w.getId(), 1), t -> new ArrayList<>())
                .add(w));
    // Only draw team boxes for real team matches — a 1v1 or triple threat (every team
    // a single wrestler) keeps the plain grid to avoid visual noise.
    boolean isTeamMatch = teams.size() > 1 && teams.values().stream().anyMatch(m -> m.size() > 1);

    if (isTeamMatch) {
      Div teamRow = new Div();
      teamRow
          .getStyle()
          .set("display", "flex")
          .set("flex-wrap", "wrap")
          .set("gap", "var(--lumo-space-m)")
          .set("width", "100%")
          .set("align-items", "stretch");
      teams.forEach((teamNumber, members) -> {
        Div teamBox = new Div();
        teamBox.setId("match-team-" + teamNumber);
        teamBox
            .getStyle()
            .set("flex", "1 1 280px")
            .set("border", "1px solid var(--lumo-contrast-20pct)")
            .set("border-radius", "var(--lumo-border-radius-m)")
            .set("padding", "var(--lumo-space-s)");
        Span teamLabel = new Span("Team " + teamNumber);
        teamLabel.addClassNames(FontSize.XSMALL, FontWeight.SEMIBOLD, TextColor.SECONDARY);
        teamLabel.getStyle().set("text-transform", "uppercase").set("letter-spacing", "0.05em");
        Div memberGrid = new Div();
        memberGrid
            .getStyle()
            .set("display", "grid")
            .set("grid-template-columns", "repeat(auto-fill, minmax(240px, 1fr))")
            .set("gap", "var(--lumo-space-s)")
            .set("margin-top", "var(--lumo-space-xs)")
            .set("align-items", "start");
        members.forEach(w -> memberGrid.add(cardFactory.apply(w)));
        teamBox.add(teamLabel, memberGrid);
        teamRow.add(teamBox);
      });
      participantsCard.add(teamRow);
    } else {
      Div cardGrid = new Div();
      cardGrid
          .getStyle()
          .set("display", "grid")
          .set("grid-template-columns", "repeat(auto-fill, minmax(260px, 1fr))")
          .set("gap", "var(--lumo-space-m)")
          .set("width", "100%")
          .set("align-items", "start");
      wrestlers.stream().filter(Objects::nonNull).forEach(w -> cardGrid.add(cardFactory.apply(w)));
      participantsCard.add(cardGrid);
    }
    leftCol.add(participantsCard);
    mainContent.add(leftCol);

    // Side column: rules, ringside actions, adjudication — fixed width, wraps below on mobile
    VerticalLayout sideCol = new VerticalLayout();
    sideCol.setPadding(false);
    sideCol.getStyle().set("flex", "0 0 340px").set("min-width", "280px");

    // Rules & Titles
    DashboardCard infoCard = new DashboardCard("Match Info");
    infoCard.add(new Span("Rules"));
    var rules = segment.getSegmentRules();
    if (rules == null || rules.isEmpty()) {
      Span p = new Span("Standard Match");
      p.addClassNames(FontSize.SMALL, TextColor.SECONDARY, Margin.Left.MEDIUM);
      infoCard.add(p);
    } else {
      rules.forEach(rule -> {
        if (rule != null) {
          Span p = new Span("• " + rule.getName());
          p.addClassNames(FontSize.SMALL, Margin.Left.MEDIUM);
          infoCard.add(p);
        }
      });
    }

    infoCard.add(new Span("Referee"));
    if (segment.getReferee() != null) {
      Span p = new Span("⚖️ " + segment.getReferee().getName());
      p.addClassNames(FontSize.SMALL, FontWeight.BOLD, Margin.Left.MEDIUM);
      infoCard.add(p);

      Span awareness = new Span("Awareness: " + segment.getRefereeAwarenessLevel() + "%");
      awareness.addClassNames(FontSize.XSMALL, TextColor.SECONDARY, Margin.Left.LARGE);
      infoCard.add(awareness);
    } else {
      Span p = new Span("None assigned");
      p.addClassNames(FontSize.SMALL, TextColor.SECONDARY, Margin.Left.MEDIUM);
      infoCard.add(p);
    }

    infoCard.add(new Span("Titles Contested"));
    var titles = segment.getTitles();
    if (titles == null || titles.isEmpty()) {
      Span p = new Span("None");
      p.addClassNames(FontSize.SMALL, TextColor.SECONDARY, Margin.Left.MEDIUM);
      infoCard.add(p);
    } else {
      titles.forEach(t -> {
        if (t != null) {
          Span p = new Span("🏆 " + t.getName());
          p.addClassNames(FontSize.SMALL, FontWeight.BOLD, Margin.Left.MEDIUM);
          infoCard.add(p);
        }
      });
    }

    // Title skill button — visible to the champion of a contested title, once per match
    if (!isPromo
        && isPlayerInMatch
        && playerWrestler != null
        && segment.getIsTitleSegment()
        && !segment.isTitleSkillUsed()
        && titles != null) {
      final Wrestler finalPlayer = playerWrestler;
      titles.stream()
          .filter(t ->
              t != null
                  && TitleScriptService.hasActivatedEffects(t)
                  && t.getCurrentChampions().stream()
                      .anyMatch(c -> c.getId().equals(finalPlayer.getId())))
          .findFirst()
          .ifPresent(championTitle -> {
            Button skillBtn =
                new Button(
                    "Activate Title Skill: " + championTitle.getName(), new Icon(VaadinIcon.STAR));
            skillBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            skillBtn.setId("activate-title-skill-button");
            skillBtn.setWidthFull();
            skillBtn.addClickListener(
                e -> onActivateTitleSkill(championTitle, finalPlayer, skillBtn));
            infoCard.add(skillBtn);
          });
    }

    sideCol.add(infoCard);

    // Abilities panel — shown to the player, using the account-matched wrestler from the segment.
    if (!isPromo && isPlayerInMatch) {
      wrestlers.stream()
          .filter(w -> w != null && playerWrestlerIds.contains(w.getId()))
          .findFirst()
          .ifPresent(matchPlayer -> {
            var abilities = wrestlerAbilityRepository.findByWrestlerId(matchPlayer.getId());
            if (!abilities.isEmpty()) {
              // Reminder mode: timing chips + human-readable trigger lines so the player
              // remembers when to apply each ability at the table. "Mark used" logs the
              // usage into the match notes (advisory — the table is the authority); notes
              // feed the AI narration and, from there, the match summary.
              Map<String, Integer> usedCounts = new HashMap<>();
              abilities.forEach(a ->
                  usedCounts.put(
                      a.getName(),
                      abilityReminderTextService.countUses(
                          segment.getNotes(), a.getName(), matchPlayer.getName())));
              Details abilitiesSection =
                  new Details(
                      "Your Abilities",
                      new WrestlerAbilityPanel(
                          abilities,
                          abilityReminderTextService,
                          ability -> logAbilityUsage(matchPlayer.getName(), ability),
                          usedCounts));
              abilitiesSection.setOpened(false);
              sideCol.add(abilitiesSection);
            }
          });
    }

    // Ringside Actions Section — only available in GLOBAL universe matches
    boolean isGlobalUniverse =
        segment.getShow() != null
            && segment.getShow().getUniverse() != null
            && Universe.UniverseType.GLOBAL == segment.getShow().getUniverse().getType();
    if (!isPromo && isGlobalUniverse) {
      final RingsideActionComponent[] actionComponentWrapper = new RingsideActionComponent[1];

      actionComponentWrapper[0] =
          new RingsideActionComponent(
              ringsideActionService,
              ringsideActionDataService,
              segment,
              playerWrestler,
              (action, result) -> {
                if (result.success()) {
                  // Add action to feedback for next generation
                  String currentFeedback = feedbackArea.getValue();
                  if (currentFeedback == null) {
                    currentFeedback = "";
                  }
                  feedbackArea.setValue(
                      currentFeedback + "\nIncorporate successful " + action.getName() + ".");
                }

                // Chance for NPC opponent to retaliate if they have a manager or faction member
                segment.getWrestlers().stream()
                    .filter(w -> w != null && !w.equals(playerWrestler))
                    .forEach(opponent ->
                        wrestlerService
                            .findByIdWithDetails(opponent.getId())
                            .flatMap(Wrestler::getDefaultState)
                            .map(WrestlerState::getManager)
                            .flatMap(manager ->
                                ringsideAiService.evaluateRingsideAction(
                                    segment, manager, opponent))
                            .ifPresent(npcResult -> {
                              Notification.show("Opponent Retaliation: " + npcResult.message())
                                  .addThemeVariants(NotificationVariant.LUMO_CONTRAST);
                              if (npcResult.success()) {
                                String currentFeedback = feedbackArea.getValue();
                                feedbackArea.setValue(
                                    (currentFeedback == null ? "" : currentFeedback)
                                        + "\n"
                                        + "Incorporate successful opponent"
                                        + " ringside action: "
                                        + npcResult.action().getName()
                                        + ".");
                              }
                              // Update UI to reflect new awareness level
                              if (actionComponentWrapper[0] != null) {
                                actionComponentWrapper[0].updateUI();
                              }
                            }));
              });
      sideCol.add(new DashboardCard("Ringside Actions", actionComponentWrapper[0]));
    }

    // Determine roles once — used for several visibility decisions below
    boolean isBookerOrAdmin = securityUtils.isBooker() || securityUtils.isAdmin();
    boolean isPlayerOnly = securityUtils.isPlayer() && !isBookerOrAdmin;

    // Winners / Match Result section — hidden for viewer-only accounts (PLAYER with no wrestler
    // in this segment, e.g. a spectator who somehow navigates to the match page)
    boolean isParticipatingPlayer =
        isPlayerOnly
            && wrestlers.stream()
                .filter(Objects::nonNull)
                .anyMatch(w -> {
                  Long accountId = securityUtils.getCurrentAccountId().orElse(null);
                  return accountId != null
                      && w.getAccount() != null
                      && accountId.equals(w.getAccount().getId());
                });
    boolean canSubmitResult = isBookerOrAdmin || isParticipatingPlayer;

    DashboardCard winnersCard = new DashboardCard("Match Result");
    winnersComboBox = new MultiSelectComboBox<>("Select Winner(s)");
    winnersComboBox.setWidthFull();
    winnersComboBox.setItems(wrestlers.stream().filter(Objects::nonNull).toList());
    winnersComboBox.setItemLabelGenerator(Wrestler::getName);
    var winners = segment.getWinners();
    winnersComboBox.setValue(
        new HashSet<>(
            winners != null ? winners.stream().filter(Objects::nonNull).toList() : List.of()));
    winnersComboBox.setId("winners-combobox");

    // Declared result: DRAW / NO_CONTEST disable the winners combo (owner decision —
    // a booked draw/no-contest is authoritative and carries no winner).
    resultRadio = new RadioButtonGroup<>("Outcome");
    resultRadio.setItems(SegmentResult.values());
    resultRadio.setItemLabelGenerator(r ->
        switch (r) {
          case WINNERS -> "Winners";
          case DRAW -> "Draw";
          case NO_CONTEST -> "No Contest";
        });
    resultRadio.setValue(segment.getResult() != null ? segment.getResult() : SegmentResult.WINNERS);
    resultRadio.setId("match-result-radio");
    resultRadio.addValueChangeListener(e -> {
      boolean hasWinners = e.getValue() == SegmentResult.WINNERS;
      winnersComboBox.setEnabled(hasWinners);
      if (!hasWinners) {
        winnersComboBox.clear();
      }
    });
    if (segment.getResult() != null && segment.getResult() != SegmentResult.WINNERS) {
      // Booked draw/no-contest: outcome is fixed, result entry is disabled.
      resultRadio.setEnabled(false);
      winnersComboBox.setEnabled(false);
    }

    String saveButtonText = isBookerOrAdmin ? "Adjudicate Match" : "Submit Result";
    Button saveWinnersButton = new Button(saveButtonText, event -> saveWinners());
    saveWinnersButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
    saveWinnersButton.setWidthFull();
    saveWinnersButton.setId("save-winners-button");
    if (segment.getResult() != null && segment.getResult() != SegmentResult.WINNERS) {
      // Booked draw/no-contest is authoritative — nothing left to submit (ATW-ktta pin).
      saveWinnersButton.setEnabled(false);
    }

    winnersCard.add(resultRadio, winnersComboBox);

    boolean hasPlayerWrestler =
        wrestlers.stream().filter(Objects::nonNull).anyMatch(w -> w.getAccount() != null);
    if (!isPromo && canSubmitResult && hasPlayerWrestler) {
      // One compact row per player wrestler: momentum / stamina / health side
      // by side (the old three stacked field groups scrolled for screenfuls).
      Span statsHeader = new Span("Final Stats per Wrestler");
      statsHeader.addClassNames(FontSize.SMALL, FontWeight.SEMIBOLD, Margin.Bottom.XSMALL);
      winnersCard.add(statsHeader);
      for (Wrestler w :
          wrestlers.stream()
              .filter(Objects::nonNull)
              .filter(w -> w.getAccount() != null)
              .toList()) {
        Integer existingMomentum =
            segment.getParticipants().stream()
                .filter(p -> w.getId().equals(p.getWrestler().getId()))
                .map(SegmentParticipant::getFinalMomentum)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        Integer existingStamina =
            segment.getParticipants().stream()
                .filter(p -> w.getId().equals(p.getWrestler().getId()))
                .map(SegmentParticipant::getFinalStamina)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        Integer existingHealth =
            segment.getParticipants().stream()
                .filter(p -> w.getId().equals(p.getWrestler().getId()))
                .map(SegmentParticipant::getFinalHealth)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        var built =
            AdjudicationTable.wrestlerRow(
                w.getName(),
                w.getId(),
                startingStatsService.resolve(w).getHealth(),
                existingMomentum,
                existingStamina,
                existingHealth);
        momentumFields.put(w.getId(), built.momentum());
        staminaFields.put(w.getId(), built.stamina());
        healthFields.put(w.getId(), built.health());
        winnersCard.add(built.row());
      }

      // Bonus match data — shown for campaign matches to enable bonus VP evaluation
      var activeCampaign =
          wrestlers.stream()
              .filter(Objects::nonNull)
              .filter(w -> w.getAccount() != null)
              .map(w -> campaignRepository.findActiveByWrestler(w).orElse(null))
              .filter(Objects::nonNull)
              .filter(c -> {
                var cm = c.getState().getCurrentMatch();
                return cm != null && cm.getId().equals(segment.getId());
              })
              .findFirst()
              .orElse(null);
      if (activeCampaign != null) {
        finishTypeGroup = new RadioButtonGroup<>("Finish Type");
        boolean refereeStoppageAllowed =
            segment.getSegmentRules().isEmpty()
                || segment.getSegmentRules().stream().allMatch(SegmentRule::isAllowsRefereeStopage);
        List<String> finishTypes = new ArrayList<>(List.of("PINFALL", "SUBMISSION", "COUNTOUT"));
        if (refereeStoppageAllowed) {
          finishTypes.add("REFEREE STOPPAGE");
        }
        finishTypes.add("OTHER");
        finishTypeGroup.setItems(finishTypes);
        finishTypeGroup.setWidthFull();
        finishTypeGroup.setId("finish-type-group");

        winningCardField = new ComboBox<>("Winning Card");
        winningCardField.setPlaceholder("Select finishing card...");
        winningCardField.setWidthFull();
        winningCardField.setId("winning-card-field");
        List<String> deckCardNames =
            deckService.findByWrestlerWithCards(activeCampaign.getWrestler()).stream()
                .flatMap(deck -> deck.getCards().stream())
                .map(dc -> dc.getCard().getName())
                .distinct()
                .sorted()
                .toList();
        winningCardField.setItems(deckCardNames);

        winnersCard.add(finishTypeGroup, winningCardField);

        // Cards Played — one IntegerField per unique card name referenced in bonus conditions
        var bonusConditions =
            campaignEncounterService.getCurrentChoiceBonusConditions(activeCampaign.getState());
        var cardNames = new LinkedHashSet<String>();
        for (var cond : bonusConditions) {
          if (cond.getCardGroups() != null) {
            for (var group : cond.getCardGroups()) {
              if (group.getAnyOf() != null) {
                cardNames.addAll(group.getAnyOf());
              }
            }
          }
        }
        if (!cardNames.isEmpty()) {
          var cardsLayout = new VerticalLayout();
          cardsLayout.setPadding(false);
          cardsLayout.setSpacing(false);
          cardsLayout.add(new Span("Cards Played"));
          for (String cardName : cardNames) {
            var cf = new IntegerField(cardName);
            cf.setValue(0);
            cf.setMin(0);
            cf.setStepButtonsVisible(true);
            cf.setWidthFull();
            cardPlayedFields.put(cardName, cf);
            cardsLayout.add(cf);
          }
          winnersCard.add(cardsLayout);
        }
      }
    }

    winnersCard.add(saveWinnersButton);
    winnersCard.setVisible(canSubmitResult);
    sideCol.add(winnersCard);

    mainContent.add(sideCol);
    add(mainContent);

    // Narration Section — sits below wrestler cards in the left column
    narrationCard = new DashboardCard(isPromo ? "Promo Narration" : "Match Narration");
    narrationCard.getStyle().set("width", "100%");
    VerticalLayout narrationContent = new VerticalLayout();
    narrationContent.setPadding(false);

    String feedbackLabel;
    String feedbackPlaceholder;
    if (isBookerOrAdmin) {
      feedbackLabel = isPromo ? "Promo Notes" : "Generation Feedback";
      feedbackPlaceholder =
          isPromo
              ? "Provide bullet points or a general idea of the promo content..."
              : "Provide specific details about the match (key spots, ringside actions, etc.) to"
                  + " guide the AI...";
    } else {
      feedbackLabel = isPromo ? "Promo Notes" : "Match Notes";
      feedbackPlaceholder =
          isPromo
              ? "Describe what happened in the promo..."
              : "Describe what happened in the match (key spots, outcome details, etc.)...";
    }
    List<WrestlerDTO> participantDTOs =
        segment.getWrestlers().stream()
            .flatMap(w -> wrestlerService.findByIdWithDecks(w.getId()).stream())
            .map(WrestlerDTO::new)
            .collect(Collectors.toList());
    List<Npc> segmentNpcs =
        segment.getReferee() != null ? List.of(segment.getReferee()) : List.of();
    feedbackArea = new GenerationFeedbackEditor(feedbackLabel, participantDTOs, segmentNpcs);
    feedbackArea.setWidthFull();
    feedbackArea.setPlaceholder(feedbackPlaceholder);
    feedbackArea.setValue(segment.getNotes() == null ? "" : segment.getNotes());
    feedbackArea.setId("feedback-area");

    HorizontalLayout narrationButtons = new HorizontalLayout();
    narrationButtons.setWidthFull();

    String generateLabel = isPromo ? "Auto-Generate Promo (AI)" : "Generate Match Narration (AI)";
    aiGenerateButton = new Button(generateLabel, event -> generateAiNarration());
    aiGenerateButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    aiGenerateButton.setId("ai-generate-narration-button");

    Button saveButton =
        new Button(isPromo ? "Save Transcript" : "Save Narration", event -> saveNarration());
    saveButton.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
    saveButton.setId("save-narration-button");
    // Players read the generated narration but cannot edit or save it
    saveButton.setVisible(isBookerOrAdmin);
    narrationArea.setReadOnly(isPlayerOnly);

    commentaryComponent = new CommentaryComponent();
    updateCommentaryDisplay();

    boolean isCampaignMatch = false;
    if (playerWrestler != null) {
      var campaignOpt = campaignRepository.findActiveByWrestler(playerWrestler);
      if (campaignOpt.isPresent()) {
        var campaign = campaignOpt.get();
        if (campaign.getState() != null
            && campaign.getState().getCurrentMatch() != null
            && campaign.getState().getCurrentMatch().getId().equals(segment.getId())) {
          isCampaignMatch = true;
        }
      }
    }

    boolean isLeagueMatch = false;
    if (playerWrestler != null) {
      Optional<MatchFulfillment> fulfillment = matchFulfillmentRepository.findBySegment(segment);
      if (fulfillment.isPresent() && segment.getWrestlers().contains(playerWrestler)) {
        isLeagueMatch = true;
      }
    }

    boolean showGenerateButton =
        securityUtils.isBooker() || securityUtils.isAdmin() || isCampaignMatch || isLeagueMatch;

    if (showGenerateButton) {
      narrationButtons.add(aiGenerateButton);
    }

    Wrestler roleplayWrestler = playerWrestler;
    if (roleplayWrestler == null && currentAccountId != null) {
      roleplayWrestler =
          segment.getWrestlers().stream()
              .filter(w ->
                  w != null
                      && w.getAccount() != null
                      && w.getAccount().getId().equals(currentAccountId))
              .findFirst()
              .orElse(null);
    }

    final Wrestler finalPlayerWrestler = roleplayWrestler;
    boolean isPlayerParticipant = finalPlayerWrestler != null;

    if (isPromo && isPlayerParticipant) {
      // 1. Full Smart Promo (Hooks/Choices)
      Button hooksBtn =
          new Button(
              "Use Smart Promo (Hooks)",
              e -> {
                Wrestler opponent =
                    segment.getWrestlers().stream()
                        .filter(w -> w != null && !w.getId().equals(finalPlayerWrestler.getId()))
                        .findFirst()
                        .orElse(null);

                String route = "campaign/promo";
                if (opponent != null) {
                  route += "/" + opponent.getId();
                }

                Map<String, List<String>> params = new HashMap<>();
                params.put("playerWrestler", List.of(finalPlayerWrestler.getId().toString()));
                params.put("segment", List.of(segment.getId().toString()));

                UI.getCurrent().navigate(route, new QueryParameters(params));
              });
      hooksBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
      hooksBtn.setId("go-smart-promo-hooks-button");
      hooksBtn.setTooltipText(
          "Switch to the choice-based Smart Promo system. Story progression only in Campaigns.");
      narrationButtons.add(hooksBtn);

      // 2. Interactive Chat (Free-form)
      Button interactiveBtn =
          new Button(
              "Start Interactive Chat",
              e -> {
                narrationCard.setVisible(false);
                showInteractivePromoInterface(finalPlayerWrestler);
              });
      interactiveBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
      interactiveBtn.setId("go-interactive-promo-button");
      interactiveBtn.setTooltipText("Switch to real-time chat with AI opponent.");
      narrationButtons.add(interactiveBtn);
    }

    if (entranceAnnouncerService.isAvailable()) {
      ttsNarrationButton = new Button(VaadinIcon.PLAY.create());
      ttsNarrationButton.setTooltipText("Read narration aloud");
      ttsNarrationButton.setId("tts-narration-button");
      ttsNarrationButton.setVisible(!narrationArea.getValue().isBlank());
      ttsNarrationButton.addClickListener(e -> toggleNarrationTts());
      narrationArea.addValueChangeListener(e -> {
        if (ttsNarrationButton != null) {
          ttsNarrationButton.setVisible(!e.getValue().isBlank());
        }
      });
      narrationButtons.add(ttsNarrationButton);
    }

    narrationButtons.add(saveButton);

    // Show the feedback/notes area if: BOOKER/ADMIN (generation feedback), or participating player
    // (match notes submitted with their result). Hide for viewer-only accounts.
    boolean showFeedbackArea = isBookerOrAdmin || isParticipatingPlayer;
    if (showFeedbackArea) {
      narrationContent.add(feedbackArea);
    }
    narrationContent.add(commentaryComponent, narrationArea, narrationButtons);

    narrationCard.add(narrationContent);
    leftCol.add(narrationCard);
  }

  private void updateCommentaryDisplay() {
    String narration = segment.getNarration();
    if (narration != null && !narration.isBlank()) {
      Map<String, String> alignments = new HashMap<>();
      CommentaryTeam team = segment.getShow().getCommentaryTeam();
      if (team != null) {
        team.getCommentators()
            .forEach(c -> {
              if (c.getNpc().getAlignment() != null) {
                alignments.put(c.getNpc().getName(), c.getNpc().getAlignment().name());
              }
            });
      }
      commentaryComponent.setCommentary(narrationParserService.parse(narration), alignments);
      commentaryComponent.setVisible(true);
    } else {
      commentaryComponent.setVisible(false);
    }
  }

  private void generateAiNarration() {
    if (narrationServiceFactory.getAvailableServicesInPriorityOrder().isEmpty()) {
      viewContext.showAiSetupNotification("No AI providers are currently enabled or reachable.");
      return;
    }

    log.info("Generating AI narration for segment: {}", segment.getId());
    Notification.show("Connecting to Story Director...")
        .addThemeVariants(NotificationVariant.LUMO_CONTRAST);

    try {
      SegmentNarrationContext context = new SegmentNarrationContext();
      context.setUniverseId(universeContextService.getCurrentUniverseId());

      SegmentTypeContext typeContext = new SegmentTypeContext();
      typeContext.setSegmentType(segment.getSegmentType().getName());
      typeContext.setRules(segment.getSegmentRules().stream().map(SegmentRule::getName).toList());
      context.setSegmentType(typeContext);

      List<String> passiveEffectNotes = new ArrayList<>();
      context.setWrestlers(
          segment.getParticipants().stream()
              .map(p -> {
                WrestlerContext wc = new WrestlerContext();
                Wrestler w =
                    wrestlerService
                        .findByIdWithDetails(p.getWrestler().getId())
                        .orElse(p.getWrestler());
                wc.setName(w.getName());
                wc.setDescription(w.getDescription());
                wc.setHailingFrom(w.getHeritageTag());
                // Resolved stats already include passive title effects, in any match type.
                StartingStats stats = startingStatsService.resolve(w);
                wc.setHealth(stats.getHealth());
                wc.setStamina(stats.getStamina());
                wc.setMomentum(stats.getMomentum());
                wc.setHandSize(stats.getHandSize());
                passiveEffectNotes.addAll(stats.getNotes());
                wc.setActiveStatuses(
                    w.getStatuses().stream()
                        .map(status ->
                            (status.getLevel() == 1
                                    ? status.getStatusCard().getLevel1Name()
                                    : status.getStatusCard().getLevel2Name())
                                + " (Level "
                                + status.getLevel()
                                + ")")
                        .toList());
                // Ability reminders so the narration can reference signature abilities.
                wc.setAbilities(
                    wrestlerAbilityRepository.findByWrestlerId(w.getId()).stream()
                        .filter(WrestlerAbility::isDefault)
                        .map(a -> {
                          String trigger = abilityReminderTextService.triggerText(a);
                          return a.getName()
                              + (trigger.isBlank() ? "" : " (" + trigger + ")")
                              + (a.getDescription() == null ? "" : ": " + a.getDescription());
                        })
                        .toList());
                if (w.getAlignment() != null) {
                  wc.setAlignment(w.getAlignment().getAlignmentType().name());
                }

                // Briefcase holder context (ATW-brrz): narration introduces a holder like a
                // champion.
                wc.setHeldBriefcase(titleOpportunityService.heldBriefcaseContextOf(w.getId()));
                // Trophy honors: past tournament wins the narrator can reference.
                wc.setTrophyHonors(trophyReignService.trophyHonorsOf(w.getId()));

                // Set manager/supporter context
                Object supporter = ringsideActionService.getBestSupporter(segment, w);
                if (supporter != null) {
                  if (supporter instanceof Npc n) {
                    wc.setManagerName(n.getName());
                  } else if (supporter instanceof Wrestler other) {
                    wc.setManagerName(other.getName());
                  }
                }

                return wc;
              })
              .toList());

      context.setDeterminedOutcome(
          segment.getWinners().stream().map(Wrestler::getName).collect(Collectors.joining(", ")));

      // Only narratively relevant NPCs: the assigned referee and any NPC supporters
      // (managers) resolved for the participants. Commentators ride in the dedicated
      // 'commentators' field and everyone else is roster noise (ATW-2ax7).
      LinkedHashMap<String, NPCContext> relevantNpcs = new LinkedHashMap<>();
      if (segment.getReferee() != null) {
        NPCContext nc = new NPCContext();
        nc.setName(segment.getReferee().getName());
        nc.setDescription(segment.getReferee().getDescription());
        nc.setRole(segment.getReferee().getNpcType());
        relevantNpcs.put(segment.getReferee().getName(), nc);
      }
      for (WrestlerContext wc : context.getWrestlers()) {
        if (wc.getManagerName() == null) {
          continue;
        }
        npcService
            .getByName(wc.getManagerName())
            .filter(n -> !relevantNpcs.containsKey(n.getName()))
            .ifPresent(npc -> {
              NPCContext nc = new NPCContext();
              nc.setName(npc.getName());
              nc.setDescription(npc.getDescription());
              nc.setRole(npc.getNpcType());
              relevantNpcs.put(npc.getName(), nc);
            });
      }
      context.setNpcs(List.copyOf(relevantNpcs.values()));

      // Commentary Team Context
      CommentaryTeam team = segment.getShow().getCommentaryTeam();
      if (team == null) {
        // Default to All-Time Broadcast Team if not set
        team =
            commentaryTeamRepository.findAll().stream()
                .filter(t -> "All-Time Broadcast Team".equalsIgnoreCase(t.getName()))
                .findFirst()
                .orElse(null);
      }

      if (team != null) {
        context.setCommentators(
            team.getCommentators().stream()
                .map(c -> {
                  CommentatorContext cc = new CommentatorContext();
                  cc.setName(c.getNpc().getName());
                  cc.setGender(
                      c.getNpc().getGender() != null ? c.getNpc().getGender().name() : null);
                  cc.setAlignment(
                      c.getNpc().getAlignment() != null ? c.getNpc().getAlignment().name() : null);
                  cc.setStyle(c.getStyle());
                  cc.setCatchphrase(c.getCatchphrase());
                  cc.setPersonaDescription(c.getPersonaDescription());
                  cc.setDescription(c.getNpc().getDescription());
                  return cc;
                })
                .toList());
      }

      // Venue Context — re-fetch arena with lazy collections initialized to avoid
      // LazyInitializationException outside the Hibernate session
      if (segment.getShow().getArena() != null && arenaService != null) {
        Arena arena =
            arenaService
                .findByIdWithTraits(segment.getShow().getArena().getId())
                .orElse(segment.getShow().getArena());
        VenueContext vc = new VenueContext();
        vc.setName(arena.getName());
        vc.setDescription(arena.getDescription());
        vc.setCapacity(arena.getCapacity());
        vc.setAlignmentBias(arena.getAlignmentBias().getDisplayName());
        vc.setEnvironmentalTraits(List.copyOf(arena.getEnvironmentalTraits()));
        vc.setImageUrl(arena.getImageUrl());
        vc.setAtmosphere("Electric and historic - where legends are made");
        vc.setSignificance("A key venue in the All Time Wrestling circuit.");

        if (arena.getLocation() != null) {
          Location location = arena.getLocation();
          vc.setLocation(location.getName());
          vc.setCulturalTags(List.copyOf(location.getCulturalTags()));
        }
        context.setVenue(vc);
      }

      String feedback = feedbackArea.getValue();
      String segmentType = segment.getSegmentType().getName();
      boolean isPromo = WellKnownSegmentType.PROMO.matches(segment.getSegmentType());

      String instructions =
          "Narrate a compelling "
              + (isPromo ? "wrestling promo transcript" : "wrestling match")
              + " based on the provided wrestlers and rules. "
              + (isPromo
                  ? "The transcript should focus on the dialogue and character work of the"
                      + " wrestlers involved, with occasional descriptive flair. Include some"
                      + " reactions from the commentary team to ground it in the broadcast. "
                  : "The match should be narrated as a conversation between the commentary team"
                      + " members provided in the context. ")
              + "Each commentator has a distinct persona (Alignment, Style, Catchphrase) that MUST"
              + " be respected. Ensure the narration flows as dynamic dialogue, capturing their"
              + " different perspectives. IMPORTANT: The characters physically acting in this match"
              + " are exclusively the wrestlers, commentators and NPCs provided in the context. Do"
              + " NOT invent new characters, announcers, or managers. If user feedback names other"
              + " wrestlers from the All Time Wrestling roster (e.g. a run-in or a rescue), they"
              + " may be mentioned and perform those described actions, but no one else may act"
              + " or speak.";

      if (feedback != null && !feedback.isBlank()) {
        // "User Feedback: " is the marker the narration prompt builder elevates as mandatory
        // story requirements (see AbstractSegmentNarrationService.buildSegmentNarrationPrompt).
        instructions += "\n\nUser Feedback: " + feedback;
      }

      if (segment.getNarration() != null && !segment.getNarration().isBlank()) {
        instructions +=
            "\n\nExisting Description/Story Beats (MUST be expanded and followed):\n"
                + segment.getNarration();
      }

      if (segment.getReferee() != null) {
        instructions +=
            "\n\nThe assigned referee for this match is: " + segment.getReferee().getName() + ".";
      }

      context.setInstructions(instructions);

      // Passive effects (titles etc.) were folded into each wrestler's stats above; surface why.
      if (!passiveEffectNotes.isEmpty()) {
        context.setInstructions(
            (context.getInstructions() + "\n\n" + String.join("\n\n", passiveEffectNotes)).trim());
      }

      // Campaign Context
      Wrestler playerWrestler =
          securityUtils.getAuthenticatedUser().map(CustomUserDetails::getWrestler).orElse(null);
      if (playerWrestler != null) {
        campaignRepository
            .findActiveByWrestler(playerWrestler)
            .ifPresent(campaign -> {
              CampaignState state = campaign.getState();
              if (state != null) {
                CampaignContext cc = new CampaignContext();
                try {
                  cc.setChapter(Integer.parseInt(state.getCurrentChapterId()));
                } catch (NumberFormatException e) {
                  cc.setChapter(0);
                }
                cc.setAlignmentType(
                    playerWrestler.getAlignment() != null
                        ? playerWrestler.getAlignment().getAlignmentType().name()
                        : "NEUTRAL");
                cc.setAlignmentLevel(
                    playerWrestler.getAlignment() != null
                        ? playerWrestler.getAlignment().getLevel()
                        : 0);
                cc.setCurrentRival(state.getRival() != null ? state.getRival().getName() : null);
                cc.setActiveInjuries(
                    playerWrestler
                        .getDefaultState()
                        .map(WrestlerState::getActiveInjuries)
                        .orElseGet(Collections::emptyList)
                        .stream()
                        .map(Injury::getName)
                        .toList());

                context.setCampaignContext(cc);
              }
            });
      }

      UI ui = UI.getCurrent();
      aiGenerateButton.setEnabled(false);
      narrationServiceFactory
          .getBestAvailableService()
          .narrateSegmentAsync(context)
          .thenAccept(generated -> {
            if (generated != null && !generated.isEmpty()) {
              ui.access(() -> {
                narrationArea.setValue(generated);
                segment.setNarration(generated);
                // The flag marks narration as final so the adjudication flow
                // never regenerates over it.
                segment.setNarrationGenerated(true);
                // Persist the feedback that drove this generation (ATW-mkvj) so it
                // survives regeneration and shows in segment notes.
                segment.setNotes(feedback);
                segmentService.updateSegment(segment);
                updateCommentaryDisplay();
                notificationService.showSuccess("Narration generated!");
                aiGenerateButton.setEnabled(true);
                ui.push();
              });
            } else {
              ui.access(() -> {
                aiGenerateButton.setEnabled(true);
                ui.push();
              });
            }
          })
          .exceptionally(ex -> {
            log.error("Failed to generate AI narration", ex);
            ui.access(() -> {
              notificationService.showAIServiceError(ex.getCause() != null ? ex.getCause() : ex);
              aiGenerateButton.setEnabled(true);
              ui.push();
            });
            return null;
          });
    } catch (Exception e) {
      log.error("Failed to build narration context", e);
      notificationService.showAIServiceError(e);
    }
  }

  private void onActivateTitleSkill(
      final Title title, final Wrestler playerWrestler, final Button skillBtn) {
    WrestlerContext wc = new WrestlerContext();
    wc.setName(playerWrestler.getName());
    var result = titleScriptService.activateTitleSkill(title, segment, wc);
    segment.setTitleSkillUsed(true);
    GeneralSecurityUtils.runAsAdmin(() -> segmentService.updateSegment(segment));
    skillBtn.setEnabled(false);
    skillBtn.setText("Title Skill Activated");
    if (result.weaponCardSetupNeeded()) {
      Notification n =
          Notification.show(
              "Title Skill: Draw the top card from the weapons deck and place it face-up in"
                  + " the display.");
      n.addThemeVariants(NotificationVariant.LUMO_CONTRAST);
      n.setDuration(0);
    } else {
      Notification.show("Title skill activated! Match rules updated.")
          .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }
  }

  private void playMatchBell() {
    getElement()
        .executeJs(
            "var a = new Audio('/audio/match/bell.mp3'); a.volume = 0.8;"
                + " a.play().catch(function(){});");
  }

  private void toggleNarrationTts() {
    if (narrationTtsActive) {
      getElement()
          .executeJs(
              "var self = this; if (self._narrationTts) { self._narrationTts.pause();"
                  + " self._narrationTts = null; }");
      narrationTtsActive = false;
      ttsNarrationButton.setIcon(VaadinIcon.PLAY.create());
      ttsNarrationButton.setTooltipText("Read narration aloud");
      return;
    }

    String narration = narrationArea.getValue();
    if (narration == null || narration.isBlank()) {
      return;
    }

    narrationTtsActive = true;
    ttsNarrationButton.setEnabled(false);
    ttsNarrationButton.setIcon(VaadinIcon.CLOCK.create());

    List<NarrationLineDTO> lines = narrationParserService.parse(narration);
    Map<String, String> voiceSnapshot = new HashMap<>(commentatorVoices);

    UI ui = UI.getCurrent();
    CompletableFuture.runAsync(
            () -> {
              List<byte[]> clips = new ArrayList<>();
              for (NarrationLineDTO line : lines) {
                String voice =
                    voiceSnapshot.getOrDefault(line.getCommentatorName().toLowerCase(), null);
                entranceAnnouncerService
                    .generateFromText(line.getContent(), voice)
                    .ifPresent(clips::add);
              }
              if (clips.isEmpty()) {
                ui.access(() -> {
                  narrationTtsActive = false;
                  ttsNarrationButton.setEnabled(true);
                  ttsNarrationButton.setIcon(VaadinIcon.PLAY.create());
                  ttsNarrationButton.setTooltipText("Read narration aloud");
                });
                return;
              }
              int totalLen = clips.stream().mapToInt(b -> b.length).sum();
              byte[] combined = new byte[totalLen];
              int pos = 0;
              for (byte[] clip : clips) {
                System.arraycopy(clip, 0, combined, pos, clip.length);
                pos += clip.length;
              }
              ui.access(() -> {
                StreamResource res =
                    new StreamResource(
                        "narration-audio.mp3", () -> new ByteArrayInputStream(combined));
                res.setContentType("audio/mpeg");
                URI audioUri =
                    VaadinSession.getCurrent()
                        .getResourceRegistry()
                        .registerResource(res)
                        .getResourceUri();
                getElement()
                    .executeJs(
                        "var self = this;"
                            + "if (self._narrationTts) { self._narrationTts.pause();"
                            + " self._narrationTts = null; }"
                            + "var a = new Audio($0); self._narrationTts = a;"
                            + "a.addEventListener('ended', function() {"
                            + " self._narrationTts = null; });"
                            + "a.play().catch(function(e){"
                            + " console.warn('narration tts:', e); });",
                        audioUri.toString());
                ttsNarrationButton.setEnabled(true);
                ttsNarrationButton.setIcon(VaadinIcon.CLOSE.create());
                ttsNarrationButton.setTooltipText("Stop narration");
              });
            })
        .exceptionally(ex -> {
          log.warn("Narration TTS generation failed", ex);
          ui.access(() -> {
            narrationTtsActive = false;
            ttsNarrationButton.setEnabled(true);
            ttsNarrationButton.setIcon(VaadinIcon.PLAY.create());
            ttsNarrationButton.setTooltipText("Read narration aloud");
          });
          return null;
        });
  }

  private void saveWinners() {
    playMatchBell();
    List<Wrestler> winners = new ArrayList<>(winnersComboBox.getValue());
    log.debug(
        "Adjudicating match {}: winners={}",
        segment.getId(),
        winners.stream().map(Wrestler::getName).toList());
    // Declared result first: DRAW/NO_CONTEST clear any winner flags.
    segment.declareResult(
        resultRadio.getValue() != null ? resultRadio.getValue() : SegmentResult.WINNERS);
    if (segment.getResult() == SegmentResult.WINNERS) {
      segment.setWinners(winners);
    }
    segment.setNotes(feedbackArea.getValue());

    // Persist final momentum values entered by the player/booker
    if (!momentumFields.isEmpty()) {
      for (SegmentParticipant p : segment.getParticipants()) {
        IntegerField field = momentumFields.get(p.getWrestler().getId());
        if (field != null) {
          p.setFinalMomentum(field.getValue());
        }
      }
    }

    // Persist final stamina values entered by the player/booker
    if (!staminaFields.isEmpty()) {
      for (SegmentParticipant p : segment.getParticipants()) {
        IntegerField field = staminaFields.get(p.getWrestler().getId());
        if (field != null) {
          p.setFinalStamina(field.getValue());
        }
      }
    }

    // Persist final health values for player-controlled wrestlers (non-promo only)
    if (!healthFields.isEmpty()) {
      for (SegmentParticipant p : segment.getParticipants()) {
        IntegerField field = healthFields.get(p.getWrestler().getId());
        if (field != null) {
          p.setFinalHealth(field.getValue());
        }
      }
    }

    // Briefcase run-in trigger (ATW-qsm9): a participant reaching HALF their starting HP in a
    // title match offers the cash-in — the tabletop moment, mirrored in the app. Runs after the
    // health capture so bookRunIn sees it; returns early (the run-in replaces adjudication of
    // this match — the FFA cash-in segment books and adjudicates on its own).
    if (maybeOfferBriefcaseRunIn()) {
      return;
    }
    adjudicateSavedWinners();
  }

  /** Continues the original match after no run-in was requested or the booker declined one. */
  private void adjudicateSavedWinners() {
    List<Wrestler> winners = new ArrayList<>(segment.getWinners());
    // Persist bonus match data (finish type, winning card) for bonus VP evaluation
    if (finishTypeGroup != null || winningCardField != null) {
      String ft = finishTypeGroup != null ? finishTypeGroup.getValue() : null;
      String wc = winningCardField != null ? winningCardField.getValue() : null;
      for (SegmentParticipant p : segment.getParticipants()) {
        if (p.getWrestler() != null && p.getWrestler().getAccount() != null) {
          p.setFinishType(ft);
          p.setWinningCardName(wc);
          if (!cardPlayedFields.isEmpty()) {
            Map<String, Integer> played = new HashMap<>();
            cardPlayedFields.forEach((cardName, f) -> {
              if (f.getValue() != null && f.getValue() > 0) {
                played.put(cardName, f.getValue());
              }
            });
            p.setCardsPlayed(played);
          }
        }
      }
    }

    try {
      // runAsAdmin mirrors the pattern used for referee assignment (line ~252): PLAYER-role users
      // cannot call updateSegment directly because canUserUpdateSegment requires wrestler.account
      // to be set, which roster wrestlers (used in campaign mode) don't have.
      GeneralSecurityUtils.runAsAdmin(() -> segmentService.updateSegment(segment));

      // Check for league match reporting first
      Optional<MatchFulfillment> fulfillmentOpt = matchFulfillmentRepository.findBySegment(segment);
      if (fulfillmentOpt.isPresent()
          && securityUtils.isPlayer()
          && !securityUtils.isAdmin()
          && !securityUtils.isBooker()) {
        securityUtils
            .getAuthenticatedUser()
            .ifPresent(userDetails -> {
              matchFulfillmentService.submitResult(
                  fulfillmentOpt.get(),
                  winners.isEmpty() ? null : winners.getFirst(),
                  userDetails.getAccount());
              Notification.show("Match result reported to league commissioner.")
                  .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
              UI.getCurrent().navigate("player");
            });
        return;
      }

      // Check if this is a campaign match for any participant
      boolean isCampaignMatch = false;
      for (Wrestler w : segment.getWrestlers()) {
        if (w == null) {
          continue;
        }
        var campaignOpt = campaignRepository.findActiveByWrestler(w);
        if (campaignOpt.isPresent()) {
          var campaign = campaignOpt.get();
          Long currentMatchId =
              campaign.getState().getCurrentMatch() != null
                  ? campaign.getState().getCurrentMatch().getId()
                  : null;
          log.warn(
              "Campaign check for wrestler {}: campaignId={}, currentMatchId={}, segmentId={},"
                  + " phase={}",
              w.getName(),
              campaign.getId(),
              currentMatchId,
              segment.getId(),
              campaign.getState().getCurrentPhase());
          // Match by ID when currentMatch is set, or by MATCH phase when it isn't (can happen
          // if the state was saved before the currentMatch FK was flushed in a prior session).
          boolean isThisMatchTheCampaignMatch =
              (currentMatchId != null && currentMatchId.equals(segment.getId()))
                  || (currentMatchId == null
                      && CampaignPhase.MATCH == campaign.getState().getCurrentPhase());
          if (isThisMatchTheCampaignMatch) {
            log.debug("Updating campaign {} for wrestler {}", campaign.getId(), w.getName());
            boolean won = winners.contains(w);
            campaignService.processMatchResult(campaign, won);
            isCampaignMatch = true;
          }
        } else {
          log.warn("No active campaign found for wrestler {}", w.getName());
        }
      }

      if (isCampaignMatch) {
        // For campaign matches, processMatchResult handles rewards.
        // We set status to ADJUDICATED to mark it done.
        segment.setAdjudicationStatus(AdjudicationStatus.ADJUDICATED);
        GeneralSecurityUtils.runAsAdmin(() -> segmentService.updateSegment(segment));
        playMatchBell();
        Notification n = Notification.show("Match adjudicated & Campaign Progress Updated!");
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        UI.getCurrent().navigate("campaign");
      } else if (securityUtils.isBooker() || securityUtils.isAdmin()) {
        // For standard matches, perform full adjudication (Booker/Admin only)
        segmentAdjudicationService.adjudicateMatch(segment.getId());
        segment.setAdjudicationStatus(AdjudicationStatus.ADJUDICATED);
        segmentService.updateSegment(segment);
        playMatchBell();
        Notification.show("Match adjudicated successfully!")
            .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        UI.getCurrent().navigate("show-list");
      } else {
        // For players editing a match (e.g. proposed result), just save.
        playMatchBell();
        Notification.show("Match results saved.")
            .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
      }

    } catch (Exception e) {
      log.error("Failed to adjudicate segment", e);
      Notification.show("Failed to adjudicate match: " + e.getMessage())
          .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
  }

  /**
   * Offers an eligible briefcase holder a mid-match interruption when the health signal permits.
   * Declining resumes ordinary adjudication; accepting replaces the interrupted outcome with a
   * three-team free-for-all whose own adjudication decides the title.
   *
   * @return true when the dialog was opened and the caller must wait for an explicit choice
   */
  private boolean maybeOfferBriefcaseRunIn() {
    if (!securityUtils.isBooker() && !securityUtils.isAdmin()) {
      return false;
    }
    if (!Boolean.TRUE.equals(segment.getIsTitleSegment())
        || segment.getTitles() == null
        || segment.getTitles().size() != 1
        || segment.getShow() == null) {
      return false;
    }
    // Trigger: a wrestler at/below half their starting health in this encounter. Health is
    // recorded only for player-controlled wrestlers, so an NPC-only match carries no signal at
    // all — absence of health data means the half-HP condition is untestable, not unmet. A
    // title match with a held briefcase therefore still gets the offer; the booker decides.
    boolean anyHealthRecorded =
        segment.getParticipants().stream().anyMatch(p -> p.getFinalHealth() != null);
    boolean halfHpReached =
        segment.getParticipants().stream()
            .anyMatch(p -> {
              if (p.getWrestler() == null || p.getFinalHealth() == null) {
                return false;
              }
              int startingHealth = startingStatsService.resolve(p.getWrestler()).getHealth();
              return startingHealth > 0 && p.getFinalHealth() * 2 <= startingHealth;
            });
    if (!halfHpReached && anyHealthRecorded) {
      return false;
    }
    Title title = segment.getTitles().iterator().next();
    // Use the same holder/title compatibility rules as booking. Reigning-champion and
    // interrupted-match validation still run inside bookRunIn. The holder is read after the
    // service transaction closes, so the holder-fetching variant is required: the plain list
    // leaves the wrestler as an uninitialized lazy proxy.
    var gameDate = viewContext.getGameClock().gameToday();
    Optional<TitleOpportunity> candidate =
        titleOpportunityService.findHeldWithHolder().stream()
            .filter(opp -> {
              try {
                opp.validateChallengeEligibility(title, gameDate);
                return true;
              } catch (IllegalStateException e) {
                return false;
              }
            })
            .findFirst();
    if (candidate.isEmpty()) {
      return false;
    }
    TitleOpportunity opportunity = candidate.get();
    Wrestler holder = opportunity.getWrestler();
    ConfirmDialog dialog = new ConfirmDialog();
    dialog.setHeader("Briefcase run-in?");
    if (anyHealthRecorded) {
      dialog.setText(
          holder.getName()
              + " holds "
              + opportunity.getName()
              + ". A wrestler in this match just hit half their starting HP — did "
              + holder.getName()
              + " storm the ring and cash in mid-match?");
    } else {
      dialog.setText(
          holder.getName()
              + " holds "
              + opportunity.getName()
              + " on the line in this match — did "
              + holder.getName()
              + " storm the ring and cash in mid-match?");
    }
    dialog.setConfirmText("Cash in mid-match");
    dialog.setCancelText("No run-in");
    dialog.setCancelable(true);
    dialog.setCloseOnEsc(false);
    dialog.addCancelListener(event -> adjudicateSavedWinners());
    dialog.addConfirmListener(event -> {
      try {
        Segment runIn =
            GeneralSecurityUtils.runAsAdmin(() ->
                titleOpportunityService.bookRunIn(
                    opportunity.getId(), title.getId(), segment.getShow().getId(), segment));
        // Booking atomically closes the interrupted match as no contest and creates its
        // replacement, leaving the title to the free-for-all's adjudication.
        Notification.show(
                "Run-in cash-in booked: "
                    + runIn.getSegmentType().getName()
                    + " — adjudicate it to decide the title.")
            .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        if (runIn.getId() != null) {
          UI.getCurrent().navigate("match/" + runIn.getId());
        }
      } catch (Exception e) {
        log.error("Run-in cash-in booking failed for segment {}", segment.getId(), e);
        Notification failure = new Notification();
        failure.add(
            new Span(
                "Run-in failed: "
                    + e.getMessage()
                    + ". Retry the cash-in or adjudicate the original match without a run-in."));
        Button adjudicateOriginal =
            new Button(
                "No run-in — adjudicate original",
                click -> {
                  failure.close();
                  adjudicateSavedWinners();
                });
        adjudicateOriginal.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        failure.add(adjudicateOriginal);
        failure.addThemeVariants(NotificationVariant.LUMO_ERROR);
        failure.setDuration(0);
        failure.open();
      }
    });
    dialog.open();
    return true;
  }

  private void saveNarration() {
    segment.setNarration(narrationArea.getValue());
    segment.setNotes(feedbackArea.getValue());
    // Hand-typed narration is final too — adjudication must not overwrite it.
    segment.setNarrationGenerated(true);
    segmentService.updateSegment(segment);
    updateCommentaryDisplay();
    Notification.show("Narration saved!");
  }

  /**
   * Appends an ability usage line to the match notes so it flows into the AI narration and, from
   * there, the match summary. Advisory bookkeeping only — nothing is enforced.
   */
  private void logAbilityUsage(final String wrestlerName, final WrestlerAbility ability) {
    if (feedbackArea == null) {
      return;
    }
    String line = abilityReminderTextService.usageNoteLine(ability, wrestlerName);
    String current = feedbackArea.getValue();
    feedbackArea.setValue(current == null || current.isBlank() ? line : current + "\n" + line);
    Notification.show("Logged: " + ability.getName());
  }
}
