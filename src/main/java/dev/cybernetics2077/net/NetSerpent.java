package dev.cybernetics2077.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/** Server/session adapter for the shared constant-speed geometric patrol. */
public final class NetSerpent {
  public static final int HEAD = SerpentPath.HEAD,
      SEGMENTS = SerpentPath.SEGMENTS,
      HOLD = SerpentPath.HOLD;
  public static final double RANGE = SerpentPath.RANGE,
      HALF_ANGLE = SerpentPath.HALF_ANGLE,
      PERIOD = SerpentPath.PERIOD,
      SPACING = SerpentPath.SPACING;

  public record Pose(Vec3 eye, Vec3 forward) {}

  public static Pose pose(double clock) {
    var p = SerpentPath.pose(clock);
    return new Pose(vec(p.eye()), vec(p.forward()));
  }

  public static Vec3 segment(double clock, int index) {
    return vec(SerpentPath.segment(clock, index));
  }

  private static Vec3 vec(SerpentPath.Point p) {
    return new Vec3(p.x(), p.y(), p.z());
  }

  public static double clock(CompoundTag s, double now) {
    return SerpentPath.clock(
        now,
        s.getLong("encounterStart"),
        s.getLong("snakePaused"),
        s.getLong("snakeHoldStart"),
        s.getLong("anchorUntil"));
  }

  public static void anchor(CompoundTag s, long now) {
    long old = s.getLong("snakeHoldStart");
    if (old >= 0)
      s.putLong(
          "snakePaused",
          s.getLong("snakePaused") + Math.max(0, Math.min(now, s.getLong("anchorUntil")) - old));
    s.putLong("snakeHoldStart", now);
    s.putInt("anchorNode", HEAD);
    s.putLong("anchorUntil", now + HOLD);
  }

  public static boolean inCone(Pose p, Vec3 at) {
    var d = at.subtract(p.eye);
    double len = d.length();
    return len <= RANGE && len > .001 && p.forward.dot(d.scale(1 / len)) >= Math.cos(HALF_ANGLE);
  }

  private NetSerpent() {}
}
