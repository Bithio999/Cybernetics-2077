package dev.cybernetics2077;

import static org.junit.jupiter.api.Assertions.*;

import dev.cybernetics2077.net.*;
import org.junit.jupiter.api.Test;

class NetSerpentTest {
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
  void pursuitCurvesAndFixedLengthBodyStaySmoothAndInsideTheShaft() {
    var a = new SerpentPath.Point(0, 103, 230);
    var b = new SerpentPath.Point(15, 107, 233);
    var c = new SerpentPath.Point(15, 153, 255);
    var d = new SerpentPath.Point(0, 157, 263);
    var trail = new java.util.ArrayList<SerpentPath.Point>();
    for (int i = 0; i <= 400; i++) {
      var at = SerpentPath.bezier(a, b, c, d, i / 400.0);
      assertTrue(Math.hypot(at.x(), at.z() - 246) <= 18.5);
      assertTrue(at.y() >= 103 && at.y() <= 157);
      if (i > 0) assertTrue(at.distanceTo(SerpentPath.bezier(a, b, c, d, (i - 1) / 400.0)) < .3);
      trail.addFirst(at);
    }
    var body = SerpentPath.chain(trail, 80);
    for (int i = 1; i < body.length; i++)
      assertEquals(.72, body[i].distanceTo(body[i - 1]), .000001);
    assertTrue(body[4].distanceTo(body[0]) > 2, "Body collapsed");
    var another = SerpentPath.chain(trail, 90);
    assertEquals(0, body[0].distanceTo(another[0]), .000001);
    assertTrue(body[12].distanceTo(another[12]) > .05, "No traveling snake wave");
  }
}
