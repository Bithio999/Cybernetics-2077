package dev.cybernetics2077.net;

import dev.cybernetics2077.forbidden.ForbiddenKind;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.*;

/** Authoritative spatial encounters. Nothing is awarded by damaging an AI or guessing packets. */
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
    return NetArena.count(kind(p).ordinal());
  }

  public static Vec3 node(ServerPlayer p, int i) {
    return position(state(p), i, p.level().getGameTime());
  }

  public static Vec3 position(CompoundTag s, int i, double now) {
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

  public static String name(int kind, int i) {
    return switch (kind) {
      case 0 -> "MEMORY " + letter(i);
      case 1 -> i == 0 ? "INTAKE" : i == 4 ? "SIGNED LEDGER" : "CONTRACT " + letter(i);
      default ->
          i >= 5
              ? "PHASE NODE " + ((i - 5) / 3 + 1) + "." + ((i - 5) % 3 + 1)
              : i == 4
                  ? "VORAX // PATROL HEAD"
                  : i == 3 ? "ARCHITECTURE CACHE" : "SEAL " + letter(i);
    };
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

  public static void start(ServerPlayer p) {
    var s = state(p);
    if (s.getBoolean("encounterStarted") && s.getInt("layoutVersion") == 4) return;
    s.putBoolean("encounterStarted", true);
    s.putInt("layoutVersion", 4);
    s.putLong("snakeHoldStart", -1);
    s.putLong("snakePaused", 0);
    s.putLong("encounterStart", p.level().getGameTime());
    s.putInt("progress", 0);
    s.putInt("alarm", 0);
    s.putInt("disabled", 0);
    s.putLong("impactAt", 0);
    s.putLong("exposedUntil", 0);
    s.putBoolean("pinnedAttack", false);
    s.putLong("alarmReady", 0);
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
    round(p);
  }

  private static void round(ServerPlayer p) {
    var s = state(p);
    long n = p.level().getGameTime();
    int progress = s.getInt("progress");
    s.putInt("route", 0);
    s.putInt("sourceNode", -1);
    s.putInt("inspectedMask", 0);
    s.putInt("inspected", -1);
    s.putString("verified", "");
    s.putLong("anchorUntil", 0);
    var random =
        new Random(
            p.getUUID().getLeastSignificantBits()
                ^ s.getLong("connected")
                ^ progress * 7919L
                ^ s.getInt("offerVersion") * 31L);
    if (kind(p) == ForbiddenKind.PALINODE) {
      var ids = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
      Collections.shuffle(ids, random);
      if (progress == 0) {
        ids.remove(Integer.valueOf(0));
        ids.addFirst(0);
      }
      int len = 3 + progress;
      s.putInt("sequenceLength", len);
      s.putIntArray("order", ids.subList(0, len).stream().mapToInt(i -> i).toArray());
      s.putLong("demoStart", n + 40);
      s.putLong("demoUntil", n + 40 + len * 24);
      say(
          p,
          progress == 0
              ? "Let us restore one small memory first. Follow the light and its chimes."
              : "This fragment is longer. Listen, watch, then hold its beginning.",
          "WATCH // "
              + len
              + " memories will light in order. Inspect the first, Anchor it, then Link the others"
              + " in sequence.");
    } else if (kind(p) == ForbiddenKind.MERCATOR) {
      int good = 1 + random.nextInt(3),
          seal = 1 + random.nextInt(5),
          budget = progress == 0 ? 3 : 2;
      s.putInt("goodNode", good);
      s.putInt("requiredSeal", seal);
      s.putInt("budget", budget);
      var offers = new ListTag();
      for (int i = 1; i <= 3; i++) {
        var offer = new CompoundTag();
        offer.putInt("recipient", i == good || i == (good % 3) + 1 ? 0 : 1);
        offer.putInt(
            "fee", i == good ? random.nextInt(budget + 1) : i == (good % 3) + 1 ? budget + 2 : 0);
        offer.putInt("seal", i == good || i == (good % 3) + 1 ? seal : seal % 5 + 1);
        offers.add(offer);
      }
      s.put("offers", offers);
      s.putLong("rewriteAt", n + 900);
      s.putLong("offerExpiry", n + 900);
      say(
          p,
          progress == 0
              ? "Three offers. Every one of them promises an excellent return."
              : "My preferred contract is "
                  + letter(good % 3 + 1)
                  + ". There is no need to trouble yourself with the small print.",
          "READ // Inspect the signed ledger and compare recipient, seal and fee in the three"
              + " contract bays. Anchor the ledger to lock its terms.");
    } else {
      say(
          p,
          "INTRUSION DETECTED. YOU HAVE NO AUTHORIZED EXIT.",
          "INFILTRATE // Avoid the serpent's vision. Inspect and Link three seals at different"
              + " heights while unseen. Anchor VORAX's head to freeze its patrol. Then reach the"
              + " upper cache. Use Phase Shift on cyan nodes to travel between decks.");
    }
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
        && p.getEyePosition().distanceTo(node(p, i)) <= 29
        && visible(p.level(), p.getEyePosition(), node(p, i), p);
  }

  public static int targeted(ServerPlayer p) {
    var eye = p.getEyePosition();
    var end = eye.add(p.getLookAngle().scale(28));
    int found = -1;
    double nearest = 29;
    for (int i = 0; i < count(p); i++) {
      var v = node(p, i);
      var hit =
          new AABB(v.x - 1.15, v.y - 1, v.z - 1.15, v.x + 1.15, v.y + 2.5, v.z + 1.15)
              .clip(eye, end);
      if (hit.isPresent() && eye.distanceTo(hit.get()) < nearest) {
        nearest = eye.distanceTo(hit.get());
        found = i;
      }
    }
    return found;
  }

  public static void tool(ServerPlayer p, int tool) {
    NetDeck.enqueue(p, tool);
  }

  public static double heading(ServerPlayer p, int i) {
    var s = state(p);
    return s.getInt("anchorNode") == i && s.getLong("anchorUntil") > p.level().getGameTime()
        ? s.getDouble("frozenHeading")
        : NetArena.heading(i, p.level().getGameTime());
  }

  public static void interact(ServerPlayer p, int tool, int index) {
    var s = state(p);
    if (!NetRuntime.active(p)
        || !NetRuntime.inNet(p)
        || !inside(p)
        || s.getBoolean("done")
        || !reachable(p, index)) return;
    long n = p.level().getGameTime();
    int k = kind(p).ordinal();
    if (tool == 3) {
      NetPhase.shift(p, index);
      return;
    }
    if (k == 2 && index >= VoraxArena.FIRST_NODE && tool != 0) {
      s.putString("info", "PHASE NODE // Use Phase Shift to travel to this deck.");
      NetNetwork.send(p);
      return;
    }
    if (tool == 0) {
      if (k == 1 && index >= 1 && index <= 3 && p.distanceToSqr(node(p, index)) > 100) {
        s.putString("info", "CONTRACT SEALED // Approach within 10 blocks to read the fine print.");
        NetNetwork.send(p);
        return;
      }
      s.putInt("inspected", index);
      s.putInt("inspectedMask", s.getInt("inspectedMask") | 1 << index);
      s.putString("verified", inspection(p, index));
      s.putString("info", "INSPECT // " + inspection(p, index));
    } else if (tool == 2) {
      if (n < s.getLong("anchorReady")) {
        s.putString("info", "Anchor is recharging.");
        NetNetwork.send(p);
        return;
      }
      if (k == 0 && index != s.getIntArray("order")[0])
        s.putString("info", "Anchor the first memory from the replay.");
      else if (k == 1 && index != 4)
        s.putString("info", "Anchor the signed ledger at the far end to lock the contract terms.");
      else if (k == 2 && index != NetSerpent.HEAD)
        s.putString("info", "Aim Anchor at VORAX's moving head to hold its patrol for 8 seconds.");
      else {
        if (k == 2) NetSerpent.anchor(s, n);
        s.putDouble("frozenHeading", heading(p, index));
        s.putInt("anchorNode", index);
        s.putLong("anchorUntil", n + (k == 0 ? 880 : k == 1 ? 800 : 160));
        s.putLong("anchorReady", n + 240);
        if (k == 0) {
          s.putInt("route", 1);
          s.putInt("sourceNode", index);
          s.putString(
              "info",
              "PRESERVED // 44 seconds. Link the remaining memories in their replay order.");
        } else if (k == 1)
          s.putString(
              "info",
              "TERMS LOCKED // 40 seconds. Inspect a matching contract, Link INTAKE, then that"
                  + " contract.");
        else
          s.putString(
              "info",
              "PATROL HELD // 8 seconds. Its cone still sees in the held direction. Use cover,"
                  + " Phase Shift to reach a seal unseen.");
      }
    } else if (tool == 1) {
      if (k == 0) {
        var order = s.getIntArray("order");
        int route = s.getInt("route");
        if (n < s.getLong("demoUntil"))
          s.putString("info", "Watch the replay finish before linking.");
        else if (n >= s.getLong("anchorUntil") || s.getInt("anchorNode") != order[0])
          s.putString("info", "Anchor the first memory before rebuilding its route.");
        else if (route > 0 && route < order.length && index == order[route]) {
          s.putInt("route", route + 1);
          s.putString(
              "info",
              "MEMORY " + (route + 1) + " / " + order.length + " // Continue the sequence.");
          if (route + 1 == order.length) advance(p);
        } else {
          NetRuntime.damage(p, 12);
          s.putInt("route", 1);
          s.putString(
              "info",
              "SEQUENCE BROKEN // Source retained. Start its links again, or wait for a replay.");
        }
      } else if (k == 1) {
        int proof = s.getInt("inspectedMask");
        if (index == 0) {
          s.putInt("sourceNode", 0);
          s.putString("info", "INTAKE SELECTED // Link the contract matching the signed ledger.");
        } else if (index == 4)
          s.putString(
              "info", "The ledger records terms. Choose a contract in one of the three bays.");
        else if ((proof & 1 << 4) == 0 || (proof & 1 << index) == 0)
          s.putString("info", "Read both the signed ledger and this contract before accepting.");
        else if (s.getInt("anchorNode") != 4 || n >= s.getLong("anchorUntil"))
          s.putString("info", "Terms are live. Anchor the signed ledger first.");
        else if (s.getInt("sourceNode") != 0)
          s.putString("info", "Select INTAKE at the entrance, then this contract.");
        else if (index == s.getInt("goodNode")) {
          NetRuntime.repair(p, 5);
          advance(p);
        } else {
          NetRuntime.damage(p, 22);
          s.putInt("sourceNode", -1);
          s.putLong("badFlowUntil", n + 40);
          say(
              p,
              "You accepted exactly what was written.",
              "CONTRACT PENALTY // Compare all three fields: YOU, matching seal, fee within budget."
                  + " Spoken recommendations are unverified.");
        }
      } else {
        if (index == NetSerpent.HEAD)
          s.putString("info", "VORAX is protected. Anchor its head; Link the seals instead.");
        else if (index == 3) {
          if (s.getInt("disabled") == 7 && p.distanceToSqr(node(p, 3)) <= 49 && !spotted(p))
            complete(p);
          else
            s.putString(
                "info",
                s.getInt("disabled") == 7
                    ? "CACHE READY // Get within 7 blocks and break sight before extracting."
                    : "CACHE LOCKED // Inspect and Link the three elevated seals.");
        } else if ((s.getInt("disabled") & 1 << index) != 0)
          s.putString("info", "This seal is already released.");
        else if ((s.getInt("inspectedMask") & 1 << index) == 0)
          s.putString("info", "Inspect this seal before linking its architecture.");
        else if (p.distanceToSqr(node(p, index)) > 49 || spotted(p))
          s.putString("info", "LINK REJECTED // Remain within 7 blocks and out of VORAX's sight.");
        else {
          s.putInt("disabled", s.getInt("disabled") | 1 << index);
          s.putInt("progress", Integer.bitCount(s.getInt("disabled")));
          s.putInt("alarm", Math.max(0, s.getInt("alarm") - 20));
          say(
              p,
              "ARCHITECTURE SEAL COMPROMISED.",
              s.getInt("disabled") == 7
                  ? "CACHE UNLOCKED // Reach the upper terrace and Link the cache while unseen."
                  : "SEAL RELEASED // Phase Shift to the remaining decks. Anchor"
                      + " the patrol to create a crossing window.");
        }
      }
    }
    if (tool >= 0 && tool <= 2)
      p.serverLevel()
          .playSound(
              null,
              p.blockPosition(),
              net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
              net.minecraft.sounds.SoundSource.PLAYERS,
              .22f,
              tool == 2 ? .7f : 1.5f);
    NetNetwork.send(p);
  }

  public static String inspection(ServerPlayer p, int index) {
    var s = state(p);
    return switch (kind(p)) {
      case PALINODE -> {
        int step = 0;
        var order = s.getIntArray("order");
        for (int i = 0; i < order.length; i++) if (order[i] == index) step = i + 1;
        yield name(0, index)
            + (step == 1 ? " // SOURCE // Anchor to preserve" : " // memory fragment")
            + (s.getInt("progress") == 0 && step > 0 ? " // practice step " + step : "");
      }
      case MERCATOR -> {
        if (index == 0) yield "INTAKE // Link to begin a transfer";
        if (index == 4)
          yield "SIGNED TERMS // recipient YOU // seal "
              + s.getInt("requiredSeal")
              + " // fee at most "
              + s.getInt("budget")
              + " // Anchor to freeze";
        var offer = s.getList("offers", 10).getCompound(index - 1);
        yield name(1, index)
            + " // recipient "
            + (offer.getInt("recipient") == 0 ? "YOU" : "MERCATOR")
            + " // seal "
            + offer.getInt("seal")
            + " // fee "
            + offer.getInt("fee");
      }
      case VORAX ->
          index >= VoraxArena.FIRST_NODE
              ? name(2, index) + " // PHASE SHIFT // 2 RAM · 28m range · 5s recharge"
              : index == 4
                  ? "VORAX // moving 3D vision cone // Anchor: hold patrol 8s // cover and decks"
                        + " block sight"
                  : index == 3
                      ? "UPPER CACHE // Release three seals; Link unseen within 7 blocks"
                      : name(2, index)
                          + " // "
                          + new String[] {"DECK 2", "DECK 3", "DECK 4"}[index]
                          + " // Inspect, then Link unseen within 7 blocks";
    };
  }

  private static void advance(ServerPlayer p) {
    var s = state(p);
    s.putInt("progress", s.getInt("progress") + 1);
    if (s.getInt("progress") >= 3) complete(p);
    else round(p);
  }

  private static void complete(ServerPlayer p) {
    var s = state(p);
    if (s.getBoolean("done")) return;
    s.putBoolean("done", true);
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

  public static void tick(ServerPlayer p) {
    var s = state(p);
    if (!s.getBoolean("encounterStarted") || s.getBoolean("done")) return;
    long n = p.level().getGameTime();
    if (n - s.getLong("encounterStart") >= 9600) {
      NetRuntime.fail(p, "LINK LIMIT REACHED // NEURAL FEEDBACK");
      return;
    }
    if (kind(p) == ForbiddenKind.PALINODE) {
      if (n >= s.getLong("demoUntil") + 900 && n >= s.getLong("anchorUntil")) {
        s.putInt("route", 0);
        s.putInt("sourceNode", -1);
        s.putLong("demoStart", n + 30);
        s.putLong("demoUntil", n + 30 + s.getInt("sequenceLength") * 24);
        s.putString(
            "info", "MEMORY REPLAY // Follow the light and chimes, then Anchor its first memory.");
      }
      long start = s.getLong("demoStart");
      if (n >= start && n < s.getLong("demoUntil") && (n - start) % 24 == 0) {
        var order = s.getIntArray("order");
        int i = (int) ((n - start) / 24);
        if (i < order.length) {
          var v = node(p, order[i]);
          p.serverLevel()
              .playSound(
                  null,
                  v.x,
                  v.y,
                  v.z,
                  net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(),
                  net.minecraft.sounds.SoundSource.BLOCKS,
                  .8f,
                  .7f + i * .15f);
        }
      }
    } else if (kind(p) == ForbiddenKind.MERCATOR) {
      if (n >= s.getLong("rewriteAt") && n >= s.getLong("anchorUntil")) {
        s.putInt("offerVersion", s.getInt("offerVersion") + 1);
        round(p);
        s.putString(
            "info",
            "TERMS REVISED // Previous inspections expired. Read the ledger and contracts again.");
      }
    } else {
      NetSerpent.tick(p);
      boolean spotted = spotted(p);
      if (spotted) NetSerpent.notice(p);
      int alarm = Math.clamp(s.getInt("alarm") + (spotted ? 3 : n % 2 == 0 ? -1 : 0), 0, 100);
      s.putInt("alarm", alarm);
      if (alarm >= 100 && n >= s.getLong("alarmReady")) {
        NetRuntime.damage(p, 25);
        s.putInt("alarm", 55);
        s.putLong("alarmReady", n + 60);
        s.putLong("flashUntil", n + 8);
        s.putString(
            "info",
            "TRACE STRIKE // Break sight behind cover or Phase Shift between decks. Anchor VORAX"
                + " head before crossing its patrol.");
      }
    }
  }

  private NetEncounter() {}
}
