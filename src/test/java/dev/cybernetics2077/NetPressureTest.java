package dev.cybernetics2077;

import static org.junit.jupiter.api.Assertions.*;

import dev.cybernetics2077.net.NetPressure;
import org.junit.jupiter.api.Test;

class NetPressureTest {
  @Test
  void corruptionHasWarningContinuousSweepAndRecovery() {
    for (int r = 0; r < 3; r++) {
      assertTrue(Double.isNaN(NetPressure.waveZ(59, r)));
      assertEquals(216, NetPressure.waveZ(60, r));
      assertEquals(275.4, NetPressure.waveZ(159, r), .001);
      assertTrue(Double.isNaN(NetPressure.waveZ(160, r)));
      assertEquals(0, NetPressure.wavePhase(NetPressure.wavePeriod(r), r));
      for (int t = 60; t < 159; t++)
        assertEquals(.6, NetPressure.waveZ(t + 1, r) - NetPressure.waveZ(t, r), .00001);
    }
    assertTrue(NetPressure.wavePeriod(2) < NetPressure.wavePeriod(0));
  }

  @Test
  void gatesAreStaggeredAndAnchorOverridesClosedPhase() {
    for (int r = 0; r < 3; r++)
      for (int t = 0; t < 240; t++) {
        int open = 0;
        for (int lane = 0; lane < 3; lane++) if (NetPressure.gateOpen(t, 0, r, lane, -1, 0)) open++;
        assertTrue(open >= 1 || r == 2, "Early rounds leave every route closed");
      }
    assertTrue(NetPressure.gateOpen(200, 0, 2, 0, 4, 201));
    assertFalse(NetPressure.gateOpen(201, 0, 2, 0, 4, 201));
    for (int round = 0; round < 3; round++) {
      assertEquals(round + 1, NetPressure.gateRows(round));
      assertEquals(246 + 12 * round, NetPressure.deliveryZ(round));
      for (int gate = 0; gate < 9; gate++) {
        assertEquals(236 + gate / 3 * 12, NetPressure.gateZ(gate));
        for (int tick = 0; tick < 240; tick++)
          assertEquals(
              NetPressure.gateOpen(tick, 0, round, gate % 3, -1, 0),
              NetPressure.gateOpen(tick + gate / 3 * 40, 0, round, gate, -1, 0));
      }
    }
    assertEquals(270, NetPressure.deliveryZ(3));
  }

  @Test
  void gateCountdownIncludesTheOpenWindowAtAnchorExpiry() {
    for (int round = 0; round < 3; round++)
      for (int lane = 0; lane < 9; lane++)
        for (long now = 1000; now < 1240; now++)
          for (int hold : new int[] {0, 1, 160}) {
            int left = NetPressure.gateTicks(now, 1000, round, lane, lane + 4, now + hold);
            assertNotEquals(0, left);
            for (int dt : new int[] {0, Math.abs(left) - 1, Math.abs(left)}) {
              long phase = Math.floorMod(now + dt - 1000 + lane % 3 * 80 - lane / 3 * 40, 240);
              boolean open = dt < hold || phase < 110 - 20 * round;
              assertEquals(open, dt == Math.abs(left) ? left < 0 : left > 0);
            }
          }
  }
}
