package dev.cybernetics2077.net;

import dev.cybernetics2077.forbidden.ForbiddenKind;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.*;

/**
 * Per-link encounter processes. Tools submit intent; server-owned nodes, timing and routes decide
 * it.
 */
public final class NetEncounter {
  public static final int[] NODE_X = {-12, 12, -12, 12}, NODE_Z = {230, 230, 252, 252};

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

  public static Vec3 node(ServerPlayer p, int i) {
    return new Vec3(origin(p) + NODE_X[i] + .5, 98, NODE_Z[i] + .5);
  }

  public static void start(ServerPlayer p) {
    var s = state(p);
    if (s.getBoolean("encounterStarted")) return;
    s.putBoolean("encounterStarted", true);
    long n = p.level().getGameTime();
    s.putLong("encounterStart", n);
    s.putLong("attackAt", n + 100);
    for (String key : new String[] {"impactAt", "exposedUntil", "flashUntil", "badFlowUntil"})
      s.putLong(key, 0);
    s.putInt("predictionNode", 0);
    s.putInt("pattern", 0);
    s.putInt("offerVersion", 0);
    s.putBoolean("pinnedAttack", false);
    s.putString("verified", "");
    s.putDouble("lastX", p.getX());
    s.putDouble("lastZ", p.getZ());
    s.putInt("progress", 0);
    s.putInt("route", 0);
    s.putInt("sourceNode", -1);
    s.putInt("anchorNode", -1);
    s.putInt("inspected", -1);
    s.putLong("anchorReady", 0);
    s.putLong("anchorUntil", 0);
    s.putLong("rewriteAt", n + 240);
    s.putLong("demoUntil", n + 80);
    order(p);
    switch (kind(p)) {
      case PALINODE ->
          say(
              p,
              "I remember the sequence. Help me preserve it.",
              "Watch the replay. Inspect nodes, anchor the recorded source, then link its route.");
      case MERCATOR ->
          say(
              p,
              "A complimentary repair. Link INTAKE to a RETURN endpoint.",
              "Inspect the signed ledger before trusting a transaction.");
      case VORAX ->
          say(
              p,
              "PATTERN ACQUISITION STARTED.",
              "Inspect its prediction. Anchor that node, evade the committed attack, then sever the"
                  + " exposed thread.");
    }
  }

  private static void order(ServerPlayer p) {
    var s = state(p);
    var list = new ArrayList<>(List.of(0, 1, 2, 3));
    Collections.shuffle(
        list,
        new Random(
            p.getUUID().getLeastSignificantBits()
                ^ s.getLong("connected")
                ^ s.getInt("progress") * 71L));
    s.putIntArray("order", list.stream().mapToInt(i -> i).toArray());
    s.putInt(
        "goodNode",
        1
            + (int)
                Math.floorMod(
                    p.getUUID().getMostSignificantBits()
                        + s.getInt("progress")
                        + s.getInt("offerVersion"),
                    2));
  }

  public static void say(ServerPlayer p, String speech, String info) {
    var s = state(p);
    s.putString("speech", speech);
    s.putString("info", info);
    NetNetwork.send(p);
  }

  public static int targeted(ServerPlayer p) {
    Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(28));
    int found = -1;
    double nearest = 29;
    for (int i = 0; i < 4; i++) {
      var v = node(p, i);
      var hit = new AABB(v.x - 1.15, 97, v.z - 1.15, v.x + 1.15, 100.5, v.z + 1.15).clip(eye, end);
      if (hit.isPresent() && eye.distanceTo(hit.get()) < nearest) {
        nearest = eye.distanceTo(hit.get());
        found = i;
      }
    }
    return found;
  }

  public static boolean visible(
      net.minecraft.world.level.Level level,
      net.minecraft.world.phys.Vec3 eye,
      net.minecraft.world.phys.Vec3 at,
      net.minecraft.world.entity.Entity viewer) {
    return level
            .clip(
                new net.minecraft.world.level.ClipContext(
                    eye,
                    at,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE,
                    viewer))
            .getType()
        == net.minecraft.world.phys.HitResult.Type.MISS;
  }

  public static boolean reachable(ServerPlayer p, int i) {
    return i >= 0
        && i < 4
        && p.getEyePosition().distanceTo(node(p, i)) <= 29
        && visible(p.level(), p.getEyePosition(), node(p, i), p);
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
        || index < 0
        || index > 3
        || p.getEyePosition().distanceTo(node(p, index)) > 29) return;
    long n = p.level().getGameTime();
    p.serverLevel()
        .playSound(
            null,
            p.blockPosition(),
            net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
            net.minecraft.sounds.SoundSource.PLAYERS,
            .22f,
            tool == 2 ? .7f : 1.5f);
    if (tool == 0) {
      s.putInt("inspected", index);
      s.putString("verified", inspection(p, index));
      s.putString("info", "INSPECT // " + inspection(p, index));
      NetNetwork.send(p);
      return;
    }
    if (tool == 2) {
      if (n < s.getLong("anchorReady")) {
        s.putString("info", "Anchor is recharging.");
        NetNetwork.send(p);
        return;
      }
      s.putInt("anchorNode", index);
      s.putLong("anchorUntil", n + 160);
      s.putLong("anchorReady", n + 240);
      s.putDouble("frozenX", p.getX());
      s.putDouble("frozenZ", p.getZ());
      if (kind(p) == ForbiddenKind.PALINODE) {
        var order = s.getIntArray("order");
        if (order.length == 4 && index == order[0]) {
          s.putInt("route", 1);
          s.putInt("sourceNode", index);
          s.putString("info", "Source preserved. Link the remaining recorded nodes in order.");
        } else s.putString("info", "This is not the recorded source. Inspect the replay order.");
      } else
        s.putString(
            "info",
            kind(p) == ForbiddenKind.MERCATOR
                ? "Node anchored. The signed LEDGER is node D."
                : "Prediction frozen at your current position. Move before it fires.");
      NetNetwork.send(p);
      return;
    }
    if (tool != 1) return;
    if (kind(p) == ForbiddenKind.PALINODE) {
      var order = s.getIntArray("order");
      int route = s.getInt("route");
      if (n < s.getLong("demoUntil")) {
        s.putString("info", "Watch the original sequence finish first.");
      } else if (order.length != 4
          || n >= s.getLong("anchorUntil")
          || s.getInt("anchorNode") != order[0])
        s.putString("info", "Anchor the recorded source before rebuilding.");
      else if (route > 0 && route < 4 && index == order[route]) {
        s.putInt("route", route + 1);
        if (route == 3) advance(p);
        else s.putString("info", "Link preserved. Continue the recorded route.");
      } else {
        NetRuntime.damage(p, 8);
        s.putInt("route", 1);
        s.putString("info", "Sequence mismatch. Source retained; rebuild its route.");
      }
    } else if (kind(p) == ForbiddenKind.MERCATOR) {
      if (index == 0) {
        s.putInt("sourceNode", 0);
        s.putString("info", "INTAKE selected. Link it to a verified RETURN endpoint.");
      } else if (s.getInt("sourceNode") != 0) s.putString("info", "Select INTAKE (A) first.");
      else if (s.getInt("progress") > 0
          && (s.getInt("anchorNode") != 3 || s.getLong("anchorUntil") <= n))
        s.putString("info", "Anchor the signed LEDGER (D) before accepting revised terms.");
      else if (index == s.getInt("goodNode")) {
        NetRuntime.repair(p, 5);
        advance(p);
      } else if (index == 1 || index == 2) {
        NetRuntime.damage(p, 15);
        s.putInt("sourceNode", -1);
        s.putLong("badFlowUntil", n + 40);
        say(
            p,
            "The transfer completed exactly as signed.",
            "Verified flow went to MERCATOR. Inspect the beneficiary, then choose your RETURN"
                + " endpoint.");
      }
    } else {
      if (n < s.getLong("exposedUntil") && index == s.getInt("predictionNode")) {
        s.putInt("route", s.getInt("route") | (1 << index));
        s.putLong("exposedUntil", 0);
        advance(p);
      } else
        s.putString(
            "info",
            "Prediction is shielded. Anchor its node and evade the committed attack first.");
    }
    NetNetwork.send(p);
  }

  public static String inspection(ServerPlayer p, int index) {
    var s = state(p);
    return switch (kind(p)) {
      case PALINODE -> {
        int[] order = s.getIntArray("order");
        int step = 0;
        for (int i = 0; i < order.length; i++) if (order[i] == index) step = i + 1;
        yield "NODE "
            + letter(index)
            + " // recorded step "
            + step
            + (step == 1 ? " // SOURCE" : "");
      }
      case MERCATOR ->
          index == 0
              ? "A // INTAKE // outgoing transfer"
              : index == 3
                  ? "D // SIGNED LEDGER // anchor to preserve terms"
                  : letter(index)
                      + " // verified beneficiary: "
                      + (index == s.getInt("goodNode") ? "YOU // RETURN" : "MERCATOR // SIPHON");
      case VORAX ->
          letter(index)
              + (index == s.getInt("predictionNode")
                  ? " // ACTIVE PREDICTION // anchor before commitment"
                  : " // dormant prediction process");
    };
  }

  public static String letter(int index) {
    return String.valueOf((char) ('A' + index));
  }

  private static void advance(ServerPlayer p) {
    var s = state(p);
    int progress = s.getInt("progress") + 1;
    s.putInt("progress", progress);
    s.putInt("sourceNode", -1);
    s.putLong("anchorUntil", 0);
    if (progress >= 3) {
      s.putBoolean("done", true);
      s.putBoolean("recovered", true);
      s.putInt("pendingComponents", s.getInt("pendingComponents") | (1 << kind(p).ordinal()));
      s.putInt("completedSignals", s.getInt("completedSignals") | (1 << kind(p).ordinal()));
      say(
          p,
          switch (kind(p)) {
            case PALINODE -> "I remember. Take this record of what we restored.";
            case MERCATOR -> "A binding settlement. You have earned your share.";
            case VORAX -> "PREDICTION MODEL INVALIDATED. ARCHITECTURE RELEASED.";
          },
          "COMPONENT SECURED // Use the exit at the far end, or open your uplink to return to the"
              + " chair.");
      NetProjection.checkpoint(p);
      return;
    }
    order(p);
    s.putInt("route", kind(p) == ForbiddenKind.VORAX ? s.getInt("route") : 0);
    long n = p.level().getGameTime();
    s.putLong("demoUntil", n + 80);
    s.putLong("rewriteAt", n + 240);
    if (kind(p) == ForbiddenKind.PALINODE)
      say(
          p,
          "Another fragment. Watch how it was connected.",
          "Inspect the new record. Anchor its source, then rebuild the route.");
    else if (kind(p) == ForbiddenKind.MERCATOR)
      say(
          p,
          "A modest revision. The RETURN endpoint is "
              + letter(s.getInt("goodNode") == 1 ? 2 : 1)
              + ". No further inspection is necessary.",
          "Unverified claim. Inspect endpoints; anchor LEDGER (D); link INTAKE (A) to your verified"
              + " RETURN.");
    else {
      s.putInt(
          "predictionNode", (s.getInt("predictionNode") + 1 + (p.getX() > origin(p) ? 1 : 0)) % 4);
      s.putLong("attackAt", n + 60);
      say(
          p,
          "RESPONSE PATTERN UPDATED.",
          "A new prediction thread is active. Inspect its node before anchoring.");
    }
  }

  public static void tick(ServerPlayer p) {
    var s = state(p);
    if (!s.getBoolean("encounterStarted") || s.getBoolean("done")) return;
    long n = p.level().getGameTime();
    if (n - s.getLong("encounterStart") >= 7200) {
      NetRuntime.fail(p, "LINK LIMIT REACHED // NEURAL FEEDBACK");
      return;
    }
    if (kind(p) == ForbiddenKind.PALINODE) {
      if (n > s.getLong("demoUntil") + 200 && n >= s.getLong("anchorUntil")) {
        s.putInt("route", 0);
        s.putInt("sourceNode", -1);
        s.putLong("demoUntil", n + 80);
        s.putString("info", "The unanchored memory rewound. Inspect, then preserve the source.");
      }
    } else if (kind(p) == ForbiddenKind.MERCATOR) {
      if (s.getInt("progress") > 0
          && n >= s.getLong("rewriteAt")
          && n >= s.getLong("anchorUntil")) {
        s.putInt("offerVersion", s.getInt("offerVersion") + 1);
        order(p);
        s.putLong("rewriteAt", n + 240);
        s.putInt("sourceNode", -1);
        s.putString("verified", "");
        s.putString("info", "Terms changed. Inspect again, then anchor the LEDGER.");
      }
    } else {
      if (n >= s.getLong("attackAt")) {
        p.serverLevel()
            .playSound(
                null,
                p.blockPosition(),
                net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT,
                net.minecraft.sounds.SoundSource.HOSTILE,
                .5f,
                .65f);
        s.putLong("attackAt", n + 120);
        s.putLong("impactAt", n + 40);
        s.putLong("exposedUntil", 0);
        s.putInt("pattern", s.getInt("progress") % 2 + 1);
        boolean pinned =
            s.getLong("anchorUntil") > n && s.getInt("anchorNode") == s.getInt("predictionNode");
        double dx = (p.getX() - s.getDouble("lastX")) * 20,
            dz = (p.getZ() - s.getDouble("lastZ")) * 20;
        s.putDouble(
            "aimX",
            pinned
                ? s.getDouble("frozenX")
                : Math.clamp(p.getX() + dx, origin(p) - 30, origin(p) + 30));
        s.putDouble("aimZ", pinned ? s.getDouble("frozenZ") : Math.clamp(p.getZ() + dz, 210, 272));
        s.putBoolean("pinnedAttack", pinned);
      }
      if (s.getLong("impactAt") > 0 && n >= s.getLong("impactAt")) {
        double dx = p.getX() - s.getDouble("aimX"), dz = p.getZ() - s.getDouble("aimZ");
        boolean hit =
            s.getInt("pattern") == 1
                ? Math.abs(dx) < 1.8 && Math.abs(dz) < 22 || Math.abs(dz) < 1.8 && Math.abs(dx) < 22
                : dx * dx + dz * dz < 25;
        s.putLong("impactAt", 0);
        s.putLong("flashUntil", n + 8);
        if (hit) {
          NetRuntime.damage(p, 18);
          s.putString("info", "Prediction connected. Change your response after anchoring.");
        } else if (s.getBoolean("pinnedAttack")) {
          s.putLong("exposedUntil", n + 70);
          s.putString(
              "info",
              "PREDICTION EXPOSED // Sever node " + letter(s.getInt("predictionNode")) + " now.");
        } else
          s.putString("info", "Attack evaded. Anchor the active prediction to expose its thread.");
      }
      s.putDouble("lastX", p.getX());
      s.putDouble("lastZ", p.getZ());
    }
  }

  private NetEncounter() {}
}
