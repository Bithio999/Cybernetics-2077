package dev.cybernetics2077.client.gorilla;

import dev.cybernetics2077.client.mantis.*;
import dev.cybernetics2077.client.monowire.MonowireView;
import org.joml.Matrix4f;

/** Close boxing lens with a rigid shoulder guard; the native arm dimensions never change. */
public final class GorillaView {
  public static Matrix4f frame(
      boolean left, boolean main, boolean slim, float equip, float swing, MantisMotion.Pose pose) {
    var f = MantisView.filamentFrame(left, main, slim, equip, swing, pose);
    f.m32(f.m32() + .12f * pose.ready() + .14f * pose.tip());
    return MonowireView.frame(f, pose.ready());
  }

  private GorillaView() {}
}
