package dev.cybernetics2077.client.gorilla;

import dev.cybernetics2077.client.mantis.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Real shoulder/elbow chain, entering from the side of the lens instead of sliding whole fists. */
public final class GorillaView {
  public static Matrix4f frame(
      boolean left, boolean main, boolean slim, float equip, float swing, MantisMotion.Pose pose) {
    var start = MantisView.vanilla(left, slim, equip, swing);
    if (!main) {
      var p = start.getTranslation(new Vector3f());
      start.setTranslation(p.x + (left ? -1 : 1) * 1.25f, p.y - .85f, p.z);
    }
    return MantisView.blend(start, GorillaArmRig.solve(left, true, pose), pose.ready());
  }

  private GorillaView() {}
}
