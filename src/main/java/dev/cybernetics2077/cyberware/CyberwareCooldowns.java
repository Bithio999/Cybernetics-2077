package dev.cybernetics2077.cyberware;

import static dev.cybernetics2077.cyberware.Augment.*;

import dev.cybernetics2077.temporal.Sandevistan;
import java.util.*;
import java.util.function.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** Actual timer storage shared by Quantum Tuner and kill-based cooldown recovery. */
public final class CyberwareCooldowns {
  public record Entry(String id, long ready, LongConsumer set) {}

  public static List<Entry> pending(LivingEntity e, boolean includeRunning) {
    var entries = new ArrayList<Entry>();
    var s = AugmentRuntime.state(e);
    var x = ExpansionRuntime.extra(e);
    long n = e.level().getGameTime();
    boolean player = e instanceof ServerPlayer;
    BiConsumer<String, Augment> extra =
        (key, kind) -> {
          if (AugmentRuntime.tier(e, kind) > 0 && x.getLong(key) > n)
            entries.add(new Entry(key, x.getLong(key), v -> x.putLong(key, v)));
        };
    if (AugmentRuntime.tier(e, SECOND_HEART) > 0) {
      if (player) add(entries, "heartReady", s.heartReady, n, v -> s.heartReady = v);
      else extra.accept("heartReady", SECOND_HEART);
    }
    if (AugmentRuntime.berserkTier(e) > 0
        && (includeRunning || (player ? s.berserkEnd : x.getLong("berserkEnd")) <= n)) {
      if (player) add(entries, "berserkReady", s.berserkReady, n, v -> s.berserkReady = v);
      else
        add(
            entries,
            "berserkReady",
            x.getLong("berserkReady"),
            n,
            v -> x.putLong("berserkReady", v));
    }
    if (AugmentRuntime.tier(e, OPTICAL_CAMO) > 0
        && (includeRunning || (player ? s.camoEnd : x.getLong("camoEnd")) <= n)) {
      if (player) add(entries, "camoReady", s.camoReady, n, v -> s.camoReady = v);
      else extra.accept("camoReady", OPTICAL_CAMO);
    }
    if (AugmentRuntime.tier(e, SELF_ICE) > 0)
      add(entries, "iceReady", s.iceReady, n, v -> s.iceReady = v);
    if (AugmentRuntime.tier(e, BLOOD_PUMP) > 0
        && (includeRunning || (player ? s.pumpCharges : x.getInt("pumpCharges")) == 0)) {
      if (player) add(entries, "pumpNext", s.pumpNext, n, v -> s.pumpNext = v);
      else extra.accept("pumpNext", BLOOD_PUMP);
    }
    if (AugmentRuntime.tier(e, ADRENALINE_CONVERTER) > 0
        && (includeRunning || (player ? s.adrenalineEnd : x.getLong("adrenalineEnd")) <= n)) {
      if (player) add(entries, "adrenalineReady", s.adrenalineReady, n, v -> s.adrenalineReady = v);
      else extra.accept("adrenalineReady", ADRENALINE_CONVERTER);
    }
    if (AugmentRuntime.tier(e, MICROGENERATOR) > 0) {
      if (player) add(entries, "microReady", s.microReady, n, v -> s.microReady = v);
      else extra.accept("microReady", MICROGENERATOR);
    }
    if (includeRunning || x.getLong("reflexEnd") <= n) {
      if (AugmentRuntime.tier(e, REVULSOR) > 0) extra.accept("reflexReady", REVULSOR);
      else extra.accept("reflexReady", REFLEX_TUNER);
    }
    if (includeRunning || x.getLong("synapticEnd") <= n)
      extra.accept("synapticReady", SYNAPTIC_ACCELERATOR);
    if (includeRunning || x.getLong("kerenzikovEnd") <= n)
      extra.accept("kerenzikovReady", KERENZIKOV);
    if (AugmentRuntime.tier(e, RAM_REALLOCATOR) > 0)
      extra.accept("ramManagerReady", RAM_REALLOCATOR);
    else extra.accept("ramManagerReady", CAMILLO_RAM_MANAGER);
    if (includeRunning || x.getLong("disguiseEnd") <= n)
      extra.accept("faceplateReady", BEHAVIORAL_FACEPLATE);
    if (includeRunning || x.getLong("adrenoEnd") <= n) extra.accept("adrenoReady", ADRENO_TRIGGER);
    if (Sandevistan.tier(e) > 0 && !Sandevistan.active(e)) {
      // Charge may already be partially restored. Refund a fraction of the remaining time.
      double period = Sandevistan.rechargeTicks(e, s);
      long ready =
          n
              + (long)
                  Math.ceil(
                      Math.max(0, (1 - s.sandyCharge) * period - Math.max(0, n - s.sandyClock)));
      add(entries, "sandyBattery", ready, n, v -> s.sandyClock -= ready - v);
    }
    if (e instanceof ServerPlayer p) {
      var kind = dev.cybernetics2077.forbidden.ForbiddenRuntime.installed(p);
      var f = dev.cybernetics2077.forbidden.ForbiddenRuntime.state(p);
      String key =
          kind == dev.cybernetics2077.forbidden.ForbiddenKind.PALINODE ? "palReady" : "preyReady";
      if (kind != null && kind != dev.cybernetics2077.forbidden.ForbiddenKind.MERCATOR)
        add(entries, key, f.getLong(key), n, v -> f.putLong(key, v));
    }
    return entries;
  }

  private static void add(List<Entry> entries, String id, long ready, long now, LongConsumer set) {
    if (ready > now) entries.add(new Entry(id, ready, set));
  }

  public static void reduce(LivingEntity e, double fraction) {
    fraction = Math.clamp(fraction, 0, 1);
    if (fraction <= 0) return;
    long n = e.level().getGameTime();
    for (var entry : pending(e, true))
      entry.set.accept(n + (long) ((entry.ready - n) * (1 - fraction)));
  }

  private CyberwareCooldowns() {}
}
