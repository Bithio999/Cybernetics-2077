package dev.cybernetics2077.net;

/** Pure spline, articulated-body and vision math shared by server and presentation. */
public final class SerpentPath {
  public static final int HEAD = 4, SEGMENTS = 24, HOLD = 160;
  public static final double RANGE = 32, HALF_ANGLE = Math.toRadians(32), SPACING = .72;

  public record Point(double x, double y, double z) {
    public Point add(Point p) {
      return new Point(x + p.x, y + p.y, z + p.z);
    }

    public Point subtract(Point p) {
      return new Point(x - p.x, y - p.y, z - p.z);
    }

    public Point scale(double s) {
      return new Point(x * s, y * s, z * s);
    }

    public double dot(Point p) {
      return x * p.x + y * p.y + z * p.z;
    }

    public double length() {
      return Math.sqrt(dot(this));
    }

    public double distanceTo(Point p) {
      return subtract(p).length();
    }

    public Point normalize() {
      double len = length();
      return len < .000001 ? new Point(0, 0, 0) : scale(1 / len);
    }

    public Point cross(Point p) {
      return new Point(y * p.z - z * p.y, z * p.x - x * p.z, x * p.y - y * p.x);
    }
  }

  public static double clock(double now, long start, long paused, long holdStart, long holdEnd) {
    return now
        - start
        - paused
        - (holdStart < 0 ? 0 : Math.max(0, Math.min(now, holdEnd) - holdStart));
  }

  public record Pose(Point eye, Point forward) {}

  /** Cubic path controls stay inside the hunting cylinder by convexity. */
  public static Point bezier(Point a, Point b, Point c, Point d, double t) {
    t = Math.clamp(t, 0, 1);
    double u = 1 - t;
    return a.scale(u * u * u)
        .add(b.scale(3 * u * u * t))
        .add(c.scale(3 * u * t * t))
        .add(d.scale(t * t * t));
  }

  /** Arc-distance following plus a traveling lateral wave, with fixed-length vertebrae. */
  public static Point[] chain(java.util.List<Point> trail, double clock) {
    Point[] out = new Point[SEGMENTS];
    if (trail.isEmpty()) return out;
    out[0] = trail.getFirst();
    for (int i = 1; i < SEGMENTS; i++) {
      double remaining = i * SPACING;
      Point at = trail.getLast(), tangent = new Point(0, 0, 1);
      for (int j = 1; j < trail.size(); j++) {
        Point a = trail.get(j - 1), b = trail.get(j);
        double length = a.distanceTo(b);
        if (remaining <= length && length > .00001) {
          at = a.add(b.subtract(a).scale(remaining / length));
          tangent = a.subtract(b).normalize();
          break;
        }
        remaining -= length;
      }
      Point side = tangent.cross(new Point(0, 1, 0)).normalize();
      at = at.add(side.scale(Math.sin(clock * .095 - i * .62) * .6 * Math.min(1, i / 5.0)));
      Point delta = at.subtract(out[i - 1]).normalize();
      if (delta.length() < .1) delta = tangent.scale(-1);
      out[i] = out[i - 1].add(delta.scale(SPACING));
    }
    return out;
  }

  public static boolean inCone(Pose pose, Point target) {
    var delta = target.subtract(pose.eye);
    double length = delta.length();
    return length <= RANGE
        && length > .001
        && pose.forward.dot(delta.scale(1 / length)) >= Math.cos(HALF_ANGLE);
  }

  private SerpentPath() {}
}
