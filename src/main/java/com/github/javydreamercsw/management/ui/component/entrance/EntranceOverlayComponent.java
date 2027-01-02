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
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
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

  /** One entrance group (solo = 1 wrestler, tag/faction = 2+). */
  private final List<List<Wrestler>> groups;

  private final Runnable onComplete;
  @Nullable private final SegmentNarrationService narrationService;

  /** Returns current active title names for a wrestler. */
  @Nullable private final Function<Wrestler, List<String>> titlesResolver;

  /** Returns the team/tag-team name for a group of 2+ wrestlers, or null if not a named team. */
  @Nullable private final Function<List<Wrestler>, String> teamNameResolver;

  /** Spoken before any wrestler entrance, e.g. "The following contest is a Ladder Match!" */
  @Nullable private final String openingAnnouncement;

  /** Returns the photo URL for a wrestler, or null if no real photo is available. */
  @Nullable private final Function<Wrestler, String> imageResolver;

  @Nullable private final EntranceAnnouncerService announcerService;

  private int currentIndex = 0;
  private boolean showingOpening = false;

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
      @Nullable final String openingAnnouncement,
      @Nullable final Function<Wrestler, String> imageResolver,
      @Nullable final EntranceAnnouncerService announcerService) {
    this.groups = List.copyOf(groups);
    this.onComplete = onComplete;
    this.narrationService = narrationService;
    this.titlesResolver = titlesResolver;
    this.teamNameResolver = teamNameResolver;
    this.openingAnnouncement = openingAnnouncement;
    this.imageResolver = imageResolver;
    this.announcerService = announcerService;

    if (this.groups.isEmpty()) {
      onComplete.run();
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
    setMaxWidth("640px");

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
        new VerticalLayout(wrestlerPhoto, groupNameLabel, announcementText, skipBtn);
    content.setAlignItems(FlexComponent.Alignment.CENTER);
    content.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
    add(content);

    if (openingAnnouncement != null && !openingAnnouncement.isBlank()) {
      showOpeningAnnouncement();
    } else {
      showGroup(0);
    }
    open();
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
