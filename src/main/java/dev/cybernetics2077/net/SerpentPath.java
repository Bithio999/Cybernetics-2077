package dev.cybernetics2077.net;

/** Constant-speed closed patrol and three-dimensional vision, shared by server and presentation. */
public final class SerpentPath {
  public static final int HEAD = 4, SEGMENTS = 24, HOLD = 160;
  public static final double RANGE = 32,
      HALF_ANGLE = Math.toRadians(32),
      PERIOD = 1400,
      SPACING = .72;
  private static final Point[] POINTS = {
    new Point(0, 100, 222),
    new Point(-12, 104, 239),
    new Point(-10, 112, 250),
    new Point(-10, 112, 268),
    new Point(15, 112, 269),
    new Point(12, 112, 250),
    new Point(2, 104, 237),
    new Point(12, 100, 222)
  };
  private static final int SAMPLES = 2800;
  private static final double[] LENGTH = new double[SAMPLES + 1];
  private static final double TOTAL;

  static {
    Point prev = curve(0);
    for (int i = 1; i <= SAMPLES; i++) {
      Point next = curve(i / (double) SAMPLES * POINTS.length);
      LENGTH[i] = LENGTH[i - 1] + prev.distanceTo(next);
      prev = next;
    }
    TOTAL = LENGTH[SAMPLES];
  }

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

  private static Point curve(double t) {
    t = (t % POINTS.length + POINTS.length) % POINTS.length;
    int i = (int) t;
    t -= i;
    Point a = POINTS[(i + POINTS.length - 1) % POINTS.length],
        b = POINTS[i],
        c = POINTS[(i + 1) % POINTS.length],
        d = POINTS[(i + 2) % POINTS.length];
    return b.scale(2)
        .add(c.subtract(a).scale(t))
        .add(a.scale(2).subtract(b.scale(5)).add(c.scale(4)).subtract(d).scale(t * t))
        .add(a.scale(-1).add(b.scale(3)).subtract(c.scale(3)).add(d).scale(t * t * t))
        .scale(.5);
  }

  private static Point center(double clock) {
    double distance = ((clock / PERIOD * TOTAL) % TOTAL + TOTAL) % TOTAL;
    int lo = 0, hi = SAMPLES;
    while (lo + 1 < hi) {
      int mid = (lo + hi) >>> 1;
      if (LENGTH[mid] <= distance) lo = mid;
      else hi = mid;
    }
    double f = (distance - LENGTH[lo]) / Math.max(.000001, LENGTH[hi] - LENGTH[lo]);
    return curve((lo + f) / SAMPLES * POINTS.length);
  }

  public static Pose pose(double clock) {
    Point eye = center(clock),
        forward = center(clock + .1).subtract(center(clock - .1)).normalize();
    return new Pose(eye, forward);
  }

  public static Point segment(double clock, int index) {
    double t = clock - index * SPACING / (TOTAL / PERIOD);
    var p = pose(t);
    Point right = p.forward.cross(new Point(0, 1, 0)).normalize();
    double wave = Math.sin(t * .07 - index * .29) * .20 * Math.min(1, index / 4.0);
    return p.eye.add(right.scale(wave));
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
