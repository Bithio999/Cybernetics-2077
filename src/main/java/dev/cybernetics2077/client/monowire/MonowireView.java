package dev.cybernetics2077.client.monowire;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Keep finite shoulder ends outside the lens using a rigid camera-space translation. */
public final class MonowireView {
  public static Matrix4f frame(Matrix4fc source, float ready) {
    var frame = new Matrix4f(source);
    float tangent = (float) Math.tan(Math.toRadians(70) / 2), cap = -.125f;
    float boundary =
        (frame.m11() - tangent * frame.m12()) * cap
            + frame.m31()
            - tangent * frame.m32()
            + .08f
            + Math.abs(frame.m01() - tangent * frame.m02()) * .145f
            + Math.abs(frame.m21() - tangent * frame.m22()) * .145f;
    // Move the complete chain, including the spool and wire port. Never shear or lengthen skin.
    return frame.m31(
        frame.m31()
            - Math.max(0, boundary) * dev.cybernetics2077.combat.MonowireRules.smooth(ready));
  }

  private MonowireView() {}
}
