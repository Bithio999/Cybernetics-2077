package dev.cybernetics2077.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.psychosis.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class RefinementGameTests {
  @GameTest(template = "empty", batch = "quantumExactMinute", timeoutTicks = 1280)
  public static void
      secondHeartConsumesInitialTunerChargeAndReceivesAnotherAfterExactlySixtyPeacefulSeconds(
          GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    AugmentGameTests.equip(p, Augment.QUANTUM_TUNER, 5, 0);
    AugmentGameTests.equip(p, Augment.SECOND_HEART, 5, 0);
    p.hurt(p.damageSources().generic(), 1000);
    var s = AugmentRuntime.state(p);
    long n = p.level().getGameTime(), deadline = s.heartReady;
    h.assertTrue(
        p.getHealth() == p.getMaxHealth() && deadline - n == 2400,
        "Fatal revival did not apply passive 15% plus initial 50s refund: " + (deadline - n));
    h.runAfterDelay(
        1199,
        () -> {
          QuantumTuner.tick(p);
          h.assertTrue(s.heartReady == deadline, "Tuner rearmed before 60 seconds");
        });
    h.runAfterDelay(
        1200,
        () -> {
          QuantumTuner.tick(p);
          h.assertTrue(
              s.heartReady == deadline - 1000,
              "Rearm did not service the running Second Heart cooldown");
          QuantumTuner.tick(p);
          h.assertTrue(s.heartReady == deadline - 1000, "Rearm spent more than one charge");
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "quantumThreat", timeoutTicks = 60)
  public static void hostileAggroPreventsRearmingAndPendingCooldownIsServicedOnceThreatEnds(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    AugmentGameTests.equip(p, Augment.QUANTUM_TUNER, 5, 0);
    AugmentGameTests.equip(p, Augment.SECOND_HEART, 5, 0);
    var s = AugmentRuntime.state(p);
    var x = s.extra;
    long n = p.level().getGameTime();
    x.putBoolean("quantumInitialized", true);
    x.putBoolean("quantumAvailable", false);
    x.putLong("quantumSpentAt", n - 2400);
    x.putLong("quantumLastThreat", n - 2400);
    x.putLong("lastDamage", n - 2400);
    x.putLong("lastAttack", n - 2400);
    s.heartReady = n + 3000;
    var enemy = EntityType.HUSK.create(h.getLevel());
    enemy.setPos(p.position().add(0, 0, 4));
    enemy.setNoAi(true);
    enemy.setTarget(p);
    h.getLevel().addFreshEntity(enemy);
    QuantumTuner.tick(p);
    h.assertTrue(s.heartReady == n + 3000, "Tuner rearmed against a live threat");
    enemy.setTarget(null);
    enemy.discard();
    x.putLong("quantumLastThreat", n - 1200);
    QuantumTuner.tick(p);
    h.assertTrue(s.heartReady == n + 2000, "Tuner ignored a pending cooldown after threat ended");
    var saved = s.serializeNBT(p.registryAccess());
    var restored = new AugmentState();
    restored.deserializeNBT(p.registryAccess(), saved);
    h.assertTrue(
        !restored.extra.getBoolean("quantumAvailable")
            && restored.extra.getLong("quantumSpentAt") == n,
        "Spent state did not persist");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "psychosisCosts", timeoutTicks = 60)
  public static void lateStagesReduceRealHealingAndIncreaseRealInjuryWithoutAffectingStageOne(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    CyberpsychosisGameTests.stage(p, 2);
    p.setHealth(40);
    p.heal(20);
    h.assertTrue(Math.abs(p.getHealth() - 55) < .001, "Stage 2 healing penalty missing");
    CyberpsychosisGameTests.stage(p, 3);
    p.heal(20);
    h.assertTrue(Math.abs(p.getHealth() - 65) < .001, "Stage 3 healing penalty missing");
    p.setHealth(100);
    p.invulnerableTime = 0;
    p.hurt(p.damageSources().generic(), 10);
    h.assertTrue(
        Math.abs(p.getHealth() - 86.5) < .001,
        "Stage 3 damage vulnerability missing: " + p.getHealth());
    CyberpsychosisGameTests.stage(p, 1);
    p.setHealth(100);
    p.invulnerableTime = 0;
    p.hurt(p.damageSources().generic(), 10);
    h.assertTrue(Math.abs(p.getHealth() - 90) < .001, "Stage 1 was unintentionally penalized");
    h.succeed();
  }
}
