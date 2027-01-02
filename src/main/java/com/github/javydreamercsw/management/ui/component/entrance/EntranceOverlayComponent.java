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
package com.github.javydreamercsw.management.ui.component.entrance;

import com.github.javydreamercsw.base.ai.SegmentNarrationService;
import com.github.javydreamercsw.base.audio.EntranceAnnouncerService;
import com.github.javydreamercsw.management.domain.campaign.AlignmentType;
import com.github.javydreamercsw.management.domain.campaign.WrestlerAlignment;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.server.VaadinSession;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Full-screen entrance overlay shown before a match starts, cycling through each entrance group
 * (solo, tag team, or faction). Calls {@code onComplete} when all entrances have been shown.
 *
 * <p>Each inner list in {@code groups} represents one entrance event — wrestlers in the same list
 * enter together. Build groups from {@code Segment.getWrestlersByTeam()} sorted by team number.
 */
public class EntranceOverlayComponent extends Dialog {

  private static final Logger log = LoggerFactory.getLogger(EntranceOverlayComponent.class);

  /**
   * Data for the pre-entrance match card graphic — shown as the first step before the TTS opening
   * announcement and wrestler entrances.
   */
  public record MatchCardContext(
      String showName,
      String showDay,
      String arenaName,
      String matchTypeBanner,
      List<Participant> participants,
      @Nullable String showBackdropUrl,
      @Nullable String titleBeltUrl) {

    /** One participant slot on the match card (left = index 0, right = index 1+). */
    public record Participant(
        String displayName, @Nullable String roleLabel, @Nullable String imageUrl) {}
  }

  /** One entrance group (solo = 1 wrestler, tag/faction = 2+). */
  private final List<List<Wrestler>> groups;

  private final Runnable onComplete;
  @Nullable private final SegmentNarrationService narrationService;

  /** Returns current active title names for a wrestler. */
  @Nullable private final Function<Wrestler, List<String>> titlesResolver;

  /** Returns the team/tag-team name for a group of 2+ wrestlers, or null if not a named team. */
  @Nullable private final Function<List<Wrestler>, String> teamNameResolver;

  /** Pre-entrance match card graphic; shown before the opening announcement when non-null. */
  @Nullable private final MatchCardContext matchCard;

  /** Spoken before any wrestler entrance, e.g. "The following contest is a Ladder Match!" */
  @Nullable private final String openingAnnouncement;

  /** Returns the photo URL for a wrestler, or null if no real photo is available. */
  @Nullable private final Function<Wrestler, String> imageResolver;

  /**
   * Returns true if a wrestler is a heel. Pre-resolved in the caller's JPA context to avoid
   * lazy-loading the alignments collection inside async UI callbacks.
   */
  @Nullable private final Function<Wrestler, Boolean> heelResolver;

  @Nullable private final EntranceAnnouncerService announcerService;

  private int currentIndex = 0;
  private boolean showingMatchCard = false;
  private boolean showingOpening = false;

  /**
   * Incremented each time a new entrance group starts; TTS callbacks capture this at dispatch time
   * and silently drop if the value has changed (stale async result).
   */
  private int entranceSessionId = 0;

  private final Div matchCardDiv;
  private final Image wrestlerPhoto;
  private final H2 groupNameLabel;
  private final Paragraph announcementText;
  private final Button skipBtn;

  /**
   * @param groups ordered entrance groups: each inner list enters together
   * @param onComplete called after the last group or when skipped past all
   * @param narrationService nullable — used for AI-generated announcement text
   * @param titlesResolver nullable — maps a wrestler to their current title names
   * @param teamNameResolver nullable — returns tag/faction team name for a 2+ member group
   * @param matchCard nullable — pre-entrance match card graphic data
   * @param openingAnnouncement nullable — spoken before wrestlers enter (e.g. match type)
   * @param imageResolver nullable — returns a wrestler's photo URL, null when none available
   * @param heelResolver nullable — pre-resolved heel flag; avoids lazy-loading alignments in async
   *     callbacks; pass null to attempt direct entity access (may silently default to face)
   * @param announcerService nullable — speaks the entrance text via TTS
   */
  public EntranceOverlayComponent(
      final List<List<Wrestler>> groups,
      final Runnable onComplete,
      @Nullable final SegmentNarrationService narrationService,
      @Nullable final Function<Wrestler, List<String>> titlesResolver,
      @Nullable final Function<List<Wrestler>, String> teamNameResolver,
      @Nullable final MatchCardContext matchCard,
      @Nullable final String openingAnnouncement,
      @Nullable final Function<Wrestler, String> imageResolver,
      @Nullable final Function<Wrestler, Boolean> heelResolver,
      @Nullable final EntranceAnnouncerService announcerService) {
    this.groups = List.copyOf(groups);
    this.onComplete = onComplete;
    this.narrationService = narrationService;
    this.titlesResolver = titlesResolver;
    this.teamNameResolver = teamNameResolver;
    this.matchCard = matchCard;
    this.openingAnnouncement = openingAnnouncement;
    this.imageResolver = imageResolver;
    this.heelResolver = heelResolver;
    this.announcerService = announcerService;

    if (this.groups.isEmpty()) {
      onComplete.run();
      matchCardDiv = new Div();
      wrestlerPhoto = new Image();
      groupNameLabel = new H2();
      announcementText = new Paragraph();
      skipBtn = new Button();
      return;
    }

    setModal(true);
    setDraggable(false);
    setResizable(false);
    setCloseOnEsc(false);
    setCloseOnOutsideClick(false);
    // Full-viewport sizing; CSS custom properties control the overlay element
    setWidth("100vw");
    setHeight("100vh");
    getElement()
        .executeJs(
            "this.$.overlay.style.setProperty('--vaadin-dialog-width', '100vw');"
                + "this.$.overlay.style.setProperty('--vaadin-dialog-height', '100vh');"
                + "this.$.overlay.style.width='100vw';"
                + "this.$.overlay.style.height='100vh';"
                + "this.$.overlay.style.maxWidth='100vw';"
                + "this.$.overlay.style.maxHeight='100vh';"
                + "this.$.overlay.$.overlay.style.width='100%';"
                + "this.$.overlay.$.overlay.style.height='100%';"
                + "this.$.overlay.$.overlay.style.maxWidth='none';"
                + "this.$.overlay.$.overlay.style.maxHeight='none';"
                + "this.$.overlay.$.overlay.style.borderRadius='0';"
                + "this.$.overlay.$.overlay.style.padding='0';");

    matchCardDiv = matchCard != null ? buildMatchCard(matchCard) : new Div();
    matchCardDiv.setVisible(false);
    // Card stretches to fill remaining layout height
    matchCardDiv.getStyle().set("flex", "1").set("width", "100%").set("min-height", "0");

    wrestlerPhoto = new Image();
    wrestlerPhoto.setAlt("Wrestler photo");
    wrestlerPhoto
        .getStyle()
        .set("max-height", "65vh")
        .set("max-width", "45vw")
        .set("object-fit", "contain");
    wrestlerPhoto.setVisible(false);

    groupNameLabel = new H2();
    groupNameLabel.setId("entrance-wrestler-name");

    announcementText = new Paragraph();
    announcementText.setId("entrance-wrestler-details");

    skipBtn = new Button("Skip");
    skipBtn.setId("entrance-skip");
    skipBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    skipBtn.addClickListener(e -> advance());

    VerticalLayout content =
        new VerticalLayout(matchCardDiv, wrestlerPhoto, groupNameLabel, announcementText, skipBtn);
    content.setSizeFull();
    content.setPadding(false);
    content.setMargin(false);
    content.setSpacing(false);
    content.setAlignItems(FlexComponent.Alignment.CENTER);
    content.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
    add(content);

    if (matchCard != null) {
      showMatchCard();
    } else if (openingAnnouncement != null && !openingAnnouncement.isBlank()) {
      showOpeningAnnouncement();
    } else {
      showGroup(0);
    }
    open();
  }

  private void showMatchCard() {
    showingMatchCard = true;
    matchCardDiv.setVisible(true);
    // Skip is inside the card; hide the external one while card is shown
    skipBtn.setVisible(false);
    wrestlerPhoto.setVisible(false);
    groupNameLabel.setText("");
    announcementText.setText("");
  }

  private Div buildMatchCard(final MatchCardContext ctx) {
    Div card = new Div();
    card.setSizeFull();
    card.getStyle()
        .set("position", "relative")
        .set("background", "linear-gradient(135deg, #1a0a00 0%, #0d0d0d 50%, #1a0a00 100%)")
        .set("border-radius", "0")
        .set("overflow", "hidden")
        .set("color", "white")
        .set("display", "flex")
        .set("flex-direction", "column")
        .set("justify-content", "space-between");

    // Backdrop image overlay
    if (ctx.showBackdropUrl() != null) {
      Div backdrop = new Div();
      backdrop
          .getStyle()
          .set("position", "absolute")
          .set("inset", "0")
          .set("background-image", "url('" + ctx.showBackdropUrl() + "')")
          .set("background-size", "cover")
          .set("background-position", "center")
          .set("opacity", "0.35");
      card.add(backdrop);
    }

    // Content sits above the backdrop and fills the card
    Div content = new Div();
    content
        .getStyle()
        .set("position", "relative")
        .set("z-index", "1")
        .set("display", "flex")
        .set("flex-direction", "column")
        .set("height", "100%")
        .set("justify-content", "space-between");

    // Show name at top
    Div showName = new Div();
    showName.setText(ctx.showName().toUpperCase());
    showName
        .getStyle()
        .set("text-align", "center")
        .set("font-size", "clamp(1.6rem, 5vw, 4rem)")
        .set("font-weight", "900")
        .set("letter-spacing", "6px")
        .set("padding", "16px 20px 6px")
        .set("color", "#ffd700")
        .set("text-shadow", "0 0 30px rgba(255,215,0,0.6)");
    content.add(showName);

    // Left participant — absolutely positioned so it fills available card height
    if (!ctx.participants().isEmpty() && ctx.participants().get(0).imageUrl() != null) {
      Image leftImg =
          new Image(ctx.participants().get(0).imageUrl(), ctx.participants().get(0).displayName());
      leftImg
          .getStyle()
          .set("position", "absolute")
          .set("bottom", "110px")
          .set("left", "0")
          .set("height", "calc(100% - 160px)")
          .set("max-width", "35%")
          .set("object-fit", "contain")
          .set("object-position", "bottom")
          .set("z-index", "2");
      card.add(leftImg);
    }

    // Right participant — mirrored
    if (ctx.participants().size() > 1 && ctx.participants().get(1).imageUrl() != null) {
      Image rightImg =
          new Image(ctx.participants().get(1).imageUrl(), ctx.participants().get(1).displayName());
      rightImg
          .getStyle()
          .set("position", "absolute")
          .set("bottom", "110px")
          .set("right", "0")
          .set("height", "calc(100% - 160px)")
          .set("max-width", "35%")
          .set("object-fit", "contain")
          .set("object-position", "bottom")
          .set("transform", "scaleX(-1)")
          .set("z-index", "2");
      card.add(rightImg);
    }

    // Center: title belt + match type banner (flexes in the content column)
    Div center = new Div();
    center
        .getStyle()
        .set("display", "flex")
        .set("flex-direction", "column")
        .set("align-items", "center")
        .set("justify-content", "center")
        .set("flex", "1")
        .set("padding", "8px");
    if (ctx.titleBeltUrl() != null) {
      Image belt = new Image(ctx.titleBeltUrl(), "Title Belt");
      belt.getStyle().set("max-height", "120px").set("max-width", "160px");
      center.add(belt);
    }
    Div matchType = new Div();
    matchType.setText(ctx.matchTypeBanner().toUpperCase());
    matchType
        .getStyle()
        .set(
            "background",
            "linear-gradient(90deg, transparent, #b8860b 15%, #ffd700 50%,"
                + " #b8860b 85%, transparent)")
        .set("color", "#1a0a00")
        .set("font-weight", "900")
        .set("text-align", "center")
        .set("padding", "8px 24px")
        .set("font-size", "clamp(0.9rem, 2.5vw, 1.8rem)")
        .set("letter-spacing", "3px")
        .set("white-space", "nowrap");
    center.add(matchType);
    content.add(center);

    // Name banner
    content.add(buildNameBanner(ctx));

    // Footer
    Div footer = new Div();
    String footerText =
        ctx.showName().toUpperCase()
            + " · "
            + ctx.showDay().toUpperCase()
            + " · "
            + ctx.arenaName().toUpperCase();
    footer.setText(footerText);
    footer
        .getStyle()
        .set("background", "rgba(0,0,0,0.85)")
        .set("text-align", "center")
        .set("font-size", "0.7em")
        .set("letter-spacing", "3px")
        .set("padding", "6px 16px")
        .set("color", "#aaa")
        .set("border-top", "1px solid #333");
    content.add(footer);

    card.add(content);

    // Skip button pinned to bottom-right, absolute inside the relative card
    Button cardSkipBtn = new Button("Skip", e -> advance());
    cardSkipBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
    cardSkipBtn
        .getStyle()
        .set("position", "absolute")
        .set("bottom", "12px")
        .set("right", "20px")
        .set("z-index", "10")
        .set("color", "rgba(255,255,255,0.45)")
        .set("font-size", "0.8em");
    card.add(cardSkipBtn);

    return card;
  }

  private Div buildNameBanner(final MatchCardContext ctx) {
    Div banner = new Div();
    banner
        .getStyle()
        .set("background", "rgba(0,0,0,0.88)")
        .set("border-top", "2px solid #ffd700")
        .set("display", "flex")
        .set("align-items", "center")
        .set("width", "100%");

    // Left participant details
    Div left = new Div();
    left.getStyle().set("flex", "1").set("padding", "10px 16px").set("text-align", "left");
    if (!ctx.participants().isEmpty()) {
      MatchCardContext.Participant p = ctx.participants().get(0);
      if (p.roleLabel() != null) {
        Span role = new Span(p.roleLabel().toUpperCase());
        role.getStyle()
            .set("display", "block")
            .set("font-size", "0.6em")
            .set("letter-spacing", "2px")
            .set("color", "#ffd700");
        left.add(role);
      }
      Span name = new Span(p.displayName().toUpperCase());
      name.getStyle().set("display", "block").set("font-size", "1.1em").set("font-weight", "900");
      left.add(name);
    }
    banner.add(left);

    // VS
    Div vs = new Div();
    vs.setText("VS");
    vs.getStyle()
        .set("background", "#333")
        .set("border", "2px solid #ffd700")
        .set("border-radius", "50%")
        .set("width", "42px")
        .set("height", "42px")
        .set("display", "flex")
        .set("align-items", "center")
        .set("justify-content", "center")
        .set("font-weight", "900")
        .set("font-size", "0.8em")
        .set("flex-shrink", "0")
        .set("color", "#ffd700");
    banner.add(vs);

    // Right participant details
    Div right = new Div();
    right.getStyle().set("flex", "1").set("padding", "10px 16px").set("text-align", "right");
    if (ctx.participants().size() > 1) {
      MatchCardContext.Participant p = ctx.participants().get(1);
      if (p.roleLabel() != null) {
        Span role = new Span(p.roleLabel().toUpperCase());
        role.getStyle()
            .set("display", "block")
            .set("font-size", "0.6em")
            .set("letter-spacing", "2px")
            .set("color", "#ffd700");
        right.add(role);
      }
      Span name = new Span(p.displayName().toUpperCase());
      name.getStyle().set("display", "block").set("font-size", "1.1em").set("font-weight", "900");
      right.add(name);
    }
    banner.add(right);

    return banner;
  }

  private void showOpeningAnnouncement() {
    showingOpening = true;
    wrestlerPhoto.setVisible(false);
    groupNameLabel.setText(openingAnnouncement);
    announcementText.setText("");
    UI ui = UI.getCurrent();
    if (announcerService != null && announcerService.isAvailable() && ui != null) {
      CompletableFuture.supplyAsync(() -> announcerService.generateFromText(openingAnnouncement))
          .thenAccept(optBytes -> optBytes.ifPresent(bytes -> ui.access(() -> playAudio(bytes))));
    }
  }

  private void showGroup(final int index) {
    List<Wrestler> group = groups.get(index);

    // Show wrestler photo for single-wrestler groups when a real photo is available
    if (group.size() == 1 && imageResolver != null) {
      String photoUrl = imageResolver.apply(group.get(0));
      if (photoUrl != null) {
        wrestlerPhoto.setSrc(photoUrl);
        wrestlerPhoto.setVisible(true);
      } else {
        wrestlerPhoto.setVisible(false);
      }
    } else {
      wrestlerPhoto.setVisible(false);
    }

    groupNameLabel.setText(buildGroupDisplayName(group));
    String template = buildTemplateText(group, index);
    announcementText.setText(template);

    UI ui = UI.getCurrent();

    // Crowd reaction plays immediately on solo entrances (cheer for face/neutral, boo for heel).
    if (group.size() == 1 && ui != null) {
      ui.access(() -> playCrowdSound(group.get(0)));
    }

    // Speak the template text — lowercase to prevent TTS from spelling out ALL-CAPS words.
    if (announcerService != null && announcerService.isAvailable() && ui != null) {
      String ttsText = template.toLowerCase(Locale.ROOT);
      final int sessionId = ++entranceSessionId;
      CompletableFuture.supplyAsync(() -> announcerService.generateFromText(ttsText))
          .thenAccept(optBytes ->
              optBytes.ifPresent(bytes -> {
                if (sessionId == entranceSessionId) {
                  ui.access(() -> playAudio(bytes));
                }
              }));
    }

    // AI text generation runs in parallel and only updates the display label.
    if (narrationService != null && narrationService.isAvailable() && ui != null) {
      String prompt = buildAnnouncerPrompt(group, index);
      CompletableFuture.supplyAsync(() -> narrationService.generateText(prompt))
          .thenAccept(text -> {
            if (text != null && !text.isBlank()) {
              ui.access(() -> announcementText.setText(text.trim()));
            }
          });
    }
  }

  /**
   * Plays a crowd reaction clip: boos for heels, cheers for faces and neutral wrestlers.
   *
   * <p>Boos sound: Sound Effect by freesound_community from Pixabay
   */
  private void playCrowdSound(final Wrestler wrestler) {
    boolean heel = isHeel(wrestler);
    log.info("Entrance crowd: {} id={} isHeel={}", wrestler.getName(), wrestler.getId(), heel);
    String clip = heel ? "audio/crowd/boos-01.mp3" : "audio/crowd/crowd-03-strong-cheering-I.mp3";
    getElement()
        .executeJs(
            // Stop and clear any previous crowd audio and fade timer.
            "if (this._crowdAudio) { this._crowdAudio.pause(); this._crowdAudio = null; }if"
                + " (this._crowdFadeTimer) { clearTimeout(this._crowdFadeTimer);"
                + " this._crowdFadeTimer = null; }"
                // Install a reusable fade helper on the element (idempotent).
                + "var self = this;"
                + "self._fadeCrowd = function() {"
                + "  var c = self._crowdAudio;"
                + "  if (!c) return;"
                + "  self._crowdAudio = null;"
                + "  var fade = setInterval(function() {"
                + "    if (c.volume > 0.05) { c.volume = Math.max(0, c.volume - 0.05); }"
                + "    else { c.pause(); clearInterval(fade); }"
                + "  }, 100);"
                + "};"
                // Start the looping crowd clip; fall back to fade after 8 s if TTS never fires.
                + "var crowd = new Audio($0);"
                + "crowd.loop = true;"
                + "crowd.volume = 0.45;"
                + "console.warn('[ATW] crowd clip=', $0, ' heel=' + ($0.indexOf('boos') >= 0));"
                + "crowd.play().catch(function(e){ console.warn('[ATW] crowd play error:', e); });"
                + "self._crowdAudio = crowd;"
                + "self._crowdFadeTimer = setTimeout(function() { self._fadeCrowd(); }, 8000);",
            clip);
  }

  private boolean isHeel(final Wrestler wrestler) {
    if (heelResolver != null) {
      return Boolean.TRUE.equals(heelResolver.apply(wrestler));
    }
    // Fallback: direct entity access — only safe when alignments are already loaded
    WrestlerAlignment alignment = wrestler.getAlignment();
    return alignment != null && AlignmentType.HEEL.equals(alignment.getAlignmentType());
  }

  /** Registers audio bytes as a stream resource and triggers browser playback via JS. */
  private void playAudio(final byte[] bytes) {
    StreamResource res =
        new StreamResource("entrance-audio.mp3", () -> new ByteArrayInputStream(bytes));
    res.setContentType("audio/mpeg");
    URI audioUri =
        VaadinSession.getCurrent().getResourceRegistry().registerResource(res).getResourceUri();
    getElement()
        .executeJs(
            "var self = this;"
                // Stop any prior TTS clip so its 'ended' callback cannot fire late and
                // accidentally fade the next wrestler's crowd audio.
                + "if (self._ttsAudio) { self._ttsAudio.pause(); self._ttsAudio = null; }"
                // Duck the crowd while the announcer speaks.
                + "if (self._crowdAudio) { self._crowdAudio.volume = 0.15; }"
                + "var a = new Audio($0);"
                + "self._ttsAudio = a;"
                // When TTS ends: cancel the fallback timer and start crowd fade after 1 s.
                + "a.addEventListener('ended', function() {  if (self._ttsAudio === a) {"
                + " self._ttsAudio = null; }  if (self._crowdFadeTimer) {"
                + " clearTimeout(self._crowdFadeTimer); self._crowdFadeTimer = null; } "
                + " setTimeout(function() { if (self._fadeCrowd) self._fadeCrowd(); }, 1000);"
                + "});a.play().catch(function(e){ console.warn('entrance audio play:', e); });",
            audioUri.toString());
  }

  /** "André the Giant" / team name if resolver provides one / "Wrestler A & Wrestler B" */
  private String buildGroupDisplayName(final List<Wrestler> group) {
    if (group.size() > 1 && teamNameResolver != null) {
      String teamName = teamNameResolver.apply(group);
      if (teamName != null && !teamName.isBlank()) {
        return teamName;
      }
    }
    return group.stream()
        .map(w -> w.getName() != null ? w.getName() : "Unknown")
        .collect(Collectors.joining(" & "));
  }

  private String buildTemplateText(final List<Wrestler> group, final int index) {
    boolean isFirst = index == 0;
    String position = isFirst ? "FIRST" : "their opponent" + (group.size() > 1 ? "s" : "");

    if (group.size() == 1) {
      Wrestler w = group.get(0);
      String name = w.getName() != null ? w.getName().toUpperCase() : "UNKNOWN";
      String from =
          w.getHeritageTag() != null && !w.getHeritageTag().isBlank()
              ? "from " + w.getHeritageTag() + "... "
              : "";
      List<String> titles = titlesResolver != null ? titlesResolver.apply(w) : List.of();
      String titleText =
          titles.isEmpty()
              ? ""
              : titles.stream()
                      .map(t -> t + " Champion")
                      .map(String::toUpperCase)
                      .collect(Collectors.joining(", "))
                  + "... ";
      return "Introducing " + position + "... " + from + titleText + name + "!";
    }

    // Multi-person group
    List<String> names =
        group.stream()
            .map(w -> w.getName() != null ? w.getName().toUpperCase() : "UNKNOWN")
            .collect(Collectors.toList());
    List<String> allTitles =
        group.stream()
            .flatMap(w -> {
              List<String> t = titlesResolver != null ? titlesResolver.apply(w) : List.of();
              return t.stream();
            })
            .distinct()
            .collect(Collectors.toList());
    String nameStr = String.join(" and ", names);
    String titleText =
        allTitles.isEmpty()
            ? ""
            : allTitles.stream()
                    .map(t -> t + " Champions")
                    .map(String::toUpperCase)
                    .collect(Collectors.joining(", "))
                + "... ";
    String teamName = teamNameResolver != null ? teamNameResolver.apply(group) : null;
    String teamSuffix =
        teamName != null && !teamName.isBlank() ? "... " + teamName.toUpperCase() + "!" : "!";
    return "Introducing " + position + "... " + titleText + nameStr + teamSuffix;
  }

  private String buildAnnouncerPrompt(final List<Wrestler> group, final int index) {
    boolean isFirst = index == 0;
    String position = isFirst ? "first" : "as the opponent" + (group.size() > 1 ? "s" : "");

    if (group.size() == 1) {
      Wrestler w = group.get(0);
      String name = w.getName() != null ? w.getName() : "the wrestler";
      String heritage =
          w.getHeritageTag() != null && !w.getHeritageTag().isBlank()
              ? " from " + w.getHeritageTag()
              : "";
      List<String> titles = titlesResolver != null ? titlesResolver.apply(w) : List.of();
      String titleInfo =
          titles.isEmpty() ? "" : " Currently holding: " + String.join(", ", titles) + ".";
      return "You are a professional wrestling ring announcer. Write a single formal entrance "
          + "announcement (under 30 words) for "
          + name
          + " entering "
          + position
          + heritage
          + "."
          + titleInfo
          + " Use ALL CAPS for the wrestler's name and title names."
          + " Use ellipsis (...) between phrases for dramatic pauses."
          + " Start with 'Introducing'.";
    }

    // Multi-person group
    String memberDescriptions =
        group.stream()
            .map(w -> {
              String name = w.getName() != null ? w.getName() : "Unknown";
              String heritage =
                  w.getHeritageTag() != null && !w.getHeritageTag().isBlank()
                      ? " from " + w.getHeritageTag()
                      : "";
              return name + heritage;
            })
            .collect(Collectors.joining("; "));
    List<String> allTitles =
        group.stream()
            .flatMap(w -> {
              List<String> t = titlesResolver != null ? titlesResolver.apply(w) : List.of();
              return t.stream();
            })
            .distinct()
            .collect(Collectors.toList());
    String titleInfo =
        allTitles.isEmpty() ? "" : " Currently holding: " + String.join(", ", allTitles) + ".";
    return "You are a professional wrestling ring announcer. Write a single formal entrance "
        + "announcement (under 40 words) for a team entering "
        + position
        + ". Members: "
        + memberDescriptions
        + "."
        + titleInfo
        + " Use ALL CAPS for each wrestler's name and title names."
        + " Use ellipsis (...) between phrases for dramatic pauses."
        + " Mention each member by name. Start with 'Introducing'.";
  }

  private void advance() {
    if (showingMatchCard) {
      showingMatchCard = false;
      matchCardDiv.setVisible(false);
      // Restore external Skip button for all post-card phases
      skipBtn.setVisible(true);
      if (openingAnnouncement != null && !openingAnnouncement.isBlank()) {
        showOpeningAnnouncement();
      } else {
        showGroup(0);
      }
      return;
    }
    if (showingOpening) {
      showingOpening = false;
      showGroup(0);
      return;
    }
    currentIndex++;
    if (currentIndex >= groups.size()) {
      close();
      onComplete.run();
    } else {
      showGroup(currentIndex);
    }
  }
}
