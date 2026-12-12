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
    return held == lane + 4 && now < holdEnd
        || Math.floorMod(now - start + lane % 3 * 80 - lane / 3 * 40, 240)
            < 110 - Math.clamp(round, 0, 2) * 20;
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
