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
package com.github.javydreamercsw.management.domain.team;

import com.github.javydreamercsw.management.domain.faction.Faction;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeamRepository extends JpaRepository<Team, Long>, JpaSpecificationExecutor<Team> {

  // If you don't need a total row count, Slice is better than Page.
  Page<Team> findAllBy(Pageable pageable);

  /** Find team by name. */
  Optional<Team> findByName(String name);

  /**
   * Find team by name with members eagerly loaded — the startup sync iterates members on the
   * returned entity after its transaction has closed (detached), so a lazy collection here would
   * throw LazyInitializationException.
   */
  @Query("SELECT DISTINCT t FROM Team t LEFT JOIN FETCH t.members WHERE t.name = :name")
  Optional<Team> findByNameWithMembers(@Param("name") String name);

  /** Check if team name exists. */
  boolean existsByName(String name);

  /** Find all active teams. */
  List<Team> findByStatus(TeamStatus status);

  /** Find all teams associated with a faction. */
  List<Team> findByFaction(Faction faction);

  /** Find teams where a specific wrestler is a member. */
  @Query("SELECT DISTINCT t FROM Team t JOIN t.members m WHERE m.wrestler = :wrestler")
  List<Team> findByWrestler(@Param("wrestler") Wrestler wrestler);

  /** Find active teams where a specific wrestler is a member. */
  @Query(
      """
      SELECT DISTINCT t FROM Team t JOIN t.members m WHERE m.wrestler = :wrestler AND t.status\
       = :status\
      """)
  List<Team> findByWrestlerAndStatus(
      @Param("wrestler") Wrestler wrestler, @Param("status") TeamStatus status);

  /**
   * Find team whose member slots 0/1 hold exactly the two given wrestlers (either order) — the
   * legacy duo lookup. The size guard keeps trios from matching a duo pair.
   */
  @Query(
      """
      SELECT t FROM Team t JOIN t.members m0 JOIN t.members m1\
       WHERE SIZE(t.members) = 2 AND m0.slot = 0 AND m1.slot = 1\
       AND ((m0.wrestler = :wrestler1 AND m1.wrestler = :wrestler2)\
       OR (m0.wrestler = :wrestler2 AND m1.wrestler = :wrestler1))\
      """)
  Optional<Team> findByBothWrestlers(
      @Param("wrestler1") Wrestler wrestler1, @Param("wrestler2") Wrestler wrestler2);

  /** Find active team whose member slots 0/1 hold exactly the two given wrestlers. */
  @Query(
      """
      SELECT t FROM Team t JOIN t.members m0 JOIN t.members m1\
       WHERE SIZE(t.members) = 2 AND m0.slot = 0 AND m1.slot = 1\
       AND ((m0.wrestler = :wrestler1 AND m1.wrestler = :wrestler2)\
       OR (m0.wrestler = :wrestler2 AND m1.wrestler = :wrestler1)) AND t.status = 'ACTIVE'\
      """)
  Optional<Team> findActiveTeamByBothWrestlers(
      @Param("wrestler1") Wrestler wrestler1, @Param("wrestler2") Wrestler wrestler2);

  /** Count active teams. */
  long countByStatus(TeamStatus status);

  /** Find teams by faction and status. */
  List<Team> findByFactionAndStatus(Faction faction, TeamStatus status);

  /**
   * Paged variant deliberately avoids the {@code t.members} collection fetch: a collection {@code
   * JOIN FETCH} with {@code Pageable} forces Hibernate to load the whole result set and paginate in
   * memory (HHH000104). Members load lazily per team instead, so SQL-side pagination is preserved.
   */
  @Query(
      value = "SELECT t FROM Team t LEFT JOIN FETCH t.faction",
      countQuery = "SELECT count(t) FROM Team t")
  @Override
  Page<Team> findAll(Pageable pageable);

  @Query(
      """
      SELECT DISTINCT t FROM Team t\
       LEFT JOIN FETCH t.members\
       LEFT JOIN FETCH t.faction\
      """)
  @Override
  List<Team> findAll();
}
