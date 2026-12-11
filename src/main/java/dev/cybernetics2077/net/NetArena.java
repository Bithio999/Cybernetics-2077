package dev.cybernetics2077.net;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Distinct deterministic spaces, shared by generation, navigation, scanner and rendering. */
public final class NetArena {
  private static final int[][] X = {
    {-16, -7, 10, -10, 14, 0}, {0, -20, 0, 20, 0}, {-12, -20, 18, 0, 0}
  };
  private static final int[][] Z = {
    {220, 231, 239, 250, 260, 271}, {218, 242, 250, 242, 269}, {230, 251, 269, 274, 238}
  };

  public static int kind(int origin) {
    return Math.floorMod((origin - 512) / 192, 3);
  }

  public static int count(int kind) {
    return X[Math.clamp(kind, 0, 2)].length;
  }

  public static int x(int kind, int index) {
    return X[Math.clamp(kind, 0, 2)][index];
  }

  public static int z(int kind, int index) {
    return Z[Math.clamp(kind, 0, 2)][index];
  }

  public static int floor(int kind, int x, int z) {
    if (kind == 0) return 96 + Math.clamp((z - 224) / 14, 0, 3);
    if (kind != 2) return 96;
    int base = baseFloor(z);
    if (x >= -24 && x <= -16 && z >= 221 && z <= 263)
      return Math.max(base, 96 + Math.clamp((z - 221) / 2, 0, 12));
    if (x >= -16 && x <= 18 && z >= 249 && z <= 252) return 108;
    if (x >= 16 && x <= 24 && z >= 249 && z <= 262)
      return Math.max(base, 108 - Math.clamp((z - 254 + 1) / 2, 0, 4));
    return base;
  }

  public static int baseFloor(int z) {
    return 96 + Math.clamp((z - 230 + 1) / 2, 0, 4) + Math.clamp((z - 252 + 1) / 2, 0, 4);
  }

  public static boolean halfStep(int kind, int x, int z) {
    return kind == 2
        && contains(kind, x, z)
        && (floor(kind, x, z + 1) == floor(kind, x, z) + 1
            || floor(kind, x, z - 1) == floor(kind, x, z) + 1);
  }

  public static Vec3 node(int kind, int index, double origin) {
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
      return Math.abs(x) <= 28 && z >= 224 && z <= 263 || Math.abs(x) <= 5 && z >= 217 && z <= 276;
    return Math.abs(x) <= 27 && z >= 216 && z <= 277;
  }

  public static boolean cover(int kind, int x, int z) {
    if (kind == 2)
      return x >= -14 && x <= -8 && z >= 224 && z <= 226
          || x >= 7 && x <= 23 && z >= 240 && z <= 242
          || x >= -13 && x <= -5 && z >= 262 && z <= 264;
    if (kind == 1) {
      // Three separate bays, with real doors facing the central aisle.
      if (z >= 247 && z <= 258 && Math.abs(x) == 8) return true;
      if ((z == 247 || z == 258) && Math.abs(x) >= 3 && Math.abs(x) <= 8) return true;
      if (z >= 231 && z <= 256 && (x == -10 || x == 10)) return z < 240 || z > 244;
      return Math.abs(x) >= 11 && Math.abs(x) <= 28 && (z == 231 || z == 256);
    }
    return false;
  }

  public static BlockState at(int kind, int x, int y, int z) {
    if (y < 94 || y > 144) return Blocks.AIR.defaultBlockState();
    int floor = floor(kind, x, z);
    if (kind == 2) {
      int base = baseFloor(z);
      if (contains(kind, x, z)) {
        if (y <= base)
          return y == base
              ? Blocks.BLACK_CONCRETE.defaultBlockState()
              : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        // Raised routes leave a true underpass instead of a solid mound.
        if (floor > base && y == floor) return Blocks.BLACK_CONCRETE.defaultBlockState();
        if (floor > base && y == floor - 1) return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        if (halfStep(kind, x, z) && y == floor + 1)
          return Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState();
        if (x == -23 && (z == 246 || z == 261) && y < floor)
          return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
      }
      if (cover(kind, x, z) && y >= base + 1 && y <= base + 4)
        return y == base + 4 && Math.floorMod(x + z, 5) == 0
            ? Blocks.SEA_LANTERN.defaultBlockState()
            : Blocks.DEEPSLATE_TILES.defaultBlockState();
    } else {
      if (contains(kind, x, z) && y <= floor)
        return y == floor
            ? Blocks.BLACK_CONCRETE.defaultBlockState()
            : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
      if (cover(kind, x, z) && y >= 97 && y <= 102)
        return y == 102 && Math.floorMod(x + z, 5) == 0
            ? Blocks.SEA_LANTERN.defaultBlockState()
            : Blocks.DEEPSLATE_TILES.defaultBlockState();
    }
    if (y == floor + 1 && x == 0 && z == 275) return NetContent.TERMINAL.get().defaultBlockState();
    if (kind == 0) {
      for (int gate : new int[] {222, 245, 266})
        if (z == gate
            && (Math.abs(x) == 19 && y >= 97 && y <= 116 || y == 116 && Math.abs(x) <= 19))
          return y == 116
              ? Blocks.SEA_LANTERN.defaultBlockState()
              : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    }
    if (kind == 1 && Math.abs(x) == 28 && z >= 224 && z <= 263 && y >= 97 && y <= 107)
      return y == 107
          ? Blocks.SEA_LANTERN.defaultBlockState()
          : Blocks.DEEPSLATE_TILES.defaultBlockState();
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
