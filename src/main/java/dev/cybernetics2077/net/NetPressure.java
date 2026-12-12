package dev.cybernetics2077.net;

/** Shared deterministic hazard timing: warning, moving wave and recovery; staggered gate cycles. */
public final class NetPressure {
  public static int wavePeriod(int round) {
    return 300 - 40 * Math.clamp(round, 0, 2);
  }

  public static double waveZ(double clock, int round) {
    double phase = Math.floorMod((long) clock, wavePeriod(round)) + (clock - Math.floor(clock));
    return phase >= 60 && phase < 160 ? 216 + (phase - 60) * .6 : Double.NaN;
  }

  public static int wavePhase(double clock, int round) {
    return Math.floorMod((int) Math.floor(clock), wavePeriod(round));
  }

  public static boolean gateOpen(
      long now, long start, int round, int lane, int held, long holdEnd) {
    return gateTicks(now, start, round, lane, held, holdEnd) > 0;
  }

  /** Positive while open, negative while closed. Include any regular opening joined by Anchor. */
  public static int gateTicks(long now, long start, int round, int lane, int held, long holdEnd) {
    long until = held == lane + 4 ? Math.max(now, holdEnd) : now;
    int phase = Math.floorMod(until - start + lane % 3 * 80 - lane / 3 * 40, 240);
    int window = 110 - Math.clamp(round, 0, 2) * 20;
    if (until > now) return (int) (until - now) + Math.max(0, window - phase);
    return phase < window ? window - phase : phase - 240;
  }

  public static int drainRate(int round) {
    return 3 + Math.clamp(round, 0, 2);
  }

  public static int gateRows(int completed) {
    return 1 + Math.clamp(completed, 0, 2);
  }

  public static int gateZ(int gate) {
    return 236 + gate / 3 * 12;
  }

  public static int deliveryZ(int completed) {
    return 246 + Math.clamp(completed, 0, 2) * 12;
  }

  private NetPressure() {}
}
