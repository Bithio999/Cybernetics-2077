package dev.cybernetics2077.gorilla;

import static org.junit.jupiter.api.Assertions.*;

import dev.cybernetics2077.client.gorilla.*;
import dev.cybernetics2077.client.mantis.*;
import dev.cybernetics2077.combat.GorillaRules;
import java.io.*;
import java.nio.file.*;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class GorillaAnimationTest {
  @Test
  void contactFrameAndRecoveryAreContinuousAndOnlyTheStrikingHandExtends() {
    for (int c = 0; c < 4; c++) {
      assertEquals(1, GorillaMotion.strike(GorillaRules.impact(c), c), 1e-6);
      assertEquals(0, GorillaMotion.strike(c == 3 ? 22 : 11, c), 1e-6);
      for (float age = 0; age < 24; age += .05f)
        for (boolean left : new boolean[] {true, false}) {
          boolean lead = (c == 0 || c == 2) ? left : !left;
          var p = GorillaMotion.arm(left, !left, true, 1, age, c, 0, false, 100);
          var q = GorillaMotion.arm(left, !left, true, 1, age + .001f, c, 0, false, 100);
          assertTrue(
              Math.abs(p.x() - q.x()) < .001
                  && Math.abs(p.y() - q.y()) < .001
                  && Math.abs(p.elbow() - q.elbow()) < .1);
          if (!lead) assertEquals(0, p.tip(), 1e-6);
        }
    }
  }

  @Test
  void chargedReleaseKeepsTheHeldPoseAndIdleMovementIsSmall() {
    for (boolean left : new boolean[] {true, false}) {
      var held = GorillaMotion.arm(left, !left, true, 1, 100, 0, 1, false, 100);
      var release = GorillaMotion.arm(left, !left, true, 1, 0, 3, 1, false, 100);
      assertEquals(held.x(), release.x(), 1e-6);
      assertEquals(held.y(), release.y(), 1e-6);
      assertEquals(held.z(), release.z(), 1e-6);
      assertEquals(held.elbow(), release.elbow(), 1e-6);
      for (int clock = 0; clock < 500; clock++) {
        var p = GorillaMotion.arm(left, !left, true, 1, 100, 0, 0, false, clock);
        assertTrue(Math.abs(p.y() - .04) < .007 && Math.abs(p.z() - .045) < .005);
      }
    }
  }

  @Test
  void cameraFramingUsesRigidArmsAndKeepsShoulderCapsBelowTheLens() {
    float tangent = (float) Math.tan(Math.toRadians(70) / 2);
    for (boolean left : new boolean[] {true, false})
      for (boolean slim : new boolean[] {true, false})
        for (int c = 0; c < 4; c++)
          for (int sample = 0; sample <= 100; sample++) {
            var p = GorillaMotion.arm(left, !left, true, 1, sample * .24f, c, 0, false, 100);
            var original = MantisView.filamentFrame(left, !left, slim, 0, 0, p);
            var f = GorillaView.frame(left, !left, slim, 0, 0, p);
            for (var axis :
                new Vector3f[] {
                  new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1)
                })
              assertEquals(
                  original.transformDirection(new Vector3f(axis)).length(),
                  f.transformDirection(new Vector3f(axis)).length(),
                  1e-6);
            for (float x : new float[] {-.145f, .145f})
              for (float z : new float[] {-.145f, .145f}) {
                var cap = f.transformPosition(new Vector3f(x, -.14f, z));
                assertTrue(cap.y - tangent * cap.z < -.04, "Shoulder cap entered view");
              }
          }
  }

  @Test
  void fingerJointsRemainConnectedWhileClosingWithoutScaling() {
    for (int finger = 0; finger < 4; finger++)
      for (int n = 0; n <= 100; n++)
        for (int joint = 0; joint < 2; joint++) {
          float grip = n / 100f,
              x = -.084f + finger * .056f,
              y = .493f + .064f + (joint == 1 ? .052f : 0);
          var a = GorillaRig.finger(finger, joint, grip);
          var b = GorillaRig.finger(finger, joint + 1, grip);
          assertEquals(
              0,
              a.transformPosition(new Vector3f(x, y, 0))
                  .distance(b.transformPosition(new Vector3f(x, y, 0))),
              1e-6);
          assertEquals(1, a.determinant(), 1e-5);
          assertEquals(1, b.determinant(), 1e-5);
        }
  }

  @Test
  void runtimeMeshesHaveFiniteBoundedGeometryAndAMeaningfullyCheaperDistantLod() throws Exception {
    int near = vertices("near"), far = vertices("far");
    assertTrue(near < 15000 && far < near * .4);
  }

  static int vertices(String lod) throws Exception {
    try (var in =
        new DataInputStream(
            Files.newInputStream(
                Path.of(
                    "src/main/resources/assets/cybernetics2077/meshes/gorilla/"
                        + lod
                        + ".gmesh")))) {
      assertEquals(0x474f5241, in.readInt());
      assertEquals(1, in.readInt());
      assertEquals(21, in.readInt());
      int total = 0;
      for (int group = 0; group < 21; group++) {
        assertFalse(in.readUTF().isBlank());
        int n = in.readInt();
        assertEquals(0, n % 3);
        total += n;
        for (int v = 0; v < n; v++)
          for (int k = 0; k < 9; k++) {
            float x = in.readFloat();
            assertTrue(Float.isFinite(x) && Math.abs(x) < 2);
          }
      }
      assertEquals(-1, in.read());
      return total;
    }
  }
}
