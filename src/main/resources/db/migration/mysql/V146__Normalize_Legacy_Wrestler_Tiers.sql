-- Normalize legacy wrestler tier values that no longer exist in the
-- WrestlerTier enum. Hibernate maps the tier column with EnumType.STRING,
-- so any row carrying a value outside the current enum crashes entity
-- materialization at boot (WrestlerService.getOrCreateState and every other
-- read of wrestler_state). Historical snapshots carried 'VETERAN' rows from
-- a pre-dynamic-tiers enum.
--
-- The replacement value is derived from the row's own fan count through the
-- same absolute ranges WrestlerTier.fromFanCount uses, which is also what
-- TierRecalculationService would eventually reassign — this just makes the
-- row readable before Hibernate ever touches it.

UPDATE wrestler_state
SET tier = CASE
  WHEN fans >= 150000 THEN 'ICON'
  WHEN fans >= 100000 THEN 'MAIN_EVENTER'
  WHEN fans >= 60000 THEN 'MIDCARDER'
  WHEN fans >= 40000 THEN 'CONTENDER'
  WHEN fans >= 25000 THEN 'RISER'
  ELSE 'ROOKIE'
END
WHERE tier NOT IN ('ROOKIE', 'RISER', 'CONTENDER', 'MIDCARDER', 'MAIN_EVENTER', 'ICON');
