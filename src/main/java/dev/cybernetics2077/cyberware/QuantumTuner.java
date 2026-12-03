package dev.cybernetics2077.cyberware;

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
    long last = ExpansionRuntime.lastActivity(e);
    if (threat) last = n;
    x.putLong("quantumLastThreat", Math.max(x.getLong("quantumLastThreat"), last));
    if (!x.getBoolean("quantumAvailable")
        && n - Math.max(x.getLong("quantumSpentAt"), x.getLong("quantumLastThreat")) >= 1200)
      x.putBoolean("quantumAvailable", true);
    if (!x.getBoolean("quantumAvailable")) return;
    CyberwareCooldowns.pending(e, false).stream()
        .max(java.util.Comparator.comparingLong(CyberwareCooldowns.Entry::ready))
        .ifPresent(entry -> entry.set().accept(spend(e, entry.ready())));
  }

  private QuantumTuner() {}
}
