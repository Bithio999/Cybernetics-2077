package dev.cybernetics2077.client.gorilla;

import dev.cybernetics2077.client.mantis.MantisMotion;
import dev.cybernetics2077.combat.GorillaRules;
import org.joml.Vector3f;

/** Anticipation, acceleration, contact, follow-through and a separate recovery arc. */
public final class GorillaMotion {
  private static float smooth(float t) {
    return GorillaRules.smooth(t);
  }

  private static float phase(float t, float a, float b) {
    return smooth((t - a) / (b - a));
  }

  /** Shape-preserving Hermite interpolation keeps velocity continuous through contact. */
  private static float curve(float age, float[] time, float[] value) {
    if (age <= 0 || age >= time[time.length - 1]) return 0;
    int i = 0;
    while (i < time.length - 2 && age > time[i + 1]) i++;
    float dt = time[i + 1] - time[i], t = (age - time[i]) / dt, t2 = t * t, t3 = t2 * t;
    return (2 * t3 - 3 * t2 + 1) * value[i]
        + (t3 - 2 * t2 + t) * dt * slope(i, time, value)
        + (-2 * t3 + 3 * t2) * value[i + 1]
        + (t3 - t2) * dt * slope(i + 1, time, value);
  }

  private static float slope(int i, float[] t, float[] v) {
    if (i == 0 || i == t.length - 1) return 0;
    float a = (v[i] - v[i - 1]) / (t[i] - t[i - 1]), b = (v[i + 1] - v[i]) / (t[i + 1] - t[i]);
    return a * b <= 0 ? 0 : 2 * a * b / (a + b);
  }

  private static final float[] LIGHT_TIME = {0, .6f, 1.25f, 4, 4.7f, 9.2f, 11};
  private static final float[] HEAVY_TIME = {0, .8f, 1.6f, 7, 8.1f, 18.8f, 22};
  private static final float[] VALUE = {0, -.04f, 0, 1, 1.035f, .06f, 0};

  public static float strike(float age, int combo) {
    return curve(age, combo == 3 ? HEAVY_TIME : LIGHT_TIME, VALUE);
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
    float side = left ? -1 : 1, ready = smooth(deploy), travel = strike(age, combo);
    boolean lead = combo == 0 || combo == 2 ? !main : main;
    float drive = lead ? travel : 0,
        body = smooth(Math.clamp(travel, 0, 1)),
        charge = windup * (main ? 1 : .12f);
    float recovery =
        age > GorillaRules.impact(combo)
            ? (float)
                Math.sin(Math.PI * phase(age, GorillaRules.impact(combo), combo == 3 ? 22 : 11))
            : 0;
    float arc = (float) Math.sin(Math.PI * Math.clamp(drive, 0, 1));
    float x, y, z;
    if (first) {
      float aim = .07f;
      x =
          side
              * (.28f + (aim - .28f) * drive + (combo == 2 ? .065f : .012f) * arc + .075f * charge);
      y =
          -.26f
              + (.14f + (combo == 3 ? .01f : 0)) * drive
              + .012f * charge
              - .018f * recovery * (lead ? 1 : .2f);
      z = -.75f - .20f * drive + .085f * charge;
      if (!lead) {
        x -= side * .02f * body;
        y += .018f * body;
        z += .015f * body;
      }
      if (block) {
        x = side * .32f;
        y = -.12f;
        z = -.56f;
      }
    } else {
      x = side * (.08f - .20f * drive + (combo == 2 ? .09f : .025f) * arc + .04f * charge);
      y = .10f - .045f * drive + .025f * recovery * (lead ? 1 : 0) - .04f * charge;
      z = -.29f - .15f * drive + .06f * charge;
      if (!lead) {
        y -= .015f * body;
        z += .015f * body;
      }
      if (block) {
        x = side * -.025f;
        y = -.015f;
        z = -.26f;
      }
    }
    if (!block) {
      y +=
          (float) Math.sin(clock * .08f + (left ? .6f : 0))
              * .004f
              * (1 - Math.clamp(travel, 0, 1));
      z += (float) Math.sin(clock * .065f) * .003f * (1 - Math.clamp(travel, 0, 1));
    }
    float draw = 1 - smooth((deploy - .65f) / .35f);
    y += (first ? -.06f : .05f) * draw;
    float shoulder = body * (lead ? 1 : .2f);
    var root = GorillaArmRig.root(left, first, shoulder);
    float bend =
        GorillaArmRig.bend(root, new Vector3f(x, y, z), first ? GorillaArmRig.VIEW_SCALE : 1);
    return new MantisMotion.Pose(
        deploy,
        0,
        x,
        y,
        z,
        (combo == 2 ? 35 : combo == 1 ? 10 : 0) * Math.max(0, drive),
        0,
        0,
        Math.clamp(travel, 0, 1),
        bend * ready,
        charge * ready,
        ready,
        side * (35 + 65 * drive - 15 * charge) * ready,
        lead ? Math.max(0, drive) * ready : 0,
        shoulder);
  }

  private GorillaMotion() {}
}
