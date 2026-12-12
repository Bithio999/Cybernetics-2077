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
    assertEquals(30, NetPressure.fee(0));
    assertEquals(50, NetPressure.fee(2));
  }
}
