package dev.cybernetics2077.client.monowire;

import dev.cybernetics2077.client.mantis.MantisMotion;
import dev.cybernetics2077.combat.MonowireRules;

/** Fitted to the supplied draw/grip/pull/settle and alternating whip footage. */
public final class MonowireMotion {
  private static final float[] DRAW_TIME = {0, .18f, .36f, .59f, .77f, 1};
  // Camera offsets, shoulder pitch/yaw/roll, elbow and forearm roll relative to ready.
  private static final float[][] LEFT_DRAW = {
    {0, -.30f, .05f, 0, 0, 0, 0, 0}, {-.04f, .27f, .10f, 20, -12, -20, -27, 78},
    {-.04f, .25f, .08f, 22, -8, -18, -25, 78}, {-.08f, .22f, .04f, 14, -12, -16, -20, 65},
    {.20f, .13f, .10f, 12, 20, -10, -26, 20}, {0, 0, 0, 0, 0, 0, 0, 0}
  };
  private static final float[][] RIGHT_DRAW = {
    {0, -.25f, .10f, 0, 0, 0, 0, 0}, {.06f, -.25f, .05f, 5, 5, 0, 0, 0},
    {-.49f, .25f, .12f, 24, -40, 42, -26, 20}, {.11f, .25f, -.02f, 8, 25, -18, -18, -10},
    {-.24f, .13f, .10f, 12, -24, 14, -26, -20}, {0, 0, 0, 0, 0, 0, 0, 0}
  };
  private static final float[] CUT_TIME = {0, .16f, .36f, .57f, .79f, 1};
  private static final float[][] LEAD = {
    {0, 0, 0, 0, 0, 0, 0, 0}, {.10f, -.06f, .08f, 18, 28, -28, -22, -15},
    {-.30f, .20f, -.11f, -14, -40, 62, 18, 20}, {-.43f, .04f, -.02f, 18, -65, 85, 26, 27},
    {-.13f, -.09f, .06f, 22, -16, 28, 5, 8}, {0, 0, 0, 0, 0, 0, 0, 0}
  };
  private static final float[][] GUARD = {
    {0, 0, 0, 0, 0, 0, 0, 0}, {-.04f, .025f, .02f, -6, -12, 12, 5, 0},
    {.06f, -.04f, .05f, 8, 10, -14, -8, -5}, {.10f, -.06f, .04f, 10, 17, -16, -10, -4},
    {.03f, .01f, 0, 0, 4, -4, -3, 0}, {0, 0, 0, 0, 0, 0, 0, 0}
  };
  private static final float[][] HEAVY = {
    {0, 0, 0, 0, 0, 0, 0, 0}, {.06f, .12f, .10f, 28, 10, -14, -28, -8},
    {-.09f, -.16f, -.20f, -38, -12, 36, 12, 15}, {-.18f, -.23f, -.10f, -16, -25, 42, 20, 18},
    {-.08f, -.10f, .03f, 15, -8, 12, 3, 5}, {0, 0, 0, 0, 0, 0, 0, 0}
  };

  static float value(float[] times, float[][] keys, int col, float t) {
    if (t <= times[0]) return keys[0][col];
    if (t >= times[times.length - 1]) return keys[keys.length - 1][col];
    int i = 0;
    while (times[i + 1] < t) i++;
    float dt = times[i + 1] - times[i], u = (t - times[i]) / dt;
    float m0 = i == 0 ? 0 : (keys[i + 1][col] - keys[i - 1][col]) / (times[i + 1] - times[i - 1]);
    float m1 =
        i + 2 == times.length ? 0 : (keys[i + 2][col] - keys[i][col]) / (times[i + 2] - times[i]);
    return (2 * u * u * u - 3 * u * u + 1) * keys[i][col]
        + (u * u * u - 2 * u * u + u) * dt * m0
        + (-2 * u * u * u + 3 * u * u) * keys[i + 1][col]
        + (u * u * u - u * u) * dt * m1;
  }

  public static float wireReady(float deploy) {
    return MonowireRules.smooth((deploy - .37f) / .19f);
  }

  public static float stroke(float age, int combo) {
    float duration = combo == 3 ? MonowireRules.HEAVY : MonowireRules.LIGHT,
        impact = MonowireRules.impact(combo);
    return age < 0 || age >= duration
        ? 0
        : age < impact
            ? MonowireRules.smooth(age / impact)
            : 1 - MonowireRules.smooth((age - impact) / (duration - impact));
  }

  public static MantisMotion.Pose arm(
      boolean left, float deploy, float age, int combo, float charging, float clock) {
    float side = left ? -1 : 1;
    float ready = MonowireRules.smooth((deploy - (left ? 0 : .10f)) / (left ? .22f : .28f));
    float t = Math.clamp(age / (combo == 3 ? MonowireRules.HEAVY : MonowireRules.LIGHT), 0, 1);
    boolean active = age >= 0 && t < 1, lead = combo == 1 ? left : !left;
    float[][] cut = combo == 3 ? HEAVY : lead ? LEAD : GUARD;
    float charge =
        charging > 0
            ? charging
            : combo == 3 && age >= 0 ? 1 - MonowireRules.smooth(age / MonowireRules.impact(3)) : 0;
    float mirror = combo == 3 ? side : combo == 1 ? -1 : 1;
    float x =
        value(DRAW_TIME, left ? LEFT_DRAW : RIGHT_DRAW, 0, deploy)
            + (active ? value(CUT_TIME, cut, 0, t) * mirror : 0)
            - side * .10f * charge;
    float y =
        value(DRAW_TIME, left ? LEFT_DRAW : RIGHT_DRAW, 1, deploy)
            + (active ? value(CUT_TIME, cut, 1, t) : 0)
            + .80f * charge;
    float z =
        value(DRAW_TIME, left ? LEFT_DRAW : RIGHT_DRAW, 2, deploy)
            + (active ? value(CUT_TIME, cut, 2, t) : 0)
            + .16f * charge;
    float pitch =
        value(DRAW_TIME, left ? LEFT_DRAW : RIGHT_DRAW, 3, deploy)
            + (active ? value(CUT_TIME, cut, 3, t) : 0)
            + 42 * charge;
    if (active && combo == 2 && lead) {
      y += stroke(age, combo) * .16f;
      pitch -= stroke(age, combo) * 22;
    }
    float yaw =
        value(DRAW_TIME, left ? LEFT_DRAW : RIGHT_DRAW, 4, deploy)
            + (active ? value(CUT_TIME, cut, 4, t) * mirror : 0);
    float roll =
        value(DRAW_TIME, left ? LEFT_DRAW : RIGHT_DRAW, 5, deploy)
            + (active ? value(CUT_TIME, cut, 5, t) * mirror : 0)
            - side * 18 * charge;
    float elbow =
        value(DRAW_TIME, left ? LEFT_DRAW : RIGHT_DRAW, 6, deploy)
            + (active ? value(CUT_TIME, cut, 6, t) : 0)
            - 38 * charge;
    float twist =
        value(DRAW_TIME, left ? LEFT_DRAW : RIGHT_DRAW, 7, deploy)
            + (active ? value(CUT_TIME, cut, 7, t) * mirror : 0)
            - side * 14 * charge;
    return new MantisMotion.Pose(
        deploy,
        0,
        (side * .025f + x) * ready,
        (-.015f + y + (float) Math.sin(clock * .065f) * .004f) * ready,
        z * ready,
        (-30 + pitch) * ready,
        (-side * 7 + yaw) * ready,
        (side * 10 + roll) * ready,
        stroke(age, combo),
        (-18 + elbow) * ready,
        0,
        ready,
        (side * 155 + twist) * ready,
        0,
        0);
  }

  private MonowireMotion() {}
}
