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
package com.github.javydreamercsw.management.domain.wrestler;

import com.github.javydreamercsw.base.ai.SegmentNarrationService.Move;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.MoveSet;
import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.base.domain.wrestler.WrestlerTier;
import com.github.javydreamercsw.management.domain.card.Card;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Data
@NoArgsConstructor
public class WrestlerDTO implements Serializable {
  private Long id; // Add id field
  private String name;
  private String description;
  private String gender;
  private WrestlerTier tier;
  private MoveSet moveSet; // Add MoveSet field
  private Long fans;
  private String imageUrl;
  private String managerName;
  private boolean injured;
  private String alignment;
  private Integer drive;
  private Integer resilience;
  private Integer charisma;
  private Integer brawl;
  private String heritageTag;
  private Integer deckSize;
  private Integer startingHealth;
  private Integer lowHealth;
  private Integer startingStamina;
  private Integer lowStamina;

  public WrestlerDTO(@NonNull final WrestlerState state) {
    this(state.getWrestler());
    this.fans = state.getFans();
    this.tier = state.getTier();
    if (state.getManager() != null) {
      this.managerName = state.getManager().getName();
    }
    // Note: Faction and Alignment might need more careful mapping if they become league-specific
  }

  public WrestlerDTO(@NonNull final Wrestler wrestler) {
    this.id = wrestler.getId(); // Initialize id
    this.name = wrestler.getName();
    this.description = wrestler.getDescription();
    this.gender = wrestler.getGender() != null ? wrestler.getGender().name() : Gender.MALE.name();
    this.tier = WrestlerTier.ROOKIE; // Default for template
    this.moveSet = convertToMoveSet(wrestler); // Populate MoveSet
    this.fans = 0L; // Default for template
    this.imageUrl = wrestler.getImageUrl();
    this.injured = false; // Default for template
    this.drive = wrestler.getDrive();
    this.resilience = wrestler.getResilience();
    this.charisma = wrestler.getCharisma();
    this.brawl = wrestler.getBrawl();
    this.heritageTag = wrestler.getHeritageTag();
    this.deckSize = wrestler.getDeckSize();
    this.startingHealth = wrestler.getStartingHealth();
    this.lowHealth = wrestler.getLowHealth();
    this.startingStamina = wrestler.getStartingStamina();
    this.lowStamina = wrestler.getLowStamina();

    if (wrestler.getAlignment() != null && wrestler.getAlignment().getAlignmentType() != null) {
      this.alignment = wrestler.getAlignment().getAlignmentType().name();
    }
  }

  /**
   * Creates a minimal DTO containing only the wrestler's id and name. Safe to call on detached JPA
   * entities because only basic persistent fields are accessed (no lazy associations).
   */
  public static WrestlerDTO nameOnly(@NonNull final Wrestler wrestler) {
    WrestlerDTO dto = new WrestlerDTO();
    dto.setId(wrestler.getId());
    dto.setName(wrestler.getName());
    return dto;
  }

  private MoveSet convertToMoveSet(final Wrestler wrestler) {
    MoveSet ms = new MoveSet();
    List<Move> finishers = new ArrayList<>();
    List<Move> trademarks = new ArrayList<>();
    List<Move> commonMoves = new ArrayList<>();

    try {
      wrestler
          .getDecks()
          .forEach(deck ->
              deck.getCards()
                  .forEach(deckCard -> {
                    Card card = deckCard.getCard();
                    String moveDescription = card.getName();
                    if (card.getFinisher()) {
                      moveDescription += " (Finisher)";
                    } else if (card.getSignature()) {
                      moveDescription += " (Signature)";
                    } else if (card.getTaunt()) {
                      moveDescription += " (Taunt)";
                    } else if (card.getRecover()) {
                      moveDescription += " (Recovery)";
                    } else if (card.getPin()) {
                      moveDescription += " (Pin Attempt)";
                    }
                    Move move = new Move(card.getName(), moveDescription, card.getType());
                    if (card.getFinisher()) {
                      finishers.add(move);
                    } else if (card.getSignature()) {
                      trademarks.add(move);
                    } else {
                      commonMoves.add(move);
                    }
                  }));
    } catch (RuntimeException ignored) {
      // Decks not initialized on this entity (detached JPA context); moveset left empty.
    }

    ms.setFinishers(finishers);
    ms.setTrademarks(trademarks);
    ms.setCommonMoves(commonMoves);

    return ms;
  }
}
