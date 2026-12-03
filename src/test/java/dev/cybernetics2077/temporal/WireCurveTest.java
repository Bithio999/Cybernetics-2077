package dev.cybernetics2077.temporal;

import static org.junit.jupiter.api.Assertions.*;

import dev.cybernetics2077.client.mantis.*;
import dev.cybernetics2077.client.monowire.*;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class WireCurveTest {
  @Test
  void cameraFramingPreservesArmLengthsAndHidesShoulderCapsWithoutStretching() {
    float tangent = (float) Math.tan(Math.toRadians(70) / 2);
    for (boolean left : new boolean[] {false, true})
      for (boolean slim : new boolean[] {false, true})
        for (boolean main : new boolean[] {false, true})
          for (int sample = 0; sample <= 100; sample++) {
            float charge = sample / 100f;
            for (var pose :
                new MantisMotion.Pose[] {
                  MonowireMotion.arm(left, 1, 100, 0, charge, 100),
                  MonowireMotion.arm(left, 1, charge * 28, 3, 0, 100)
                }) {
              var source = MantisView.filamentFrame(left, main, slim, 0, 0, pose);
              var framed = MonowireView.frame(source, pose.ready());
              assertEquals(source, MonowireView.frame(source, 0));
              // Both upper skin and wrist hardware must retain the source rig's dimensions.
              for (var axis :
                  new Vector3f[] {
                    new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1)
                  })
                assertEquals(
                    0,
                    source
                        .transformDirection(new Vector3f(axis))
                        .distance(framed.transformDirection(new Vector3f(axis))),
                    1e-6);
              for (float x : new float[] {-.145f, .145f})
                for (float z : new float[] {-.145f, .145f}) {
                  var cap = framed.transformPosition(new Vector3f(x, -.14f, z));
                  assertTrue(
                      cap.y - tangent * cap.z < -.04, "Finite shoulder cap entered the lens");
                }
              var elbow = new Vector3f(0, MantisRig.ELBOW_Y, 0);
              var wrist = new Vector3f(0, .544f, .17f);
              assertEquals(
                  source
                      .transformPosition(new Vector3f(elbow))
                      .distance(source.transformPosition(new Vector3f(wrist))),
                  framed
                      .transformPosition(new Vector3f(elbow))
                      .distance(framed.transformPosition(new Vector3f(wrist))),
                  1e-6);
            }
          }
  }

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
