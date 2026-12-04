package dev.cybernetics2077.client.gorilla;

import dev.cybernetics2077.client.mantis.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Two rigid bones: shoulder to elbow and elbow to knuckles. No animated bone scaling. */
public final class GorillaArmRig {
  public static final float ELBOW = .19f, KNUCKLE = .493f, VIEW_SCALE = 1.40f;

  public static Vector3f root(boolean left, boolean first, float body) {
    float side = left ? -1 : 1;
    return first
        ? new Vector3f(side * (.32f - .04f * body), -.62f + .14f * body, -.37f - .05f * body)
        : new Vector3f();
  }

  public static float bend(Vector3f root, Vector3f hand, float scale) {
    float a = ELBOW * scale, b = (KNUCKLE - ELBOW) * scale, d = root.distance(hand);
    return -(float)
        Math.toDegrees(Math.acos(Math.clamp((d * d - a * a - b * b) / (2 * a * b), -1, 1)));
  }

  public static Matrix4f elbow(MantisMotion.Pose pose) {
    return new Matrix4f()
        .translate(0, ELBOW, 0)
        .rotateX((float) Math.toRadians(pose.elbow()))
        .rotateY((float) Math.toRadians(pose.twist()))
        .translate(0, -ELBOW, 0);
  }

  /** Build the upper bone from a hand target and a stable down/out elbow pole. */
  public static Matrix4f solve(boolean left, boolean first, MantisMotion.Pose pose) {
    float scale = first ? VIEW_SCALE : 1, side = left ? -1 : 1;
    var root = root(left, first, pose.slide());
    var hand = new Vector3f(pose.x(), pose.y(), pose.z());
    var direction = hand.sub(root, new Vector3f());
    float a = ELBOW * scale,
        b = (KNUCKLE - ELBOW) * scale,
        d = Math.clamp(direction.length(), .025f, a + b - .00001f);
    direction.normalize();
    float lift = (float) Math.toRadians(pose.pitch());
    var pole =
        new Vector3f(
            side * (.35f + (float) Math.sin(lift)),
            (first ? -1 : 1) * (float) Math.cos(lift),
            first ? -.05f : .05f);
    pole.sub(new Vector3f(direction).mul(pole.dot(direction))).normalize();
    float along = (a * a - b * b + d * d) / (2 * d),
        height = (float) Math.sqrt(Math.max(0, a * a - along * along));
    var upper = new Vector3f(direction).mul(along).fma(height, pole).div(a).normalize();
    var forearm = new Vector3f(direction).mul(d).sub(new Vector3f(upper).mul(a)).div(b).normalize();
    float cos = upper.dot(forearm), sin = (float) Math.sqrt(Math.max(.000001f, 1 - cos * cos));
    var z = new Vector3f(upper).mul(cos).sub(forearm).div(sin).normalize();
    var x = new Vector3f(upper).cross(z).normalize();
    return new Matrix4f()
        .m00(x.x * scale)
        .m01(x.y * scale)
        .m02(x.z * scale)
        .m10(upper.x * scale)
        .m11(upper.y * scale)
        .m12(upper.z * scale)
        .m20(z.x * scale)
        .m21(z.y * scale)
        .m22(z.z * scale)
        .setTranslation(root);
  }

  public static Matrix4f world(boolean left, boolean slim, MantisMotion.Pose pose) {
    var rest =
        MantisRig.shoulder(
            left, slim, new MantisMotion.Pose(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
    return MantisView.blend(rest, solve(left, false, pose), pose.ready());
  }

  private GorillaArmRig() {}
}
