package dev.cybernetics2077.client.net;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class RogueModelTest {
  @Test
  void memoryIrisFollowsEachStationAndRestsBetweenNotes() {
    int[] order = {3, 5, 0, 4, 2, 1};
    for (int round = 4; round <= 6; round++) {
      int duration = round * 24;
      assertEquals(-1, NetAiGeometry.memoryAt(order, -.05, duration));
      for (int note = 0; note < round; note++) {
        int start = note * 24;
        assertEquals(order[note], NetAiGeometry.memoryAt(order, start, duration));
        assertEquals(order[note], NetAiGeometry.memoryAt(order, start + 15.99, duration));
        assertEquals(-1, NetAiGeometry.memoryAt(order, start + 16, duration));
        assertEquals(-1, NetAiGeometry.memoryAt(order, start + 23.99, duration));
      }
      assertEquals(-1, NetAiGeometry.memoryAt(order, duration, duration));
    }
    assertEquals(-1, NetAiGeometry.memoryAt(new int[0], 1, 100));
  }

  @Test
  void serpentFacesItsSightLineThroughVerticalDives() {
    var up = new Vector3f(0, 1, 0);
    var frame = new Quaternionf();
    for (int i = 0; i <= 360; i++) {
      double a = Math.toRadians(i);
      var dir = new Vector3f(0, (float) Math.sin(a), (float) Math.cos(a));
      var previous = new Vector3f(up);
      VoraxModel.orient(frame, dir, up);
      assertTrue(frame.transform(new Vector3f(0, 0, -1)).distance(dir) < 1e-5);
      assertTrue(up.dot(previous) > .999f);
      assertEquals(0, up.dot(dir), 1e-5);
    }
    for (int sign : new int[] {-1, 1}) {
      up.set(0, 1, 0);
      VoraxModel.orient(frame, new Vector3f(0, sign, 0), up);
      assertTrue(up.isFinite());
      assertEquals(1, up.length(), 1e-5);
    }
  }
}
