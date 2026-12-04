package dev.cybernetics2077.client.gorilla;

import org.joml.Matrix4f;

/** Rigid serial finger joints shared by the exported Blender pivots and runtime. */
public final class GorillaRig {
  public static final float FINGER_Z = .06f;

  public static Matrix4f finger(int finger, int joint, float grip) {
    float x = -.084f + finger * .056f;
    var m = new Matrix4f().translate(x, .493f, FINGER_Z).rotateX((float) Math.toRadians(65 * grip));
    if (joint > 0) m.translate(0, .064f, 0).rotateX((float) Math.toRadians(88 * grip));
    if (joint > 1) m.translate(0, .052f, 0).rotateX((float) Math.toRadians(53 * grip));
    return m.translate(-x, -(.493f + (joint > 0 ? .064f : 0) + (joint > 1 ? .052f : 0)), -FINGER_Z);
  }

  private GorillaRig() {}
}
