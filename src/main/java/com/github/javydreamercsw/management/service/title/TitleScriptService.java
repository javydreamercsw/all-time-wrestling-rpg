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
package com.github.javydreamercsw.management.service.title;

import com.github.javydreamercsw.base.ai.SegmentNarrationService.SegmentNarrationContext;
import com.github.javydreamercsw.base.ai.SegmentNarrationService.WrestlerContext;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRuleRepository;
import com.github.javydreamercsw.management.domain.title.Title;
import com.github.javydreamercsw.management.domain.wrestler.StartingStats;
import com.github.javydreamercsw.management.domain.wrestler.StartingStatsModifier;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Service for executing scripts associated with Titles to modify narration context. */
@Service
@Slf4j
@RequiredArgsConstructor
public class TitleScriptService {

  private final SegmentRuleRepository segmentRuleRepository;

  /**
   * Applies title-based effects to the segment narration context.
   *
   * @param context The segment narration context to modify.
   * @param titles The titles to check for effects.
   */
  public void applyTitleEffects(
      final SegmentNarrationContext context, final Collection<Title> titles) {
    if (titles == null || titles.isEmpty()) {
      return;
    }

    for (Title title : titles) {
      if (!hasScript(title)) {
        continue;
      }

      List<Wrestler> currentChampions = title.getCurrentChampions();
      if (currentChampions == null || currentChampions.isEmpty()) {
        continue;
      }

      for (Wrestler champion : currentChampions) {
        // Find corresponding WrestlerContext in the segment context
        WrestlerContext wrestlerContext =
            context.getWrestlers().stream()
                .filter(w -> w.getName().equalsIgnoreCase(champion.getName()))
                .findFirst()
                .orElse(null);

        if (wrestlerContext != null) {
          StartingStats stats =
              new StartingStats(
                  wrestlerContext.getHealth(),
                  wrestlerContext.getStamina(),
                  wrestlerContext.getMomentum(),
                  wrestlerContext.getHandSize());
          modifierFor(title, wrestlerContext.getName()).apply(stats);
          wrestlerContext.setHealth(stats.getHealth());
          wrestlerContext.setStamina(stats.getStamina());
          wrestlerContext.setMomentum(stats.getMomentum());
          wrestlerContext.setHandSize(stats.getHandSize());
          appendInstructions(context, stats.getNotes());
        }
      }
    }
  }

  /**
   * A {@link StartingStatsModifier} that runs the title's passive script against the given stats.
   * Match-time calls inside the script ({@code addMatchRule}, {@code setupWeaponCard}) are ignored
   * here; they only take effect through {@link #activateTitleSkill}.
   *
   * @param title the title whose script to run
   * @param championName the champion's name, used in narration notes
   */
  public static StartingStatsModifier modifierFor(final Title title, final String championName) {
    return stats -> {
      if (!hasScript(title)) {
        return;
      }
      try {
        evaluate(title.getEffectScript(), new TitleEffectContext(stats, championName));
      } catch (Exception e) {
        log.error("Error executing title script: {}", title.getEffectScript(), e);
      }
    };
  }

  /**
   * Whether the title's script contains effects that need the player to trigger them (a match rule
   * or weapon card), as opposed to purely passive championship benefits. Probed against a throwaway
   * context, so nothing is modified.
   */
  public static boolean hasActivatedEffects(final Title title) {
    if (!hasScript(title)) {
      return false;
    }
    TitleEffectContext probe = new TitleEffectContext(new StartingStats(0, 0, 0, 0), "probe");
    try {
      evaluate(title.getEffectScript(), probe);
    } catch (Exception e) {
      log.warn("Could not probe title script for {}: {}", title.getName(), e.getMessage());
    }
    return probe.isActivationRequired();
  }

  /**
   * Activates a title's effect script in the match-time context (player-triggered).
   *
   * @param title the title whose script to run
   * @param segment the live segment to modify
   * @param champion the wrestler activating the skill
   * @return result indicating whether the script requests a weapon card prompt
   */
  public TitleActivationResult activateTitleSkill(
      final Title title, final Segment segment, final WrestlerContext champion) {
    if (!hasScript(title)) {
      return new TitleActivationResult(false);
    }
    log.info("Activating title skill for {} (title: {})", champion.getName(), title.getName());
    try {
      // Passive effects already apply automatically; the throwaway stats keep them from stacking.
      TitleEffectContext effectContext =
          new TitleEffectContext(
              new StartingStats(0, 0, 0, 0), champion.getName(), segment, segmentRuleRepository);
      evaluate(title.getEffectScript(), effectContext);
      return new TitleActivationResult(effectContext.isWeaponCardSetupNeeded());
    } catch (Exception e) {
      log.error("Error activating title skill for {}: {}", title.getName(), e.getMessage(), e);
      return new TitleActivationResult(false);
    }
  }

  /** Result returned after a player-triggered title skill activation. */
  public record TitleActivationResult(boolean weaponCardSetupNeeded) {}

  private static boolean hasScript(final Title title) {
    return title != null && title.getEffectScript() != null && !title.getEffectScript().isBlank();
  }

  private static void evaluate(final String script, final TitleEffectContext effectContext) {
    Binding binding = new Binding();
    binding.setProperty("context", effectContext);
    new GroovyShell(binding).evaluate("context.with { " + script + " }");
  }

  private static void appendInstructions(
      final SegmentNarrationContext context, final List<String> notes) {
    if (notes.isEmpty()) {
      return;
    }
    String instr = context.getInstructions() == null ? "" : context.getInstructions();
    context.setInstructions((instr + "\n\n" + String.join("\n\n", notes)).trim());
  }
}
