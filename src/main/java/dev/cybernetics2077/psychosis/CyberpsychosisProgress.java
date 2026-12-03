package dev.cybernetics2077.psychosis;

/** Online simulation time, with a finite medication budget for each transition. */
public class CyberpsychosisProgress {
  protected int stage, delayTicks, doses, doseCooldown;
  protected double work;

  public int stage() {
    return stage;
  }

  public boolean locked() {
    return stage >= 2;
  }

  public int doses() {
    return doses;
  }

  public int doseCooldown() {
    return doseCooldown;
  }

  public static double rate(int used, int capacity) {
    return 1 + 5.0 * Math.max(0L, (long) used - capacity) / Math.max(1, capacity);
  }

  public boolean refresh(int used, int capacity, int firstTicks) {
    int old = stage;
    if (stage == 0 && used > capacity) {
      stage = 1;
      work = firstTicks;
    } else if (stage == 1 && used <= capacity) {
      stage = 0;
      work = 0;
      delayTicks = doses = 0;
    }
    return old != stage;
  }

  public boolean tick(int used, int capacity, int firstTicks, int secondTicks) {
    int old = stage;
    if (doseCooldown > 0) doseCooldown--;
    refresh(used, capacity, firstTicks);
    if (stage == 1 || stage == 2) {
      if (delayTicks > 0) delayTicks--;
      else work = Math.max(0, work - rate(used, capacity));
      if (work <= 0 && delayTicks == 0) {
        stage++;
        work = stage == 2 ? secondTicks : 0;
        delayTicks = doses = 0;
      }
    }
    return old != stage;
  }

  public int remainingTicks(int used, int capacity) {
    if (stage != 1 && stage != 2) return 0;
    return (int) Math.min(Integer.MAX_VALUE, Math.ceil(work / rate(used, capacity)) + delayTicks);
  }

  public boolean medicate(int ticks, int maxDoses, int cooldown) {
    if ((stage != 1 && stage != 2) || doses >= maxDoses || doseCooldown > 0) return false;
    doses++;
    delayTicks = (int) Math.min(Integer.MAX_VALUE, (long) delayTicks + ticks);
    doseCooldown = cooldown;
    return true;
  }
}
