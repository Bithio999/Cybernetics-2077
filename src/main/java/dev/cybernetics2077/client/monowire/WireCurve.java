package dev.cybernetics2077.client.monowire;

import dev.cybernetics2077.combat.MonowireRules;
import org.joml.Vector3f;

/** Paid-out guide path; the rendered filament follows this through an inertial solver. */
public final class WireCurve {
  public static Vector3f point(
      float t,
      Vector3f a,
      Vector3f b,
      float age,
      int combo,
      float charge,
      float clock,
      float reach) {
    float loop = (float) Math.sin(Math.PI * t), cross = (float) Math.sin(Math.PI * 2 * t);
    float delayed = age - .75f * loop;
    float stroke = MonowireMotion.stroke(delayed, combo);
    float phase = MonowireRules.smooth((delayed - 1.3f) / (MonowireRules.impact(combo) + 3));
    float angle = (float) Math.toRadians(105 - 210 * phase), sign = combo == 1 ? -1 : 1;
    float distance = stroke * reach;
    float lateral =
        combo == 3 ? cross * distance * .12f : sign * (float) Math.sin(angle) * distance * .83f;
    float vertical =
        combo == 3
            ? (float) Math.sin(angle) * distance * .85f
            : combo == 2
                ? -sign * (float) Math.sin(angle) * distance * .4f
                : cross * distance * .08f;
    float forward = .035f + (float) Math.cos(angle) * distance;
    return new Vector3f(a)
        .lerp(b, t)
        .add(
            loop * lateral,
            loop
                * (vertical
                    - .028f * (1 - charge)
                    + .003f * (float) Math.sin(clock * .07f + t * 5)),
            -loop * forward + cross * stroke * .10f);
  }

  private WireCurve() {}
}
