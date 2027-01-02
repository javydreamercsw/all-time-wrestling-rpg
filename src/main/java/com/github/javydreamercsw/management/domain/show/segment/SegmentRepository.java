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

import com.github.javydreamercsw.management.domain.AdjudicationStatus;
import com.github.javydreamercsw.management.domain.npc.Npc;
import com.github.javydreamercsw.management.domain.season.Season;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SegmentRepository
    extends JpaRepository<Segment, Long>, JpaSpecificationExecutor<Segment> {

  @Query("SELECT s FROM Segment s JOIN FETCH s.show")
  List<Segment> findAllWithShow();

  // If you don't need a total row count, Slice is better than Page.
  Page<Segment> findAllBy(Pageable pageable);

  /** Find all segments for a specific show. */
  @Query(
      """
      SELECT s FROM Segment s
      JOIN FETCH s.show
      WHERE s.show = :show
      ORDER BY s.segmentOrder ASC
      """)
  List<Segment> findByShow(@Param("show") Show show);

  /** Find all segments where a wrestler participated. */
  @Query(
      value =
          """
          SELECT s FROM Segment s
          JOIN FETCH s.show
          JOIN s.participants p
          WHERE p.wrestler = :wrestler
          ORDER BY s.segmentDate DESC
          """,
      countQuery =
          """
          SELECT COUNT(s) FROM Segment s
          JOIN s.participants p
          WHERE p.wrestler = :wrestler
          """)
  Page<Segment> findByWrestlerParticipation(
      @Param("wrestler") Wrestler wrestler, Pageable pageable);

  /** Find all segments won by a specific wrestler. */
  @Query(
      """
      SELECT s FROM Segment s
      JOIN s.participants p
      WHERE p.wrestler = :wrestler AND p.isWinner = true
      ORDER BY s.segmentDate DESC
      """)
  List<Segment> findByWinner(@Param("wrestler") Wrestler wrestler);

  /** Find recent segments between two wrestlers. */
  @Query(
      """
      SELECT s FROM Segment s
      JOIN s.participants p1
      JOIN s.participants p2
      WHERE p1.wrestler = :wrestler1 AND p2.wrestler = :wrestler2
      AND p1.id != p2.id
      ORDER BY s.segmentDate DESC
      """)
  List<Segment> findSegmentsBetween(
      @Param("wrestler1") Wrestler wrestler1, @Param("wrestler2") Wrestler wrestler2);

  /** Find NPC-generated segments. */
  List<Segment> findByIsNpcGeneratedTrue();

  /** Find title segments. */
  List<Segment> findByIsTitleSegmentTrue();

  /** Find segments involving a specific title. */
  @Query("SELECT s FROM Segment s JOIN s.titles t WHERE t = :title AND s.isTitleSegment = true")
  List<Segment> findByTitle(@Param("title") Title title);

  /** Find segments whose rules include the given rule (seed-review removal dependent check). */
  @Query("SELECT s FROM Segment s JOIN s.segmentRules r WHERE r = :rule")
  List<Segment> findBySegmentRulesContaining(@Param("rule") SegmentRule rule);

  /** Find segments officiated by the given NPC referee (seed-review removal dependent check). */
  List<Segment> findByReferee(Npc referee);

  /**
   * Distinct shows that have at least one completed (non-promo-blind) segment — used by the
   * one-time rating rebalance to touch only shows that actually ran matches, rather than every show
   * in the database. Deliberately projected from SegmentRepository so the rebalance does not call
   * {@code ShowRepository.findAll()} — some tests pin that call count for cache-eviction
   * verification (ATW-gegc).
   */
  @Query("SELECT DISTINCT s.show FROM Segment s WHERE s.status = 'COMPLETED'")
  List<Show> findShowsWithCompletedSegments();

  /**
   * Completed segments carrying a specific rivalry id, most recent first — used to backfill a feud
   * arc's pending beats from matches that already ran (ATW-1csz).
   */
  @Query(
      """
      SELECT s FROM Segment s
      WHERE s.rivalryId = :rivalryId
      AND s.status = 'COMPLETED'
      ORDER BY s.segmentDate DESC, s.id DESC
      """)
  List<Segment> findCompletedByRivalryId(@Param("rivalryId") Long rivalryId);

  /** Nulls the rivalry reference on every segment pointing at the given rivalry id. */
  @Query("UPDATE Segment s SET s.rivalryId = null WHERE s.rivalryId = :rivalryId")
  @Modifying
  int clearRivalryReference(@Param("rivalryId") Long rivalryId);

  /**
   * Completed segments involving any of the given wrestlers that no story-arc beat is linked to —
   * candidates for manually completing a beat whose match already ran but was never credited (the
   * arc card's Complete dialog). Most recent first. The subquery excludes NULL links explicitly:
   * {@code NOT IN} over a set containing NULL would filter out every row.
   */
  @Query(
      """
      SELECT DISTINCT s FROM Segment s
      JOIN FETCH s.show
      JOIN s.participants p
      WHERE s.status = 'COMPLETED'
      AND s.id NOT IN (
          SELECT b.actualSegment.id FROM FeudScriptBeat b WHERE b.actualSegment IS NOT NULL)
      AND p.wrestler.id IN :wrestlerIds
      ORDER BY s.segmentDate DESC, s.id DESC
      """)
  List<Segment> findLinkableForBeat(@Param("wrestlerIds") Collection<Long> wrestlerIds);

  /**
   * Completed segments where every given wrestler participates (JOIN semantics: all ids must be
   * present among the segment's participants), most recent first — rivalry-less backfill path when
   * the arc has no rivalry id to query by (ATW-1csz).
   */
  @Query(
      """
      SELECT s FROM Segment s JOIN s.participants p
      WHERE p.wrestler.id IN :wrestlerIds
      AND s.status = 'COMPLETED'
      GROUP BY s.id
      HAVING COUNT(DISTINCT p.wrestler.id) = :wrestlerCount
      ORDER BY MAX(s.segmentDate) DESC
      """)
  List<Segment> findCompletedByAllParticipants(
      @Param("wrestlerIds") Collection<Long> wrestlerIds,
      @Param("wrestlerCount") long wrestlerCount);

  /** Find all segments for a title ordered chronologically — used by the reign rebuild repair. */
  @Query(
      "SELECT s FROM Segment s JOIN s.titles t WHERE t = :title AND s.isTitleSegment = true"
          + " ORDER BY s.show.showDate ASC, s.id ASC")
  List<Segment> findByTitleOrderedByShowDate(@Param("title") Title title);

  /** Find segments after a specific date. */
  List<Segment> findBySegmentDateAfter(Instant date);

  /** Find segments between two dates. */
  List<Segment> findBySegmentDateBetween(Instant startDate, Instant endDate);

  /** Count wins for a wrestler in a specific universe. */
  @Query(
      """
      SELECT COUNT(s) FROM Segment s
      JOIN s.participants p
      WHERE p.wrestler = :wrestler AND p.isWinner = true
      AND s.show.universe.id = :universeId
      AND UPPER(s.segmentType.name) NOT LIKE 'PROMO%'
      AND s.status = 'COMPLETED'
      """)
  long countWinsByWrestler(
      @Param("wrestler") Wrestler wrestler, @Param("universeId") Long universeId);

  /** Count losses for a wrestler in a specific universe. */
  @Query(
      """
      SELECT COUNT(s) FROM Segment s
      JOIN s.participants p
      WHERE p.wrestler = :wrestler AND p.isWinner = false
      AND s.show.universe.id = :universeId
      AND UPPER(s.segmentType.name) NOT LIKE 'PROMO%'
      AND s.status = 'COMPLETED'
      """)
  long countLossesByWrestler(
      @Param("wrestler") Wrestler wrestler, @Param("universeId") Long universeId);

  /** Count total match segments for a wrestler in a specific universe. */
  @Query(
      """
      SELECT COUNT(s) FROM Segment s
      JOIN s.participants p
      WHERE p.wrestler = :wrestler
      AND s.show.universe.id = :universeId
      AND UPPER(s.segmentType.name) NOT LIKE 'PROMO%'
      AND s.status = 'COMPLETED'
      """)
  long countMatchSegmentsByWrestler(
      @Param("wrestler") Wrestler wrestler, @Param("universeId") Long universeId);

  /** Count wins for a wrestler, excluding 'Promo' segments and only for completed segments. */
  @Query(
      """
      SELECT COUNT(s) FROM Segment s
      JOIN s.participants p
      WHERE p.wrestler = :wrestler AND p.isWinner = true
      AND UPPER(s.segmentType.name) NOT LIKE 'PROMO%'
      AND s.status = 'COMPLETED'
      """)
  long countWinsByWrestler(@Param("wrestler") Wrestler wrestler);

  /** Count total segments for a wrestler. */
  @Query(
      """
      SELECT COUNT(s) FROM Segment s
      JOIN s.participants p
      WHERE p.wrestler = :wrestler
      """)
  long countSegmentsByWrestler(@Param("wrestler") Wrestler wrestler);

  /**
   * Count total match segments for a wrestler, excluding 'Promo' segments and only for completed
   * segments.
   */
  @Query(
      """
      SELECT COUNT(s) FROM Segment s
      JOIN s.participants p
      WHERE p.wrestler = :wrestler
      AND UPPER(s.segmentType.name) NOT LIKE 'PROMO%'
      AND s.status = 'COMPLETED'
      """)
  long countMatchSegmentsByWrestler(@Param("wrestler") Wrestler wrestler);

  @Query(
      """
      SELECT DISTINCT s FROM Segment s
      JOIN FETCH s.segmentType st
      LEFT JOIN FETCH s.participants p
      LEFT JOIN FETCH p.wrestler
      LEFT JOIN FETCH s.titles
      WHERE s.show = :show
      ORDER BY s.segmentOrder ASC
      """)
  List<Segment> findByShowOrderBySegmentOrderAsc(@Param("show") Show show);

  @Query(
      value =
          """
          SELECT s FROM Segment s
          JOIN FETCH s.show sh
          JOIN s.participants p
          JOIN sh.season se
          WHERE p.wrestler = :wrestler AND se = :season
          ORDER BY s.segmentDate DESC
          """,
      countQuery =
          """
          SELECT COUNT(s) FROM Segment s
          JOIN s.participants p
          JOIN s.show sh
          JOIN sh.season se
          WHERE p.wrestler = :wrestler AND se = :season
          """)
  Page<Segment> findByWrestlerParticipationAndSeason(
      @Param("wrestler") Wrestler wrestler, @Param("season") Season season, Pageable pageable);

  @Query(
      """
      SELECT COUNT(s) FROM Segment s
      JOIN s.participants p
      JOIN s.show sh
      JOIN sh.season se
      WHERE p.wrestler = :wrestler AND se = :season
      """)
  long countByWrestlerParticipationAndSeason(
      @Param("wrestler") Wrestler wrestler, @Param("season") Season season);

  @Query(
      """
      SELECT s FROM Segment s
      JOIN FETCH s.show
      JOIN s.participants p
      WHERE p.wrestler = :wrestler
      ORDER BY s.segmentDate DESC
      """)
  List<Segment> findByWrestlerParticipationWithShow(@Param("wrestler") Wrestler wrestler);

  @Query(
      """
      SELECT s FROM Segment s
      JOIN FETCH s.show
      JOIN s.participants p
      WHERE p.wrestler = :wrestler AND s.show.showDate >= :referenceDate
      ORDER BY s.show.showDate ASC
      """)
  List<Segment> findUpcomingSegmentsForWrestler(
      @Param("wrestler") Wrestler wrestler,
      @Param("referenceDate") LocalDate referenceDate,
      Pageable pageable);

  @Query("SELECT s FROM Segment s JOIN FETCH s.show WHERE s.id = :id")
  Optional<Segment> findByIdWithShow(@Param("id") Long id);

  /**
   * Distinct non-promo segments a wrestler participated in on shows dated after the given date,
   * show eagerly fetched — used by the retroactive injury-recovery migration's resting-set scan.
   * Promo segments never mark participation (ShowService treats promo participants as resting).
   */
  @Query(
      """
      SELECT DISTINCT s FROM Segment s
      JOIN FETCH s.show sh
      JOIN s.participants p
      WHERE p.wrestler = :wrestler
      AND sh.showDate > :referenceDate
      AND UPPER(s.segmentType.name) NOT LIKE 'PROMO%'
      ORDER BY sh.showDate ASC
      """)
  List<Segment> findNonPromoParticipationAfter(
      @Param("wrestler") Wrestler wrestler, @Param("referenceDate") LocalDate referenceDate);

  @Query(
      """
      SELECT s FROM Segment s
      JOIN FETCH s.show sh
      LEFT JOIN FETCH sh.universe u
      LEFT JOIN FETCH sh.arena a
      LEFT JOIN FETCH sh.template tmpl
      JOIN FETCH s.segmentType st
      LEFT JOIN FETCH s.segmentRules sr
      LEFT JOIN FETCH s.titles t
      LEFT JOIN FETCH s.referee r
      LEFT JOIN FETCH s.participants p
      LEFT JOIN FETCH p.wrestler w
      WHERE s.id = :id
      """)
  Optional<Segment> findByIdWithDetails(@Param("id") Long id);

  long countByAdjudicationStatus(AdjudicationStatus adjudicationStatus);
}
