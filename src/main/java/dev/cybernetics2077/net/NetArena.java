package dev.cybernetics2077.net;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Distinct deterministic spaces, shared by generation, navigation, scanner and rendering. */
public final class NetArena {
  private static final int[][] X = {
    {-16, -7, 10, -10, 14, 0, 0},
    {0, -20, 0, 20, -20, 0, 20, -20, 0, 20, -20, 0, 20},
    {-12, -20, 18, 0, 0}
  };
  private static final int[][] Z = {
    {220, 231, 239, 250, 260, 271, 218},
    {218, 270, 270, 270, 236, 236, 236, 248, 248, 248, 260, 260, 260},
    {230, 251, 269, 274, 238}
  };

  public static int kind(int origin) {
    return Math.floorMod((origin - 512) / 192, 3);
  }

  public static int count(int kind) {
    return kind == 2 ? VoraxArena.FIRST_NODE + VoraxArena.NODES : X[Math.clamp(kind, 0, 2)].length;
  }

  public static int x(int kind, int index) {
    return X[Math.clamp(kind, 0, 2)][index];
  }

  public static int z(int kind, int index) {
    return Z[Math.clamp(kind, 0, 2)][index];
  }

  public static int floor(int kind, int x, int z) {
    if (kind == 0) return 96 + Math.clamp((z - 224) / 14, 0, 3);
    return kind == 2 ? VoraxArena.highest(x, z) : 96;
  }

  public static Vec3 node(int kind, int index, double origin) {
    if (kind == 2) return VoraxArena.process(index).add(origin, 0, 0);
    int x = x(kind, index), z = z(kind, index);
    return new Vec3(origin + x + .5, floor(kind, x, z) + 2, z + .5);
  }

  private static double segment(double x, double z, double a, double b, double c, double d) {
    double dx = c - a,
        dz = d - b,
        t = Math.clamp(((x - a) * dx + (z - b) * dz) / (dx * dx + dz * dz), 0, 1);
    return Math.hypot(x - a - dx * t, z - b - dz * t);
  }

  public static boolean contains(int kind, int x, int z) {
    if (Math.abs(x) <= 10 && z >= 204 && z <= 220) return true;
    if (kind == 0) {
      for (int i = 0; i < count(0); i++) {
        if (Math.hypot(x - X[0][i], z - Z[0][i]) <= 6) return true;
        if (i > 0 && segment(x, z, X[0][i - 1], Z[0][i - 1], X[0][i], Z[0][i]) <= 3) return true;
      }
      return segment(x, z, 0, 216, -16, 220) <= 3 || Math.abs(x) <= 7 && z >= 266 && z <= 276;
    }
    if (kind == 1)
      return Math.abs(x) <= 26
              && (z >= 217 && z <= 229 || z >= 270 && z <= 276 || z >= 240 && z <= 243)
          || z >= 224
              && z <= 270
              && (Math.abs(x) <= 2 || Math.abs(x - 20) <= 2 || Math.abs(x + 20) <= 2);
    return Math.hypot(x, z - VoraxArena.CENTER) <= 30.5;
  }

  public static boolean cover(int kind, int x, int z) {
    if (kind == 2) return VoraxArena.cover(0, x, z);
    if (kind == 0)
      for (int i = 0; i < 6; i++)
        if (x >= X[0][i] - 3 && x <= X[0][i] - 1 && z == Z[0][i] - 2) return true;
    return false;
  }

  public static BlockState at(int kind, int x, int y, int z) {
    if (kind == 2) return VoraxArena.at(x, y, z);
    if (y < 94 || y > 144) return Blocks.AIR.defaultBlockState();
    int floor = floor(kind, x, z);
    if (contains(kind, x, z) && y <= floor)
      return y == floor
          ? Blocks.BLACK_CONCRETE.defaultBlockState()
          : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    if (cover(kind, x, z) && y >= floor + 1 && y <= floor + 4)
      return y == floor + 4
          ? Blocks.SEA_LANTERN.defaultBlockState()
          : Blocks.DEEPSLATE_TILES.defaultBlockState();
    if (y == floor + 1 && x == 0 && z == 275) return NetContent.TERMINAL.get().defaultBlockState();
    return Blocks.AIR.defaultBlockState();
  }

  public static double heading(int sensor, double now) {
    return Math.PI + Math.sin(now / (95.0 + sensor * 23) + sensor * 2.1) * 1.85;
  }

  public static double angle(double dx, double dz, double heading) {
    return Math.acos(
        Math.clamp(
            (dx * Math.sin(heading) + dz * Math.cos(heading)) / Math.max(.0001, Math.hypot(dx, dz)),
            -1,
            1));
  }

  private NetArena() {}
}
