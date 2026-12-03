package dev.cybernetics2077.combat;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class MonowireRulesTest {
  @Test
  void sweepHitsTheFrontFanButNotBehindTheShouldersOrBeyondItsRadius() {
    assertTrue(MonowireRules.inSweep(4, 3, 0, 0));
    assertFalse(MonowireRules.inSweep(-1, 0, 0, 0));
    assertFalse(MonowireRules.inSweep(6.5, 1, 0, 0));
    assertFalse(MonowireRules.inSweep(2, 0, 3, 0));
  }

  @Test
  void chargedLashReachesFurtherButHasANarrowerFan() {
    assertTrue(MonowireRules.inSweep(7, 0, 0, 3));
    assertFalse(MonowireRules.inSweep(7, 0, 0, 0));
    assertTrue(MonowireRules.inSweep(3, 3, 0, 0));
    assertFalse(MonowireRules.inSweep(3, 3, 0, 3));
  }
}
