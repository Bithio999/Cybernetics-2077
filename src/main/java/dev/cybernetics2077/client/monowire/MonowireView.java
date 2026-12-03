package dev.cybernetics2077.client.monowire;

import dev.cybernetics2077.client.mantis.MantisRig;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/** Keep the shoulder below the lens without dragging the animated wrists down with it. */
public final class MonowireView {
  public static Matrix4f upperWarp(Matrix4fc frame) {
    float tangent = (float) Math.tan(Math.toRadians(70) / 2), cap = -.125f;
    float boundary =
        (frame.m11() - tangent * frame.m12()) * cap
            + frame.m31()
            - tangent * frame.m32()
            + .08f
            + Math.abs(frame.m01() - tangent * frame.m02()) * .145f
            + Math.abs(frame.m21() - tangent * frame.m22()) * .145f;
    float drop = Math.max(0, boundary);
    if (drop <= 0) return new Matrix4f();
    // An affine upper-arm bridge leaves the elbow seam, lower arm, hand and skin UVs intact.
    var offset = new Matrix4f(frame).invert().transformDirection(new Vector3f(0, -drop, 0));
    float span = MantisRig.ELBOW_Y - cap;
    return new Matrix4f()
        .m10(-offset.x / span)
        .m11(1 - offset.y / span)
        .m12(-offset.z / span)
        .m30(offset.x * MantisRig.ELBOW_Y / span)
        .m31(offset.y * MantisRig.ELBOW_Y / span)
        .m32(offset.z * MantisRig.ELBOW_Y / span);
  }

  private MonowireView() {}
}
