package dev.cybernetics2077.net;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Simple rules, spatial execution. These trials never trust a client-supplied destination or
 * solution.
 */
public final class NetTrials {
  public static String symbol(int i) {
    return new String[] {"DIAMOND", "TRIANGLE", "SQUARE"}[Math.floorMod(i, 3)];
  }

  public static double waveClock(CompoundTag s, double now) {
    return SerpentPath.clock(
        now,
        s.getLong("waveEpoch"),
        s.getLong("wavePaused"),
        s.getLong("waveHoldStart"),
        s.getLong("anchorUntil"));
  }

  public static boolean heldGate(CompoundTag s, long now, int lane) {
    return NetPressure.gateOpen(
        now,
        s.getLong("encounterStart"),
        s.getInt("progress"),
        lane,
        s.getInt("anchorNode"),
        s.getLong("anchorUntil"));
  }

  public static void replay(ServerPlayer p) {
    NetDeck.cancel(p);
    var s = NetRuntime.data(p);
    long n = p.level().getGameTime();
    s.putInt("route", 0);
    s.putLong("demoStart", n + 30);
    s.putLong("demoUntil", n + 30 + s.getInt("sequenceLength") * 24);
    s.putLong("waveEpoch", s.getLong("demoUntil"));
    s.putLong("wavePaused", 0);
    s.putLong("waveHoldStart", -1);
    s.putLong("anchorUntil", 0);
    NetEncounter.say(
        p,
        "Watch carefully. The memory will not change.",
        "WATCH // Repeat the lights in order. Link each memory within 5 blocks. Link REPLAY to"
            + " watch again; this resets your sequence.");
  }

  public static void round(ServerPlayer p) {
    NetDeck.cancel(p);
    var s = NetRuntime.data(p);
    int r = s.getInt("progress");
    long n = p.level().getGameTime();
    s.putInt("route", 0);
    s.putInt("sourceNode", -1);
    s.putInt("inspectedMask", 0);
    s.putInt("inspected", -1);
    s.putString("verified", "");
    s.putLong("anchorUntil", 0);
    s.putInt("anchorNode", -1);
    var random =
        new Random(p.getUUID().getLeastSignificantBits() ^ s.getLong("connected") ^ r * 7919L);
    if (s.getInt("kind") == 0) {
      var ids = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
      Collections.shuffle(ids, random);
      s.putInt("sequenceLength", 4 + r);
      s.putIntArray("order", ids.subList(0, 4 + r).stream().mapToInt(i -> i).toArray());
      replay(p);
    } else {
      var ids = new ArrayList<>(List.of(0, 1, 2));
      Collections.shuffle(ids, random);
      s.putIntArray("symbols", ids.stream().mapToInt(i -> i).toArray());
      s.putInt("packetSymbol", random.nextInt(3));
      s.putBoolean("carrying", false);
      s.putLong("deliveryClock", n);
      s.putBoolean("shortcutUsed", false);
      NetEncounter.say(
          p,
          r == 0
              ? "One packet. One matching terminal. Time is money."
              : "Another delivery. Same rules. A less forgiving route.",
          "DELIVER // Link INTAKE to collect "
              + symbol(s.getInt("packetSymbol"))
              + ". Deliver to its matching symbol. Carrying drains integrity; Anchor opens a gate"
              + " for 8s.");
      gates(p);
    }
  }

  public static void interact(ServerPlayer p, int tool, int index) {
    var s = NetRuntime.data(p);
    long n = p.level().getGameTime();
    int k = s.getInt("kind");
    if (tool == 2) {
      if (n < s.getLong("anchorReady")) {
        NetEncounter.say(p, "", "Anchor is recharging.");
        return;
      }
      if (k == 0) {
        if (n < s.getLong("demoUntil")) {
          NetEncounter.say(p, "", "Watch the replay finish before anchoring the wave.");
          return;
        }
        if (index >= 6) {
          NetEncounter.say(p, "", "Anchor a memory to hold the corruption wave.");
          return;
        }
        long old = s.getLong("waveHoldStart");
        if (old >= 0)
          s.putLong(
              "wavePaused",
              s.getLong("wavePaused") + Math.max(0, Math.min(n, s.getLong("anchorUntil")) - old));
        s.putLong("waveHoldStart", n);
        s.putInt("anchorNode", index);
        s.putLong("anchorUntil", n + 300);
        s.putLong("anchorReady", n + 480);
        NetEncounter.say(
            p,
            "Hold this moment.",
            "WAVE HELD // 15 seconds. Its position is fixed; stay out of the visible wave.");
      } else {
        if (index < 4 || index > 6) {
          NetEncounter.say(p, "", "Aim Anchor at a gate to hold it open.");
          return;
        }
        s.putInt("anchorNode", index);
        s.putLong("anchorUntil", n + 160);
        s.putLong("anchorReady", n + 240);
        gates(p);
        NetEncounter.say(p, "A brief extension. Nothing more.", "GATE HELD OPEN // 8 seconds.");
      }
      return;
    }
    if (tool != 1) return;
    if (p.distanceToSqr(NetEncounter.node(p, index)) > 25) {
      NetEncounter.say(p, "", "APPROACH // Link within 5 blocks.");
      return;
    }
    if (k == 0) {
      if (index == 6) {
        replay(p);
        return;
      }
      if (n < s.getLong("demoUntil")) {
        NetEncounter.say(p, "", "Watch the replay finish before linking.");
        return;
      }
      int[] order = s.getIntArray("order");
      int route = s.getInt("route");
      if (route < order.length && index == order[route]) {
        s.putInt("route", route + 1);
        if (route + 1 == order.length) NetEncounter.advance(p);
        else
          NetEncounter.say(
              p, "", "MEMORY " + (route + 1) + " / " + order.length + " // Continue the sequence.");
      } else {
        NetRuntime.damage(p, 18);
        s.putInt("route", 0);
        NetEncounter.say(
            p,
            "That is not how it happened.",
            "SEQUENCE BROKEN // Start the same sequence again, or Link REPLAY.");
      }
    } else {
      if (index == 0) {
        s.putBoolean("carrying", !s.getBoolean("carrying"));
        s.putLong("deliveryClock", n);
        NetEncounter.say(
            p,
            "The clock is running.",
            s.getBoolean("carrying")
                ? "CARRYING // "
                    + symbol(s.getInt("packetSymbol"))
                    + " · Match its symbol at a delivery terminal."
                : "PACKET RETURNED // Integrity drain stopped.");
      } else if (index >= 1 && index <= 3) {
        if (!s.getBoolean("carrying")) {
          NetEncounter.say(p, "", "Collect a packet at INTAKE first.");
          return;
        }
        if (s.getIntArray("symbols")[index - 1] == s.getInt("packetSymbol")) {
          s.putBoolean("carrying", false);
          NetRuntime.repair(p, 10);
          NetEncounter.advance(p);
        } else {
          NetRuntime.damage(p, 18);
          NetEncounter.say(
              p, "Read the label.", "WRONG TERMINAL // Packet retained. Match its symbol.");
        }
      } else if (index == 7) {
        int fee = NetPressure.fee(s.getInt("progress"));
        if (!s.getBoolean("carrying") || s.getBoolean("shortcutUsed")) {
          NetEncounter.say(
              p, "", "The express relay needs a carried packet and can be used once per delivery.");
          return;
        }
        if (s.getFloat("integrity") <= fee) {
          NetEncounter.say(p, "", "Insufficient integrity for the displayed express fee.");
          return;
        }
        int dest = 1;
        for (int i = 0; i < 3; i++)
          if (s.getIntArray("symbols")[i] == s.getInt("packetSymbol")) dest = i + 1;
        spend(p, fee);
        var v = NetEncounter.node(p, dest);
        p.teleportTo(p.serverLevel(), v.x, 97, v.z - 3, Set.of(), p.getYRot(), p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        s.putBoolean("shortcutUsed", true);
        NetEncounter.say(
            p,
            "Convenience has a price.",
            "EXPRESS FEE PAID // " + fee + " integrity. Link the matching terminal.");
      } else
        NetEncounter.say(p, "", "Use Anchor to hold this gate open, or wait for its cyan opening.");
    }
  }

  public static String inspection(ServerPlayer p, int index) {
    var s = NetRuntime.data(p);
    if (s.getInt("kind") == 0)
      return index == 6
          ? "REPLAY // Link within 5 blocks to replay this sequence; resets current links."
          : "MEMORY "
              + NetEncounter.letter(index)
              + " // Watch its light and tone; Link in replay order within 5 blocks. Anchor holds"
              + " the wave for 15s.";
    if (index == 0)
      return "INTAKE // Link to collect or return "
          + symbol(s.getInt("packetSymbol"))
          + ". Carrying costs "
          + NetPressure.drainRate(s.getInt("progress"))
          + " integrity/s.";
    if (index == 7)
      return "EXPRESS RELAY // Link while carrying to skip the crossing. COST: "
          + NetPressure.fee(s.getInt("progress"))
          + " integrity. Once per delivery.";
    if (index >= 4) {
      long now = p.level().getGameTime();
      int phase = Math.floorMod((int) (now - s.getLong("encounterStart") + (index - 4) * 80), 240),
          window = 110 - s.getInt("progress") * 20;
      boolean held = s.getInt("anchorNode") == index && now < s.getLong("anchorUntil"),
          open = heldGate(s, now, index - 4);
      long ticks =
          open
              ? Math.max(
                  held ? s.getLong("anchorUntil") - now : 0, phase < window ? window - phase : 0)
              : 240 - phase;
      return "GATE "
          + NetEncounter.letter(index - 4)
          + " // "
          + (open ? "OPEN · closes in " : "CLOSED · opens in ")
          + (long) Math.ceil(ticks / 20.0)
          + "s. Anchor holds it open for 8s.";
    }
    return symbol(s.getIntArray("symbols")[index - 1])
        + " // DELIVERY TERMINAL // Link within 5 blocks with its matching packet.";
  }

  private static void gates(ServerPlayer p) {
    var s = NetRuntime.data(p);
    long now = p.level().getGameTime();
    var pos = new BlockPos.MutableBlockPos();
    for (int i = 0; i < 3; i++) {
      int x = s.getInt("arenaX") + NetArena.x(1, i + 4);
      boolean open =
          s.getBoolean("done")
              || heldGate(s, now, i)
              || Math.abs(p.getX() - x) < 3 && Math.abs(p.getZ() - 236) < 1.3;
      for (int dx = -2; dx <= 2; dx++)
        for (int y = 97; y <= 100; y++) {
          pos.set(x + dx, y, 236);
          var state =
              open ? Blocks.AIR.defaultBlockState() : Blocks.RED_STAINED_GLASS.defaultBlockState();
          if (!p.level().getBlockState(pos).equals(state)) p.serverLevel().setBlock(pos, state, 18);
        }
    }
  }

  public static void tick(ServerPlayer p) {
    var s = NetRuntime.data(p);
    long n = p.level().getGameTime();
    if (s.getInt("kind") == 0) {
      long start = s.getLong("demoStart");
      if (n >= start && n < s.getLong("demoUntil") && (n - start) % 24 == 0) {
        int i = (int) ((n - start) / 24);
        int[] order = s.getIntArray("order");
        if (i < order.length) {
          var v = NetEncounter.node(p, order[i]);
          p.playNotifySound(
              SoundEvents.NOTE_BLOCK_CHIME.value(),
              SoundSource.BLOCKS,
              .7f,
              .65f + order[i] * .14f);
        }
      }
      if (n >= s.getLong("demoUntil")) {
        double z = NetPressure.waveZ(waveClock(s, n), s.getInt("progress"));
        if (Double.isFinite(z)
            && Math.abs(p.getZ() - z) < 1.6
            && p.getY()
                < NetArena.floor(0, (int) (p.getX() - NetEncounter.origin(p)), (int) p.getZ()) + 6
            && n >= s.getLong("waveHitReady")
            && NetEncounter.visible(
                p.level(), p.getEyePosition().add(0, 0, -6), p.getEyePosition(), p)) {
          s.putLong("waveHitReady", n + 35);
          NetRuntime.damage(p, 22);
          NetEncounter.say(
              p,
              "The archive is coming apart.",
              "CORRUPTION HIT // Shelter behind nearby cover or Anchor a memory to hold the wave.");
        }
      }
    } else {
      if (n % 2 == 0) gates(p);
      long delta = Math.clamp(n - s.getLong("deliveryClock"), 0, 20);
      s.putLong("deliveryClock", n);
      if (s.getBoolean("carrying"))
        spend(p, delta * NetPressure.drainRate(s.getInt("progress")) / 20f);
    }
  }

  private static void spend(ServerPlayer p, float amount) {
    if (amount <= 0) return;
    var s = NetRuntime.data(p);
    float value = Math.max(0, s.getFloat("integrity") - amount);
    s.putFloat("integrity", value);
    if (value <= 0) NetRuntime.fail(p, "DELIVERY LOST // INTEGRITY EXHAUSTED");
  }

  public static void openExitGates(ServerPlayer p) {
    if (NetRuntime.data(p).getInt("kind") == 1) gates(p);
  }

  private NetTrials() {}
}
