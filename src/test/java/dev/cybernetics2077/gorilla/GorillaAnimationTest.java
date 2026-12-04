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
        assertTrue(Math.abs(p.y() + .26) < .005 && Math.abs(p.z() + .75) < .004);
      }
    }
  }

  @Test
  void handTargetsAreReachedByRigidBonesAndElbowsNeverHyperextend() {
    for (boolean first : new boolean[] {true, false})
      for (boolean left : new boolean[] {true, false})
        for (boolean main : new boolean[] {true, false})
          for (int c = 0; c < 4; c++)
            for (int sample = 0; sample <= 96; sample++) {
              float age = sample * .25f;
              for (float charge : new float[] {0, .5f, 1}) {
                var p = GorillaMotion.arm(left, main, first, 1, age, c, charge, false, 100);
                var f = GorillaArmRig.solve(left, first, p);
                float scale = first ? GorillaArmRig.VIEW_SCALE : 1;
                for (var axis :
                    new Vector3f[] {
                      new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1)
                    }) assertEquals(scale, f.transformDirection(new Vector3f(axis)).length(), 1e-5);
                assertTrue(p.elbow() <= 0 && p.elbow() > -170, "Elbow hyperextension");
                var hand =
                    f.mul(GorillaArmRig.elbow(p), new org.joml.Matrix4f())
                        .transformPosition(new Vector3f(0, GorillaArmRig.KNUCKLE, 0));
                assertEquals(
                    0,
                    hand.distance(new Vector3f(p.x(), p.y(), p.z())),
                    .0002,
                    "Unreachable hand target first="
                        + first
                        + " left="
                        + left
                        + " main="
                        + main
                        + " combo="
                        + c
                        + " age="
                        + age
                        + " charge="
                        + charge);
              }
            }
  }

  @Test
  void blockRemainsReachableDuringBothHandsRecovery() {
    for (boolean first : new boolean[] {true, false})
      for (boolean left : new boolean[] {true, false})
        for (boolean main : new boolean[] {true, false})
          for (int c = 0; c < 4; c++)
            for (float age = 0; age < 24; age += .25f) {
              var p = GorillaMotion.arm(left, main, first, 1, age, c, 0, true, 100);
              var f = GorillaArmRig.solve(left, first, p).mul(GorillaArmRig.elbow(p));
              var hand = f.transformPosition(new Vector3f(0, GorillaArmRig.KNUCKLE, 0));
              assertEquals(0, hand.distance(new Vector3f(p.x(), p.y(), p.z())), .0002);
            }
  }

  @Test
  void forearmExtendsAndPronatesThroughContactInsteadOfTranslatingAFixedFist() {
    for (int c = 0; c < 4; c++) {
      boolean main = c == 1 || c == 3;
      var guard = GorillaMotion.arm(false, main, true, 1, 100, c, 0, false, 100);
      var hit = GorillaMotion.arm(false, main, true, 1, GorillaRules.impact(c), c, 0, false, 100);
      assertTrue(hit.elbow() - guard.elbow() > 40, "Elbow barely opens");
      assertTrue(Math.abs(hit.twist() - guard.twist()) > 45, "No pronation");
      var f = GorillaArmRig.solve(false, true, hit).mul(GorillaArmRig.elbow(hit));
      var forward = f.transformDirection(new Vector3f(0, 1, 0)).normalize();
      assertTrue(
          forward.z < -.65 && Math.abs(forward.z) > Math.abs(forward.x),
          "Fist is not directed into the strike");
      var camera = new org.joml.Matrix4f(f).invert().transformPosition(new Vector3f());
      assertTrue(camera.y < GorillaArmRig.KNUCKLE, "Punch points back toward the camera");
    }
  }

  @Test
  void punchVelocityIsContinuousThroughContactAndRecoveryIsNotTheOutboundPathReversed() {
    for (int c = 0; c < 4; c++) {
      float contact = GorillaRules.impact(c), eps = .0005f;
      float before =
          (GorillaMotion.strike(contact, c) - GorillaMotion.strike(contact - eps, c)) / eps;
      float after =
          (GorillaMotion.strike(contact + eps, c) - GorillaMotion.strike(contact, c)) / eps;
      assertEquals(before, after, .005);
      assertTrue(before > .01, "Impact stops the hand prematurely");
      assertTrue(GorillaMotion.strike(contact + .4f, c) > 1, "No follow through");
    }
  }

  @Test
  void cameraShoulderCapsStayOutsideTheLensAndStowedHandoverIsNative() {
    float tangent = (float) Math.tan(Math.toRadians(68) / 2) * 16 / 9;
    for (boolean left : new boolean[] {true, false})
      for (boolean slim : new boolean[] {true, false})
        for (int c = 0; c < 4; c++)
          for (int sample = 0; sample <= 96; sample++) {
            var p = GorillaMotion.arm(left, !left, true, 1, sample * .25f, c, 0, false, 100);
            var f = GorillaView.frame(left, !left, slim, 0, 0, p);
            for (float x : new float[] {-.145f, .145f})
              for (float z : new float[] {-.145f, .145f}) {
                var cap = f.transformPosition(new Vector3f(x, -.14f, z));
                assertTrue(
                    Math.abs(cap.x) > -cap.z * tangent || cap.y < cap.z * tangent * 9 / 16,
                    "Exposed shoulder cap at combo " + c + " age " + sample * .25f);
              }
          }
    var rest = GorillaMotion.arm(false, true, true, 0, 100, 0, 0, false, 0);
    assertEquals(
        MantisView.vanilla(false, false, 0, 0), GorillaView.frame(false, true, false, 0, 0, rest));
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
              a.transformPosition(new Vector3f(x, y, GorillaRig.FINGER_Z))
                  .distance(b.transformPosition(new Vector3f(x, y, GorillaRig.FINGER_Z))),
              1e-6);
          assertEquals(1, a.determinant(), 1e-5);
          assertEquals(1, b.determinant(), 1e-5);
        }
  }

  @Test
  void closedFingertipsReachThePalmSurfaceInsteadOfDisappearingInsideIt() {
    for (int finger = 0; finger < 4; finger++) {
      float x = -.084f + finger * .056f;
      var tip =
          GorillaRig.finger(finger, 2, 1)
              .transformPosition(new Vector3f(x, .646f, GorillaRig.FINGER_Z));
      assertTrue(tip.y < .493f && tip.y > .40f);
      assertTrue(tip.z > .115f && tip.z < .15f, "Fingertip buried in the palm: " + tip);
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
