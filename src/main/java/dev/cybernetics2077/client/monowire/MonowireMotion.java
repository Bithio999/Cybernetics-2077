package dev.cybernetics2077.client.monowire;

import dev.cybernetics2077.client.mantis.MantisMotion;
import dev.cybernetics2077.combat.MonowireRules;

/** Fluid anticipation, a fast cutting interval, then a longer elastic recovery. */
public final class MonowireMotion {
  public static float stroke(float age, int combo) {
    float impact = MonowireRules.impact(combo);
    float duration = combo == 3 ? MonowireRules.HEAVY : MonowireRules.LIGHT;
    if (age < 0 || age >= duration) return 0;
    return age <= impact
        ? MonowireRules.smooth(age / impact)
        : 1 - MonowireRules.smooth((age - impact) / (duration - impact));
  }

  public static MantisMotion.Pose arm(
      boolean left, float deploy, float age, int combo, float charging, float clock) {
    float side = left ? -1 : 1, ready = MonowireRules.smooth(deploy);
    float hit = stroke(age, combo), idle = (float) Math.sin(clock * .065f);
    float charge =
        charging > 0
            ? charging
            : combo == 3 && age >= 0 && age < MonowireRules.impact(3)
                ? 1 - MonowireRules.smooth(age / MonowireRules.impact(3))
                : 0;
    float draw = (float) Math.sin(Math.PI * deploy) * .55f;
    float crossing = combo == 0 ? 1 : combo == 1 ? -1 : side;
    float x = -side * .07f - crossing * hit * .23f;
    float y = .045f + idle * .006f + hit * (combo == 3 ? .04f : .10f) + .22f * charge + draw * .25f;
    float z = -.04f - hit * .18f;
    float pitch = -36 + hit * (combo == 3 ? 22 : -22) - 26 * charge - draw * 25;
    float yaw = side * -6 + crossing * hit * 26;
    float roll = side * (14 + charge * 12) + crossing * hit * (combo == 3 ? 12 : 38);
    return new MantisMotion.Pose(
        ready,
        0,
        x * ready,
        y * ready,
        z * ready,
        pitch * ready,
        yaw * ready,
        roll * ready,
        hit,
        (-14 + hit * (combo == 3 ? 12 : -8) - charge * 12) * ready,
        0,
        ready,
        side * 155 * ready,
        0,
        0);
  }

  private MonowireMotion() {}
}
