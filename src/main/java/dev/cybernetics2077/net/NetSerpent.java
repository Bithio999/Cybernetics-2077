package dev.cybernetics2077.net;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Server-planned spline pursuit, predicted from identical controls on the client. */
public final class NetSerpent {
  public static final int HEAD = SerpentPath.HEAD,
      SEGMENTS = SerpentPath.SEGMENTS,
      HOLD = SerpentPath.HOLD;
  public static final double RANGE = SerpentPath.RANGE,
      HALF_ANGLE = SerpentPath.HALF_ANGLE,
      SPACING = SerpentPath.SPACING;

  public record Pose(Vec3 eye, Vec3 forward) {}

  private static Vec3 vec(SerpentPath.Point p) {
    return new Vec3(p.x(), p.y(), p.z());
  }

  private static SerpentPath.Point point(Vec3 v) {
    return new SerpentPath.Point(v.x, v.y, v.z);
  }

  private static Vec3 read(CompoundTag t, String key) {
    return new Vec3(t.getDouble(key + "X"), t.getDouble(key + "Y"), t.getDouble(key + "Z"));
  }

  private static void write(CompoundTag t, String key, Vec3 v) {
    t.putDouble(key + "X", v.x);
    t.putDouble(key + "Y", v.y);
    t.putDouble(key + "Z", v.z);
  }

  private static Vec3 bound(Vec3 v) {
    var radial = new Vec3(v.x, 0, v.z - VoraxArena.CENTER);
    if (radial.length() > 18.5) radial = radial.normalize().scale(18.5);
    return new Vec3(radial.x, Math.clamp(v.y, 101, 158), radial.z + VoraxArena.CENTER);
  }

  private static CompoundTag leg(Vec3 start, Vec3 velocity, Vec3 end, double clock, Random random) {
    var t = new CompoundTag();
    double duration = Math.clamp(start.distanceTo(end) / .19 + 35, 85, 180);
    Vec3 direction = end.subtract(start).normalize();
    Vec3 finishTangent =
        direction
            .add(new Vec3(-direction.z, (random.nextDouble() - .5) * .6, direction.x).scale(.8))
            .normalize();
    write(t, "a", start);
    write(t, "b", bound(start.add(velocity.scale(duration / 3))));
    write(t, "c", bound(end.subtract(finishTangent.scale(duration * .19 / 3))));
    write(t, "d", end);
    t.putDouble("start", clock);
    t.putDouble("duration", duration);
    return t;
  }

  private static CompoundTag current(CompoundTag s, double clock) {
    var next = s.getCompound("snakeNext");
    return !next.isEmpty() && clock >= next.getDouble("start") ? next : s.getCompound("snakeCurve");
  }

  private static Vec3 evaluate(CompoundTag t, double clock) {
    if (t.isEmpty()) return new Vec3(0, 103, 230);
    return vec(
        SerpentPath.bezier(
            point(read(t, "a")),
            point(read(t, "b")),
            point(read(t, "c")),
            point(read(t, "d")),
            (clock - t.getDouble("start")) / Math.max(1, t.getDouble("duration"))));
  }

  public static Pose pose(CompoundTag s, double now) {
    double c = clock(s, now);
    var t = current(s, c);
    Vec3 at = evaluate(t, c);
    Vec3 forward = evaluate(t, c + .2).subtract(evaluate(t, c - .2)).normalize();
    if (forward.lengthSqr() < .01) forward = read(t, "d").subtract(read(t, "c")).normalize();
    if (forward.lengthSqr() < .01) forward = new Vec3(1, 0, 0);
    return new Pose(at, forward);
  }

  public static Vec3[] chain(CompoundTag s, double now) {
    var trail = new ArrayList<SerpentPath.Point>();
    var head = pose(s, now);
    trail.add(point(head.eye));
    int[] packed = s.getIntArray("snakeTrail");
    for (int i = 0; i + 2 < packed.length; i += 3)
      trail.add(
          new SerpentPath.Point(
              Float.intBitsToFloat(packed[i]),
              Float.intBitsToFloat(packed[i + 1]),
              Float.intBitsToFloat(packed[i + 2])));
    if (trail.size() < 2)
      for (int i = 1; i < 128; i++) trail.add(point(head.eye.subtract(head.forward.scale(i * .3))));
    var body = SerpentPath.chain(trail, clock(s, now));
    Vec3[] out = new Vec3[body.length];
    for (int i = 0; i < out.length; i++) out[i] = vec(body[i]);
    return out;
  }

  private static Vec3 goal(ServerPlayer p, long now, Random random) {
    var s = NetRuntime.data(p);
    boolean hunting = now < s.getLong("snakeAlertUntil");
    Vec3 focus =
        hunting ? read(s, "snakeSeen") : p.getEyePosition().subtract(s.getInt("arenaX"), 0, 0);
    double a =
        Math.atan2(focus.z - VoraxArena.CENTER, focus.x)
            + (random.nextDouble() - .5) * (hunting ? 1.0 : 3.2);
    double r = hunting ? 17.5 : 12 + random.nextDouble() * 6;
    return bound(
        new Vec3(
            Math.cos(a) * r,
            focus.y + 1 + random.nextDouble() * 5,
            VoraxArena.CENTER + Math.sin(a) * r));
  }

  public static void tick(ServerPlayer p) {
    var s = NetRuntime.data(p);
    long now = p.level().getGameTime();
    double c = clock(s, now);
    var random =
        new Random(
            p.getUUID().getLeastSignificantBits()
                ^ s.getLong("encounterStart")
                ^ s.getLong("snakeLeg") * 7919);
    if (s.getCompound("snakeCurve").isEmpty()) {
      s.put(
          "snakeCurve",
          leg(new Vec3(0, 103, 230), new Vec3(.19, 0, 0), goal(p, now, random), c, random));
      s.putLong("snakeLeg", 1);
      int[] trail = new int[384];
      for (int i = 0; i < 128; i++) {
        double a = -Math.PI / 2 - i * .01875;
        trail[i * 3] = Float.floatToIntBits((float) (Math.cos(a) * 16));
        trail[i * 3 + 1] = Float.floatToIntBits(103);
        trail[i * 3 + 2] = Float.floatToIntBits((float) (246 + Math.sin(a) * 16));
      }
      s.putIntArray("snakeTrail", trail);
    }
    var next = s.getCompound("snakeNext");
    if (!next.isEmpty() && c >= next.getDouble("start")) {
      s.put("snakeCurve", next.copy());
      s.remove("snakeNext");
    }
    var curve = s.getCompound("snakeCurve");
    double end = curve.getDouble("start") + curve.getDouble("duration");
    // Publish the upcoming turn one second early, while using a recent player/last-seen position.
    if (s.getCompound("snakeNext").isEmpty() && end - c <= 20) {
      Vec3 velocity =
          read(curve, "d").subtract(read(curve, "c")).scale(3 / curve.getDouble("duration"));
      s.put("snakeNext", leg(read(curve, "d"), velocity, goal(p, now, random), end, random));
      s.putLong("snakeLeg", s.getLong("snakeLeg") + 1);
    }
    Vec3 at = pose(s, now).eye;
    int[] old = s.getIntArray("snakeTrail");
    if (old.length < 3
        || at.distanceTo(
                new Vec3(
                    Float.intBitsToFloat(old[0]),
                    Float.intBitsToFloat(old[1]),
                    Float.intBitsToFloat(old[2])))
            > .30) {
      int[] packed = new int[Math.min(384, old.length + 3)];
      packed[0] = Float.floatToIntBits((float) at.x);
      packed[1] = Float.floatToIntBits((float) at.y);
      packed[2] = Float.floatToIntBits((float) at.z);
      System.arraycopy(old, 0, packed, 3, packed.length - 3);
      s.putIntArray("snakeTrail", packed);
    }
  }

  public static void notice(ServerPlayer p) {
    var s = NetRuntime.data(p);
    long now = p.level().getGameTime();
    boolean fresh = now >= s.getLong("snakeAlertUntil");
    write(s, "snakeSeen", p.getEyePosition().subtract(s.getInt("arenaX"), 0, 0));
    s.putLong("snakeAlertUntil", now + 120);
    if (fresh) {
      double c = clock(s, now);
      var pose = pose(s, now);
      var random = new Random(now ^ p.getUUID().getMostSignificantBits());
      s.put("snakeCurve", leg(pose.eye, pose.forward.scale(.19), goal(p, now, random), c, random));
      s.remove("snakeNext");
    }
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
