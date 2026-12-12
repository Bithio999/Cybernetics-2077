package dev.cybernetics2077.net;

import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;

/**
 * Chair-supplied virtual deck. It never installs items or enables physical cyberware in the Net.
 */
public final class NetDeck {
  public static final int RAM = 8, QUEUE = 3;
  private static final int[] COST = {0, 1, 2, 2}, UPLOAD = {6, 8, 12, 12};
  private static final String[] NAME = {"", "Link / Sever", "Anchor", "Phase Shift"},
      ICON = {"", "link", "anchor", "phase"},
      SUMMARY =
          {
            "",
            "Link memories, collect/deliver packets or release a seal",
            "Preserve a process for 8 seconds",
            "Teleport to a cyan phase node · 28m range · 5s recharge"
          };

  public static void cancel(ServerPlayer p) {
    var s = NetRuntime.data(p);
    int refund = 0;
    for (var raw : s.getList("netUploads", Tag.TAG_COMPOUND))
      refund += ((CompoundTag) raw).getInt("cost");
    s.putFloat("netRam", Math.min(RAM, s.getFloat("netRam") + refund));
    s.remove("netUploads");
  }

  public static void reset(ServerPlayer p) {
    var s = NetRuntime.data(p);
    s.putFloat("netRam", RAM);
    s.putLong("netRamClock", p.level().getGameTime());
    s.remove("netUploads");
    s.putLong("netUploadReady", 0);
  }

  public static boolean available(ServerPlayer p) {
    return NetRuntime.active(p)
        && NetRuntime.inNet(p)
        && NetEncounter.inside(p)
        && NetRuntime.data(p).getBoolean("encounterStarted")
        && !NetRuntime.data(p).getBoolean("done")
        && !NetRuntime.breaching(p)
        && p.isAlive()
        && p.containerMenu == p.inventoryMenu;
  }

  public static boolean enqueue(ServerPlayer p, int tool) {
    if (tool < 1 || tool > 3 || !available(p)) return false;
    var s = NetRuntime.data(p);
    long now = p.level().getGameTime();
    if (now < s.getLong("netUploadReady")) return false;
    int target = NetEncounter.targeted(p);
    if (target < 0 || !NetEncounter.reachable(p, target)) return false;
    if (NetEncounter.kind(p) == dev.cybernetics2077.forbidden.ForbiddenKind.VORAX
        && tool == 1
        && target < 4
        && p.distanceToSqr(NetEncounter.node(p, target)) > 49) {
      s.putString("info", "APPROACH // Remain within 7 blocks while linking a seal or cache.");
      NetNetwork.send(p);
      return false;
    }
    if (tool == 1 && s.getInt("kind") < 2 && p.distanceToSqr(NetEncounter.node(p, target)) > 25) {
      s.putString("info", "APPROACH // Link within 5 blocks.");
      NetNetwork.send(p);
      return false;
    }
    if (s.getInt("kind") == 0
        && now < s.getLong("demoUntil")
        && (tool == 2 || tool == 1 && target != 6)) {
      s.putString("info", "WATCH // Let the replay finish first.");
      NetNetwork.send(p);
      return false;
    }
    if (tool == 3 && !NetPhase.valid(p, target, true)) return false;
    var queue = s.getList("netUploads", Tag.TAG_COMPOUND);
    if (queue.size() >= QUEUE
        || s.getFloat("netRam") < COST[tool]
        || tool == 2 && now < s.getLong("anchorReady")) return false;
    for (var raw : queue) {
      var q = (CompoundTag) raw;
      if (q.getInt("kind") == tool && q.getInt("target") == target) return false;
      if ((tool == 2 || tool == 3) && q.getInt("kind") == tool) return false;
    }
    long start =
        queue.isEmpty()
            ? now
            : Math.max(now, queue.getCompound(queue.size() - 1).getLong("finish"));
    var q = new CompoundTag();
    q.putInt("kind", tool);
    q.putInt("target", target);
    q.putLong("start", start);
    q.putLong("finish", start + upload(p, tool));
    q.putInt("cost", COST[tool]);
    q.putString("icon", ICON[tool]);
    q.putString("texture", "textures/gui/net/" + ICON[tool] + ".png");
    queue.add(q);
    s.put("netUploads", queue);
    s.putFloat("netRam", s.getFloat("netRam") - COST[tool]);
    s.putLong("netUploadReady", now + 4);
    NetNetwork.send(p);
    return true;
  }

  public static void tick(ServerPlayer p) {
    var s = NetRuntime.data(p);
    long now = p.level().getGameTime();
    long delta = Math.clamp(now - s.getLong("netRamClock"), 0, 20);
    s.putLong("netRamClock", now);
    s.putFloat("netRam", Math.min(RAM, s.getFloat("netRam") + delta * .1f));
    var queue = s.getList("netUploads", Tag.TAG_COMPOUND);
    if (queue.isEmpty()) return;
    if (!available(p)) {
      s.remove("netUploads");
      return;
    }
    var q = queue.getCompound(0);
    if (NetEncounter.kind(p) == dev.cybernetics2077.forbidden.ForbiddenKind.VORAX
        && q.getInt("kind") == 1
        && q.getInt("target") < 4
        && (NetEncounter.spotted(p)
            || p.distanceToSqr(NetEncounter.node(p, q.getInt("target"))) > 49))
      q.putBoolean("interrupted", true);
    if (q.getInt("kind") == 1
        && s.getInt("kind") < 2
        && (!NetEncounter.reachable(p, q.getInt("target"))
            || p.distanceToSqr(NetEncounter.node(p, q.getInt("target"))) > 25))
      q.putBoolean("interrupted", true);
    if (now < q.getLong("finish")) return;
    queue.remove(0);
    s.put("netUploads", queue);
    int target = q.getInt("target"), tool = q.getInt("kind");
    if (q.getBoolean("interrupted")) {
      s.putFloat("netRam", Math.min(RAM, s.getFloat("netRam") + q.getInt("cost")));
      s.putString(
          "info", "LINK INTERRUPTED // Stay unseen and within 7 blocks for the whole upload.");
    } else if (tool == 3) {
      if (!NetPhase.shift(p, target))
        s.putFloat("netRam", Math.min(RAM, s.getFloat("netRam") + q.getInt("cost")));
    } else if (NetEncounter.reachable(p, target)) NetEncounter.interact(p, tool, target);
    else {
      s.putFloat("netRam", Math.min(RAM, s.getFloat("netRam") + q.getInt("cost")));
      s.putString("info", "UPLOAD INTERRUPTED // Process out of range or behind cover.");
    }
    NetNetwork.send(p);
  }

  private static int upload(ServerPlayer p, int tool) {
    return NetEncounter.kind(p) == dev.cybernetics2077.forbidden.ForbiddenKind.VORAX && tool == 1
        ? 32
        : UPLOAD[tool];
  }

  public static CompoundTag snapshot(ServerPlayer p) {
    var s = NetRuntime.data(p);
    var t = new CompoundTag();
    t.putBoolean("deck", true);
    t.putFloat("ram", s.contains("netRam") ? s.getFloat("netRam") : RAM);
    t.putInt("ramMax", RAM);
    t.putInt("queueLimit", QUEUE);
    var programs = new ListTag();
    for (int i = 1; i < (s.getInt("kind") == 2 ? 4 : 3); i++) {
      var q = new CompoundTag();
      q.putInt("kind", i);
      q.putBoolean("net", true);
      q.putString("name", NAME[i]);
      q.putInt("cost", COST[i]);
      q.putInt("uploadTicks", upload(p, i));
      q.putString("category", "NET TOOL");
      q.putString("texture", "textures/gui/net/" + ICON[i] + ".png");
      q.putString(
          "summary",
          i == 2
              ? (NetEncounter.kind(p) == dev.cybernetics2077.forbidden.ForbiddenKind.PALINODE
                  ? "Hold the corruption wave for 15 seconds"
                  : NetEncounter.kind(p) == dev.cybernetics2077.forbidden.ForbiddenKind.MERCATOR
                      ? "Hold a gate open for 8 seconds"
                      : "Hold VORAX patrol for 8 seconds")
              : SUMMARY[i]);
      q.putLong(
          "readyAt", i == 2 ? s.getLong("anchorReady") : i == 3 ? s.getLong("phaseReady") : 0);
      if (s.getBoolean("done")) q.putString("blocked", "ARCHITECTURE SECURED");
      programs.add(q);
    }
    t.put("programs", programs);
    t.put("uploads", s.getList("netUploads", Tag.TAG_COMPOUND).copy());
    return t;
  }

  private NetDeck() {}
}
