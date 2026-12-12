package dev.cybernetics2077.net;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Five stacked ring decks around an unobstructed central hunting shaft. */
public final class VoraxArena {
  public static final int CENTER = 246,
      LEVELS = 5,
      BASE = 96,
      STEP = 14,
      TOP = 166,
      FIRST_NODE = 5,
      NODES = 15;
  private static final boolean[][][] DECK = new boolean[LEVELS][65][75],
      COVER = new boolean[LEVELS][65][75];

  static {
    for (int l = 0; l < LEVELS; l++)
      for (int x = -32; x <= 32; x++)
        for (int z = 204; z <= 278; z++) DECK[l][x + 32][z - 204] = calculateDeck(l, x, z);
    for (int l = 0; l < LEVELS; l++)
      for (int x = -32; x <= 32; x++)
        for (int z = 204; z <= 278; z++) COVER[l][x + 32][z - 204] = calculateCover(l, x, z);
  }

  public static int height(int level) {
    return BASE + STEP * level;
  }

  public static double angle(int level, int bay) {
    return Math.toRadians(-90 + level * 30 + bay * 120);
  }

  public static Vec3 anchor(int i) {
    int level = i / 3, bay = i % 3;
    double a = angle(level, bay);
    return new Vec3(Math.cos(a) * 20.5 + .5, height(level) + 3.5, CENTER + Math.sin(a) * 20.5 + .5);
  }

  public static Vec3 landing(int i) {
    int level = i / 3, bay = i % 3;
    double a = angle(level, bay);
    return new Vec3(
        Math.floor(Math.cos(a) * 25) + .5,
        height(level) + 1,
        Math.floor(CENTER + Math.sin(a) * 25) + .5);
  }

  public static Vec3 process(int i) {
    if (i >= FIRST_NODE) return anchor(i - FIRST_NODE);
    if (i == 4) return new Vec3(0, 103, 230);
    if (i == 3) return new Vec3(.5, 154, 270.5);
    int level = i + 1;
    double a = angle(level, 1) + .27;
    return new Vec3(
        Math.floor(Math.cos(a) * 25) + .5,
        height(level) + 2,
        Math.floor(CENTER + Math.sin(a) * 25) + .5);
  }

  public static boolean pad(int level, int x, int z) {
    for (int b = 0; b < 3; b++) {
      var at = landing(level * 3 + b);
      if (Math.hypot(x + .5 - at.x, z + .5 - at.z) < 3) return true;
    }
    var v = level == 4 ? process(3) : level > 0 ? process(level - 1) : null;
    return v != null && Math.hypot(x + .5 - v.x, z + .5 - v.z) < 3;
  }

  private static boolean calculateDeck(int level, int x, int z) {
    double r = Math.hypot(x, z - CENTER);
    if (level == 0) return r <= 29 || Math.abs(x) <= 5 && z >= 204 && z <= 222;
    if (pad(level, x, z)) return true;
    double a = Math.atan2(z - CENTER, x);
    double gap = Math.sin(a - Math.toRadians(74 + level * 37));
    return r >= 22 && r <= 28 && Math.abs(gap) > .23;
  }

  private static boolean calculateCover(int level, int x, int z) {
    if (!deck(level, x, z) || pad(level, x, z)) return false;
    for (int b = 0; b < 3; b++) {
      double a = angle(level, b) + .65;
      int cx = (int) Math.round(Math.cos(a) * 27), cz = CENTER + (int) Math.round(Math.sin(a) * 27);
      if (Math.abs(Math.cos(a)) > Math.abs(Math.sin(a))
          ? x == cx && Math.abs(z - cz) <= 1
          : z == cz && Math.abs(x - cx) <= 1) return true;
    }
    return false;
  }

  public static boolean deck(int level, int x, int z) {
    return level >= 0
        && level < LEVELS
        && x >= -32
        && x <= 32
        && z >= 204
        && z <= 278
        && DECK[level][x + 32][z - 204];
  }

  public static boolean cover(int level, int x, int z) {
    return level >= 0
        && level < LEVELS
        && x >= -32
        && x <= 32
        && z >= 204
        && z <= 278
        && COVER[level][x + 32][z - 204];
  }

  public static int highest(int x, int z) {
    for (int i = LEVELS - 1; i >= 0; i--) if (deck(i, x, z)) return height(i);
    return BASE;
  }

  public static BlockState at(int x, int y, int z) {
    if (y < 94 || y > TOP) return Blocks.AIR.defaultBlockState();
    double r = Math.hypot(x, z - CENTER);
    if (x == 0 && z == 273 && y == 153) return NetContent.TERMINAL.get().defaultBlockState();
    for (int i = 0; i < LEVELS; i++) {
      int h = height(i);
      if (deck(i, x, z)) {
        if (y == h) return Blocks.BLACK_CONCRETE.defaultBlockState();
        if (y == h - 1 || i == 0 && y < h) return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        if (cover(i, x, z) && y > h && y <= h + 3)
          return y == h + 3
              ? Blocks.SEA_LANTERN.defaultBlockState()
              : Blocks.DEEPSLATE_TILES.defaultBlockState();
        // Recessed inner parapet, with open bays for each anchor and process.
        if (i > 0 && r < 23 && y == h + 1 && !pad(i, x, z))
          return Blocks.DEEPSLATE_TILES.defaultBlockState();
      }
    }
    return Blocks.AIR.defaultBlockState();
  }

  private VoraxArena() {}
}
