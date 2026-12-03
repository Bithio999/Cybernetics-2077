package dev.cybernetics2077.temporal;

import static org.junit.jupiter.api.Assertions.*;

import dev.cybernetics2077.client.monowire.*;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class WireDynamicsTest {
  @Test
  void momentumTrailsWristChangesButBothPortsStayPinned() {
    var d = new WireDynamics();
    var a = new Vector3f(-.4f, -.4f, -1);
    var b = new Vector3f(.4f, -.4f, -1);
    d.sample(new Matrix4f(), a, b, 100, 0, 0, 0, 6, 0);
    var space = new Matrix4f().rotateY(.7f);
    var p = d.sample(space, a, b, 4, 0, 0, 1, 6, .05);
    assertEquals(0, p[0].distance(a), 1e-5);
    assertEquals(0, p[32].distance(b), 1e-5);
    assertTrue(p[16].distance(WireCurve.point(.5f, a, b, 4, 0, 0, 1, 6)) > .1);
    for (int frame = 2; frame < 240; frame++) {
      p = d.sample(space, a, b, frame / 3f, frame % 4, 0, frame, 6, frame / 60.0);
      for (var v : p) assertTrue(v.isFinite() && v.length() < 15);
    }
  }

  @Test
  void cameraSpaceKeepsPrecisionFarFromWorldOriginAndRebasesTeleports() {
    var d = new WireDynamics();
    var a = new Vector3f(-.4f, -.4f, -1);
    var b = new Vector3f(.4f, -.4f, -1);
    var space = d.space(20000000.123, 120, 20000000.456, new Quaternionf(), new Matrix4f());
    d.sample(space, a, b, 3, 0, 0, 0, 6, 0);
    space = d.space(20001000.123, 120, 20001000.456, new Quaternionf().rotateY(1), new Matrix4f());
    var p = d.sample(space, a, b, 100, 0, 0, 1, 6, .05);
    assertEquals(0, p[0].distance(a), 1e-5);
    assertEquals(0, p[32].distance(b), 1e-5);
    assertEquals(0, p[16].distance(WireCurve.point(.5f, a, b, 100, 0, 0, 1, 6)), 1e-4);
  }

  @Test
  void drawPresentsLeftPalmBeforeRightGripAndOnlyThenPaysOutTheWire() {
    assertTrue(MonowireMotion.arm(true, .1f, 100, 0, 0, 0).ready() > 0);
    assertEquals(0, MonowireMotion.arm(false, .1f, 100, 0, 0, 0).ready());
    assertEquals(0, MonowireMotion.wireReady(.3f));
    assertTrue(MonowireMotion.wireReady(.5f) > 0);
    var left = MonowireMotion.arm(true, 1, 5, 0, 0, 100);
    var right = MonowireMotion.arm(false, 1, 5, 0, 0, 100);
    assertTrue(Math.abs(left.y() - right.y()) > .08);
  }
}
