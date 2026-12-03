package dev.cybernetics2077.temporal;

import static org.junit.jupiter.api.Assertions.*;

import dev.cybernetics2077.client.monowire.*;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class WireCurveTest {
  @Test
  void releasingAChargedAttackDoesNotJumpTheArmsToANewPose() {
    for (boolean left : new boolean[] {false, true}) {
      var held = MonowireMotion.arm(left, 1, 100, 0, 1, 100);
      var release = MonowireMotion.arm(left, 1, 0, 3, 0, 100);
      assertEquals(held.x(), release.x(), 1e-6);
      assertEquals(held.y(), release.y(), 1e-6);
      assertEquals(held.z(), release.z(), 1e-6);
      assertEquals(held.pitch(), release.pitch(), 1e-6);
      assertEquals(held.elbow(), release.elbow(), 1e-6);
    }
  }

  @Test
  void everyStrokeStaysAttachedToBothWristPortsAndHasFiniteBoundedGeometry() {
    var a = new Vector3f(-.4f, -.4f, -1);
    var b = new Vector3f(.4f, -.4f, -1);
    for (int combo = 0; combo < 4; combo++)
      for (int age = 0; age < 50; age++) {
        assertEquals(0, WireCurve.point(0, a, b, age, combo, 0, age, 6).distance(a), 1e-6);
        assertEquals(0, WireCurve.point(1, a, b, age, combo, 0, age, 6).distance(b), 1e-6);
        for (int i = 0; i <= 56; i++) {
          var p = WireCurve.point(i / 56f, a, b, age, combo, 0, age, 6);
          assertTrue(p.isFinite() && p.length() < 10);
        }
      }
  }

  @Test
  void subframeSamplingAndContactHaveContinuousPositions() {
    var a = new Vector3f(-.4f, -.4f, -1);
    var b = new Vector3f(.4f, -.4f, -1);
    for (int c = 0; c < 4; c++)
      for (float age = 0; age < 30; age += .1f) {
        var first = WireCurve.point(.5f, a, b, age, c, 0, age, 6);
        var next = WireCurve.point(.5f, a, b, age + .001f, c, 0, age + .001f, 6);
        assertTrue(first.distance(next) < .01);
      }
  }
}
