package dev.cybernetics2077.psychosis;

/** Late-stage cyberpsychosis has continuous physiological costs as well as motor episodes. */
public final class PsychosisEffects {
  public static float healing(int stage) {
    return stage < 2 ? 1 : stage == 2 ? .75f : .5f;
  }

  public static float incoming(int stage) {
    return stage < 2 ? 1 : stage == 2 ? 1.15f : 1.35f;
  }

  public static int duration(int stage) {
    return stage == 1 ? 8 : stage == 2 ? 36 : 60;
  }

  public static int minimumInterval(int stage) {
    return stage == 1 ? 45 : stage == 2 ? 7 : 3;
  }

  public static int intervalVariation(int stage) {
    return stage == 1 ? 30 : stage == 2 ? 6 : 3;
  }

  public static boolean pulse(long elapsed) {
    return elapsed >= 0 && elapsed % 10 == 0;
  }

  private PsychosisEffects() {}
}
