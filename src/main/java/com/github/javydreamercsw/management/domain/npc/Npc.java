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
package com.github.javydreamercsw.management.domain.npc;

import com.github.javydreamercsw.base.domain.AbstractEntity;
import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.management.domain.campaign.AlignmentType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "npc")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Npc extends AbstractEntity<Long> {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Getter
  private Long id;

  @Column(unique = true, nullable = false)
  private String name;

  @Column(name = "expansion_code", nullable = false)
  @Builder.Default
  private String expansionCode = "BASE_GAME";

  @Column(length = 4000)
  private String description;

  @Column private String imageUrl;

  @Column(nullable = false)
  private String
      npcType; // Used for the NPC's role (e.g., Referee, Commentator, Commissioner, Other)

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  @Builder.Default
  private Gender gender = Gender.MALE;

  @Enumerated(EnumType.STRING)
  @Column(name = "alignment", nullable = false)
  @Builder.Default
  private AlignmentType alignment = AlignmentType.NEUTRAL;

  @Column(name = "is_active", nullable = false)
  @Builder.Default
  private boolean isActive = true;

  @Convert(converter = NpcAttributesConverter.class)
  @Column(columnDefinition = "TEXT")
  @Builder.Default
  private Map<String, Object> attributes = new HashMap<>();

  /**
   * Optional TTS voice name used when this NPC speaks narration. Falls back to the system default.
   */
  @Column(name = "tts_voice", length = 100)
  private String ttsVoice;

  /**
   * Seed verify mode: SHA-256 over the seed-owned field values as shipped by the seed payload. NULL
   * means a pre-fingerprint-era (legacy) or user-created row.
   */
  @Column(name = "seed_fingerprint", length = 64)
  private String seedFingerprint;

  @PrePersist
  protected void onCreate() {
    if (expansionCode == null) {
      expansionCode = "BASE_GAME";
    }
  }
}
