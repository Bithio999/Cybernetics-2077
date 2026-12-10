package dev.cybernetics2077.net;

/** World positions and bounded progression shared by server generation, effects and tests. */
public final class NetRules {
  public static final int FLOOR = 96, WALL = 128, ARENA = 240;
  public static final int BREACH_TICKS = 120, WINDOW_TICKS = 600;
  public static final int[] RELAY_X = {-24, 24, -24}, RELAY_Z = {24, 52, 82};

  public static int arenaOrigin(int x) {
    if (x < 608 || x > 512 + 256 * 192 + 95) return 0;
    return 512 + Math.floorDiv(x - 512 + 96, 192) * 192;
  }

  public static boolean platform(int x, int z) {
    int origin = arenaOrigin(x);
    if (origin != 0) {
      x -= origin;
      return (long) x * x + (long) (z - ARENA) * (z - ARENA) <= 42 * 42;
    }

    if ((long) x * x + (long) z * z <= 34 * 34) return true;
    if (Math.abs(x) <= 8 && z >= -40 && z <= ARENA + 40) return true;
    if (Math.abs(x) <= 44 && z >= 104 && z <= 144) return true;
    int az = z - ARENA;
    if ((long) x * x + (long) az * az <= 42 * 42) return true;
    for (int i = 0; i < 3; i++)
      if (Math.abs(x - RELAY_X[i]) <= 9 && Math.abs(z - RELAY_Z[i]) <= 9
          || Math.abs(x) <= Math.abs(RELAY_X[i]) && Math.abs(z - RELAY_Z[i]) <= 3) return true;
    return Math.abs(z - ARENA) <= 3 && Math.abs(x) <= 58
        || Math.abs(Math.abs(x) - 54) <= 10 && Math.abs(z - ARENA) <= 12;
  }

  public static boolean allowedCrossing(boolean active, long window, long now, double x) {
    return active && window > now && Math.abs(x) < 5;
  }

  public static float corruptionRate(boolean beyond, boolean fighting) {
    return !beyond ? -.09f : fighting ? .085f : .035f;
  }

  public static float clampCorruption(float value) {
    return Float.isFinite(value) ? Math.clamp(value, 0, 100) : 100;
  }

  public static int encodedRelays(int mask, int id) {
    return mask | 1 << Math.clamp(id, 0, 2);
  }

  public static boolean authenticated(int mask) {
    return (mask & 7) == 7;
  }

  private NetRules() {}
}
