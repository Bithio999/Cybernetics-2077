package dev.cybernetics2077;

import static org.junit.jupiter.api.Assertions.*;

import dev.cybernetics2077.net.*;
import org.junit.jupiter.api.Test;

class NetSerpentTest {
  @Test
  void arcLengthPatrolIsContinuousAndClimbsWithoutSpeedSpikes() {
    double min = 100, max = -100, slow = 100, fast = 0;
    for (int i = 0; i < SerpentPath.PERIOD; i++) {
      var p = SerpentPath.pose(i);
      var next = SerpentPath.pose(i + 1);
      min = Math.min(min, p.eye().y());
      max = Math.max(max, p.eye().y());
      double speed = p.eye().distanceTo(next.eye());
      slow = Math.min(speed, slow);
      fast = Math.max(speed, fast);
      assertEquals(1, p.forward().length(), .00001);
      for (int segment = 0; segment < 24; segment++) {
        double gap =
            SerpentPath.segment(i, segment).distanceTo(SerpentPath.segment(i, segment + 1));
        assertTrue(gap > .55 && gap < .9, "Detached/compressed vertebra: " + gap);
      }
    }
    assertTrue(max - min > 11);
    assertTrue(fast / slow < 1.03, "Nonconstant patrol speed");
    assertTrue(
        SerpentPath.pose(-.001).eye().distanceTo(SerpentPath.pose(SerpentPath.PERIOD - .001).eye())
            < .000001);
  }

  @Test
  void heldClockIsContinuousAtBothEdges() {
    for (int now = 200; now <= 360; now++)
      assertEquals(200, SerpentPath.clock(now, 0, 0, 200, 360), .0001);
    assertEquals(201, SerpentPath.clock(361, 0, 0, 200, 360), .0001);
    assertEquals(290, SerpentPath.clock(500, 0, 160, 450, 610), .0001);
    assertEquals(291, SerpentPath.clock(611, 0, 160, 450, 610), .0001);
  }

  @Test
  void visionIsThreeDimensionalAndTurnsWithTheHead() {
    var p = new SerpentPath.Pose(new SerpentPath.Point(0, 100, 0), new SerpentPath.Point(0, 0, 1));
    assertTrue(SerpentPath.inCone(p, new SerpentPath.Point(0, 100, 20)));
    assertFalse(
        SerpentPath.inCone(p, new SerpentPath.Point(0, 115, 5)), "Saw far above its vertical cone");
    assertFalse(SerpentPath.inCone(p, new SerpentPath.Point(0, 100, -2)));
    assertFalse(SerpentPath.inCone(p, new SerpentPath.Point(0, 100, 33)));
  }

  @Test
  void levelRoutesProvideDistinctHeightsAndAnUnderpass() {
    assertEquals(96, NetArena.floor(2, -12, 228));
    assertEquals(108, NetArena.floor(2, -20, 251));
    assertEquals(104, NetArena.floor(2, 18, 269));
    assertEquals(108, NetArena.floor(2, 0, 250));
    assertEquals(100, NetArena.baseFloor(250));
  }
}
