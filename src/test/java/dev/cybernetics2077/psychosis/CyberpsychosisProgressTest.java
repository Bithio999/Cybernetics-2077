package dev.cybernetics2077.psychosis;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

final class CyberpsychosisProgressTest {
  @Test
  void exactCapacityIsSafeAndStageOneIsReversible() {
    var p = new CyberpsychosisProgress();
    p.tick(100, 100, 600, 400);
    assertEquals(0, p.stage());
    p.tick(101, 100, 600, 400);
    assertEquals(1, p.stage());
    assertTrue(p.medicate(60, 5, 20));
    p.refresh(100, 100, 600);
    assertEquals(0, p.stage());
    assertEquals(0, p.remainingTicks(100, 100));
  }

  @Test
  void overloadContinuouslyAcceleratesBothTransitions() {
    var mild = new CyberpsychosisProgress();
    var severe = new CyberpsychosisProgress();
    for (int i = 0; i < 30; i++) {
      mild.tick(110, 100, 120, 120);
      severe.tick(200, 100, 120, 120);
    }
    assertEquals(1, mild.stage());
    assertEquals(2, severe.stage());
    for (int i = 0; i < 10; i++) severe.tick(200, 100, 120, 120);
    assertEquals(3, severe.stage());
  }

  @Test
  void stageTwoCannotBeCuredByCapacityGrowthAndStageThreeNeverResets() {
    var p = new CyberpsychosisProgress();
    p.tick(200, 100, 1, 20);
    assertEquals(2, p.stage());
    assertTrue(p.locked());
    for (int i = 0; i < 20; i++) p.tick(0, 1000, 1, 20);
    assertEquals(3, p.stage());
    for (int i = 0; i < 100; i++) p.tick(0, 1000, 1, 20);
    assertEquals(3, p.stage());
    assertFalse(p.medicate(100, 5, 0));
  }

  @Test
  void medicationAddsActualTimeNotPressureScaledTimeAndHasAFiniteBudget() {
    var p = new CyberpsychosisProgress();
    p.refresh(200, 100, 60000);
    int before = p.remainingTicks(200, 100);
    assertTrue(p.medicate(1200, 5, 0));
    assertEquals(before + 1200, p.remainingTicks(200, 100));
    for (int i = 0; i < 4; i++) assertTrue(p.medicate(1200, 5, 0));
    for (int i = 0; i < 10000; i++) assertFalse(p.medicate(1200, 5, 0));
    assertEquals(before + 6000, p.remainingTicks(200, 100));
    for (int i = 0; i < 6000; i++) p.tick(200, 100, 60000, 400);
    assertEquals(before, p.remainingTicks(200, 100));
  }

  @Test
  void medicineCooldownAndTransitionBudgetAreIndependent() {
    var p = new CyberpsychosisProgress();
    p.refresh(200, 100, 12);
    assertTrue(p.medicate(2, 1, 3));
    assertFalse(p.medicate(2, 1, 3));
    for (int i = 0; i < 4; i++) p.tick(200, 100, 12, 120);
    assertEquals(2, p.stage());
    assertEquals(0, p.doses());
    assertTrue(p.medicate(2, 1, 3));
  }

  @Test
  void changingLoadNeverRebasesOrRestoresProgress() {
    var p = new CyberpsychosisProgress();
    p.refresh(110, 100, 600);
    for (int i = 0; i < 100; i++) p.tick(110, 100, 600, 400);
    assertEquals(300, p.remainingTicks(110, 100));
    p.refresh(200, 100, 600);
    assertEquals(75, p.remainingTicks(200, 100));
    p.refresh(110, 100, 600);
    assertEquals(300, p.remainingTicks(110, 100));
  }
}
