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
package com.github.javydreamercsw.management.sync;

/**
 * Ordered seed-data contributor. DataInitializer calls each bean's sync() in @Order sequence.
 *
 * <p><b>Detached-entity trap:</b> implementations have no transaction of their own — every
 * repository call runs in its own short-lived transaction, so any entity returned is detached the
 * moment the next repository call starts. Iterating a lazy collection ({@code getDecks()}, {@code
 * getMembers()}, a LAZY {@code @ManyToOne} like {@code Segment.getShow()}) on such an entity throws
 * LazyInitializationException at boot. Route the access through a fetch-join repository finder
 * instead (see {@code WrestlerRepository.findAllWithAlignments()}, {@code
 * DeckRepository.findByWrestlerWithCards()}, {@code TeamRepository.findByNameWithMembers()}) —
 * {@code ProdDumpBootSyncIT} boots against a production dump and catches violations.
 */
public interface DataSyncContributor {
  void sync();
}
