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
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.server.VaadinSession;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * Full-screen entrance overlay shown before a match starts, cycling through each entrance group
 * (solo, tag team, or faction). Calls {@code onComplete} when all entrances have been shown.
 *
 * <p>Each inner list in {@code groups} represents one entrance event — wrestlers in the same list
 * enter together. Build groups from {@code Segment.getWrestlersByTeam()} sorted by team number.
 */
public class EntranceOverlayComponent extends Dialog {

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

  @Nullable private final EntranceAnnouncerService announcerService;

  private int currentIndex = 0;
  private boolean showingMatchCard = false;
  private boolean showingOpening = false;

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
      @Nullable final EntranceAnnouncerService announcerService) {
    this.groups = List.copyOf(groups);
    this.onComplete = onComplete;
    this.narrationService = narrationService;
    this.titlesResolver = titlesResolver;
    this.teamNameResolver = teamNameResolver;
    this.matchCard = matchCard;
    this.openingAnnouncement = openingAnnouncement;
    this.imageResolver = imageResolver;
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
    setWidth("100%");
    setMaxWidth("720px");

    matchCardDiv = matchCard != null ? buildMatchCard(matchCard) : new Div();
    matchCardDiv.setVisible(false);

    wrestlerPhoto = new Image();
    wrestlerPhoto.setAlt("Wrestler photo");
    wrestlerPhoto.getStyle().set("max-height", "200px").set("max-width", "100%");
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
    wrestlerPhoto.setVisible(false);
    groupNameLabel.setText("");
    announcementText.setText("");
  }

  private Div buildMatchCard(final MatchCardContext ctx) {
    Div card = new Div();
    card.setWidthFull();
    card.getStyle()
        .set("position", "relative")
        .set("background", "linear-gradient(135deg, #1a0a00 0%, #0d0d0d 50%, #1a0a00 100%)")
        .set("border-radius", "8px")
        .set("overflow", "hidden")
        .set("color", "white");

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

    // Content sits above the backdrop
    Div content = new Div();
    content.getStyle().set("position", "relative").set("z-index", "1");

    // Show name at top
    Div showName = new Div();
    showName.setText(ctx.showName().toUpperCase());
    showName
        .getStyle()
        .set("text-align", "center")
        .set("font-size", "1.4em")
        .set("font-weight", "900")
        .set("letter-spacing", "4px")
        .set("padding", "14px 20px 4px")
        .set("color", "#ffd700")
        .set("text-shadow", "0 0 20px rgba(255,215,0,0.5)");
    content.add(showName);

    // Wrestlers + title belt row
    HorizontalLayout wrestlerRow = new HorizontalLayout();
    wrestlerRow.setWidthFull();
    wrestlerRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
    wrestlerRow.setAlignItems(FlexComponent.Alignment.END);
    wrestlerRow.getStyle().set("padding", "0").set("gap", "0").set("min-height", "200px");

    // Left participant
    if (!ctx.participants().isEmpty()) {
      wrestlerRow.add(buildParticipantImage(ctx.participants().get(0), "left"));
    }

    // Center: title belt + match type banner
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
        .set("padding", "6px 20px")
        .set("font-size", "0.75em")
        .set("letter-spacing", "2px")
        .set("white-space", "nowrap");
    center.add(matchType);
    wrestlerRow.add(center);

    // Right participant
    if (ctx.participants().size() > 1) {
      wrestlerRow.add(buildParticipantImage(ctx.participants().get(1), "right"));
    }
    content.add(wrestlerRow);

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
    return card;
  }

  private Div buildParticipantImage(final MatchCardContext.Participant p, final String side) {
    Div wrapper = new Div();
    wrapper
        .getStyle()
        .set("width", "200px")
        .set("flex-shrink", "0")
        .set("display", "flex")
        .set("align-items", "flex-end");
    if (p.imageUrl() != null) {
      Image img = new Image(p.imageUrl(), p.displayName());
      img.getStyle()
          .set("max-height", "200px")
          .set("max-width", "200px")
          .set("object-fit", "contain")
          .set("object-position", "bottom")
          .set("transform", "right".equals(side) ? "scaleX(-1)" : "none");
      wrapper.add(img);
    }
    return wrapper;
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

    // Speak the template text immediately — fast path, no AI round-trip needed.
    if (announcerService != null && announcerService.isAvailable() && ui != null) {
      CompletableFuture.supplyAsync(() -> announcerService.generateFromText(template))
          .thenAccept(optBytes -> optBytes.ifPresent(bytes -> ui.access(() -> playAudio(bytes))));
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

  /** Registers audio bytes as a stream resource and triggers browser playback via JS. */
  private void playAudio(final byte[] bytes) {
    StreamResource res =
        new StreamResource("entrance-audio.mp3", () -> new ByteArrayInputStream(bytes));
    res.setContentType("audio/mpeg");
    URI audioUri =
        VaadinSession.getCurrent().getResourceRegistry().registerResource(res).getResourceUri();
    getElement()
        .executeJs(
            "var a = new Audio($0);"
                + " a.play().catch(function(e){ console.warn('entrance audio play:', e); });",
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
