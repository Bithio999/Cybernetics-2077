package dev.cybernetics2077.client.monowire;

import dev.cybernetics2077.combat.MonowireRules;
import org.joml.Vector3f;

/** One anchored filament: sag at rest, broad travelling bight and damped recoil under tension. */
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
    float stroke = MonowireMotion.stroke(age, combo);
    float tension =
        charge > 0
            ? charge
            : combo == 3 && age >= 0 && age < MonowireRules.impact(3)
                ? 1 - MonowireRules.smooth(age / MonowireRules.impact(3))
                : 0;
    float loop = (float) Math.sin(Math.PI * t), centre = (float) Math.sin(Math.PI * t * 2);
    float active = MonowireRules.smooth(stroke);
    float side = combo == 1 ? -1 : 1;
    float sweep =
        side
            * (float)
                Math.cos(
                    Math.PI * Math.clamp(age / Math.max(1, MonowireRules.impact(combo)), 0, 1));
    float forward = .12f + active * reach;
    float x = a.x + (b.x - a.x) * t + loop * sweep * active * (combo == 3 ? .5f : 2.25f);
    float y =
        a.y
            + (b.y - a.y) * t
            - loop * (.14f - .11f * tension)
            + loop * active * (combo == 3 ? 1.35f : .20f * centre);
    float z = a.z + (b.z - a.z) * t - loop * forward;
    float ripple =
        active * .035f * (float) Math.sin(t * 22 - age * 1.4f)
            + .006f * (float) Math.sin(clock * .08f + t * 6);
    y += loop * ripple;
    return new Vector3f(x, y, z);
  }

  private WireCurve() {}
}
