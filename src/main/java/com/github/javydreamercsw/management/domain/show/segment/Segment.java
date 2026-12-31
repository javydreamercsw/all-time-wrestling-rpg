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
package com.github.javydreamercsw.management.domain.show.segment;

import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;
import com.github.javydreamercsw.base.domain.AbstractEntity;
import com.github.javydreamercsw.management.domain.AdjudicationStatus;
import com.github.javydreamercsw.management.domain.npc.Npc;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;
import lombok.ToString;
import org.jspecify.annotations.Nullable;

/**
 * Represents a wrestling segment in the ATW RPG system. Tracks participants, winner, and segment
 * details for storyline continuity and statistics.
 */
@Entity
@Table(name = "segment")
@Getter
@Setter
@ToString
@JsonIdentityInfo(generator = ObjectIdGenerators.PropertyGenerator.class, property = "id")
public class Segment extends AbstractEntity<Long> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Getter(onMethod_ = {@Nullable})
  @Column(name = "segment_id")
  private Long id;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  @JoinColumn(name = "show_id", nullable = false)
  @JsonIgnore
  @ToString.Exclude
  private Show show;

  @ManyToOne(optional = false)
  @JoinColumn(name = "segment_type_id", nullable = false)
  private SegmentType segmentType;

  @Column(name = "segment_date", nullable = false)
  private Instant segmentDate;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private SegmentStatus status;

  @Enumerated(EnumType.STRING)
  @Column(name = "adjudication_status", nullable = false)
  private AdjudicationStatus adjudicationStatus;

  /** Declared result. WINNERS means decided by winner flags; DRAW/NO_CONTEST are booked calls. */
  @Enumerated(EnumType.STRING)
  @Column(name = "result", nullable = false)
  private SegmentResult result = SegmentResult.WINNERS;

  /**
   * True once the final narration exists — either AI-generated (adjudication flow, MatchView,
   * NarrationDialog) or hand-typed. The narration column otherwise holds the AI-planning brief
   * description, which is not narration.
   */
  @Column(name = "narration_generated", nullable = false)
  private boolean narrationGenerated = false;

  /**
   * Why the last narration attempt failed (provider error message, truncated); null when the last
   * attempt succeeded or none was attempted. Not set when generation was merely skipped (no
   * provider configured) — only on an actual failure. Cleared on the next successful narration.
   */
  @Column(name = "narration_last_error", length = NARRATION_LAST_ERROR_MAX_LENGTH)
  private String narrationLastError;

  /** Column width of {@code narration_last_error}; every writer must stay within it. */
  public static final int NARRATION_LAST_ERROR_MAX_LENGTH = 512;

  /**
   * Fits a failure message into {@code narration_last_error}. Any code that sets the field —
   * including in-memory mirrors of a committed mark — must go through this, or the next full-column
   * UPDATE fails with a data-truncation error.
   */
  public static String fitNarrationError(final String message) {
    if (message == null || message.length() <= NARRATION_LAST_ERROR_MAX_LENGTH) {
      return message;
    }
    return message.substring(0, NARRATION_LAST_ERROR_MAX_LENGTH);
  }

  // Segment rules (many-to-many relationship)
  @ManyToMany(fetch = FetchType.EAGER)
  @JoinTable(
      name = "segment_segment_rule",
      joinColumns = @JoinColumn(name = "segment_id"),
      inverseJoinColumns = @JoinColumn(name = "segment_rule_id"))
  @JsonIgnoreProperties({"description", "creationDate"})
  private Set<SegmentRule> segmentRules = new HashSet<>();

  @Lob
  @Column(name = "narration")
  private String narration;

  @Lob
  @Column(name = "notes")
  private String notes;

  @Lob
  @Column(name = "summary")
  private String summary;

  @Column(name = "is_title_segment", nullable = false)
  private Boolean isTitleSegment = false;

  @Column(name = "is_npc_generated", nullable = false)
  private Boolean isNpcGenerated = false;

  @Column(name = "segment_order", nullable = false)
  private int segmentOrder;

  @Column(name = "is_main_event", nullable = false)
  private boolean isMainEvent;

  /** Marks a #1 contender determination match (winner becomes the next challenger). */
  @Column(name = "is_contender_match", nullable = false)
  private boolean isContenderMatch = false;

  @Column(name = "title_skill_used", nullable = false)
  private boolean titleSkillUsed = false;

  @Column(name = "segment_rating")
  private Integer segmentRating;

  @Column(name = "duration_minutes")
  private Integer durationMinutes;

  @Column(name = "crowd_noise_level")
  @Min(0) @Max(100) private Integer crowdNoiseLevel = 0;

  @Column(name = "rivalry_id")
  private Long rivalryId;

  // Segment participants
  @OneToMany(
      mappedBy = "segment",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.EAGER)
  @JsonIgnoreProperties({"segment"})
  private Set<SegmentParticipant> participants = new HashSet<>();

  @ManyToMany(fetch = FetchType.EAGER)
  @Setter(AccessLevel.NONE)
  @JoinTable(
      name = "segment_title",
      joinColumns = @JoinColumn(name = "segment_id"),
      inverseJoinColumns = @JoinColumn(name = "title_id"))
  @JsonIgnore
  private Set<Title> titles = new HashSet<>();

  /**
   * Copy-on-assign: callers pass immutable sets (planner proposals, Vaadin multiselect values)
   * while title resolution mutates the collection via {@link #getTitles()}, so the setter must copy
   * instead of aliasing the caller's set. This file is excluded from the rewrite plugin because its
   * UseLombokSetter recipe deletes any manual setter on a Lombok-managed class.
   */
  public void setTitles(Set<Title> titles) {
    this.titles = titles == null ? new HashSet<>() : new HashSet<>(titles);
  }

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "referee_id")
  private Npc referee;

  @Column(name = "referee_awareness_level", nullable = false)
  private int refereeAwarenessLevel = 0;

  /** Ensure default values before persisting. */
  @PrePersist
  private void ensureDefaults() {
    if (segmentDate == null) {
      segmentDate = Instant.now();
    }
    if (isTitleSegment == null) {
      isTitleSegment = false;
    }
    if (isNpcGenerated == null) {
      isNpcGenerated = false;
    }
    if (status == null) {
      status = SegmentStatus.BOOKED;
    }
    if (adjudicationStatus == null) {
      adjudicationStatus = AdjudicationStatus.PENDING;
    }
  }

  /** Add a participant to the segment. */
  public void addParticipant(@NonNull final Wrestler wrestler) {
    addParticipant(wrestler, 1);
  }

  /** Add a participant to the segment with an explicit team number. */
  public void addParticipant(@NonNull final Wrestler wrestler, final int teamNumber) {
    if (participants.stream().anyMatch(p -> wrestler.equals(p.getWrestler()))) {
      return;
    }
    SegmentParticipant participant = new SegmentParticipant();
    participant.setSegment(this);
    participant.setWrestler(wrestler);
    participant.setIsWinner(false);
    participant.setTeamNumber(teamNumber);
    participants.add(participant);
  }

  /** Get all wrestlers participating in the segment. */
  public List<Wrestler> getWrestlers() {
    if (participants == null) {
      return new ArrayList<>();
    }
    return participants.stream()
        .map(SegmentParticipant::getWrestler)
        .collect(Collectors.toCollection(ArrayList::new));
  }

  /**
   * Whether any participant is a player-controlled wrestler. Segments involving players are
   * excluded from AI auto-adjudication — the player's outcome is theirs to report — so the UI flags
   * them for bookers and players at a glance.
   */
  public boolean involvesPlayerWrestler() {
    return getWrestlers().stream().anyMatch(Wrestler::isPlayerControlled);
  }

  public List<Wrestler> getWinners() {
    if (participants == null) {
      return new ArrayList<>();
    }
    return participants.stream()
        .filter(SegmentParticipant::getIsWinner)
        .map(SegmentParticipant::getWrestler)
        .collect(Collectors.toCollection(ArrayList::new));
  }

  public List<Wrestler> getLosers() {
    if (participants == null) {
      return new ArrayList<>();
    }
    return participants.stream()
        .filter(participant -> !participant.getIsWinner())
        .map(SegmentParticipant::getWrestler)
        .collect(Collectors.toCollection(ArrayList::new));
  }

  public Set<SegmentRule> getSegmentRules() {
    if (segmentRules == null) {
      segmentRules = new HashSet<>();
    }
    return segmentRules;
  }

  public Set<Title> getTitles() {
    if (titles == null) {
      titles = new HashSet<>();
    }
    return titles;
  }

  public void setWinners(final List<Wrestler> winners) {
    if (participants == null) {
      participants = new HashSet<>();
    }
    if (winners == null || winners.isEmpty()) {
      for (SegmentParticipant participant : participants) {
        participant.setIsWinner(false);
      }
    } else {
      for (SegmentParticipant participant : participants) {
        participant.setIsWinner(winners.contains(participant.getWrestler()));
      }
    }
    this.status = SegmentStatus.COMPLETED;
  }

  /**
   * Declares the segment's result. For DRAW or NO_CONTEST this also clears all winner flags — a
   * booked draw/no-contest must not carry winners. WINNERS leaves the flags untouched.
   */
  public void declareResult(final SegmentResult declaredResult) {
    this.result = declaredResult != null ? declaredResult : SegmentResult.WINNERS;
    if (this.result != SegmentResult.WINNERS) {
      setWinners(null);
    }
  }

  public void syncParticipants(final List<Wrestler> newParticipantWrestlers) {
    // Remove participants that are no longer in the new list
    participants.removeIf(existingParticipant ->
        !newParticipantWrestlers.contains(existingParticipant.getWrestler()));

    // Add new participants that are not already in the list
    for (Wrestler newWrestler : newParticipantWrestlers) {
      boolean alreadyExists =
          participants.stream()
              .anyMatch(
                  existingParticipant -> existingParticipant.getWrestler().equals(newWrestler));
      if (!alreadyExists) {
        addParticipant(newWrestler);
      }
    }
  }

  /**
   * Sync participants with explicit team assignments. teamWrestlers maps teamNumber → wrestlers.
   */
  public void syncParticipants(final Map<Integer, List<Wrestler>> teamWrestlers) {
    List<Wrestler> allWrestlers =
        teamWrestlers.values().stream().flatMap(List::stream).collect(Collectors.toList());

    // Remove participants no longer in any team
    participants.removeIf(p -> !allWrestlers.contains(p.getWrestler()));

    // Update team numbers for existing participants and add new ones
    for (Map.Entry<Integer, List<Wrestler>> entry : teamWrestlers.entrySet()) {
      int teamNumber = entry.getKey();
      for (Wrestler wrestler : entry.getValue()) {
        Optional<SegmentParticipant> existing =
            participants.stream().filter(p -> p.getWrestler().equals(wrestler)).findFirst();
        if (existing.isPresent()) {
          existing.get().setTeamNumber(teamNumber);
        } else {
          addParticipant(wrestler, teamNumber);
        }
      }
    }
  }

  /** Returns wrestlers grouped by team number, ordered by team number. */
  public Map<Integer, List<Wrestler>> getWrestlersByTeam() {
    if (participants == null) {
      return new LinkedHashMap<>();
    }
    return participants.stream()
        .collect(
            Collectors.groupingBy(
                SegmentParticipant::getTeamNumber,
                TreeMap::new,
                Collectors.mapping(SegmentParticipant::getWrestler, Collectors.toList())));
  }

  /** Add a segment rule to this segment. */
  public void addSegmentRule(@NonNull final SegmentRule segmentRule) {
    if (!segmentRules.contains(segmentRule)) {
      segmentRules.add(segmentRule);
    }
  }

  public void syncSegmentRules(final List<SegmentRule> newSegmentRules) {
    // Remove rules that are no longer in the new list
    segmentRules.removeIf(existingRule -> !newSegmentRules.contains(existingRule));

    // Add new rules that are not already in the list
    for (SegmentRule newRule : newSegmentRules) {
      if (!segmentRules.contains(newRule)) {
        addSegmentRule(newRule);
      }
    }
  }

  /** Check if this segment has any rules. */
  public boolean hasSegmentRules() {
    return !segmentRules.isEmpty();
  }

  @JsonIgnore
  public String getSegmentRulesAsString() {
    if (segmentRules.isEmpty()) {
      return "Standard Match";
    }
    return segmentRules.stream().map(SegmentRule::getName).collect(Collectors.joining(", "));
  }

  @Override
  public String getName() {
    String type = segmentType != null ? segmentType.getName() : "Unknown Type";
    String participantsStr =
        getWrestlers().stream().map(Wrestler::getName).collect(Collectors.joining(", "));
    return "%s: %s (%s)".formatted(getEntityName(), type, participantsStr);
  }

  private String getEntityName() {
    return "Segment";
  }
}
