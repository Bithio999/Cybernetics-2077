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
        || Math.floorMod(now - start + lane * 80, 240) < 110 - Math.clamp(round, 0, 2) * 20;
  }

  public static int drainRate(int round) {
    return 3 + Math.clamp(round, 0, 2);
  }

  public static int fee(int round) {
    return 30 + 10 * Math.clamp(round, 0, 2);
  }

  private NetPressure() {}
}
