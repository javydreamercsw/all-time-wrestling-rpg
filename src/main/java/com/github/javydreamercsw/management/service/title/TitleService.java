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
package com.github.javydreamercsw.management.service.title;

import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.base.domain.wrestler.TierBoundary;
import com.github.javydreamercsw.base.domain.wrestler.WrestlerTier;
import com.github.javydreamercsw.base.image.DefaultImageService;
import com.github.javydreamercsw.base.image.ImageCategory;
import com.github.javydreamercsw.management.config.CacheConfig;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.title.ChampionshipType;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.title.TitleReignRepository;
import com.github.javydreamercsw.management.domain.title.TitleRepository;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.universe.UniverseRepository;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.expansion.ExpansionService;
import com.github.javydreamercsw.management.service.ranking.TierBoundaryService;
import com.github.javydreamercsw.management.service.universe.UniverseContextService;
import com.github.javydreamercsw.management.service.universe.UniverseSettingsService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TitleService {

  private final TierBoundaryService tierBoundaryService;
  private final TitleRepository titleRepository;
  private final TitleReignRepository titleReignRepository;
  private final WrestlerRepository wrestlerRepository;
  private final WrestlerService wrestlerService;
  private final UniverseRepository universeRepository;
  private final Clock clock;
  private final DefaultImageService imageService;
  private final ExpansionService expansionService;
  private final UniverseContextService universeContextService;
  private final UniverseSettingsService universeSettingsService;
  private final GameSettingService gameSettingService;

  private Set<String> enabledExpansionCodes() {
    return universeContextService
        .getCurrentUniverse()
        .map(universeSettingsService::getEnabledExpansionCodesForUniverse)
        .orElseGet(() -> new HashSet<>(expansionService.getEnabledExpansionCodes()));
  }

  private Instant currentGameInstant() {
    return gameSettingService.getCurrentGameDate().atStartOfDay(ZoneOffset.UTC).toInstant();
  }

  public boolean isWrestlerEligible(@NonNull final Wrestler wrestler, @NonNull final Title title) {
    if (title.getGender() != null && title.getGender() != wrestler.getGender()) {
      return false;
    }

    if (title.getUniverse() == null) {
      return false;
    }

    // A wrestler is eligible if their tier is the same or higher than the title's tier.
    WrestlerTier wrestlerTier =
        wrestlerService.getOrCreateState(wrestler.getId(), title.getUniverse().getId()).getTier();

    return wrestlerTier.ordinal() >= title.getTier().ordinal();
  }

  @PreAuthorize("isAuthenticated()")
  public boolean titleNameExists(@NonNull final String name) {
    return titleRepository.findByName(name).isPresent();
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public Title createTitle(
      @NonNull final String name,
      @NonNull final String description,
      @NonNull final WrestlerTier tier,
      @NonNull final ChampionshipType type,
      @NonNull final Long universeId) {
    return createTitle(name, description, tier, type, null, universeId);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public Title createTitle(
      @NonNull final String name,
      @NonNull final String description,
      @NonNull final WrestlerTier tier,
      @NonNull final ChampionshipType type,
      final Gender gender,
      @NonNull final Long universeId) {
    Title title = new Title();
    title.setName(name);
    title.setDescription(description);
    title.setTier(tier);
    title.setGender(gender);
    title.setCreationDate(Instant.now(clock));
    title.setChampionshipType(type);
    title.setUniverse(universeRepository.findById(universeId).orElseThrow());
    return titleRepository.save(title);
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.TITLES_CACHE, key = "#id")
  public Optional<Title> getTitleById(@NonNull final Long id) {
    return titleRepository.findById(id);
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.TITLES_CACHE, key = "#name")
  public Optional<Title> findByName(@NonNull final String name) {
    return titleRepository.findByName(name);
  }

  /** Case-insensitive name search backing the title list view's search box. */
  @Transactional(readOnly = true)
  @PreAuthorize("isAuthenticated()")
  public Page<Title> searchTitles(
      @NonNull final String searchTerm, @NonNull final Pageable pageable) {
    return titleRepository.findByNameContainingIgnoreCase(searchTerm, pageable);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public Title save(@NonNull final Title title) {
    if (title.getId() == null && !"CUSTOM".equals(title.getExpansionCode())) {
      // New titles created through the app are custom content (seed sync saves via
      // createTitle/saveAll, which bypass this stamp, so official seed titles keep their
      // expansion codes).
      title.setExpansionCode("CUSTOM");
    }
    return titleRepository.save(title);
  }

  @Transactional
  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER')")
  public void setActive(final Long id, final boolean active) {
    titleRepository
        .findById(id)
        .ifPresent(title -> {
          title.setIsActive(active);
          titleRepository.save(title);
        });
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public List<Title> saveAll(@NonNull final List<Title> titles) {
    return (List<Title>) titleRepository.saveAll(titles);
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.TITLES_CACHE, key = "'all'")
  public List<Title> findAll() {
    return findAll(enabledExpansionCodes());
  }

  /**
   * Returns all titles without any filtering. Used by the seed-provenance manifest generator — the
   * championship fingerprint extraction must see every seeded row regardless of the expansion
   * toggle.
   */
  @PreAuthorize("isAuthenticated()")
  public List<Title> findAllUnfiltered() {
    return (List<Title>) titleRepository.findAll();
  }

  /**
   * Returns all titles stamped with the given expansion code, including inactive ones. Unlike
   * {@link #findAll()}, this ignores the expansion toggle — used by the card export view so the
   * user's custom content prints regardless of the CUSTOM expansion toggle.
   */
  @PreAuthorize("isAuthenticated()")
  public List<Title> findAllByExpansionCode(@NonNull final String expansionCode) {
    return titleRepository.findByExpansionCodeOrderByNameAsc(expansionCode);
  }

  /**
   * Expansion-filtered lookup using caller-supplied codes. Use this from async contexts or request
   * threads where the thread-local universe context is unavailable (e.g. {@link
   * com.github.javydreamercsw.management.ui.view.show.EditSegmentDialog.PreloadedData#load}), so
   * the result isn't cached under the universe-agnostic {@link #findAll()} key and served back to
   * unrelated universes for the cache TTL (mirrors the SegmentTypeService/SegmentRuleService fix
   * for ATW-8djt and the NpcService fix for ATW-uwqv).
   */
  @PreAuthorize("isAuthenticated()")
  public List<Title> findAll(@NonNull final Set<String> enabledExpansionCodes) {
    return ((List<Title>) titleRepository.findAll())
        .stream()
            .filter(t ->
                t.getExpansionCode() == null
                    || enabledExpansionCodes.isEmpty()
                    || enabledExpansionCodes.contains(t.getExpansionCode()))
            .collect(Collectors.toList());
  }

  @PreAuthorize("isAuthenticated()")
  public List<Title> findByUniverse(@NonNull final Universe universe) {
    return titleRepository.findByUniverse(universe);
  }

  @PreAuthorize("isAuthenticated()")
  public Page<Title> getAllTitles(final Pageable pageable) {
    return titleRepository.findAll(pageable);
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.TITLES_CACHE, key = "'active'")
  public List<Title> getActiveTitles() {
    return titleRepository.findByIsActiveTrue();
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.TITLES_CACHE, key = "'vacant'")
  public List<Title> getVacantTitles() {
    return titleRepository.findByIsActiveTrue().stream()
        .filter(Title::isVacant)
        .collect(Collectors.toList());
  }

  @PreAuthorize("isAuthenticated()")
  public Map<Long, String> getCurrentChampionNamesByTitleIds(final Collection<Long> titleIds) {
    Map<Long, String> result = new HashMap<>();
    for (Long titleId : titleIds) {
      List<com.github.javydreamercsw.management.domain.title.TitleReign> activeReigns =
          titleReignRepository.findByTitleIdAndEndDateIsNull(titleId);
      result.put(
          titleId,
          activeReigns.isEmpty()
              ? "Vacant"
              : activeReigns.get(0).getChampions().stream()
                  .map(Wrestler::getName)
                  .collect(Collectors.joining(" & ")));
    }
    return result;
  }

  @PreAuthorize("isAuthenticated()")
  @Cacheable(value = CacheConfig.TITLES_CACHE, key = "#tier")
  public List<Title> getTitlesByTier(@NonNull final WrestlerTier tier) {
    return titleRepository.findByIsActiveTrueAndTier(tier);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  @Transactional
  public void awardTitleTo(@NonNull final Title title, @NonNull final List<Wrestler> newChampions) {
    // Reload from DB so titleReigns lazy collection is accessible within the transaction.
    Title managed =
        title.getId() != null ? titleRepository.findById(title.getId()).orElse(title) : title;
    managed.awardTitleTo(newChampions, Instant.now(clock), null);
    titleRepository.save(managed);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  @Transactional
  public void awardTitleTo(
      @NonNull final Title title,
      @NonNull final List<Wrestler> newChampions,
      final Segment wonAtSegment) {
    // Reload from DB so titleReigns lazy collection is accessible within the transaction.
    Title managed =
        title.getId() != null ? titleRepository.findById(title.getId()).orElse(title) : title;
    managed.awardTitleTo(newChampions, awardDateFor(wonAtSegment), wonAtSegment);
    titleRepository.save(managed);
  }

  /**
   * Increments the consecutive-weekly-defenses counter on every active reign for {@code title}.
   * Called when the champion successfully defends (not on draws). Resets to 0 implicitly when a new
   * reign starts, since {@link TitleReign#consecutiveWeeklyDefenses} defaults to 0.
   */
  @Transactional
  public void recordSuccessfulDefense(@NonNull final Title title) {
    titleReignRepository
        .findByTitleAndEndDateIsNull(title)
        .forEach(reign -> {
          reign.setConsecutiveWeeklyDefenses(
              reign.getConsecutiveWeeklyDefenses() == null
                  ? 1
                  : reign.getConsecutiveWeeklyDefenses() + 1);
          titleReignRepository.save(reign);
        });
  }

  /**
   * Resolves the in-game date a title change should be recorded on. Prefers the show's in-game date
   * (kayfabe date) so reign history reflects the fictional timeline rather than the real-world
   * moment a booker clicked "Adjudicate".
   */
  private Instant awardDateFor(final Segment wonAtSegment) {
    if (wonAtSegment != null
        && wonAtSegment.getShow() != null
        && wonAtSegment.getShow().getShowDate() != null) {
      return wonAtSegment.getShow().getShowDate().atStartOfDay(ZoneOffset.UTC).toInstant();
    }
    return Instant.now(clock);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  @Transactional
  public Optional<Title> vacateTitle(@NonNull final Long titleId) {
    return titleRepository
        .findById(titleId)
        .map(title -> {
          title.vacateTitle(Instant.now(clock));

          return titleRepository.save(title);
        });
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public Optional<Title> updateTitle(
      @NonNull final Long id, final String name, final String description, final Boolean isActive) {
    return updateTitle(id, name, description, isActive, null);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public Optional<Title> updateTitle(
      @NonNull final Long id,
      final String name,
      final String description,
      final Boolean isActive,
      final Gender gender) {

    return titleRepository
        .findById(id)
        .map(title -> {
          if (name != null && !name.isBlank()) {

            title.setName(name);
          }

          if (description != null) {

            title.setDescription(description);
          }

          if (isActive != null) {

            title.setIsActive(isActive);
          }

          if (gender != null) {
            title.setGender(gender);
          }

          return titleRepository.save(title);
        });
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public boolean deleteTitle(@NonNull final Long id) {

    return titleRepository
        .findById(id)
        .map(title -> {
          if (!title.getIsActive() && title.isVacant()) {

            titleRepository.delete(title);

            return true;
          }

          return false;
        })
        .orElse(false);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @Transactional(readOnly = true)
  public List<com.github.javydreamercsw.management.domain.title.TitleReign> getAllReigns() {
    return titleReignRepository.findAllWithTitle();
  }

  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public com.github.javydreamercsw.management.domain.title.TitleReign saveReign(
      @NonNull final com.github.javydreamercsw.management.domain.title.TitleReign reign) {
    return titleReignRepository.save(reign);
  }

  @PreAuthorize("hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public void deleteReign(@NonNull final Long reignId) {
    titleReignRepository.deleteById(reignId);
  }

  @PreAuthorize("isAuthenticated()")
  public Long getChallengeCost(@NonNull final Title title) {
    Gender gender = title.getGender() == null ? Gender.MALE : title.getGender();
    return tierBoundaryService
        .findByTierAndGender(title.getTier(), gender)
        .map(TierBoundary::getChallengeCost)
        .orElse(title.getTier().getChallengeCost());
  }

  @PreAuthorize("isAuthenticated()")
  public Long getContenderEntryFee(@NonNull final Title title) {
    Gender gender = title.getGender() == null ? Gender.MALE : title.getGender();
    return tierBoundaryService
        .findByTierAndGender(title.getTier(), gender)
        .map(TierBoundary::getContenderEntryFee)
        .orElse(title.getTier().getContenderEntryFee());
  }

  @PreAuthorize("isAuthenticated()")
  public List<Title> findTitlesByChampion(
      @NonNull final Wrestler wrestler, @NonNull final Long universeId) {
    return titleRepository.findTitlesHeldByWrestler(wrestler, universeId);
  }

  @PreAuthorize("isAuthenticated()")
  public List<Title> findTitlesByChampion(@NonNull final Wrestler wrestler) {
    return titleRepository.findTitlesHeldByWrestler(wrestler);
  }

  @PreAuthorize("isAuthenticated()")
  public List<com.github.javydreamercsw.management.domain.title.TitleReign> findReignsByChampion(
      @NonNull final Wrestler wrestler) {
    return titleReignRepository.findByChampionsContaining(wrestler);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public ChallengeResult challengeForTitle(
      @NonNull final Long wrestlerId, @NonNull final Long titleId, @NonNull final Long universeId) {
    Optional<Wrestler> challengerOpt = wrestlerRepository.findById(wrestlerId);
    Optional<Title> titleOpt = titleRepository.findById(titleId);
    if (challengerOpt.isEmpty()) {
      return new ChallengeResult(false, "Challenger not found.");
    }

    if (titleOpt.isEmpty()) {
      return new ChallengeResult(false, "Title not found.");
    }

    Wrestler challenger = challengerOpt.get();
    Title title = titleOpt.get();
    if (!title.getIsActive()) {
      return new ChallengeResult(false, "Title is not active.");
    }

    if (title.getCurrentChampions().contains(challenger)) {
      return new ChallengeResult(false, "Wrestler is already a champion of this title.");
    }

    if (!this.isWrestlerEligible(challenger, title)) {
      return new ChallengeResult(false, "Wrestler is not eligible for this title based on tier.");
    }

    Long entryFee = getContenderEntryFee(title);
    if (!wrestlerService.getOrCreateState(challenger.getId(), universeId).canAfford(entryFee)) {
      return new ChallengeResult(false, "Wrestler cannot afford the contender entry fee.");
    }

    // All checks pass, add as a challenger and deduct fee
    wrestlerService.spendFans(challenger.getId(), universeId, entryFee);
    title.addChallenger(challenger);
    titleRepository.save(title);
    return new ChallengeResult(
        true,
        "Challenge successful! "
            + challenger.getName()
            + " is now a challenger for the "
            + title.getName()
            + ".");
  }

  @PreAuthorize("isAuthenticated()")
  public List<Wrestler> getEligibleChallengersFast(
      @NonNull final List<Wrestler> candidates,
      @NonNull final Map<Long, WrestlerState> stateMap,
      @NonNull final Title title) {
    if (title.getUniverse() == null || title.getTier() == null) {
      return List.of();
    }
    WrestlerTier titleTier = title.getTier();
    Gender titleGender = title.getGender();
    return candidates.stream()
        .filter(w -> titleGender == null || titleGender == w.getGender())
        .filter(w -> {
          WrestlerState state = stateMap.get(w.getId());
          return state != null && state.getTier().ordinal() >= titleTier.ordinal();
        })
        .collect(Collectors.toList());
  }

  @PreAuthorize("isAuthenticated()")
  public List<Wrestler> getEligibleChallengers(@NonNull final Long titleId) {
    Optional<Title> titleOpt = titleRepository.findById(titleId);
    if (titleOpt.isEmpty()) {
      return List.of();
    }

    Title title = titleOpt.get();
    return wrestlerRepository.findAll().stream()
        .filter(wrestler -> this.isWrestlerEligible(wrestler, title))
        .collect(Collectors.toList());
  }

  @PreAuthorize("isAuthenticated()")
  public TitleStats getTitleStats(@NonNull final Long id) {
    return titleRepository
        .findById(id)
        .map(title ->
            new TitleStats(
                title.getName(),
                title.getTotalReigns(),
                title.getCurrentReignDays(currentGameInstant()),
                title.getCurrentChampions().size()))
        .orElse(null);
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public ChallengeResult addChallengerToTitle(
      @NonNull final Long titleId, @NonNull final Long wrestlerId) {
    Optional<Title> titleOpt = titleRepository.findById(titleId);
    Optional<Wrestler> wrestlerOpt = wrestlerRepository.findById(wrestlerId);

    if (titleOpt.isEmpty()) {
      return new ChallengeResult(false, "Title not found.");
    }
    if (wrestlerOpt.isEmpty()) {
      return new ChallengeResult(false, "Wrestler not found.");
    }

    Title title = titleOpt.get();
    Wrestler wrestler = wrestlerOpt.get();

    if (!isWrestlerEligible(wrestler, title)) {
      return new ChallengeResult(false, "Wrestler is not eligible for this title.");
    }

    title.addChallenger(wrestler);
    titleRepository.save(title);
    return new ChallengeResult(
        true, wrestler.getName() + " has been added as a challenger for " + title.getName());
  }

  /**
   * Replaces the title's challenger list with the given wrestler. The #1 contender designation is
   * exclusive — designating a new contender must not leave the previous one lingering in the list.
   */
  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  @Transactional
  public ChallengeResult setSoleChallenger(
      @NonNull final Long titleId, @NonNull final Long wrestlerId) {
    return assignChallenger(titleId, wrestlerId, true, false);
  }

  /**
   * Grants a challenger status earned inside the ring — a contender-deciding win (Rumble,
   * contender-deciding tournament, configured contender-deciding segment) or defeating the reigning
   * champion in a non-title match. Bypasses the tier gate (that gate exists to filter implicit
   * picks, not earned shots) but still enforces gender, universe, active status, and the
   * not-already-champion guard. Callers enforce the failed-challenge cooldown before delegating
   * here.
   *
   * @param sole true replaces the challenger list (the #1 contender designation); false appends
   *     (earned availability without displacing the current #1)
   */
  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  @Transactional
  public ChallengeResult grantEarnedChallengerStatus(
      @NonNull final Long titleId, @NonNull final Long wrestlerId, final boolean sole) {
    return assignChallenger(titleId, wrestlerId, sole, true);
  }

  private ChallengeResult assignChallenger(
      @NonNull final Long titleId,
      @NonNull final Long wrestlerId,
      final boolean sole,
      final boolean bypassTierGate) {
    Optional<Title> titleOpt = titleRepository.findById(titleId);
    Optional<Wrestler> wrestlerOpt = wrestlerRepository.findById(wrestlerId);

    if (titleOpt.isEmpty()) {
      return new ChallengeResult(false, "Title not found.");
    }
    if (wrestlerOpt.isEmpty()) {
      return new ChallengeResult(false, "Wrestler not found.");
    }

    Title title = titleOpt.get();
    Wrestler wrestler = wrestlerOpt.get();

    if (bypassTierGate) {
      if (title.getGender() != null && title.getGender() != wrestler.getGender()) {
        return new ChallengeResult(false, "Wrestler is not eligible for this title (gender).");
      }
      if (title.getUniverse() == null) {
        return new ChallengeResult(false, "Title has no universe.");
      }
      if (!wrestler.getActive()) {
        return new ChallengeResult(false, "Wrestler is not active.");
      }
      if (title.getCurrentChampions().contains(wrestler)) {
        return new ChallengeResult(false, "Wrestler is already a champion of this title.");
      }
    } else if (!isWrestlerEligible(wrestler, title)) {
      return new ChallengeResult(false, "Wrestler is not eligible for this title.");
    }

    if (sole) {
      title.getChallengers().clear();
    }
    title.addChallenger(wrestler);
    titleRepository.save(title);
    return new ChallengeResult(
        true,
        sole
            ? wrestler.getName() + " is now the #1 contender for " + title.getName()
            : wrestler.getName() + " has been added as a challenger for " + title.getName());
  }

  /**
   * Removes the given wrestlers from the title's challenger list. Used after a successful defense:
   * a challenger who lost no longer holds #1 contender status.
   *
   * @param title the title whose challenger list is adjusted
   * @param wrestlers wrestlers to remove (no-op entries are ignored)
   */
  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  @Transactional
  public void removeChallengers(
      @NonNull final Title title, @NonNull final List<Wrestler> wrestlers) {
    boolean removed = title.getChallengers().removeIf(wrestlers::contains);
    if (removed) {
      titleRepository.save(title);
    }
  }

  @PreAuthorize(
      "hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_BOOKER') or hasAuthority('ROLE_SYSTEM')")
  @CacheEvict(value = CacheConfig.TITLES_CACHE, allEntries = true)
  public ChallengeResult removeChallengerFromTitle(
      @NonNull final Long titleId, @NonNull final Long wrestlerId) {
    Optional<Title> titleOpt = titleRepository.findById(titleId);
    Optional<Wrestler> wrestlerOpt = wrestlerRepository.findById(wrestlerId);

    if (titleOpt.isEmpty()) {
      return new ChallengeResult(false, "Title not found.");
    }
    if (wrestlerOpt.isEmpty()) {
      return new ChallengeResult(false, "Wrestler not found.");
    }

    Title title = titleOpt.get();
    Wrestler wrestler = wrestlerOpt.get();

    if (title.getChallengers().contains(wrestler)) {
      title.getChallengers().remove(wrestler);
      titleRepository.save(title);
      return new ChallengeResult(
          true, wrestler.getName() + " is no longer a challenger for " + title.getName());
    } else {
      return new ChallengeResult(false, "Wrestler is not a challenger for this title.");
    }
  }

  @PreAuthorize("isAuthenticated()")
  public List<Title> getTitlesHeldBy(@NonNull final Long wrestlerId) {
    Optional<Wrestler> wrestlerOpt = wrestlerRepository.findById(wrestlerId);
    return wrestlerOpt.map(titleRepository::findTitlesHeldByWrestler).orElse(List.of());
  }

  @PreAuthorize("isAuthenticated()")
  public List<Title> findEligibleTitlesForFanCount(@NonNull final Long fanCount) {
    return titleRepository.findEligibleTitlesForFanCount(fanCount);
  }

  public long count() {
    return titleRepository.count();
  }

  public String resolveTitleImage(final Title title) {
    if (title.getImageUrl() != null && !title.getImageUrl().isBlank()) {
      return title.getImageUrl();
    }
    return imageService.resolveImage(title.getName(), ImageCategory.TITLE).url();
  }

  /**
   * Applies the passive effects of every title the wrestler currently holds (e.g. a script of
   * {@code gainHitPoints(2)}) to the given starting stats. Titles that only offer activated
   * abilities leave the stats untouched.
   */
  @Transactional(readOnly = true)
  public void applyPassiveTitleEffects(final Wrestler wrestler, final StartingStats stats) {
    if (wrestler == null || wrestler.getId() == null) {
      return;
    }
    for (Title held : titleRepository.findTitlesHeldByWrestler(wrestler)) {
      TitleScriptService.modifierFor(held, wrestler.getName()).apply(stats);
    }
  }

  public record ChallengeResult(boolean success, @NonNull String message) {}

  public record TitleStats(
      String titleName, int totalReigns, long currentReignDays, int currentChampionsCount) {}
}
