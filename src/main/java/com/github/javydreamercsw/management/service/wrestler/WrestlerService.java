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
package com.github.javydreamercsw.management.service.wrestler;

import com.github.javydreamercsw.base.domain.account.Account;
import com.github.javydreamercsw.base.domain.account.AccountRepository;
import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.base.domain.wrestler.TierBoundaryRepository;
import com.github.javydreamercsw.base.domain.wrestler.WrestlerTier;
import com.github.javydreamercsw.base.image.DefaultImageService;
import com.github.javydreamercsw.base.image.ImageCategory;
import com.github.javydreamercsw.base.image.ImageResolution;
import com.github.javydreamercsw.base.security.SecurityUtils;
import com.github.javydreamercsw.management.config.CacheConfig;
import com.github.javydreamercsw.management.domain.campaign.AlignmentType;
import com.github.javydreamercsw.management.domain.campaign.WrestlerAlignment;
import com.github.javydreamercsw.management.domain.campaign.WrestlerAlignmentRepository;
import com.github.javydreamercsw.management.domain.injury.Injury;
import com.github.javydreamercsw.management.domain.injury.InjurySeverity;
import com.github.javydreamercsw.management.domain.show.segment.rule.BumpSource;
import com.github.javydreamercsw.management.domain.team.TeamRepository;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.universe.UniverseRepository;
import com.github.javydreamercsw.management.domain.universe.UniverseWrestlerExclusionRepository;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerStateRepository;
import com.github.javydreamercsw.management.event.dto.FanAwardedEvent;
import com.github.javydreamercsw.management.event.dto.WrestlerBumpEvent;
import com.github.javydreamercsw.management.event.dto.WrestlerBumpHealedEvent;
import com.github.javydreamercsw.management.service.injury.InjuryService;
import com.github.javydreamercsw.management.service.legacy.LegacyService;
import com.github.javydreamercsw.management.service.ranking.TierRecalculationService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.universe.UniverseSettingsService;
import com.github.javydreamercsw.utils.DiceBag;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class WrestlerService {

  private final WrestlerRepository wrestlerRepository;
  private final TeamRepository teamRepository;
  private final WrestlerStateRepository wrestlerStateRepository;
  private final TierBoundaryRepository tierBoundaryRepository;
  private final ApplicationEventPublisher eventPublisher;
  private final TierRecalculationService tierRecalculationService;
  private final DefaultImageService imageService;
  private final LegacyService legacyService;
  private final InjuryService injuryService;
  private final SecurityUtils securityUtils;
  private final UniverseRepository universeRepository;
  private final WrestlerAlignmentRepository wrestlerAlignmentRepository;
  private final UniverseContextService universeContextService;
  private final UniverseWrestlerExclusionRepository wrestlerExclusionRepository;
  private final UniverseSettingsService universeSettingsService;
  private final AccountRepository accountRepository;

  @Autowired
  public WrestlerService(
      final WrestlerRepository wrestlerRepository,
      final TeamRepository teamRepository,
      final WrestlerStateRepository wrestlerStateRepository,
      final TierBoundaryRepository tierBoundaryRepository,
      final ApplicationEventPublisher eventPublisher,
      final TierRecalculationService tierRecalculationService,
      final DefaultImageService imageService,
      final LegacyService legacyService,
      @Lazy final InjuryService injuryService,
      final SecurityUtils securityUtils,
      final UniverseRepository universeRepository,
      final WrestlerAlignmentRepository wrestlerAlignmentRepository,
      final UniverseContextService universeContextService,
      final UniverseWrestlerExclusionRepository wrestlerExclusionRepository,
      final UniverseSettingsService universeSettingsService,
      final AccountRepository accountRepository) {
    this.wrestlerRepository = wrestlerRepository;
    this.teamRepository = teamRepository;
    this.wrestlerStateRepository = wrestlerStateRepository;
    this.tierBoundaryRepository = tierBoundaryRepository;
    this.eventPublisher = eventPublisher;
    this.tierRecalculationService = tierRecalculationService;
    this.imageService = imageService;
    this.legacyService = legacyService;
    this.injuryService = injuryService;
    this.securityUtils = securityUtils;
    this.universeRepository = universeRepository;
    this.wrestlerAlignmentRepository = wrestlerAlignmentRepository;
    this.universeContextService = universeContextService;
    this.wrestlerExclusionRepository = wrestlerExclusionRepository;
    this.universeSettingsService = universeSettingsService;
    this.accountRepository = accountRepository;
  }

  @CacheEvict(
      value = {CacheConfig.WRESTLERS_CACHE, CacheConfig.WRESTLER_STATS_CACHE},
      allEntries = true)
  public void evictWrestlerCache() {}

  @Transactional
  @CacheEvict(
      value = {CacheConfig.WRESTLERS_CACHE, CacheConfig.WRESTLER_STATS_CACHE},
      allEntries = true)
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_SYSTEM')")
  public Wrestler save(@NonNull final Wrestler wrestler) {
    return wrestlerRepository.save(wrestler);
  }

  @Transactional
  @CacheEvict(
      value = {CacheConfig.WRESTLERS_CACHE, CacheConfig.WRESTLER_STATS_CACHE},
      allEntries = true)
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER')")
  public void setActive(final Long id, final boolean active) {
    wrestlerRepository
        .findById(id)
        .ifPresent(wrestler -> {
          wrestler.setActive(active);
          wrestlerRepository.save(wrestler);
        });
  }

  @Transactional
  @CacheEvict(
      value = {CacheConfig.WRESTLERS_CACHE, CacheConfig.WRESTLER_STATS_CACHE},
      allEntries = true)
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_SYSTEM')")
  public void delete(@NonNull final Long id) {
    // Disband teams left short-handed by this delete. The legacy wrestler1/2 columns cascaded
    // the whole team row away with the wrestler; under team_member only the membership rows
    // cascade, so the team row would survive as an empty ACTIVE husk that NPEs every roster
    // pool reading its members (segment editor, rankings, tournament registry). A below-size
    // team is disbanded rather than deleted — title_reign and tournament_entry may still
    // reference it (no cascade on those FKs), and a disband keeps the lineage readable.
    wrestlerRepository
        .findById(id)
        .ifPresent(wrestler ->
            teamRepository
                .findByWrestler(wrestler)
                .forEach(team -> {
                  long remaining =
                      team.getMembers().stream()
                          .filter(member -> !member.getWrestler().getId().equals(id))
                          .count();
                  if (team.getTeamSize() != null
                      && remaining < team.getTeamSize().getMemberCount()) {
                    team.disband();
                    teamRepository.save(team);
                    log.info(
                        "Disbanded team '{}' — member '{}' deleted left it below its"
                            + " declared size",
                        team.getName(),
                        wrestler.getName());
                  }
                }));
    wrestlerRepository.deleteById(id);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public Optional<Wrestler> findById(@NonNull final Long id) {
    return wrestlerRepository.findById(id);
  }

  /**
   * Find wrestler by ID with decks and cards eagerly loaded. Safe to call from non-transactional
   * contexts (e.g. Vaadin view layer) — no LazyInitializationException on deck/card access.
   */
  @PreAuthorize("isAuthenticated()")
  @Transactional(readOnly = true)
  public Optional<Wrestler> findByIdWithDecks(final Long id) {
    return wrestlerRepository.findByIdWithDecks(id);
  }

  /** Find wrestler by ID and fetch injuries and status cards. */
  @PreAuthorize("isAuthenticated()")
  @Transactional(readOnly = true)
  public Optional<Wrestler> findByIdWithDetails(final Long id) {
    Optional<Wrestler> wrestler = wrestlerRepository.findByIdWithStatuses(id);
    wrestler.ifPresent(w -> {
      w.getStatuses().size();
      w.getWrestlerStates()
          .forEach(state -> {
            if (state.getManager() != null) {
              state.getManager().getId();
            }
          });
      w.getAlignments().size();
    });
    return wrestler;
  }

  /** Get all wrestlers (alias for findAll for UI compatibility). */
  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.WRESTLERS_CACHE, key = "'all'")
  public List<Wrestler> getAllWrestlers() {
    return wrestlerRepository.findAll();
  }

  /**
   * Returns all active wrestlers with their {@code alignments} collection eagerly loaded, safe to
   * call from detached / non-transactional contexts such as Vaadin views. Uses a single JOIN FETCH
   * query to avoid LazyInitializationException when {@link Wrestler#getAlignment()} is called after
   * the session closes.
   */
  @PreAuthorize("isAuthenticated()")
  @Transactional(readOnly = true)
  public List<Wrestler> findAllActiveWithAlignments() {
    return wrestlerRepository.findAllWithAlignments().stream()
        .filter(w -> Boolean.TRUE.equals(w.getActive()))
        .toList();
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.WRESTLERS_CACHE, key = "'active'")
  public List<Wrestler> findAllActiveWrestlers() {
    return wrestlerRepository.findAllByActiveTrue();
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public Map<Long, WrestlerState> getStateMapByUniverseId(@NonNull final Long universeId) {
    return wrestlerStateRepository.findByUniverseIdWithWrestler(universeId).stream()
        .filter(s -> s.getWrestler() != null)
        .collect(
            Collectors.toMap(
                s -> s.getWrestler().getId(), s -> s, (existing, duplicate) -> existing));
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public Optional<Wrestler> findByName(@NonNull final String name) {
    return wrestlerRepository.findByName(name);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.WRESTLERS_CACHE, key = "'all'")
  public List<Wrestler> findAll() {
    return wrestlerRepository.findAll();
  }

  /** Case-insensitive name search backing the wrestler list view's search box. */
  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public Page<Wrestler> searchWrestlers(
      @NonNull final String searchTerm, @NonNull final Pageable pageable) {
    return wrestlerRepository.findByNameContainingIgnoreCase(searchTerm, pageable);
  }

  // ==================== ATW RPG METHODS ====================

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public List<Wrestler> findAllByAccount(@NonNull final Account account) {
    return wrestlerRepository.findByAccount(account);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public List<Wrestler> findAllIncludingInactive() {
    return wrestlerRepository.findAll();
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public Page<Wrestler> findPageFiltered(
      @Nullable final Collection<String> enabledExpansionCodes,
      @Nullable final Collection<Long> excludedIds,
      final Pageable pageable) {
    return findPageFiltered(enabledExpansionCodes, excludedIds, null, pageable);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public Page<Wrestler> findPageFiltered(
      @Nullable final Collection<String> enabledExpansionCodes,
      @Nullable final Collection<Long> excludedIds,
      @Nullable final String searchTerm,
      final Pageable pageable) {
    Specification<Wrestler> spec = filteredSpec(enabledExpansionCodes, excludedIds, searchTerm);
    return wrestlerRepository.findAll(spec, pageable);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public long countFiltered(
      @Nullable final Collection<String> enabledExpansionCodes,
      @Nullable final Collection<Long> excludedIds) {
    return countFiltered(enabledExpansionCodes, excludedIds, null);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public long countFiltered(
      @Nullable final Collection<String> enabledExpansionCodes,
      @Nullable final Collection<Long> excludedIds,
      @Nullable final String searchTerm) {
    return wrestlerRepository.count(filteredSpec(enabledExpansionCodes, excludedIds, searchTerm));
  }

  private Specification<Wrestler> filteredSpec(
      @Nullable final Collection<String> enabledExpansionCodes,
      @Nullable final Collection<Long> excludedIds,
      @Nullable final String searchTerm) {
    Specification<Wrestler> spec =
        (root, query, cb) -> {
          List<Predicate> predicates = new ArrayList<>();
          if (enabledExpansionCodes != null && !enabledExpansionCodes.isEmpty()) {
            predicates.add(root.get("expansionCode").in(enabledExpansionCodes));
          }
          if (excludedIds != null && !excludedIds.isEmpty()) {
            predicates.add(root.get("id").in(excludedIds).not());
          }
          if (searchTerm != null && !searchTerm.trim().isEmpty()) {
            predicates.add(
                cb.like(
                    cb.lower(root.get("name")),
                    "%" + searchTerm.trim().toLowerCase(Locale.ROOT) + "%"));
          }
          return cb.and(predicates.toArray(new Predicate[0]));
        };
    return spec;
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public List<Wrestler> findAllFiltered(
      @Nullable final AlignmentType alignmentType,
      final @Nullable Gender gender,
      @Nullable final Long universeId) {
    return findAllFiltered(alignmentType, gender, universeId, (String) null, null);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public List<Wrestler> findAllFiltered(
      @Nullable final AlignmentType alignmentType,
      final @Nullable Gender gender,
      @Nullable final String expansionCode) {
    return findAllFiltered(alignmentType, gender, null, expansionCode, null);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public List<Wrestler> findAllFiltered(
      @Nullable final AlignmentType alignmentType,
      final @Nullable Gender gender,
      @Nullable final Long universeId,
      @Nullable final String expansionCode) {
    return findAllFiltered(alignmentType, gender, universeId, expansionCode, null);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public List<Wrestler> findAllFiltered(
      @Nullable final AlignmentType alignmentType,
      final @Nullable Gender gender,
      @NonNull final Long universeId,
      @Nullable final Set<Wrestler> includedWrestlers) {
    return findAllFiltered(alignmentType, gender, universeId, null, includedWrestlers);
  }

  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public List<Wrestler> findAllFiltered(
      @Nullable final AlignmentType alignmentType,
      final @Nullable Gender gender,
      @Nullable final Long universeId,
      @Nullable final String expansionCode,
      @Nullable final Set<Wrestler> includedWrestlers) {
    final Long finalUniverseId =
        universeId != null ? universeId : universeContextService.getCurrentUniverseId();

    // Load excluded wrestler IDs for this universe once, outside the stream.
    // includedWrestlers acts as a force-include override (e.g. already-assigned segment
    // participants) that bypasses both the exclusion list and all other filters.
    final Set<Long> excludedIds =
        wrestlerExclusionRepository.findExcludedWrestlerIdsByUniverseId(finalUniverseId);

    // When no specific expansionCode is requested, restrict to the universe's enabled expansions.
    final Set<String> enabledExpansionCodes;
    if (expansionCode == null) {
      Universe universe = universeRepository.findById(finalUniverseId).orElse(null);
      enabledExpansionCodes =
          universe != null
              ? universeSettingsService.getEnabledExpansionCodesForUniverse(universe)
              : null;
    } else {
      enabledExpansionCodes = null;
    }

    return findAllActiveWrestlers().stream()
        .filter(w -> {
          if (includedWrestlers != null && includedWrestlers.contains(w)) {
            return true;
          }

          if (excludedIds.contains(w.getId())) {
            return false;
          }

          boolean matchesAlignment = alignmentType == null;
          if (alignmentType != null) {
            // Fetch alignment for specific universe
            Optional<WrestlerAlignment> alignment =
                wrestlerAlignmentRepository.findByWrestlerAndUniverseId(w, finalUniverseId);
            if (alignment.isPresent()) {
              matchesAlignment = alignment.get().getAlignmentType() == alignmentType;
            } else {
              // Fallback to wrestler's default alignment if no universe-specific one found
              matchesAlignment =
                  w.getAlignment() != null && w.getAlignment().getAlignmentType() == alignmentType;
            }
          }

          boolean matchesGender = gender == null || w.getGender() == gender;
          boolean matchesExpansion =
              expansionCode != null
                  ? expansionCode.equals(w.getExpansionCode())
                  : (enabledExpansionCodes == null
                      || enabledExpansionCodes.isEmpty()
                      || enabledExpansionCodes.contains(w.getExpansionCode()));
          return matchesAlignment && matchesGender && matchesExpansion;
        })
        .sorted(Comparator.comparing(Wrestler::getName))
        .toList();
  }

  @Transactional
  @CacheEvict(
      value = {CacheConfig.WRESTLERS_CACHE, CacheConfig.WRESTLER_STATS_CACHE},
      allEntries = true)
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_SYSTEM')")
  public Wrestler createWrestler(
      @NonNull final String name, @NonNull final Boolean isPlayer, final String description) {
    Wrestler wrestler = new Wrestler();
    wrestler.setName(name);
    wrestler.setIsPlayer(isPlayer);
    wrestler.setDescription(description);
    wrestler.setStartingHealth(15);
    wrestler.setStartingStamina(15);
    wrestler.setDeckSize(15);
    wrestler.setLowHealth(4);
    wrestler.setLowStamina(4);
    wrestler.setActive(true);
    return wrestlerRepository.save(wrestler);
  }

  @Transactional
  @CacheEvict(
      value = {CacheConfig.WRESTLERS_CACHE, CacheConfig.WRESTLER_STATS_CACHE},
      allEntries = true)
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_SYSTEM')")
  public Wrestler createWrestler(
      @NonNull final String name,
      @NonNull final Boolean isPlayer,
      final String description,
      @NonNull final WrestlerTier tier,
      final Universe universe) {
    Wrestler wrestler = createWrestler(name, isPlayer, description);
    if (universe != null) {
      WrestlerState state = getOrCreateState(wrestler.getId(), universe.getId());
      state.setTier(tier);
      wrestlerStateRepository.save(state);
    }
    return wrestler;
  }

  @Transactional
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_SYSTEM')")
  public void setAccountForWrestler(@NonNull final Long wrestlerId, final Long accountId) {
    wrestlerRepository
        .findById(wrestlerId)
        .ifPresent(w -> {
          Account previousOwner = w.getAccount();
          if (accountId != null) {
            accountRepository
                .findById(accountId)
                .ifPresent(account -> {
                  // Sweep a stale pointer: if the wrestler was reassigned from another
                  // account that still lists this wrestler as its active one, clear
                  // that pointer so the old account does not keep claiming it.
                  if (previousOwner != null
                      && !previousOwner.equals(account)
                      && wrestlerId.equals(previousOwner.getActiveWrestlerId())) {
                    previousOwner.setActiveWrestlerId(null);
                    accountRepository.save(previousOwner);
                  }
                  w.setAccount(account);
                  // Keep the legacy flag aligned with ownership — the column stays truthful
                  // for as long as it exists, and readers of the raw flag see one story.
                  w.setIsPlayer(true);
                  log.info("Setting account {} for wrestler {}", accountId, wrestlerId);
                });
          } else {
            // Unassigning leaves the same stale-pointer problem behind: clear the old
            // account's active pointer too.
            if (previousOwner != null && wrestlerId.equals(previousOwner.getActiveWrestlerId())) {
              previousOwner.setActiveWrestlerId(null);
              accountRepository.save(previousOwner);
            }
            w.setAccount(null);
            w.setIsPlayer(false);
          }
          wrestlerRepository.save(w);
        });
  }

  /**
   * Get or create a WrestlerState for a wrestler in a specific universe.
   *
   * @param wrestlerId The wrestler's ID
   * @param universeId The universe's ID
   * @return The WrestlerState
   */
  @Transactional
  public WrestlerState getOrCreateState(
      @NonNull final Long wrestlerId, @NonNull final Long universeId) {
    Optional<WrestlerState> existing =
        wrestlerStateRepository.findByWrestlerIdAndUniverseId(wrestlerId, universeId);
    if (existing.isPresent()) {
      return existing.get();
    }

    // Fallback for missing entities during tests/sync
    Wrestler wrestler = wrestlerRepository.findById(wrestlerId).orElse(null);
    Universe universe = universeRepository.findById(universeId).orElse(null);

    if (wrestler == null || universe == null) {
      String msg =
          "Cannot create persistent WrestlerState: Wrestler %d or Universe %d not found."
              .formatted(wrestlerId, universeId);
      log.error(msg);
      throw new IllegalStateException(msg);
    }

    WrestlerState newState =
        WrestlerState.builder()
            .wrestler(wrestler)
            .universe(universe)
            .fans(0L)
            .tier(WrestlerTier.ROOKIE)
            .bumps(0)
            .physicalCondition(100)
            .build();
    return wrestlerStateRepository.save(newState);
  }

  /**
   * Award fans to a wrestler in a specific universe.
   *
   * @param wrestlerId The wrestler's ID
   * @param universeId The universe's ID
   * @param fans The number of fans to award (can be negative)
   * @return The updated state, or empty if not found
   */
  @Transactional
  @Caching(
      evict = {
        @CacheEvict(value = CacheConfig.WRESTLERS_CACHE, key = "#wrestlerId"),
        @CacheEvict(
            value = CacheConfig.WRESTLER_STATS_CACHE,
            key = "#wrestlerId + ':' + #universeId")
      })
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER')")
  public Optional<WrestlerState> awardFans(
      @NonNull final Long wrestlerId, @NonNull final Long universeId, @NonNull final Long fans) {
    WrestlerState state = getOrCreateState(wrestlerId, universeId);
    long tempFans = fans;
    if (fans > 0) {
      tempFans =
          (long) (fans * (1.0 + (state.getMorale() != null ? state.getMorale() : 100.0) / 500.0));
    }

    long totalFans = state.getFans() + tempFans;
    if (totalFans < 0) {
      totalFans = 0;
    }

    log.debug(
        "Awarding {} fans to wrestler {} in universe {}. New total: {}",
        tempFans,
        wrestlerId,
        universeId,
        totalFans);

    state.setFans(totalFans);
    tierRecalculationService.recalculateTier(state);
    WrestlerState savedState = wrestlerStateRepository.save(state);
    eventPublisher.publishEvent(new FanAwardedEvent(this, savedState, tempFans));

    return Optional.of(savedState);
  }

  /**
   * Add a bump to a wrestler, potentially leading to an injury.
   *
   * @param wrestlerId The wrestler's ID
   * @param universeId The universe's ID
   * @return The updated state, or empty if not found
   */
  @Transactional
  @Caching(
      evict = {
        @CacheEvict(value = CacheConfig.WRESTLERS_CACHE, key = "#wrestlerId"),
        @CacheEvict(
            value = CacheConfig.WRESTLER_STATS_CACHE,
            key = "#wrestlerId + ':' + #universeId")
      })
  public Optional<WrestlerState> addBump(
      @NonNull final Long wrestlerId, @NonNull final Long universeId) {
    return addBump(wrestlerId, universeId, BumpSource.MANUAL);
  }

  @Caching(
      evict = {
        @CacheEvict(value = CacheConfig.WRESTLERS_CACHE, key = "#wrestlerId"),
        @CacheEvict(
            value = CacheConfig.WRESTLER_STATS_CACHE,
            key = "#wrestlerId + ':' + #universeId")
      })
  public Optional<WrestlerState> addBump(
      @NonNull final Long wrestlerId,
      @NonNull final Long universeId,
      @NonNull final BumpSource source) {
    WrestlerState state = getOrCreateState(wrestlerId, universeId);

    if (state.addBump()) {
      injuryService.createInjuryFromBumps(wrestlerId, universeId);
    }

    WrestlerState savedState = wrestlerStateRepository.save(state);
    eventPublisher.publishEvent(new WrestlerBumpEvent(this, savedState, source));

    return Optional.of(savedState);
  }

  /**
   * Heal a bump for a wrestler.
   *
   * @param wrestlerId The wrestler's ID
   * @param universeId The universe's ID
   * @return The updated state, or empty if not found
   */
  @Transactional
  @Caching(
      evict = {
        @CacheEvict(value = CacheConfig.WRESTLERS_CACHE, key = "#wrestlerId"),
        @CacheEvict(
            value = CacheConfig.WRESTLER_STATS_CACHE,
            key = "#wrestlerId + ':' + #universeId")
      })
  public Optional<WrestlerState> healBump(
      @NonNull final Long wrestlerId, @NonNull final Long universeId) {
    WrestlerState state = getOrCreateState(wrestlerId, universeId);
    if (state.getBumps() > 0) {
      state.setBumps(state.getBumps() - 1);
      WrestlerState savedState = wrestlerStateRepository.save(state);
      eventPublisher.publishEvent(new WrestlerBumpHealedEvent(this, savedState));
      return Optional.of(savedState);
    }
    // Debug, not warn: callers probe for available bumps before healing; 0 bumps is a
    // normal outcome of the recovery roll, not an error condition.
    log.debug(
        "Wrestler {} has 0 bumps in universe {}, cannot heal further.", wrestlerId, universeId);
    return Optional.of(state);
  }

  /**
   * ATW recovery roll for NPC wrestlers after a show. Rolls one die per point of the wrestler's
   * Resilience attribute; each die showing 4+ counts as 1 success (Focus Tokens are not
   * implemented). Per the ATW rules: 2+ successes heal 1 active Injury (prioritized over bumps);
   * otherwise each success removes 1 Bump Token (max 2).
   *
   * @param wrestlerId The wrestler's ID
   * @param universeId The universe's ID
   * @param diceBag The dice bag to use (must hold one die per Resilience point)
   * @return What the recovery roll healed
   */
  @Transactional
  @Caching(
      evict = {
        @CacheEvict(value = CacheConfig.WRESTLERS_CACHE, key = "#wrestlerId"),
        @CacheEvict(
            value = CacheConfig.WRESTLER_STATS_CACHE,
            key = "#wrestlerId + ':' + #universeId")
      })
  public NpcRecoveryResult performNpcRecovery(
      @NonNull final Long wrestlerId,
      @NonNull final Long universeId,
      @NonNull final DiceBag diceBag) {
    diceBag.roll();
    int[] rolls = diceBag.getLastRoll() != null ? diceBag.getLastRoll() : new int[0];
    int successes = 0;
    for (int roll : rolls) {
      if (roll >= 4) {
        successes++;
      }
    }
    log.debug(
        "NPC recovery for wrestler {} in universe {}: rolls={}, successes={}",
        wrestlerId,
        universeId,
        Arrays.toString(rolls),
        successes);

    NpcRecoveryResult result = new NpcRecoveryResult(successes, false, 0);

    if (successes >= 2) {
      // 2 successes: 1 Injury OR 2 bumps (injury is more severe — heal it first, per ATW rules)
      List<Injury> activeInjuries =
          injuryService.getActiveInjuriesForWrestler(wrestlerId, universeId);
      if (!activeInjuries.isEmpty()) {
        Injury injury = activeInjuries.getFirst();
        injuryService.healInjuryFree(injury.getId());
        result = new NpcRecoveryResult(successes, true, 0);
        log.info(
            "NPC recovery healed injury {} (id {}) for wrestler {} in universe {} ({} successes)",
            injury.getName(),
            injury.getId(),
            wrestlerId,
            universeId,
            successes);
        return result;
      }
    }

    // 1 success: 1 bump. 2 successes (no injuries): 2 bumps.
    if (successes >= 1) {
      int bumpsToHeal = Math.min(successes, 2);
      int bumpsHealed = 0;
      for (int i = 0; i < bumpsToHeal; i++) {
        WrestlerState state = getOrCreateState(wrestlerId, universeId);
        if (state.getBumps() > 0) {
          healBump(wrestlerId, universeId);
          bumpsHealed++;
        } else {
          break;
        }
      }
      result = new NpcRecoveryResult(successes, false, bumpsHealed);
    }
    return result;
  }

  /** Outcome of an NPC post-show recovery roll. */
  public record NpcRecoveryResult(int successes, boolean injuryHealed, int bumpsHealed) {}

  /**
   * Whether the wrestler is bookable for a show in the given universe: no active moderate, severe,
   * or critical injury and physical condition at or above {@code conditionThreshold}. Minor
   * injuries are bookable; local planning gives healthy alternatives preference.
   *
   * <p>Canonical availability predicate — the AI planning scrub, the approval-time warning pass,
   * the briefcase cash-in advisor, and the tournament booking funnel all consult this one method so
   * no two layers can disagree about who is out. A healed injury is history and never blocks. A
   * wrestler with no condition data yet counts as available (nothing to judge them below).
   *
   * @param wrestlerId the wrestler to check (null-safe: a null id reads as unavailable)
   * @param universeId the universe the show belongs to
   * @param conditionThreshold the minimum physical condition from the game settings
   * @return {@code true} when the wrestler may be booked this show
   */
  public boolean isAvailableForBooking(
      @Nullable final Long wrestlerId,
      @Nullable final Long universeId,
      final int conditionThreshold) {
    if (wrestlerId == null || universeId == null) {
      return false;
    }
    if (injuryService.getActiveInjuriesForWrestler(wrestlerId, universeId).stream()
        .anyMatch(injury -> injury.getSeverity() != InjurySeverity.MINOR)) {
      return false;
    }
    // Read-only: a missing state (no condition data yet) cannot be judged below-threshold —
    // treat as available rather than minting state rows from an availability probe.
    return wrestlerStateRepository
        .findByWrestlerIdAndUniverseId(wrestlerId, universeId)
        .map(state -> state.getPhysicalCondition() >= conditionThreshold)
        .orElse(true);
  }

  @Caching(
      evict = {
        @CacheEvict(value = CacheConfig.WRESTLERS_CACHE, key = "#wrestlerId"),
        @CacheEvict(
            value = CacheConfig.WRESTLER_STATS_CACHE,
            key = "#wrestlerId + ':' + #universeId")
      })
  @Transactional
  public Optional<WrestlerState> recoverCondition(
      @NonNull final Long wrestlerId, @NonNull final Long universeId, final int amount) {
    WrestlerState state = getOrCreateState(wrestlerId, universeId);
    int recovered = Math.min(100, state.getPhysicalCondition() + amount);
    state.setPhysicalCondition(recovered);
    log.debug(
        "Recovered condition for wrestler {} in universe {} by {}% (new: {}%)",
        wrestlerId, universeId, amount, recovered);
    return Optional.of(wrestlerStateRepository.save(state));
  }

  /**
   * Get all active wrestlers in a specific universe by their tier.
   *
   * @param tier The tier to filter by
   * @param universeId The universe ID
   * @return List of wrestlers
   */
  @Transactional(readOnly = true)
  public List<Wrestler> getWrestlersByTier(
      @NonNull final WrestlerTier tier, @NonNull final Long universeId) {
    return wrestlerStateRepository.findByUniverseIdAndTier(universeId, tier).stream()
        .map(WrestlerState::getWrestler)
        .toList();
  }

  /**
   * Get all active player-controlled wrestlers in a specific universe.
   *
   * @param universeId The universe ID
   * @return List of wrestlers
   */
  @Transactional(readOnly = true)
  public List<Wrestler> getPlayerWrestlers(@NonNull final Long universeId) {
    return wrestlerStateRepository.findByWrestlerIsPlayerTrueAndUniverseId(universeId).stream()
        .map(WrestlerState::getWrestler)
        .toList();
  }

  /**
   * Get all active NPC wrestlers in a specific universe.
   *
   * @param universeId The universe ID
   * @return List of wrestlers
   */
  @Transactional(readOnly = true)
  public List<Wrestler> getNpcWrestlers(@NonNull final Long universeId) {
    return wrestlerStateRepository.findByWrestlerIsPlayerFalseAndUniverseId(universeId).stream()
        .map(WrestlerState::getWrestler)
        .toList();
  }

  /**
   * Spend fans for a wrestler in a specific universe.
   *
   * @param wrestlerId The wrestler's ID
   * @param universeId The universe's ID
   * @param cost The number of fans to spend
   * @return true if successful
   */
  @Transactional
  public boolean spendFans(
      @NonNull final Long wrestlerId, @NonNull final Long universeId, @NonNull final Long cost) {
    return awardFans(wrestlerId, universeId, -cost).isPresent();
  }

  /**
   * Recalibrate the wrestler image path if needed.
   *
   * @param wrestler The wrestler
   * @return The resolved image source
   */
  public ImageResolution resolveWrestlerImage(@NonNull final Wrestler wrestler) {
    return imageService.resolveImage(wrestler.getName(), ImageCategory.WRESTLER);
  }

  /** Resolves an image for any entity by name and category. */
  public ImageResolution resolveImage(
      @NonNull final String name, @NonNull final ImageCategory category) {
    return imageService.resolveImage(name, category);
  }

  /**
   * Returns true when the wrestler has any HEEL alignment record with no campaign association. Uses
   * a direct repository query so it is safe to call outside an active Hibernate session and
   * tolerates duplicate alignment rows (wrestlers may have both NEUTRAL and HEEL records due to
   * seed re-runs).
   */
  public boolean isHeel(@NonNull final Wrestler wrestler) {
    boolean result =
        wrestlerAlignmentRepository.existsByWrestlerAndAlignmentTypeAndCampaignIsNull(
            wrestler, AlignmentType.HEEL);
    log.info("isHeel {} id={} → {}", wrestler.getName(), wrestler.getId(), result);
    return result;
  }

  /**
   * Recalibrates all wrestler fan counts in a universe based on their recent performance.
   *
   * @param universeId The universe ID
   */
  @Transactional
  public void recalibrateFanCounts(@NonNull final Long universeId) {
    List<Wrestler> wrestlers = findAll();
    WrestlerTier[] tiers = WrestlerTier.values();
    for (Wrestler w : wrestlers) {
      WrestlerState state = getOrCreateState(w.getId(), universeId);
      WrestlerTier currentTier = state.getTier();
      // ICON is demoted one tier down; all others reset to their tier's minimum
      if (currentTier.ordinal() > 0 && currentTier == WrestlerTier.ICON) {
        state.setFans(tiers[currentTier.ordinal() - 1].getMinFans());
      } else {
        state.setFans(currentTier.getMinFans());
      }
      wrestlerStateRepository.save(state);
    }
    log.info("Recalibrated wrestler tiers and fan counts for universe {}.", universeId);
  }

  /**
   * Resets all wrestler fan counts to zero and tier to ROOKIE in a universe.
   *
   * @param universeId The universe ID
   */
  @Transactional
  @CacheEvict(
      value = {CacheConfig.WRESTLERS_CACHE, CacheConfig.WRESTLER_STATS_CACHE},
      allEntries = true)
  public void resetAllFanCountsToZero(@NonNull final Long universeId) {
    wrestlerStateRepository.resetFansAndTierByUniverseId(universeId);
    log.info("Reset all wrestler fan counts to 0 and tier to ROOKIE in universe {}.", universeId);
  }

  /**
   * Resets the physical condition of a wrestler to 100% in a universe.
   *
   * @param wrestlerId The wrestler ID
   * @param universeId The universe ID
   */
  @Transactional
  @CacheEvict(value = CacheConfig.WRESTLER_STATS_CACHE, key = "#wrestlerId + ':' + #universeId")
  public void resetWearAndTear(@NonNull final Long wrestlerId, @NonNull final Long universeId) {
    WrestlerState state = getOrCreateState(wrestlerId, universeId);
    state.setPhysicalCondition(100);
    wrestlerStateRepository.save(state);
    log.debug(
        "Reset physical condition for wrestler {} to 100% in universe {}.", wrestlerId, universeId);
  }

  /**
   * Resets the physical condition of all wrestlers to 100% in a universe.
   *
   * @param universeId The universe ID
   */
  @Transactional
  @CacheEvict(value = CacheConfig.WRESTLER_STATS_CACHE, allEntries = true)
  public void resetAllWearAndTear(@NonNull final Long universeId) {
    wrestlerStateRepository.resetPhysicalConditionByUniverseId(universeId);
    log.info("Reset physical condition for all wrestlers to 100% in universe {}.", universeId);
  }
}
