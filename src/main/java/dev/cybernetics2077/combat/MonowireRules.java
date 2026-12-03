package dev.cybernetics2077.combat;

/** Gameplay and choreography share the same bounded sweep and contact timing. */
public final class MonowireRules {
  public static final int DEPLOY = 48,
      LIGHT = 14,
      HEAVY = 24,
      CHARGE = 12,
      PAYLOAD_COOLDOWN = 80,
      MAX_TARGETS = 8;

  public static int impact(int combo) {
    return combo == 3 ? 8 : 5;
  }

  public static float damage(int tier, int combo) {
    return (3 + 2 * tier) * (combo == 3 ? 2 : combo == 2 ? 1.25f : 1);
  }

  public static double reach(int combo) {
    return combo == 3 ? 8 : 6.5;
  }

  public static boolean inSweep(double forward, double lateral, double vertical, int combo) {
    double r = reach(combo);
    return forward >= -.2
        && forward * forward + lateral * lateral + vertical * vertical <= r * r
        && Math.abs(vertical) <= 2.25
        && Math.abs(lateral) <= Math.max(.65, forward * (combo == 3 ? .6 : 1.45));
  }

  public static float smooth(float t) {
    t = Math.clamp(t, 0, 1);
    return t * t * (3 - 2 * t);
  }

  private MonowireRules() {}
}
