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
package com.github.javydreamercsw.management.domain.campaign;

import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WrestlerAlignmentRepository extends JpaRepository<WrestlerAlignment, Long> {
  Optional<WrestlerAlignment> findByWrestler(Wrestler wrestler);

  Optional<WrestlerAlignment> findFirstByWrestler(Wrestler wrestler);

  void deleteByWrestler(Wrestler wrestler);

  Optional<WrestlerAlignment> findByWrestlerAndUniverse(Wrestler wrestler, Universe universe);

  @Query(
      """
      SELECT wa FROM WrestlerAlignment wa WHERE wa.wrestler = :wrestler AND\
       wa.universe.id = :universeId\
      """)
  Optional<WrestlerAlignment> findByWrestlerAndUniverseId(
      @Param("wrestler") Wrestler wrestler, @Param("universeId") Long universeId);

  @Query(
      "SELECT wa FROM WrestlerAlignment wa JOIN FETCH wa.wrestler WHERE wa.universe.id ="
          + " :universeId")
  List<WrestlerAlignment> findByUniverseIdWithWrestler(@Param("universeId") Long universeId);

  boolean existsByWrestlerAndAlignmentTypeAndCampaignIsNull(
      Wrestler wrestler, AlignmentType alignmentType);
}
