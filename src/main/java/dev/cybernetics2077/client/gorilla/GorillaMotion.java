package dev.cybernetics2077.client.gorilla;

import dev.cybernetics2077.client.mantis.MantisMotion;
import dev.cybernetics2077.combat.GorillaRules;

/** Boxing guard, knuckle flex, alternating jabs/cross/hook and a committed heavy cross. */
public final class GorillaMotion {
  private static float smooth(float t) {
    return GorillaRules.smooth(t);
  }

  private static float phase(float t, float a, float b) {
    return smooth((t - a) / (b - a));
  }

  public static float strike(float age, int combo) {
    if (age < 0) return 0;
    float end = combo == 3 ? GorillaRules.HEAVY : GorillaRules.LIGHT,
        hit = GorillaRules.impact(combo);
    return age < hit ? smooth(age / hit) : 1 - smooth((age - hit) / (end - hit));
  }

  public static float grip(float deploy) {
    return Math.clamp(
        .12f
            + .88f * phase(deploy, .18f, .6f)
            - .28f * (phase(deploy, .61f, .72f) - phase(deploy, .76f, .92f)),
        0,
        1);
  }

  public static MantisMotion.Pose arm(
      boolean left,
      boolean main,
      boolean first,
      float deploy,
      float age,
      int combo,
      float windup,
      boolean block,
      float clock) {
    float side = left ? -1 : 1, ready = smooth(deploy), hit = strike(age, combo);
    boolean attacking = age >= 0 && age < (combo == 3 ? GorillaRules.HEAVY : GorillaRules.LIGHT);
    boolean lead = combo == 0 || combo == 2 ? !main : main;
    float moving = attacking && lead ? hit : 0;
    float guard = block ? 1 : 0, charge = windup * (main ? 1 : .15f);
    // The other fist stays in guard; both hands never swing as a rigid pair.
    float x = side * (.035f - .035f * charge) - side * .17f * moving;
    float y = .04f + .10f * charge + .17f * moving + .13f * guard;
    float z = .045f + .04f * charge - (combo == 3 ? .30f : .24f) * moving + .04f * guard;
    float pitch = (first ? -23 : -10) - 16 * charge - 10 * moving - 12 * guard;
    float yaw = -side * 6 - side * 6 * charge - side * (combo == 2 ? 28 : 10) * moving;
    float roll =
        side * 7 - side * 6 * charge + side * (combo == 2 ? 22 : 8) * moving - side * 13 * guard;
    float elbow = -48 - 14 * charge + 12 * moving - 9 * guard;
    if (!block) {
      y += (float) Math.sin(clock * .08f + (left ? .6f : 0)) * .006f * (1 - hit);
      z += (float) Math.sin(clock * .065f) * .004f * (1 - hit);
    }
    // Draw: relaxed hands rise, open briefly, then squeeze their reinforced knuckles.
    float draw = 1 - smooth((deploy - .65f) / .35f);
    y += .08f * draw;
    roll += side * 12 * draw;
    return new MantisMotion.Pose(
        deploy,
        0,
        x * ready,
        y * ready,
        z * ready,
        pitch * ready,
        yaw * ready,
        roll * ready,
        hit,
        elbow * ready,
        charge * ready,
        ready,
        side * 105 * ready,
        moving * ready,
        0);
  }

  private GorillaMotion() {}
}
