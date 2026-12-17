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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("WrestlerDTO unit tests")
class WrestlerDTOTest {

  @Test
  @DisplayName("nameOnly creates DTO with only id and name populated")
  void nameOnly_populatesOnlyIdAndName() {
    Wrestler wrestler = mock(Wrestler.class);
    when(wrestler.getId()).thenReturn(99L);
    when(wrestler.getName()).thenReturn("Stone Cold Steve Austin");

    WrestlerDTO dto = WrestlerDTO.nameOnly(wrestler);

    assertThat(dto.getId()).isEqualTo(99L);
    assertThat(dto.getName()).isEqualTo("Stone Cold Steve Austin");
    assertThat(dto.getMoveSet()).isNull();
    assertThat(dto.getAlignment()).isNull();
    assertThat(dto.getTier()).isNull();
  }

  @Test
  @DisplayName("WrestlerDTO constructor silently handles detached entity with uninitialized decks")
  void constructor_handlesDetachedEntityGracefully() {
    Wrestler wrestler = mock(Wrestler.class);
    when(wrestler.getId()).thenReturn(1L);
    when(wrestler.getName()).thenReturn("Detached Wrestler");
    when(wrestler.getDecks())
        .thenThrow(new RuntimeException("simulated LazyInitializationException"));

    WrestlerDTO dto = new WrestlerDTO(wrestler);

    assertThat(dto.getMoveSet()).isNotNull();
    assertThat(dto.getMoveSet().getFinishers()).isEmpty();
    assertThat(dto.getMoveSet().getTrademarks()).isEmpty();
    assertThat(dto.getMoveSet().getCommonMoves()).isEmpty();
  }
}
