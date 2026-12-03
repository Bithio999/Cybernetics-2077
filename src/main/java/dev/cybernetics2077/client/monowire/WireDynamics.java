package dev.cybernetics2077.client.monowire;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/** Fixed-substep, bounded inertial filament. Both wrist ports are pinned after every solve. */
public final class WireDynamics {
  public static final int COUNT = 33;
  private final Vector3f[] position = new Vector3f[COUNT],
      velocity = new Vector3f[COUNT],
      guide = new Vector3f[COUNT],
      render = new Vector3f[COUNT];
  private double last = Double.NaN;

  private double originX = Double.NaN, originY, originZ;

  public Matrix4f space(double x, double y, double z, Quaternionfc rotation, Matrix4fc base) {
    if (Double.isNaN(originX)
        || Math.abs(x - originX) > 64
        || Math.abs(y - originY) > 64
        || Math.abs(z - originZ) > 64) {
      originX = x;
      originY = y;
      originZ = z;
      last = Double.NaN;
    }
    return new Matrix4f()
        .translate((float) (x - originX), (float) (y - originY), (float) (z - originZ))
        .rotate(rotation)
        .mul(base);
  }

  public WireDynamics() {
    for (int i = 0; i < COUNT; i++) {
      position[i] = new Vector3f();
      velocity[i] = new Vector3f();
      guide[i] = new Vector3f();
      render[i] = new Vector3f();
    }
  }

  public Vector3f[] sample(
      Matrix4f space,
      Vector3f a,
      Vector3f b,
      float age,
      int combo,
      float charge,
      float clock,
      float reach,
      double seconds) {
    for (int i = 0; i < COUNT; i++)
      space.transformPosition(
          WireCurve.point(i / (float) (COUNT - 1), a, b, age, combo, charge, clock, reach),
          guide[i]);
    double elapsed = seconds - last;
    boolean reset =
        Double.isNaN(last)
            || elapsed < 0
            || elapsed > .25
            || position[0].distanceSquared(guide[0]) > 16;
    if (reset)
      for (int i = 0; i < COUNT; i++) {
        position[i].set(guide[i]);
        velocity[i].zero();
      }
    else if (elapsed > 0) {
      int steps = Math.max(1, (int) Math.ceil(elapsed * 120));
      float dt = (float) elapsed / steps;
      for (int step = 0; step < steps; step++) {
        for (int i = 1; i < COUNT - 1; i++) {
          float stiffness = 1000;
          velocity[i]
              .add(
                  (guide[i].x - position[i].x) * stiffness * dt,
                  (guide[i].y - position[i].y) * stiffness * dt - 1.4f * dt,
                  (guide[i].z - position[i].z) * stiffness * dt)
              .mul((float) Math.exp(-24 * dt));
          float speed = velocity[i].length();
          if (speed > 120) velocity[i].mul(120 / speed);
          position[i].fma(dt, velocity[i]);
        }
        for (int iteration = 0; iteration < 5; iteration++) {
          position[0].set(guide[0]);
          position[COUNT - 1].set(guide[COUNT - 1]);
          for (int i = 0; i < COUNT - 1; i++) {
            var p = position[i];
            var q = position[i + 1];
            float dx = q.x - p.x,
                dy = q.y - p.y,
                dz = q.z - p.z,
                len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            float permitted = Math.max(.012f, guide[i].distance(guide[i + 1]) * 1.10f);
            if (len > permitted) {
              float correction = (len - permitted) / len * .5f;
              if (i != 0) p.add(dx * correction, dy * correction, dz * correction);
              if (i + 1 != COUNT - 1) q.add(-dx * correction, -dy * correction, -dz * correction);
            }
          }
        }
      }
    }
    position[0].set(guide[0]);
    position[COUNT - 1].set(guide[COUNT - 1]);
    last = seconds;
    var inverse = new Matrix4f(space).invert();
    for (int i = 0; i < COUNT; i++) inverse.transformPosition(position[i], render[i]);
    return render;
  }

  public static Vector3f interpolate(Vector3f[] p, float t) {
    float u = Math.clamp(t, 0, 1) * (p.length - 1);
    int i = Math.min(p.length - 2, (int) u);
    u -= i;
    var a = p[Math.max(0, i - 1)];
    var b = p[i];
    var c = p[i + 1];
    var d = p[Math.min(p.length - 1, i + 2)];
    float u2 = u * u, u3 = u2 * u;
    return new Vector3f()
        .set(
            .5f
                * ((2 * b.x)
                    + (-a.x + c.x) * u
                    + (2 * a.x - 5 * b.x + 4 * c.x - d.x) * u2
                    + (-a.x + 3 * b.x - 3 * c.x + d.x) * u3),
            .5f
                * ((2 * b.y)
                    + (-a.y + c.y) * u
                    + (2 * a.y - 5 * b.y + 4 * c.y - d.y) * u2
                    + (-a.y + 3 * b.y - 3 * c.y + d.y) * u3),
            .5f
                * ((2 * b.z)
                    + (-a.z + c.z) * u
                    + (2 * a.z - 5 * b.z + 4 * c.z - d.z) * u2
                    + (-a.z + 3 * b.z - 3 * c.z + d.z) * u3));
  }
}
