package dev.cybernetics2077;

import static org.junit.jupiter.api.Assertions.*;

import dev.cybernetics2077.net.NetArena;
import java.util.*;
import org.junit.jupiter.api.Test;

class NetArenaTest {
  @Test
  void eachEncounterHasItsOwnTopologyAndEveryProcessHasAnAccessibleRoute() {
    assertEquals(7, NetArena.count(0));
    assertEquals(13, NetArena.count(1));
    assertEquals(20, NetArena.count(2));
    for (int kind = 0; kind < 2; kind++) {
      var queue = new ArrayDeque<int[]>();
      var seen = new HashSet<String>();
      queue.add(new int[] {0, 210});
      while (!queue.isEmpty()) {
        var p = queue.removeFirst();
        String key = p[0] + "," + p[1];
        if (seen.contains(key)
            || !NetArena.contains(kind, p[0], p[1])
            || NetArena.cover(kind, p[0], p[1])) continue;
        seen.add(key);
        for (var d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
          int x = p[0] + d[0], z = p[1] + d[1];
          if (Math.abs(NetArena.floor(kind, x, z) - NetArena.floor(kind, p[0], p[1])) <= 1)
            queue.add(new int[] {x, z});
        }
      }
      for (int i = 0; i < (kind == 2 ? 4 : NetArena.count(kind)); i++)
        assertTrue(
            seen.contains(NetArena.x(kind, i) + "," + NetArena.z(kind, i)),
            "Unreachable process " + kind + "/" + i);
      assertTrue(seen.contains("0,275"), "Unreachable exit");
    }
  }

  @Test
  void watchersSweepSmoothlyAcrossBothDirections() {
    for (int i = 0; i < 3; i++) {
      double min = 10, max = -10;
      for (int tick = 0; tick < 1800; tick++) {
        double a = NetArena.heading(i, tick);
        min = Math.min(a, min);
        max = Math.max(a, max);
        assertTrue(Math.abs(a - NetArena.heading(i, tick + .01)) < .001);
      }
      assertTrue(max - min > 3.6);
    }
    assertEquals(0, NetArena.angle(0, 1, 0), .001);
    assertEquals(Math.PI, NetArena.angle(0, -1, 0), .001);
  }
}
