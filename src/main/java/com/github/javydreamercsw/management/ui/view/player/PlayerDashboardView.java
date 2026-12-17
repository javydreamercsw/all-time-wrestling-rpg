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
package com.github.javydreamercsw.management.ui.view.player;

import static com.github.javydreamercsw.base.domain.account.RoleName.ADMIN_ROLE;
import static com.github.javydreamercsw.base.domain.account.RoleName.BOOKER_ROLE;
import static com.github.javydreamercsw.base.domain.account.RoleName.PLAYER_ROLE;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.Achievement;
import com.github.javydreamercsw.base.domain.account.AchievementRepository;
import com.github.javydreamercsw.base.domain.wrestler.WrestlerStats;
import com.github.javydreamercsw.base.security.CustomUserDetails;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.base.ui.component.ViewToolbar;
import com.github.javydreamercsw.management.domain.AdjudicationStatus;
import com.github.javydreamercsw.management.domain.campaign.Campaign;
import com.github.javydreamercsw.management.domain.campaign.CampaignPhase;
import com.github.javydreamercsw.management.domain.campaign.CampaignState;
import com.github.javydreamercsw.management.domain.inbox.InboxItem;
import com.github.javydreamercsw.management.domain.injury.Injury;
import com.github.javydreamercsw.management.domain.rivalry.Rivalry;
import com.github.javydreamercsw.management.domain.season.Season;
import com.github.javydreamercsw.management.domain.season.SeasonRepository;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.service.AccountService;
import com.github.javydreamercsw.management.service.campaign.CampaignService;
import com.github.javydreamercsw.management.service.inbox.InboxService;
import com.github.javydreamercsw.management.service.news.NewsService;
import com.github.javydreamercsw.management.service.rivalry.RivalryService;
import com.github.javydreamercsw.management.service.season.SeasonStatsService;
import com.github.javydreamercsw.management.service.segment.SegmentService;
import com.github.javydreamercsw.management.service.title.TitleOpportunityService;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.wrestler.StartingStatsService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerFacade;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerStatsService;
import com.github.javydreamercsw.management.ui.component.BriefcaseCashInDialog;
import com.github.javydreamercsw.management.ui.component.SeasonSummaryComponent;
import com.github.javydreamercsw.management.ui.component.news.NewsTickerComponent;
import com.github.javydreamercsw.management.ui.view.MainLayout;
import com.github.javydreamercsw.management.ui.view.campaign.CampaignDashboardView;
import com.github.javydreamercsw.management.ui.view.match.MatchView;
import com.github.javydreamercsw.management.ui.view.wrestler.WrestlerProfileView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParameters;
import com.vaadin.flow.theme.lumo.LumoUtility;
import jakarta.annotation.security.RolesAllowed;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.NonNull;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.transaction.support.TransactionTemplate;

@Route(value = "player", layout = MainLayout.class)
@PageTitle("Player Dashboard | ATW RPG")
@RolesAllowed({ADMIN_ROLE, BOOKER_ROLE, PLAYER_ROLE})
public class PlayerDashboardView extends VerticalLayout {

  private final WrestlerService wrestlerService;
  private final WrestlerStatsService wrestlerStatsService;
  private final RivalryService rivalryService;
  private final InboxService inboxService;
  private final SecurityUtils securityUtils;
  private final AccountService accountService;
  private final SegmentService segmentService;
  private final NewsService newsService;
  private final TransactionTemplate transactionTemplate;
  private final AchievementRepository achievementRepository;
  private final SeasonStatsService seasonStatsService;
  private final SeasonRepository seasonRepository;
  private final UniverseContextService universeContextService;
  private final CampaignService campaignService;
  private final TitleOpportunityService titleOpportunityService;
  private final TitleService titleService;
  private final StartingStatsService startingStatsService;

  private Wrestler playerWrestler;
  private WrestlerState playerState;
  private SeasonSummaryComponent seasonSummary;

  @Autowired
  public PlayerDashboardView(
      final WrestlerService wrestlerService,
      final WrestlerStatsService wrestlerStatsService,
      final RivalryService rivalryService,
      final InboxService inboxService,
      final SecurityUtils securityUtils,
      @Qualifier("managementAccountService") final AccountService accountService,
      final SegmentService segmentService,
      final NewsService newsService,
      final TransactionTemplate transactionTemplate,
      final AchievementRepository achievementRepository,
      final SeasonStatsService seasonStatsService,
      final SeasonRepository seasonRepository,
      final UniverseContextService universeContextService,
      final CampaignService campaignService,
      final TitleOpportunityService titleOpportunityService,
      final TitleService titleService,
      final WrestlerFacade wrestlerFacade) {
    this.wrestlerService = wrestlerService;
    this.wrestlerStatsService = wrestlerStatsService;
    this.rivalryService = rivalryService;
    this.inboxService = inboxService;
    this.securityUtils = securityUtils;
    this.accountService = accountService;
    this.segmentService = segmentService;
    this.newsService = newsService;
    this.transactionTemplate = transactionTemplate;
    this.achievementRepository = achievementRepository;
    this.seasonStatsService = seasonStatsService;
    this.seasonRepository = seasonRepository;
    this.universeContextService = universeContextService;
    this.campaignService = campaignService;
    this.titleOpportunityService = titleOpportunityService;
    this.titleService = titleService;
    this.startingStatsService = wrestlerFacade.getStartingStatsService();

    setHeightFull();
    setPadding(false);
    setSpacing(false);

    init();
  }

  private static void appendTitleBonus(final StringBuilder tooltip, final int delta) {
    if (delta != 0) {
      tooltip.append("\nTitle Effects: ").append(String.format("%+d", delta));
    }
  }

  private void init() {
    transactionTemplate.execute(status -> {
      Optional<CustomUserDetails> maybeUserDetails = securityUtils.getAuthenticatedUser();
      if (maybeUserDetails.isPresent()) {
        Account account = maybeUserDetails.get().getAccount();
        // Reload account to get latest activeWrestlerId and initialize collections
        account = accountService.get(account.getId()).orElse(account);
        Hibernate.initialize(account.getAchievements());

        List<Wrestler> owned = wrestlerService.findAllByAccount(account);
        Wrestler active = null;
        if (account.getActiveWrestlerId() != null) {
          active = wrestlerService.findById(account.getActiveWrestlerId()).orElse(null);
        }

        if (active == null && !owned.isEmpty()) {
          active = owned.get(0);
          accountService.setActiveWrestlerId(account.getId(), active.getId());
        }

        final Wrestler activeWrestler = active;
        removeAll();
        add(
            new ViewToolbar(
                "Player Dashboard", createWrestlerSwitcher(account, owned, activeWrestler)));

        if (active != null) {
          playerWrestler = wrestlerService.findByIdWithDetails(active.getId()).orElse(active);
          playerState =
              wrestlerService.getOrCreateState(
                  playerWrestler.getId(), universeContextService.getCurrentUniverseId());
          buildDashboard();
        } else {
          add(new H2("No wrestler assigned to your account."));
        }
      } else {
        add(new H2("You must be logged in to see this page."));
      }
      return null;
    });
  }

  private Component createWrestlerSwitcher(
      @NonNull Account account, @NonNull List<Wrestler> owned, final Wrestler active) {
    ComboBox<Wrestler> switcher = new ComboBox<>("Active Wrestler");
    switcher.setId("active-wrestler-switcher");
    switcher.setItems(owned);
    switcher.setItemLabelGenerator(Wrestler::getName);
    if (active != null) {
      switcher.setValue(active);
    }
    switcher.addValueChangeListener(event -> {
      if (event.getValue() != null
          && (playerWrestler == null || !event.getValue().equals(playerWrestler))) {
        accountService.setActiveWrestlerId(account.getId(), event.getValue().getId());
        // Refresh the view
        init();
      }
    });
    return switcher;
  }

  private void buildDashboard() {
    Component profileCard = createProfileCard();
    NewsTickerComponent newsTicker = new NewsTickerComponent(newsService);

    List<Season> wrestlerSeasons = seasonRepository.findByWrestler(playerWrestler);
    seasonSummary =
        new SeasonSummaryComponent(
            wrestlerSeasons,
            season ->
                seasonSummary.updateStats(
                    seasonStatsService.calculateStats(playerWrestler, season)));

    // Default to active season if available
    seasonRepository
        .findActiveSeason()
        .ifPresent(activeSeason -> {
          if (wrestlerSeasons.contains(activeSeason)) {
            seasonSummary.setSelectedSeason(activeSeason);
            seasonSummary.updateStats(
                seasonStatsService.calculateStats(playerWrestler, activeSeason));
          }
        });

    HorizontalLayout topLayout = new HorizontalLayout(profileCard, seasonSummary);
    topLayout.setWidthFull();
    topLayout.setFlexGrow(1, profileCard);
    topLayout.setFlexGrow(0, seasonSummary);
    topLayout.setAlignItems(FlexComponent.Alignment.STRETCH);
    topLayout.addClassNames(LumoUtility.FlexWrap.WRAP);

    Details profileSection = new Details("Wrestler Profile", topLayout);
    // Stays open — it is the identity anchor and holds the season summary and
    // effective-stats sections. The CTA band above is the primary entry point.
    profileSection.setOpened(true);
    profileSection.setWidthFull();

    Details newsSection = new Details("News", newsTicker);
    // Collapsed: news is ambient, not a task (audit: "two always-open panels
    // before any action").
    newsSection.setOpened(false);
    newsSection.setWidthFull();

    Component tabsComponent = createTabs();

    add(buildPrimaryAction(), profileSection, newsSection, tabsComponent);
    setFlexGrow(0, profileSection);
    setFlexGrow(0, newsSection);
    setFlexGrow(1, tabsComponent);
    getStyle().set("padding", "1em");
  }

  /**
   * The dashboard's primary call to action, above everything else: resuming a pending match wins;
   * otherwise surface the campaign dashboard when one is active. Nothing renders when there is no
   * pending work (audit: "no continue-match CTA").
   */
  private Component buildPrimaryAction() {
    HorizontalLayout band = new HorizontalLayout();
    band.setWidthFull();
    band.addClassNames(
        LumoUtility.FlexWrap.WRAP, LumoUtility.Gap.SMALL, LumoUtility.AlignItems.CENTER);
    band.setSpacing(true);

    campaignService
        .getCampaignForWrestler(playerWrestler)
        .map(Campaign::getState)
        .ifPresent(state -> {
          if (state.getCurrentPhase() == CampaignPhase.MATCH
              && state.getCurrentMatch() != null
              && state.getCurrentMatch().getAdjudicationStatus()
                  != AdjudicationStatus.ADJUDICATED) {
            Button continueMatch =
                new Button(
                    "Continue Match",
                    e ->
                        UI.getCurrent()
                            .navigate(
                                MatchView.class,
                                new RouteParameters(
                                    "matchId", String.valueOf(state.getCurrentMatch().getId()))));
            continueMatch.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
            continueMatch.setId("continue-match-cta");
            band.add(continueMatch);
          } else if (state.getCurrentPhase() != CampaignPhase.POST_MATCH) {
            Button toCampaign =
                new Button("Continue Campaign", e -> UI.getCurrent().navigate("campaign"));
            toCampaign.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            toCampaign.setId("continue-campaign-cta");
            band.add(toCampaign);
          }
        });

    // Held briefcase: surface the cash-in next to the campaign CTAs (ATW-3fhh). The server
    // authorizes the holder's player via @permissionService on cashIn.
    titleOpportunityService
        .findHeldByWrestler(playerWrestler.getId())
        .ifPresent(opportunity -> {
          Span badge = new Span("💼 " + opportunity.getName() + " — HELD");
          badge
              .getElement()
              .setAttribute(
                  "style",
                  "background:var(--lumo-primary-color-10pct);border-radius:var(--lumo-border-radius-m);padding:4px"
                      + " 10px;font-weight:600");
          Button cashIn =
              new Button(
                  "Cash In",
                  e ->
                      new BriefcaseCashInDialog(
                              opportunity, titleOpportunityService, titleService, null, this::init)
                          .open());
          cashIn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
          cashIn.setId("cash-in-cta");
          cashIn.setTooltipText(
              "Book a title match on the spot against the reigning champion of any active"
                  + " championship. The briefcase is spent whether the match is won or lost.");
          HorizontalLayout briefcaseAction = new HorizontalLayout(badge, cashIn);
          briefcaseAction.setAlignItems(FlexComponent.Alignment.CENTER);
          briefcaseAction.setSpacing(true);
          band.add(briefcaseAction);
        });

    return band;
  }

  private Component createProfileCard() {
    Avatar avatar = new Avatar(playerWrestler.getName());
    if (playerWrestler.getImageUrl() != null && !playerWrestler.getImageUrl().isEmpty()) {
      avatar.setImage(playerWrestler.getImageUrl());
    }
    avatar.setThemeName("xxlarge");
    avatar.setId("wrestler-image");

    H2 name = new H2(playerWrestler.getName());
    name.setId("wrestler-name");
    name.addClassNames(LumoUtility.FontSize.XLARGE, LumoUtility.Margin.Top.NONE);

    Span tierBadge = createBadge(playerState.getTier().getDisplayName(), "pill");
    tierBadge.setId("wrestler-tier");

    HorizontalLayout nameAndTier = new HorizontalLayout(name, tierBadge);
    nameAndTier.setAlignItems(FlexComponent.Alignment.BASELINE);
    nameAndTier.setSpacing(true);

    Optional<WrestlerStats> statsOpt =
        wrestlerStatsService.getWrestlerStats(
            playerWrestler.getId(), universeContextService.getCurrentUniverseId());
    HorizontalLayout statsLayout = new HorizontalLayout();
    if (statsOpt.isPresent()) {
      WrestlerStats stats = statsOpt.get();
      statsLayout.add(createStat("Wins", String.valueOf(stats.getWins()), "wrestler-wins"));
      statsLayout.add(createStat("Losses", String.valueOf(stats.getLosses()), "wrestler-losses"));
    }
    statsLayout.add(createStat("Bumps", String.valueOf(playerState.getBumps()), "wrestler-bumps"));
    statsLayout.setSpacing(true);

    Button profileButton =
        new Button(
            "View Full Profile",
            new Icon(VaadinIcon.ARROW_RIGHT),
            e ->
                getUI()
                    .ifPresent(ui ->
                        ui.navigate(
                            WrestlerProfileView.class,
                            new RouteParameters(
                                "wrestlerId", String.valueOf(playerWrestler.getId())))));
    profileButton.setIconAfterText(true);
    profileButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    profileButton.setId("view-full-profile-link");

    Button campaignButton =
        new Button(
            "Campaign Dashboard",
            new Icon(VaadinIcon.GAMEPAD),
            e -> getUI().ifPresent(ui -> ui.navigate(CampaignDashboardView.class)));
    campaignButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
    campaignButton.setId("view-campaign-dashboard-link");

    Div injuries = createInjuriesSummary();
    Component effectiveStats = createEffectiveStatsSection();

    // Career Legacy Info
    HorizontalLayout legacyLayout = new HorizontalLayout();
    legacyLayout.setAlignItems(FlexComponent.Alignment.CENTER);
    legacyLayout.setSpacing(true);

    Account account = playerWrestler.getAccount();

    Span legacyScoreLabel = new Span("Legacy: " + (account != null ? account.getLegacyScore() : 0));
    legacyScoreLabel.getElement().getThemeList().add("badge");
    legacyScoreLabel.getElement().getThemeList().add("contrast");
    Tooltip.forComponent(legacyScoreLabel)
        .setText("Total points earned through fans and achievements");

    Span prestigeLabel = new Span("Prestige: " + (account != null ? account.getPrestige() : 0));
    prestigeLabel.getElement().getThemeList().add("badge");
    Tooltip.forComponent(prestigeLabel).setText("Permanent XP earned from achievements");

    legacyLayout.add(legacyScoreLabel, prestigeLabel);

    HorizontalLayout badgesLayout = new HorizontalLayout();
    badgesLayout.setPadding(false);
    badgesLayout.setSpacing(true);
    (account != null ? account.getAchievements() : Collections.<Achievement>emptySet())
        .forEach(achievement -> {
          Icon badgeIcon = VaadinIcon.MEDAL.create();
          badgeIcon.getStyle().set("width", "16px");
          badgeIcon.getStyle().set("height", "16px");
          badgeIcon.setColor("var(--lumo-success-color)");
          Tooltip.forComponent(badgeIcon)
              .setText(achievement.getName() + ": " + achievement.getDescription());
          badgesLayout.add(badgeIcon);
        });

    VerticalLayout infoLayout =
        new VerticalLayout(
            nameAndTier,
            legacyLayout,
            badgesLayout,
            statsLayout,
            injuries,
            effectiveStats,
            profileButton,
            campaignButton);
    infoLayout.setPadding(false);
    infoLayout.setSpacing(false);
    infoLayout.getStyle().set("gap", "0.5em");

    HorizontalLayout card = new HorizontalLayout(avatar, infoLayout);
    card.addClassNames(
        LumoUtility.Background.BASE,
        LumoUtility.Padding.LARGE,
        LumoUtility.BorderRadius.LARGE,
        LumoUtility.BoxShadow.SMALL);
    card.setAlignItems(FlexComponent.Alignment.CENTER);
    card.setSpacing(true);
    return card;
  }

  private Component createStat(
      @NonNull final String label, @NonNull final String value, @NonNull final String id) {
    VerticalLayout stat = new VerticalLayout(new H4(label), new Span(value));
    stat.setPadding(false);
    stat.setSpacing(false);
    stat.setAlignItems(FlexComponent.Alignment.CENTER);
    stat.setId(id);
    return stat;
  }

  private Component createTabs() {
    Div pages = new Div();
    pages.setSizeFull();

    Grid<Segment> upcomingMatchesGrid = createUpcomingMatchesGrid();
    Grid<Rivalry> rivalriesGrid = createActiveRivalriesGrid();
    Grid<InboxItem> inboxGrid = createInboxGrid();
    Grid<Achievement> achievementsGrid = createAchievementsGrid();

    // Wrap each tab grid in the touch-scroll container so wide grids scroll on phones
    Div upcomingWrapper = new Div(upcomingMatchesGrid);
    upcomingWrapper.addClassName("grid-scroll-container");
    Div rivalriesWrapper = new Div(rivalriesGrid);
    rivalriesWrapper.addClassName("grid-scroll-container");
    Div inboxWrapper = new Div(inboxGrid);
    inboxWrapper.addClassName("grid-scroll-container");
    Div achievementsWrapper = new Div(achievementsGrid);
    achievementsWrapper.addClassName("grid-scroll-container");

    pages.add(upcomingWrapper, rivalriesWrapper, inboxWrapper, achievementsWrapper);
    rivalriesWrapper.setVisible(false);
    inboxWrapper.setVisible(false);
    achievementsWrapper.setVisible(false);

    Tab matchesTab = new Tab("Upcoming Matches");
    Tab rivalriesTab = new Tab("Rivalries");
    Tab inboxTab = new Tab("Inbox");
    Tab achievementsTab = new Tab("Achievements");

    Map<Tab, Component> tabsToPages =
        Map.of(
            matchesTab, upcomingWrapper,
            rivalriesTab, rivalriesWrapper,
            inboxTab, inboxWrapper,
            achievementsTab, achievementsWrapper);

    Set<Tab> loadedTabs = new HashSet<>();
    loadedTabs.add(matchesTab);

    Map<Tab, Runnable> tabLoaders =
        Map.of(
            rivalriesTab,
            () -> {
              if (playerWrestler != null) {
                rivalriesGrid.setItems(
                    rivalryService.getRivalriesForWrestler(playerWrestler.getId()));
              }
            },
            inboxTab,
            () -> {
              if (playerWrestler != null) {
                inboxGrid.setItems(inboxService.getInboxItemsForWrestler(playerWrestler, 10));
              }
            },
            achievementsTab,
            () -> achievementsGrid.setItems(achievementRepository.findAll()));

    Tabs tabs = new Tabs(matchesTab, rivalriesTab, achievementsTab, inboxTab);
    tabs.addSelectedChangeListener(event -> {
      tabsToPages.values().forEach(page -> page.setVisible(false));
      Tab selected = tabs.getSelectedTab();
      if (loadedTabs.add(selected)) {
        Runnable loader = tabLoaders.get(selected);
        if (loader != null) {
          loader.run();
        }
      }
      tabsToPages.get(selected).setVisible(true);
    });
    tabs.setOrientation(Tabs.Orientation.HORIZONTAL);
    tabs.setWidthFull();

    VerticalLayout layout = new VerticalLayout(tabs, pages);
    layout.setPadding(false);
    layout.setSpacing(false);
    layout.setAlignItems(FlexComponent.Alignment.STRETCH);
    layout.setSizeFull();
    layout.setFlexGrow(1, pages);
    return layout;
  }

  private Grid<Segment> createUpcomingMatchesGrid() {
    Grid<Segment> grid = new Grid<>();
    grid.setId("upcoming-matches-grid");

    grid.addColumn(segment -> segment.getShow().getName()).setHeader("Show");
    grid.addColumn(segment -> segment.getShow().getShowDate()).setHeader("Date");
    grid.addColumn(segment ->
            segment.getWrestlers().stream()
                .filter(w -> !w.equals(playerWrestler))
                .map(Wrestler::getName)
                .collect(Collectors.joining(", ")))
        .setHeader("Opponent(s)");
    grid.addColumn(segment -> segment.getSegmentType().getName()).setHeader("Match Type");
    grid.addComponentColumn(
            segment -> {
              Button button = new Button("Go to Match");
              button.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_TERTIARY);
              button.addClickListener(event ->
                  getUI()
                      .ifPresent(ui ->
                          ui.navigate(
                              MatchView.class,
                              new RouteParameters("matchId", String.valueOf(segment.getId())))));
              button.setId("go-to-match-" + segment.getId());
              return button;
            })
        .setHeader("Actions");

    if (playerWrestler != null) {
      grid.setItems(segmentService.getUpcomingSegmentsForWrestler(playerWrestler, 5));
    } else {
      grid.setItems(Collections.emptyList());
    }
    grid.setSizeFull();
    // 5 columns incl. button column; scrolls horizontally inside .grid-scroll-container
    grid.setMinWidth("640px");
    return grid;
  }

  private Grid<Rivalry> createActiveRivalriesGrid() {
    Grid<Rivalry> grid = new Grid<>();
    grid.setId("active-rivalries-grid");
    grid.addColumn(rivalry -> rivalry.getOpponent(playerWrestler).getName())
        .setHeader("Opponent")
        .setSortable(true);
    grid.addColumn(Rivalry::getHeat).setHeader("Heat").setSortable(true);
    grid.setSizeFull();
    return grid;
  }

  private Grid<InboxItem> createInboxGrid() {
    Grid<InboxItem> grid = new Grid<>();
    grid.setId("inbox-grid");
    grid.addColumn(InboxItem::getDescription).setHeader("Message");
    grid.addColumn(InboxItem::getEventTimestamp).setHeader("Date");
    grid.setSizeFull();
    return grid;
  }

  private Grid<Achievement> createAchievementsGrid() {
    Grid<Achievement> grid = new Grid<>();
    grid.setId("achievements-grid");

    grid.addComponentColumn(
            achievement -> {
              Icon icon = VaadinIcon.MEDAL.create();
              Account acct = playerWrestler.getAccount();
              boolean earned =
                  acct != null
                      && acct.getAchievements().stream()
                          .anyMatch(a -> a.getKey().equals(achievement.getKey()));
              if (earned) {
                icon.setColor("var(--lumo-success-color)");
              } else {
                icon.setColor("var(--lumo-disabled-text-color)");
                icon.getStyle().set("opacity", "0.5");
              }
              return icon;
            })
        .setHeader("")
        .setFlexGrow(0)
        .setWidth("50px");

    grid.addColumn(Achievement::getName).setHeader("Achievement").setSortable(true);
    grid.addColumn(Achievement::getDescription).setHeader("Requirement");
    grid.addColumn(a -> a.getXpValue() + " XP").setHeader("Reward").setSortable(true);
    grid.setSizeFull();
    // 4 columns incl. fixed 50px icon; scrolls horizontally inside .grid-scroll-container
    grid.setMinWidth("520px");
    return grid;
  }

  private Component createEffectiveStatsSection() {
    VerticalLayout section = new VerticalLayout();
    section.setPadding(false);
    section.setSpacing(false);
    section.addClassNames(
        LumoUtility.Margin.Top.SMALL, LumoUtility.Padding.Top.SMALL, LumoUtility.Border.TOP);
    section.setId("effective-stats-section");

    boolean hasCampaign =
        playerWrestler.getAlignment() != null
            && playerWrestler.getAlignment().getCampaign() != null
            && playerWrestler.getAlignment().getCampaign().getState() != null;

    // Resolved stats include passive title effects; the unmodified copy lets tooltips show them.
    StartingStats resolved = startingStatsService.resolve(playerWrestler);
    StartingStats unmodified = startingStatsService.unmodified(playerWrestler);

    // Effective HP with breakdown tooltip
    int effectiveHp = resolved.getHealth();
    StringBuilder hpTooltip =
        new StringBuilder("Base Health: ").append(playerWrestler.getStartingHealth());
    if (hasCampaign) {
      CampaignState state = playerWrestler.getAlignment().getCampaign().getState();
      if (state.getCampaignHealthBonus() > 0) {
        hpTooltip.append("\nCampaign Bonus: +").append(state.getCampaignHealthBonus());
      }
      if (state.getHealthPenalty() > 0) {
        hpTooltip.append("\nCampaign Penalty: -").append(state.getHealthPenalty());
      }
    }
    int bumps = playerWrestler.getDefaultState().map(WrestlerState::getBumps).orElse(0);
    if (bumps > 0) {
      hpTooltip.append("\nBump Penalty: -").append(bumps);
    }
    // No condition/wear-and-tear HP penalty here by design (ATW-xz4): low condition manifests as a
    // per-match wear-and-tear bump roll instead (≤75% condition), and bumps are what reduce HP.

    int injuryPenalty =
        playerWrestler.getDefaultState().map(WrestlerState::getTotalInjuryPenalty).orElse(0);
    if (injuryPenalty > 0) {
      hpTooltip.append("\nInjury Penalty: -").append(injuryPenalty);
    }

    appendTitleBonus(hpTooltip, resolved.getHealth() - unmodified.getHealth());
    Span hp = new Span("❤️ HP: " + effectiveHp);
    Tooltip.forComponent(hp).setText(hpTooltip.toString());

    // Effective Stamina with breakdown tooltip
    int effectiveStamina = resolved.getStamina();
    StringBuilder stamTooltip =
        new StringBuilder("Base Stamina: ").append(playerWrestler.getStartingStamina());
    if (hasCampaign) {
      int stamBonus =
          playerWrestler.getAlignment().getCampaign().getState().getCampaignStaminaBonus();
      if (stamBonus > 0) {
        stamTooltip.append("\nCampaign Bonus: +").append(stamBonus);
      }
    }
    appendTitleBonus(stamTooltip, resolved.getStamina() - unmodified.getStamina());
    Span stam = new Span("⚡ Stamina: " + effectiveStamina);
    Tooltip.forComponent(stam).setText(stamTooltip.toString());

    // Effective Momentum with breakdown tooltip
    int effectiveMomentum = resolved.getMomentum();
    StringBuilder momTooltip = new StringBuilder("Base Momentum: 0");
    if (hasCampaign) {
      int momBonus = playerWrestler.getAlignment().getCampaign().getState().getMomentumBonus();
      if (momBonus != 0) {
        momTooltip.append("\nCampaign Bonus: +").append(momBonus);
      }
    }
    playerWrestler
        .getStatuses()
        .forEach(status -> {
          String effect =
              status.getLevel() == 1
                  ? status.getStatusCard().getLevel1Effect()
                  : status.getStatusCard().getLevel2Effect();
          if (effect != null && effect.contains("momentum:")) {
            momTooltip
                .append("\n")
                .append(
                    status.getLevel() == 1
                        ? status.getStatusCard().getLevel1Name()
                        : status.getStatusCard().getLevel2Name())
                .append(": ")
                .append(effect.replaceAll(".*momentum:\\s*", "").split(",")[0].trim());
          }
        });
    appendTitleBonus(momTooltip, resolved.getMomentum() - unmodified.getMomentum());
    Span mom = new Span("🔥 Momentum: " + effectiveMomentum);
    Tooltip.forComponent(mom).setText(momTooltip.toString());

    // Effective Hand Size with breakdown tooltip
    int effectiveHandSize = resolved.getHandSize();
    StringBuilder handTooltip = new StringBuilder("Base Hand Size: 5");
    if (hasCampaign) {
      int handPenalty = playerWrestler.getAlignment().getCampaign().getState().getHandSizePenalty();
      if (handPenalty > 0) {
        handTooltip.append("\nCampaign Penalty: -").append(handPenalty);
      }
    }
    int totalHandInjuryPenalty = playerWrestler.getTotalHandSizePenalty();
    if (totalHandInjuryPenalty > 0) {
      handTooltip.append("\nInjury Penalty: -").append(totalHandInjuryPenalty);
    }
    playerWrestler
        .getStatuses()
        .forEach(status -> {
          String effect =
              status.getLevel() == 1
                  ? status.getStatusCard().getLevel1Effect()
                  : status.getStatusCard().getLevel2Effect();
          if (effect != null && effect.contains("handSize:")) {
            handTooltip
                .append("\n")
                .append(
                    status.getLevel() == 1
                        ? status.getStatusCard().getLevel1Name()
                        : status.getStatusCard().getLevel2Name())
                .append(": ")
                .append(effect.replaceAll(".*handSize:\\s*", "").split(",")[0].trim());
          }
        });
    appendTitleBonus(handTooltip, resolved.getHandSize() - unmodified.getHandSize());
    Span hand = new Span("🃏 Hand: " + effectiveHandSize);
    Tooltip.forComponent(hand).setText(handTooltip.toString());

    List<Span> statSpans = new ArrayList<>(List.of(hp, stam, mom, hand));
    if (resolved.isInitiative()) {
      Span initiative = new Span("🚩 Initiative");
      initiative.setId("starting-initiative");
      Tooltip.forComponent(initiative)
          .setText("You have the initiative at the start of the match.");
      statSpans.add(initiative);
    }
    if (resolved.getRollModifier() != 0) {
      Span roll = new Span("🎲 Roll " + String.format("%+d", resolved.getRollModifier()));
      roll.setId("starting-roll-modifier");
      Tooltip.forComponent(roll)
          .setText("One-time critical roll bonus from your championship advantage.");
      statSpans.add(roll);
    }
    for (Span s : statSpans) {
      s.addClassNames(LumoUtility.FontSize.XSMALL, LumoUtility.FontWeight.BOLD);
    }

    HorizontalLayout statsRow = new HorizontalLayout(statSpans.toArray(new Span[0]));
    statsRow.setSpacing(true);
    section.add(statsRow);

    // Campaign upgrades
    if (hasCampaign) {
      CampaignState state = playerWrestler.getAlignment().getCampaign().getState();
      state
          .getUpgrades()
          .forEach(upgrade -> {
            Span u = new Span("✨ " + upgrade.getName());
            u.addClassNames(
                LumoUtility.FontSize.XSMALL,
                LumoUtility.TextColor.SUCCESS,
                LumoUtility.FontWeight.BOLD);
            section.add(u);
          });

      // Ability cards
      if (!state.getActiveCards().isEmpty()) {
        HorizontalLayout cardsRow = new HorizontalLayout();
        cardsRow.addClassNames(LumoUtility.FlexWrap.WRAP, LumoUtility.Gap.XSMALL);
        state
            .getActiveCards()
            .forEach(card -> {
              Span c = new Span(card.getName());
              c.addClassNames(
                  LumoUtility.FontSize.XSMALL,
                  LumoUtility.Background.CONTRAST_10,
                  LumoUtility.Padding.Horizontal.XSMALL,
                  LumoUtility.BorderRadius.SMALL);
              Tooltip.forComponent(c).setText(card.getDescription());
              cardsRow.add(c);
            });
        section.add(cardsRow);
      }
    }

    // Status cards (shown even without a campaign)
    if (!playerWrestler.getStatuses().isEmpty()) {
      HorizontalLayout statusRow = new HorizontalLayout();
      statusRow.addClassNames(LumoUtility.FlexWrap.WRAP, LumoUtility.Gap.XSMALL);
      playerWrestler
          .getStatuses()
          .forEach(status -> {
            String label =
                status.getLevel() == 1
                    ? status.getStatusCard().getLevel1Name()
                    : status.getStatusCard().getLevel2Name();
            Span s = new Span(label);
            s.addClassNames(
                LumoUtility.FontSize.XSMALL,
                LumoUtility.FontWeight.BOLD,
                LumoUtility.Padding.Horizontal.XSMALL,
                LumoUtility.BorderRadius.SMALL,
                status.getStatusCard().isPositive()
                    ? LumoUtility.Background.SUCCESS_10
                    : LumoUtility.Background.ERROR_10,
                status.getStatusCard().isPositive()
                    ? LumoUtility.TextColor.SUCCESS
                    : LumoUtility.TextColor.ERROR);
            Tooltip.forComponent(s).setText(status.getStatusCard().getDescription());
            statusRow.add(s);
          });
      section.add(statusRow);
    }

    return section;
  }

  private Div createInjuriesSummary() {
    Div layout = new Div();
    if (playerState != null && !playerState.getActiveInjuries().isEmpty()) {
      Span injuriesBadge = createBadge("Injured", "error", "pill");

      VerticalLayout injuriesList = new VerticalLayout();
      injuriesList.setSpacing(false);
      injuriesList.setPadding(false);

      for (Injury injury : playerState.getActiveInjuries()) {
        Span injurySpan = new Span(injury.getDisplayString());
        injurySpan.getStyle().set("font-size", "var(--lumo-font-size-s)");
        injuriesList.add(injurySpan);
      }
      layout.add(new HorizontalLayout(injuriesBadge, injuriesList));
    } else {
      Span healthyBadge = createBadge("Healthy", "success", "pill");
      layout.add(healthyBadge);
    }
    layout.setId("injuries-summary");
    return layout;
  }

  private Span createBadge(final String text, final String... themeNames) {
    Span badge = new Span(text);
    badge.getElement().getThemeList().add("badge");
    for (String theme : themeNames) {
      badge.getElement().getThemeList().add(theme);
    }
    return badge;
  }
}
