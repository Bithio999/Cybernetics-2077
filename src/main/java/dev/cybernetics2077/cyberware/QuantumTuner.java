package dev.cybernetics2077.cyberware;

import java.util.function.*;
import net.minecraft.world.entity.*;

/** One persisted fifty-second discharge; recharge can service an already-running cooldown. */
public final class QuantumTuner {
  private static boolean equipped(LivingEntity e) {
    return AugmentRuntime.tier(e, Augment.QUANTUM_TUNER) > 0;
  }

  private static void initialize(LivingEntity e) {
    var x = ExpansionRuntime.extra(e);
    if (!x.getBoolean("quantumInitialized")) {
      x.putBoolean("quantumInitialized", true);
      x.putBoolean("quantumAvailable", true);
    }
    if (!x.contains("quantumSpentAt")) x.putLong("quantumSpentAt", x.getLong("lastCombat"));
  }

  public static long spend(LivingEntity e, long ready) {
    if (!equipped(e)) return ready;
    initialize(e);
    var x = ExpansionRuntime.extra(e);
    long n = e.level().getGameTime();
    if (!x.getBoolean("quantumAvailable") || ready <= n) return ready;
    x.putBoolean("quantumAvailable", false);
    x.putLong("quantumSpentAt", n);
    return Math.max(n, ready - 1000);
  }

  public static void tick(LivingEntity e) {
    if (!equipped(e)) return;
    initialize(e);
    var x = ExpansionRuntime.extra(e);
    long n = e.level().getGameTime();
    boolean threat =
        e instanceof Mob m && m.getTarget() != null
            || !e.level()
                .getEntitiesOfClass(
                    Mob.class, e.getBoundingBox().inflate(24), m -> m.getTarget() == e)
                .isEmpty();
    long last = Math.max(x.getLong("lastAttack"), x.getLong("lastDamage"));
    if (threat) last = n;
    x.putLong("quantumLastThreat", Math.max(x.getLong("quantumLastThreat"), last));
    if (!x.getBoolean("quantumAvailable")
        && n - Math.max(x.getLong("quantumSpentAt"), x.getLong("quantumLastThreat")) >= 1200)
      x.putBoolean("quantumAvailable", true);
    if (!x.getBoolean("quantumAvailable")) return;
    var s = AugmentRuntime.state(e);
    long longest = n;
    LongConsumer apply = null;
    if (AugmentRuntime.tier(e, Augment.SECOND_HEART) > 0 && s.heartReady > longest) {
      longest = s.heartReady;
      apply = v -> s.heartReady = v;
    }
    if (AugmentRuntime.berserkTier(e) > 0 && s.berserkEnd <= n && s.berserkReady > longest) {
      longest = s.berserkReady;
      apply = v -> s.berserkReady = v;
    }
    if (AugmentRuntime.tier(e, Augment.OPTICAL_CAMO) > 0
        && s.camoEnd <= n
        && s.camoReady > longest) {
      longest = s.camoReady;
      apply = v -> s.camoReady = v;
    }
    if (AugmentRuntime.tier(e, Augment.SELF_ICE) > 0 && s.iceReady > longest) {
      longest = s.iceReady;
      apply = v -> s.iceReady = v;
    }
    if (AugmentRuntime.tier(e, Augment.BLOOD_PUMP) > 0
        && s.pumpCharges == 0
        && s.pumpNext > longest) {
      longest = s.pumpNext;
      apply = v -> s.pumpNext = v;
    }
    String[] keys = {
      "heartReady",
      "monitorReady",
      "reflexReady",
      "synapticReady",
      "kerenzikovReady",
      "camilloReady",
      "reallocatorReady",
      "faceplateReady",
      "adrenalineReady",
      "microReady",
      "adrenoReady",
      "berserkReady",
      "camoReady",
      "pumpNext"
    };
    Augment[] kinds = {
      Augment.SECOND_HEART,
      Augment.BIOMONITOR,
      Augment.REFLEX_TUNER,
      Augment.SYNAPTIC_ACCELERATOR,
      Augment.KERENZIKOV,
      Augment.CAMILLO_RAM_MANAGER,
      Augment.RAM_REALLOCATOR,
      Augment.BEHAVIORAL_FACEPLATE,
      Augment.ADRENALINE_CONVERTER,
      Augment.MICROGENERATOR,
      Augment.ADRENO_TRIGGER,
      Augment.BIODYNE_BERSERK,
      Augment.OPTICAL_CAMO,
      Augment.BLOOD_PUMP
    };
    for (int i = 0; i < keys.length; i++)
      if ((AugmentRuntime.tier(e, kinds[i]) > 0
              || keys[i].equals("berserkReady") && AugmentRuntime.berserkTier(e) > 0
              || keys[i].equals("reflexReady") && AugmentRuntime.tier(e, Augment.REVULSOR) > 0)
          && x.getLong(keys[i]) > longest
          && (!keys[i].endsWith("Ready") || x.getLong(keys[i].replace("Ready", "End")) <= n)
          && (!keys[i].equals("faceplateReady") || x.getLong("disguiseEnd") <= n)
          && (!keys[i].equals("pumpNext") || x.getInt("pumpCharges") == 0)) {
        String key = keys[i];
        longest = x.getLong(key);
        apply = v -> x.putLong(key, v);
      }
    if (dev.cybernetics2077.temporal.Sandevistan.tier(e) > 0
        && !dev.cybernetics2077.temporal.Sandevistan.active(e)) {
      long sandy =
          s.sandyClock + (long) dev.cybernetics2077.temporal.Sandevistan.rechargeTicks(e, s);
      if (s.sandyCharge < 1 && sandy > longest) {
        longest = sandy;
        apply = v -> s.sandyClock -= sandy - v;
      }
    }
    if (apply != null) apply.accept(spend(e, longest));
  }

  private QuantumTuner() {}
}
