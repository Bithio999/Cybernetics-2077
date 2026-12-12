package dev.cybernetics2077.net;

import dev.cybernetics2077.forbidden.ForbiddenKind;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.*;

/** Authoritative spatial encounters; tools and scanner share range and physical cover checks. */
public final class NetEncounter {
  public static CompoundTag state(ServerPlayer p) {
    return p.getData(NetContent.SESSION.get()).data;
  }

  public static boolean inside(ServerPlayer p) {
    return state(p).getBoolean("arena");
  }

  public static ForbiddenKind kind(ServerPlayer p) {
    return ForbiddenKind.byIndex(state(p).getInt("kind"));
  }

  public static double origin(ServerPlayer p) {
    return state(p).getInt("arenaX");
  }

  public static int count(ServerPlayer p) {
    return count(state(p));
  }

  public static int count(CompoundTag s) {
    return s.getInt("kind") == 1
        ? 4 + 3 * NetPressure.gateRows(s.getInt("progress"))
        : NetArena.count(s.getInt("kind"));
  }

  public static double range(CompoundTag s, int node) {
    return s.getInt("kind") == 2 && node >= 5 ? NetPhase.RANGE : 28;
  }

  public static boolean waveBlocked(
      net.minecraft.world.level.Level level, Vec3 at, net.minecraft.world.entity.Entity viewer) {
    return !visible(level, at.add(0, 0, -6), at, viewer);
  }

  public static Vec3 node(ServerPlayer p, int i) {
    return position(state(p), i, p.level().getGameTime());
  }

  public static Vec3 position(CompoundTag s, int i, double now) {
    if (s.getInt("kind") == 1 && i >= 1 && i <= 3)
      return new Vec3(
          s.getInt("arenaX") + NetArena.x(1, i) + .5,
          98,
          NetPressure.deliveryZ(s.getInt("progress")) + .5);
    if (s.getInt("kind") == 2 && i == NetSerpent.HEAD)
      return NetSerpent.pose(s, now).eye().add(s.getInt("arenaX"), 0, 0);
    return NetArena.node(s.getInt("kind"), i, s.getInt("arenaX"));
  }

  public static NetSerpent.Pose serpent(ServerPlayer p) {
    var pose = NetSerpent.pose(state(p), p.level().getGameTime());
    return new NetSerpent.Pose(pose.eye().add(origin(p), 0, 0), pose.forward());
  }

  public static boolean spotted(ServerPlayer p) {
    var pose = serpent(p);
    return NetSerpent.inCone(pose, p.getEyePosition())
        && visible(p.level(), pose.eye(), p.getEyePosition(), p);
  }

  public static String letter(int i) {
    return String.valueOf((char) ('A' + i));
  }

  public static void say(ServerPlayer p, String speech, String info) {
    var s = state(p);
    s.putString("speech", speech);
    s.putString("info", info);
    NetNetwork.send(p);
  }

  public static boolean visible(
      net.minecraft.world.level.Level l,
      Vec3 eye,
      Vec3 at,
      net.minecraft.world.entity.Entity viewer) {
    return l.clip(
                new net.minecraft.world.level.ClipContext(
                    eye,
                    at,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE,
                    viewer))
            .getType()
        == HitResult.Type.MISS;
  }

  public static boolean reachable(ServerPlayer p, int i) {
    return i >= 0
        && i < count(p)
        && p.getEyePosition().distanceTo(node(p, i)) <= range(state(p), i)
        && visibleProcess(
            p.level(), p.getEyePosition(), node(p, i), p, state(p).getInt("kind"), i, origin(p));
  }

  public static boolean visibleProcess(
      net.minecraft.world.level.Level level,
      Vec3 eye,
      Vec3 at,
      net.minecraft.world.entity.Entity viewer,
      int kind,
      int index,
      double origin) {
    var hit =
        level.clip(
            new net.minecraft.world.level.ClipContext(
                eye,
                at,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                viewer));
    if (hit.getType() == HitResult.Type.MISS) return true;
    var pos = hit.getBlockPos();
    return kind == 1
        && index >= 4
        && index < 13
        && pos.getZ() == NetArena.z(1, index)
        && Math.abs(pos.getX() - origin - NetArena.x(1, index)) <= 2
        && level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.RED_STAINED_GLASS);
  }

  public static int targeted(ServerPlayer p) {
    return targeted(state(p), p, p.level().getGameTime());
  }

  public static int targeted(CompoundTag s, net.minecraft.world.entity.LivingEntity p, double now) {
    var eye = p.getEyePosition();
    var end = eye.add(p.getLookAngle().scale(NetPhase.RANGE));
    int found = -1;
    double nearest = NetPhase.RANGE + 1;
    for (int i = 0; i < count(s); i++) {
      var v = position(s, i, now);
      if (eye.distanceTo(v) > range(s, i)) continue;
      var hit =
          new AABB(v.x - 1.35, v.y - 1.2, v.z - 1.35, v.x + 1.35, v.y + 2.5, v.z + 1.35)
              .clip(eye, end);
      if (hit.isPresent()
          && eye.distanceTo(hit.get()) < nearest
          && visibleProcess(p.level(), eye, v, p, s.getInt("kind"), i, s.getInt("arenaX"))) {
        nearest = eye.distanceTo(hit.get());
        found = i;
      }
    }
    return found;
  }

  public static void contextual(ServerPlayer p) {
    int node = targeted(p);
    if (node < 0) {
      NetFeedback.show(p, -1, "REJECTED", "Aim at an objective.");
      return;
    }
    scanAt(p, node);
    int tool = NetFeedback.context(state(p), node, p.isShiftKeyDown());
    NetDeck.enqueue(p, tool);
  }

  public static double heading(ServerPlayer p, int i) {
    var s = state(p);
    return s.getInt("anchorNode") == i && s.getLong("anchorUntil") > p.level().getGameTime()
        ? s.getDouble("frozenHeading")
        : NetArena.heading(i, p.level().getGameTime());
  }

  public static void start(ServerPlayer p) {
    var s = state(p);
    if (s.getBoolean("encounterStarted") && s.getInt("layoutVersion") == 6) return;
    s.putBoolean("encounterStarted", true);
    s.putInt("layoutVersion", 6);
    s.putLong("snakeHoldStart", -1);
    s.putLong("snakePaused", 0);
    s.putLong("encounterStart", p.level().getGameTime());
    s.putInt("progress", 0);
    s.remove("alarm");
    s.putBoolean("spotted", false);
    s.putLong("watchClock", p.level().getGameTime());
    s.putInt("disabled", 0);
    s.putLong("impactAt", 0);
    s.putLong("exposedUntil", 0);
    s.putBoolean("pinnedAttack", false);
    s.remove("alarmReady");
    s.putLong("anchorReady", 0);
    s.putInt("anchorNode", -1);
    s.putLong("anchorUntil", 0);
    s.putInt("inspected", -1);
    s.putInt("inspectedMask", 0);
    s.putString("verified", "");
    for (String key :
        new String[] {
          "snakeCurve",
          "snakeNext",
          "snakeTrail",
          "snakeAlertUntil",
          "snakeLeg",
          "phaseReady",
          "phaseAt"
        }) s.remove(key);
    if (kind(p) == ForbiddenKind.VORAX) NetSerpent.tick(p);
    NetDeck.reset(p);
    round(p);
  }

  public static String name(int kind, int i) {
    if (kind == 0) return i == 6 ? "REPLAY" : "MEMORY " + letter(i);
    if (kind == 1)
      return i == 0
          ? "INTAKE"
          : i <= 3
              ? "DELIVERY " + letter(i - 1)
              : "GATE " + ((i - 4) / 3 + 1) + "." + letter((i - 4) % 3);
    return i >= 5
        ? "PHASE NODE " + ((i - 5) / 3 + 1) + "." + ((i - 5) % 3 + 1)
        : i == 4 ? "VORAX // PATROL HEAD" : i == 3 ? "ARCHITECTURE CACHE" : "SEAL " + letter(i);
  }

  private static void round(ServerPlayer p) {
    if (kind(p) != ForbiddenKind.VORAX) {
      NetTrials.round(p);
      return;
    }
    say(
        p,
        "INTRUSION DETECTED. YOU HAVE NO AUTHORIZED EXIT.",
        "INFILTRATE // Scan and Link three seals unseen. Phase Shift between cyan nodes; Anchor"
            + " VORAX's head. Then Link the upper cache.");
  }

  public static void scan(ServerPlayer p) {
    if (p.level().getGameTime() < state(p).getLong("scanReady")) return;
    scanAt(p, targeted(p));
  }

  public static void scanAt(ServerPlayer p, int index) {
    if (!NetRuntime.active(p)
        || !NetRuntime.inNet(p)
        || !inside(p)
        || !state(p).getBoolean("encounterStarted")
        || !reachable(p, index)) return;
    var s = state(p);
    long n = p.level().getGameTime();
    s.putLong("scanReady", n + 5);
    s.putInt("inspected", index);
    s.putInt("inspectedMask", s.getInt("inspectedMask") | 1 << index);
    s.putString("verified", inspection(p, index));
    NetNetwork.send(p);
  }

  public static void tool(ServerPlayer p, int tool) {
    NetDeck.enqueue(p, tool);
  }

  public static void interact(ServerPlayer p, int tool, int index) {
    var s = state(p);
    if (!NetRuntime.active(p)
        || !NetRuntime.inNet(p)
        || !inside(p)
        || s.getBoolean("done")
        || !reachable(p, index)) return;
    long n = p.level().getGameTime();
    if (tool == 0) {
      scanAt(p, index);
      return;
    }
    if (tool == 3) {
      NetPhase.shift(p, index);
      return;
    }
    if (kind(p) != ForbiddenKind.VORAX) {
      NetTrials.interact(p, tool, index);
      NetNetwork.send(p);
      return;
    }
    if (index >= 5) {
      say(p, "", "PHASE NODE // Use Phase Shift to travel to this deck.");
      return;
    }
    if (tool == 2) {
      if (n < s.getLong("anchorReady")) {
        say(p, "", "Anchor is recharging.");
        return;
      }
      if (index != 4) {
        say(p, "", "Aim Anchor at VORAX's moving head.");
        return;
      }
      NetSerpent.anchor(s, n);
      s.putLong("anchorReady", n + 240);
      say(p, "", "PATROL HELD // 8 seconds. The cone still sees in its held direction.");
    } else if (tool == 1) {
      if (index == 4) say(p, "", "VORAX is protected. Anchor its head; Link the seals instead.");
      else if (index == 3) {
        if (s.getInt("disabled") == 7 && p.distanceToSqr(node(p, 3)) <= 49 && !spotted(p))
          complete(p);
        else
          say(
              p,
              "",
              s.getInt("disabled") == 7
                  ? "CACHE READY // Link unseen within 7 blocks."
                  : "CACHE LOCKED // Scan and Link the three seals.");
      } else if ((s.getInt("disabled") & 1 << index) != 0)
        say(p, "", "This seal is already released.");
      else if ((s.getInt("inspectedMask") & 1 << index) == 0)
        say(p, "", "Scan this seal before linking.");
      else if (p.distanceToSqr(node(p, index)) > 49 || spotted(p))
        say(p, "", "LINK REJECTED // Stay unseen within 7 blocks.");
      else {
        s.putInt("disabled", s.getInt("disabled") | 1 << index);
        s.putInt("progress", Integer.bitCount(s.getInt("disabled")));

        say(
            p,
            "ARCHITECTURE SEAL COMPROMISED.",
            s.getInt("disabled") == 7
                ? "CACHE UNLOCKED // Link the upper cache unseen."
                : "SEAL RELEASED // Phase Shift to the remaining decks.");
      }
    }
    NetNetwork.send(p);
  }

  public static String inspection(ServerPlayer p, int index) {
    if (kind(p) != ForbiddenKind.VORAX) return NetTrials.inspection(p, index);
    return index >= 5
        ? name(2, index) + " // PHASE SHIFT // 2 RAM · 34m range · 5s recharge"
        : index == 4
            ? "VORAX // 3D vision cone · Anchor holds patrol 8s; cover blocks sight"
            : index == 3
                ? "UPPER CACHE // Release three seals; Link unseen within 7 blocks"
                : name(2, index) + " // Scan, then Link unseen within 7 blocks";
  }

  public static void tick(ServerPlayer p) {
    var s = state(p);
    if (!s.getBoolean("encounterStarted") || s.getBoolean("done")) return;
    long n = p.level().getGameTime();
    if (n - s.getLong("encounterStart") >= 9600) {
      NetRuntime.fail(p, "LINK LIMIT REACHED // NEURAL FEEDBACK");
      return;
    }
    if (kind(p) != ForbiddenKind.VORAX) {
      NetTrials.tick(p);
      return;
    }
    NetSerpent.tick(p);
    boolean spotted = spotted(p);
    if (spotted && !s.getBoolean("spotted") && n >= s.getLong("lockSoundReady")) {
      NetSound.VORAX_LOCK.play(p, .56f, 1);
      s.putLong("lockSoundReady", n + 40);
    }
    if (spotted) NetSerpent.notice(p);
    s.putBoolean("spotted", spotted);
    long delta = Math.clamp(n - s.getLong("watchClock"), 0, 1);
    s.putLong("watchClock", n);
    if (spotted) NetTrials.spend(p, delta * .3f, "LINK LOST // VORAX SURVEILLANCE");
  }

  public static void advance(ServerPlayer p) {
    var s = state(p);
    s.putInt("progress", s.getInt("progress") + 1);
    if (s.getInt("progress") >= 3) complete(p);
    else round(p);
  }

  private static void complete(ServerPlayer p) {
    var s = state(p);
    if (s.getBoolean("done")) return;
    s.putBoolean("done", true);
    NetTrials.openExitGates(p);
    s.putBoolean("recovered", true);
    s.putInt("pendingComponents", s.getInt("pendingComponents") | 1 << kind(p).ordinal());
    s.putInt("completedSignals", s.getInt("completedSignals") | 1 << kind(p).ordinal());
    say(
        p,
        switch (kind(p)) {
          case PALINODE -> "The archive is whole. This architecture belongs to you.";
          case MERCATOR -> "A binding settlement. You have earned your share.";
          case VORAX -> "SURVEILLANCE NETWORK OFFLINE. ARCHITECTURE EXTRACTED.";
        },
        "COMPONENT SECURED // Use the exit or K uplink to return to your physical body.");
    NetProjection.checkpoint(p);
  }

  private NetEncounter() {}
}
