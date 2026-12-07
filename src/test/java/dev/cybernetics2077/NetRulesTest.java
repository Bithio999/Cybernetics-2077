package dev.cybernetics2077;

import static org.junit.jupiter.api.Assertions.*;

import dev.cybernetics2077.net.NetRules;
import org.junit.jupiter.api.Test;

class NetRulesTest {
  @Test
  void routeConnectsEveryObjectiveAndHasVoidOutsideItsFootprint() {
    for (int z = -12; z <= 280; z++) assertTrue(NetRules.platform(0, z));
    for (int i = 0; i < 3; i++)
      for (int x = Math.min(0, NetRules.RELAY_X[i]); x <= Math.max(0, NetRules.RELAY_X[i]); x++)
        assertTrue(NetRules.platform(x, NetRules.RELAY_Z[i]));
    assertTrue(NetRules.platform(-32, 240));
    assertTrue(NetRules.platform(32, 240));
    assertTrue(NetRules.platform(0, 268));
    assertFalse(NetRules.platform(500, 500));
    assertFalse(NetRules.platform(30000000, 30000000));
    assertFalse(NetRules.platform(0, -100));
  }

  @Test
  void crossingRequiresUnexpiredPermissionAndTheNarrowTouchZone() {
    assertTrue(NetRules.allowedCrossing(true, 100, 99, 0));
    assertFalse(NetRules.allowedCrossing(true, 100, 100, 0));
    assertFalse(NetRules.allowedCrossing(false, 100, 0, 0));
    assertFalse(NetRules.allowedCrossing(true, 100, 1, 5));
  }

  @Test
  void duplicateRelaysCannotInflateAuthenticationOrLeakUnknownBits() {
    int mask = 0;
    for (int i = 0; i < 3; i++) {
      mask = NetRules.encodedRelays(mask, i);
      mask = NetRules.encodedRelays(mask, i);
    }
    assertEquals(7, mask);
    assertTrue(NetRules.authenticated(mask));
    assertFalse(NetRules.authenticated(3));
  }

  @Test
  void exposureBuildsOnlyBeyondTheWallAndIsBounded() {
    assertTrue(NetRules.corruptionRate(false, false) < 0);
    assertTrue(NetRules.corruptionRate(true, true) > NetRules.corruptionRate(true, false));
    assertEquals(100, NetRules.clampCorruption(125));
    assertEquals(0, NetRules.clampCorruption(-20));
  }
}
