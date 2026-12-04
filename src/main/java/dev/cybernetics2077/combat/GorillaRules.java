package dev.cybernetics2077.combat;

/** Close-range blunt combat; contact timing is shared by server and animation. */
public final class GorillaRules {
  public static final int DEPLOY = 32, LIGHT = 11, HEAVY = 22, CHARGE = 12;
  public static final double REACH = 3.25;

  public static int impact(int combo) {
    return combo == 3 ? 7 : 4;
  }

  public static float damage(int tier, int combo) {
    return (5 + tier * 2) * (combo == 3 ? 2.25f : combo == 2 ? 1.15f : 1);
  }

  public static float effectChance(int tier) {
    return switch (tier) {
      case 2 -> .07f;
      case 3 -> .10f;
      case 4 -> .15f;
      default -> .20f;
    };
  }

  public static float smooth(float t) {
    t = Math.clamp(t, 0, 1);
    return t * t * (3 - 2 * t);
  }

  private GorillaRules() {}
}
