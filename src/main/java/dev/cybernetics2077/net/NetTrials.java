package dev.cybernetics2077.net;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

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
    s.remove("waveWarningPlayed");
    s.remove("waveSurgePlayed");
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
        if (index < 4 || index >= NetEncounter.count(p)) {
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
          NetRuntime.repair(p, 15);
          NetEncounter.advance(p);
        } else {
          NetRuntime.damage(p, 18);
          NetEncounter.say(
              p, "Read the label.", "WRONG TERMINAL // Packet retained. Match its symbol.");
        }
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
    if (index >= 4) {
      long now = p.level().getGameTime();
      int remaining =
          NetPressure.gateTicks(
              now,
              s.getLong("encounterStart"),
              s.getInt("progress"),
              index - 4,
              s.getInt("anchorNode"),
              s.getLong("anchorUntil"));
      boolean open = remaining > 0;
      int ticks = Math.abs(remaining);
      return "GATE "
          + ((index - 4) / 3 + 1)
          + "."
          + NetEncounter.letter((index - 4) % 3)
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
    for (int i = 0; i < 9; i++) {
      int z = NetPressure.gateZ(i);
      int x = s.getInt("arenaX") + NetArena.x(1, i + 4);
      boolean open =
          s.getBoolean("done")
              || i / 3 >= NetPressure.gateRows(s.getInt("progress"))
              || heldGate(s, now, i)
              || Math.abs(p.getX() - x) < 3 && Math.abs(p.getZ() - z) < 1.3;
      for (int dx = -2; dx <= 2; dx++)
        for (int y = 97; y <= 100; y++) {
          pos.set(x + dx, y, z);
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
          NetSound.PALINODE_MEMORY.play(p, .59f, NetSound.memoryPitch(order[i]));
        }
      }
      if (n >= s.getLong("demoUntil")) {
        int round = s.getInt("progress");
        double clock = waveClock(s, n);
        long sweep = 1 + (long) clock / NetPressure.wavePeriod(round);
        double z = NetPressure.waveZ(clock, round);
        if (NetPressure.wavePhase(clock, round) == 0 && s.getLong("waveWarningPlayed") != sweep) {
          NetSound.PALINODE_WARNING.play(p, .42f, 1);
          s.putLong("waveWarningPlayed", sweep);
        }
        if (Double.isFinite(z)
            && n >= s.getLong("anchorUntil")
            && p.getZ() - z <= 7
            && p.getZ() >= z - 1.6
            && s.getLong("waveSurgePlayed") != sweep) {
          NetSound.PALINODE_SURGE.play(
              p, NetEncounter.waveBlocked(p.level(), p.getEyePosition(), p) ? .18f : .47f, 1);
          s.putLong("waveSurgePlayed", sweep);
        }
        if (Double.isFinite(z)
            && Math.abs(p.getZ() - z) < 1.6
            && p.getY()
                < NetArena.floor(0, (int) (p.getX() - NetEncounter.origin(p)), (int) p.getZ()) + 6
            && n >= s.getLong("waveHitReady")
            && !NetEncounter.waveBlocked(p.level(), p.getEyePosition(), p)) {
          s.putLong("waveHitReady", n + 35);
          NetSound.PALINODE_HIT.play(p, .54f, 1);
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
        spend(
            p,
            delta * NetPressure.drainRate(s.getInt("progress")) / 20f,
            "DELIVERY LOST // INTEGRITY EXHAUSTED");
    }
  }

  public static void spend(ServerPlayer p, float amount, String failure) {
    if (amount <= 0) return;
    var s = NetRuntime.data(p);
    float value = Math.max(0, s.getFloat("integrity") - amount);
    s.putFloat("integrity", value);
    if (value <= 0) NetRuntime.fail(p, failure);
  }

  public static void openExitGates(ServerPlayer p) {
    if (NetRuntime.data(p).getInt("kind") == 1) gates(p);
  }

  private NetTrials() {}
}
