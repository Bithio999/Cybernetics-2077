package dev.cybernetics2077.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.city.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.forbidden.*;
import dev.cybernetics2077.net.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class ForbiddenGameTests {
  static ServerPlayer equipped(GameTestHelper h, ForbiddenKind kind) {
    var p = AugmentGameTests.player(h);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            kind.category.firstSlot(), new ItemStack(ForbiddenContent.IMPLANTS.get(kind).get()));
    return p;
  }

  static net.minecraft.world.entity.monster.Husk target(GameTestHelper h, ServerPlayer p) {
    h.getLevel().getChunk(net.minecraft.core.BlockPos.containing(p.position().add(2, 0, 0)));
    var mob = EntityType.HUSK.create(h.getLevel());
    mob.setPos(p.position().add(2, 0, 0));
    mob.setNoAi(true);
    mob.setNoGravity(true);
    mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
    mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
    mob.setHealth(1000);
    h.getLevel().addFreshEntity(mob);
    return mob;
  }

  static void clean(ServerPlayer p, Entity mob) {
    p.discard();
    if (mob != null) mob.discard();
  }

  @GameTest(template = "empty", batch = "forbiddenInstall")
  public static void normalSlotsAllowOnlyOneForbiddenAcrossCategories(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.PALINODE);
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    try {
      h.assertTrue(
          !inv.isItemValid(
              ForbiddenKind.MERCATOR.category.firstSlot(),
              new ItemStack(ForbiddenContent.IMPLANTS.get(ForbiddenKind.MERCATOR).get())),
          "Second Forbidden accepted");
      h.assertTrue(
          !inv.isItemValid(
              CyberwareCategory.FACE.firstSlot(),
              new ItemStack(ForbiddenContent.IMPLANTS.get(ForbiddenKind.PALINODE).get())),
          "Wrong category accepted");
      h.assertTrue(
          inv.capacityUsed() == 35 && ForbiddenRuntime.installed(p) == ForbiddenKind.PALINODE,
          "Wrong capacity/runtime");
      inv.setStackInSlot(
          ForbiddenKind.MERCATOR.category.firstSlot(),
          new ItemStack(ForbiddenContent.IMPLANTS.get(ForbiddenKind.MERCATOR).get()));
      h.assertTrue(
          ForbiddenRuntime.installed(p) == null, "Malformed multiple implants grant effects");
    } finally {
      p.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenFabrication")
  public static void fabricationIsAtomicWithFullInventoryAndRequiresBothInputsAndMoney(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    var kind = ForbiddenKind.PALINODE;
    try {
      h.assertTrue(ForbiddenFabrication.fabricate(p, kind) == 20, "Missing component accepted");
      p.getInventory().setItem(0, new ItemStack(ForbiddenContent.COMPONENTS.get(kind).get()));
      h.assertTrue(ForbiddenFabrication.fabricate(p, kind) == 21, "Missing base accepted");
      p.getInventory().setItem(1, new ItemStack(ForbiddenFabrication.base(kind)));
      h.assertTrue(
          ForbiddenFabrication.fabricate(p, kind) == 1 && !p.getInventory().getItem(0).isEmpty(),
          "Insufficient funds consumed inputs");
      for (int i = 2; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
      p.getData(CityContent.ACCOUNT).credit(100000);
      h.assertTrue(
          ForbiddenFabrication.fabricate(p, kind) == 22
              && p.getInventory().getItem(0).is(ForbiddenContent.IMPLANTS.get(kind).get())
              && p.getInventory().getItem(1).isEmpty()
              && p.getData(CityContent.ACCOUNT).eddies() == 0,
          "Atomic full-inventory fabrication failed");
      h.assertTrue(
          ForbiddenFabrication.fabricate(p, kind) == 20, "Repeated fabrication duplicated output");
    } finally {
      p.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenMenu")
  public static void fabricationRequiresNearbyRipperdocCorrectTabAndEmptyCursor(GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    var npc = CityContent.RIPPERDOC.get().create(h.getLevel());
    npc.setPos(p.position().add(1, 0, 0));
    npc.setNoAi(true);
    npc.setNoGravity(true);
    h.getLevel().addFreshEntity(npc);
    var menu = new RipperdocMenu(1, p.getInventory(), npc.getId());
    try {
      var k = ForbiddenKind.MERCATOR;
      p.getInventory().setItem(0, new ItemStack(ForbiddenContent.COMPONENTS.get(k).get()));
      p.getInventory().setItem(1, new ItemStack(ForbiddenFabrication.base(k)));
      p.getData(CityContent.ACCOUNT).credit(100000);
      h.assertTrue(!menu.clickMenuButton(p, 4001), "Wrong tab accepted");
      menu.clickMenuButton(p, 12);
      menu.setCarried(new ItemStack(Items.STONE));
      h.assertTrue(!menu.clickMenuButton(p, 4001), "Occupied cursor accepted");
      menu.setCarried(ItemStack.EMPTY);
      h.assertTrue(
          menu.clickMenuButton(p, 4001) && menu.result() == 22, "Valid fabrication rejected");
      p.setPos(p.position().add(100, 0, 0));
      h.assertTrue(!menu.clickMenuButton(p, 12), "Remote menu accepted");
    } finally {
      clean(p, npc);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenEcho", timeoutTicks = 60)
  public static void temporalEchoRepeatsHalfDamageOnceThroughHurtCooldown(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.PALINODE);
    var mob = target(h, p);
    h.assertTrue(mob.hurt(p.damageSources().playerAttack(p), 20), "Initial hit failed");
    h.assertTrue(Math.abs(mob.getHealth() - 980) < .01, "Initial amount wrong");
    h.runAfterDelay(
        9,
        () -> {
          ForbiddenRuntime.tick(p);
          h.assertTrue(
              Math.abs(mob.getHealth() - 970) < .01,
              "Echo missing or wrong amount: " + mob.getHealth());
          h.runAfterDelay(
              10,
              () -> {
                try {
                  ForbiddenRuntime.tick(p);
                  h.assertTrue(Math.abs(mob.getHealth() - 970) < .01, "Echo recursed");
                } finally {
                  clean(p, mob);
                }
                h.succeed();
              });
        });
  }

  @GameTest(template = "empty", batch = "forbiddenEchoArmor", timeoutTicks = 60)
  public static void temporalEchoAppliesTargetArmorOnceAndNeverReappliesAttackerMultiplier(
      GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.PALINODE);
    AugmentGameTests.equip(p, Augment.DENSE_MARROW, 5, 0);
    var mob = target(h, p);
    mob.getAttribute(Attributes.ARMOR).setBaseValue(10);
    mob.hurt(p.damageSources().playerAttack(p), 20);
    float after = mob.getHealth();
    h.runAfterDelay(
        9,
        () -> {
          try {
            ForbiddenRuntime.tick(p);
            float echo = after - mob.getHealth();
            h.assertTrue(
                Math.abs(echo - 11.18f) < .02f,
                "Echo skipped armor or doubled attacker bonus: " + echo);
          } finally {
            clean(p, mob);
          }
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "forbiddenDebt", timeoutTicks = 140)
  public static void painMatrixConservesDamageForFiveSecondsAfterRemovalAndStateReload(
      GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.MERCATOR);
    p.hurt(p.damageSources().generic(), 20);
    h.assertTrue(
        Math.abs(p.getHealth() - 92) < .01 && Math.abs(ForbiddenRuntime.debt(p) - 8) < .01,
        "Incorrect immediate/deferred split");
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(ForbiddenKind.MERCATOR.category.firstSlot(), ItemStack.EMPTY);
    var saved = p.getData(ForbiddenContent.STATE).serializeNBT(p.registryAccess());
    var reload = new ForbiddenState();
    reload.deserializeNBT(p.registryAccess(), saved);
    p.setData(ForbiddenContent.STATE, reload);
    for (int i = 1; i <= 101; i++) {
      final int tick = i;
      h.runAfterDelay(
          i,
          () -> {
            ForbiddenRuntime.tick(p);
            if (tick == 101) {
              try {
                h.assertTrue(
                    Math.abs(p.getHealth() - 84) < .02 && ForbiddenRuntime.debt(p) < .0001,
                    "Debt erased/double-mitigated: hp="
                        + p.getHealth()
                        + " debt="
                        + ForbiddenRuntime.debt(p));
              } finally {
                p.discard();
              }
              h.succeed();
            }
          });
    }
  }

  @GameTest(template = "empty", batch = "forbiddenRejectedDebt")
  public static void canceledDebtPaymentIsRetainedRatherThanErased(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.MERCATOR);
    try {
      p.hurt(p.damageSources().generic(), 20);
      try {
        var f = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
        f.setAccessible(true);
        f.setInt(p, 20);
      } catch (ReflectiveOperationException e) {
        throw new IllegalStateException(e);
      }
      float debt = ForbiddenRuntime.debt(p);
      ForbiddenRuntime.tick(p);
      h.assertTrue(
          Math.abs(ForbiddenRuntime.debt(p) - debt) < .0001, "Rejected payment erased debt");
    } finally {
      p.discard();
    }
    h.succeed();
  }

  static void mark(GameTestHelper h, ServerPlayer p, LivingEntity target) {
    AugmentRuntime.state(p).scanUntil = p.level().getGameTime() + 12;
    p.lookAt(
        net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
    h.assertTrue(
        CyberwareRuntime.queue(p, target.getId(), ForbiddenRuntime.PURSUIT),
        "Visible prey rejected");
  }

  @GameTest(template = "empty", batch = "forbiddenPursuit")
  public static void pursuitBuildsOnlySuccessfulDirectHitsAndCapsAtTen(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.VORAX);
    var mob = target(h, p);
    try {
      mark(h, p, mob);
      h.assertTrue(
          dev.cybernetics2077.scanner.ScannerNetwork.installed(p)
              && CyberwareRuntime.snapshot(p).getList("programs", 10).getCompound(0).getInt("cost")
                  == 0,
          "Pursuit requires a cyberdeck or RAM");
      for (int i = 0; i < 12; i++) {
        float before = mob.getHealth();
        mob.invulnerableTime = 0;
        mob.hurt(p.damageSources().playerAttack(p), 10);
        h.assertTrue(
            Math.abs(before - mob.getHealth() - (10 + Math.min(i, 10))) < .01,
            "Stack applied to its own hit or cap failed at " + i);
      }
      h.assertTrue(ForbiddenRuntime.state(p).getInt("preyHits") == 10, "Hit cap failed");
      var other = target(h, p);
      other.hurt(p.damageSources().playerAttack(p), 10);
      h.assertTrue(other.getHealth() == 990, "Bonus leaked to another target");
      other.discard();
      var dotKey =
          net.minecraft.resources.ResourceKey.create(
              net.minecraft.core.registries.Registries.DAMAGE_TYPE,
              Cybernetics2077.id("contagion"));
      float beforeDot = mob.getHealth();
      mob.invulnerableTime = 0;
      mob.hurt(
          new net.minecraft.world.damagesource.DamageSource(
              p.registryAccess()
                  .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                  .getHolderOrThrow(dotKey),
              p,
              p),
          10);
      h.assertTrue(
          Math.abs(beforeDot - mob.getHealth() - 10) < .01, "Pursuit amplified damage over time");
      long ready = ForbiddenRuntime.state(p).getLong("preyReady");
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(ForbiddenKind.VORAX.category.firstSlot(), ItemStack.EMPTY);
      ForbiddenRuntime.tick(p);
      h.assertTrue(
          ForbiddenRuntime.prey(p) == null
              && ready == ForbiddenRuntime.state(p).getLong("preyReady"),
          "Swap retained hunt/reset cooldown");
    } finally {
      clean(p, mob);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenFixation")
  public static void fixationExemptsPreyButNotOtherDirectAttackers(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.VORAX);
    var mob = target(h, p);
    var other = target(h, p);
    try {
      mark(h, p, mob);
      p.hurt(mob.damageSources().mobAttack(mob), 10);
      h.assertTrue(p.getHealth() == 90, "Prey damage was amplified/evaded");
      p.invulnerableTime = 0;
      p.hurt(other.damageSources().mobAttack(other), 10);
      h.assertTrue(Math.abs(p.getHealth() - 76.5) < .01, "Fixation not applied");
      p.invulnerableTime = 0;
      p.hurt(p.damageSources().generic(), 10);
      h.assertTrue(Math.abs(p.getHealth() - 66.5) < .01, "Environmental damage amplified");
    } finally {
      clean(p, mob);
      other.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenPursuitSecurity")
  public static void pursuitRejectsNoScannerRemoteDeadAndAlliedTargets(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.VORAX);
    var mob = target(h, p);
    try {
      h.assertTrue(!ForbiddenRuntime.designate(p, mob.getId()), "Unheld scanner accepted");
      AugmentRuntime.state(p).scanUntil = p.level().getGameTime() + 12;
      mob.setPos(p.position().add(40, 0, 0));
      p.lookAt(
          net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, mob.getEyePosition());
      h.assertTrue(!ForbiddenRuntime.designate(p, mob.getId()), "Remote prey accepted");
      mob.setPos(p.position().add(2, 0, 0));
      p.lookAt(
          net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, mob.getEyePosition());
      var board = h.getLevel().getScoreboard();
      var team = board.addPlayerTeam("forbiddenAllies");
      board.addPlayerToTeam(p.getScoreboardName(), team);
      board.addPlayerToTeam(mob.getScoreboardName(), team);
      h.assertTrue(!ForbiddenRuntime.designate(p, mob.getId()), "Allied prey accepted");
      board.removePlayerTeam(team);
      mob.setHealth(0);
      h.assertTrue(!ForbiddenRuntime.designate(p, mob.getId()), "Dead prey accepted");
      h.assertTrue(
          ForbiddenRuntime.state(p).getLong("preyReady") == 0,
          "Rejected activation spent cooldown");
    } finally {
      clean(p, mob);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenCooldownRecovery")
  public static void recoveryReducesRechargeButNeverForbiddenLiabilities(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.VORAX);
    var mob = target(h, p);
    try {
      mark(h, p, mob);
      long now = p.level().getGameTime();
      CyberwareCooldowns.reduce(p, .5);
      h.assertTrue(
          ForbiddenRuntime.state(p).getLong("preyReady") == now + 300
              && ForbiddenRuntime.state(p).getLong("preyEnd") == now + 400,
          "Recovery changed pursuit duration");
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(ForbiddenKind.VORAX.category.firstSlot(), ItemStack.EMPTY);
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(
              ForbiddenKind.PALINODE.category.firstSlot(),
              new ItemStack(ForbiddenContent.IMPLANTS.get(ForbiddenKind.PALINODE).get()));
      ForbiddenRuntime.state(p).putBoolean("forbiddenCombat", false);
      ForbiddenRuntime.combat(p, true);
      CyberwareCooldowns.reduce(p, .5);
      h.assertTrue(
          ForbiddenRuntime.state(p).getLong("palReady") == now + 600
              && ForbiddenRuntime.state(p).getLong("palBacklash") == now + 240,
          "Recovery changed backlash");
    } finally {
      clean(p, mob);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenBurst")
  public static void combatEntryBurstUsesSharedStrongestChronoAndHasDurableBacklash(
      GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.PALINODE);
    try {
      ForbiddenRuntime.combat(p, true);
      long now = p.level().getGameTime();
      h.assertTrue(
          ExpansionRuntime.temporalStrength(p) == 4 && ExpansionRuntime.personalStrength(p) == 4,
          "75% field/owner pace wrong");
      long ready = ForbiddenRuntime.state(p).getLong("palReady");
      ForbiddenRuntime.combat(p, false);
      ForbiddenRuntime.combat(p, true);
      h.assertTrue(
          ready == ForbiddenRuntime.state(p).getLong("palReady"), "Repeated entry reset cooldown");
      ForbiddenRuntime.state(p).putLong("palReady", 0);
      ForbiddenRuntime.combat(p, false);
      ForbiddenRuntime.combat(p, true);
      h.assertTrue(
          ForbiddenRuntime.state(p).getLong("palEnd") == now + 120
              && ForbiddenRuntime.state(p).getLong("palBacklash") == now + 240,
          "A recovered cooldown postponed the existing liability");
      ForbiddenRuntime.state(p).putLong("palEnd", now);
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(ForbiddenKind.PALINODE.category.firstSlot(), ItemStack.EMPTY);
      p.hurt(p.damageSources().generic(), 20);
      h.assertTrue(Math.abs(p.getHealth() - 75) < .01, "Removal erased backlash");
    } finally {
      p.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenHealing")
  public static void mercatorArmorAndHealingPenaltyRemainCorrectAfterRemoval(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.MERCATOR);
    try {
      ForbiddenRuntime.tick(p);
      h.assertTrue(
          p.getArmorValue() == 5 && p.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 2,
          "Base armor/toughness missing");
      p.setHealth(50);
      p.hurt(p.damageSources().generic(), 20);
      float hp = p.getHealth();
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(ForbiddenKind.MERCATOR.category.firstSlot(), ItemStack.EMPTY);
      p.heal(10);
      h.assertTrue(Math.abs(p.getHealth() - hp - 7) < .01, "Debt healing penalty erased/doubled");
      ForbiddenRuntime.tick(p);
      h.assertTrue(
          p.getArmorValue() == 0 && p.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 0,
          "Removed defenses lingered");
    } finally {
      p.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenMigration")
  public static void legacyVoraxMovesToFaceWithoutLosingEitherImplant(GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    try {
      inv.setStackInSlot(
          CyberwareCategory.NERVOUS_SYSTEM.firstSlot(),
          new ItemStack(ForbiddenContent.IMPLANTS.get(ForbiddenKind.VORAX).get()));
      inv.setStackInSlot(
          CyberwareCategory.FACE.firstSlot(),
          new ItemStack(Cybernetics2077.augment(Augment.ORACLE, 5)));
      ForbiddenRuntime.migrate(p);
      h.assertTrue(
          ForbiddenRuntime.installed(p) == ForbiddenKind.VORAX
              && inv.getStackInSlot(CyberwareCategory.NERVOUS_SYSTEM.firstSlot()).isEmpty()
              && p.getInventory().countItem(Cybernetics2077.augment(Augment.ORACLE, 5)) == 1,
          "Migration lost equipment");
      h.assertTrue(
          ForbiddenFabrication.base(ForbiddenKind.VORAX)
              == Cybernetics2077.augment(Augment.ORACLE, 5),
          "Fabrication still uses Reflex Tuner");
    } finally {
      p.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenDot", timeoutTicks = 40)
  public static void damageOverTimeCannotCreateTemporalEchoes(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.PALINODE);
    var mob = target(h, p);
    var key =
        net.minecraft.resources.ResourceKey.create(
            net.minecraft.core.registries.Registries.DAMAGE_TYPE, Cybernetics2077.id("contagion"));
    var source =
        new net.minecraft.world.damagesource.DamageSource(
            p.registryAccess()
                .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                .getHolderOrThrow(key),
            p,
            p);
    mob.hurt(source, 20);
    float after = mob.getHealth();
    h.runAfterDelay(
        9,
        () -> {
          try {
            ForbiddenRuntime.tick(p);
            h.assertTrue(mob.getHealth() == after, "Damage-over-time echoed");
          } finally {
            clean(p, mob);
          }
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "forbiddenBlockedHits")
  public static void blockedHitsDoNotBuildAndExpiredPreyCannotGrantBonuses(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.VORAX);
    var mob = target(h, p);
    try {
      mark(h, p, mob);
      mob.hurt(p.damageSources().playerAttack(p), 10);
      mob.hurt(p.damageSources().playerAttack(p), 5);
      h.assertTrue(
          ForbiddenRuntime.state(p).getInt("preyHits") == 1, "Hurt-time-rejected hit built stacks");
      ForbiddenRuntime.state(p).putLong("preyEnd", p.level().getGameTime());
      mob.invulnerableTime = 0;
      float hp = mob.getHealth();
      mob.hurt(p.damageSources().playerAttack(p), 10);
      h.assertTrue(
          Math.abs(hp - mob.getHealth() - 10) < .01 && ForbiddenRuntime.prey(p) == null,
          "Expired hunt retained damage bonus");
    } finally {
      clean(p, mob);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenFullMigration")
  public static void fullInventoryMigrationWaitsWithoutDroppingOrActivatingOldEquipment(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    try {
      for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
      inv.setStackInSlot(
          CyberwareCategory.NERVOUS_SYSTEM.firstSlot(),
          new ItemStack(ForbiddenContent.IMPLANTS.get(ForbiddenKind.VORAX).get()));
      inv.setStackInSlot(
          CyberwareCategory.FACE.firstSlot(),
          new ItemStack(Cybernetics2077.augment(Augment.ORACLE, 5)));
      ForbiddenRuntime.migrate(p);
      h.assertTrue(
          ForbiddenRuntime.installed(p) == null
              && !inv.getStackInSlot(CyberwareCategory.NERVOUS_SYSTEM.firstSlot()).isEmpty(),
          "Full inventory lost/activated old item");
      p.getInventory().setItem(0, ItemStack.EMPTY);
      ForbiddenRuntime.migrate(p);
      h.assertTrue(
          ForbiddenRuntime.installed(p) == ForbiddenKind.VORAX
              && p.getInventory().countItem(Cybernetics2077.augment(Augment.ORACLE, 5)) == 1,
          "Migration failed after space freed");
    } finally {
      p.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenRevival")
  public static void secondHeartRevivalRespectsOutstandingMercatorHealingDebt(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.MERCATOR);
    try {
      AugmentGameTests.equip(p, Augment.SECOND_HEART, 5, 0);
      p.hurt(p.damageSources().generic(), 1000);
      h.assertTrue(
          p.isAlive() && Math.abs(p.getHealth() - 70) < .01 && ForbiddenRuntime.debt(p) > 0,
          "Second Heart erased debt healing penalty: " + p.getHealth());
    } finally {
      p.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "quietDeferredDamage")
  public static void deferredPaymentsDoNotReplacePrimaryHitMemoryOrCreateAnotherImpact(
      GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.MERCATOR);
    try {
      var part = new net.minecraft.nbt.CompoundTag();
      part.putFloat("amount", 10);
      part.putLong("end", p.level().getGameTime() + 100);
      var debt = new net.minecraft.nbt.ListTag();
      debt.add(part);
      ForbiddenRuntime.state(p).put("debt", debt);
      p.hurtTime = 3;
      p.hurtDuration = 8;
      p.invulnerableTime = 17;
      ((dev.cybernetics2077.mixin.LivingDamageMemory) p).cybernetics$lastHurt(40);
      var movement = new net.minecraft.world.phys.Vec3(.3, .2, .1);
      p.setDeltaMovement(movement);
      p.hurtMarked = false;
      ForbiddenRuntime.tick(p);
      h.assertTrue(
          p.getHealth() < 100 && ForbiddenRuntime.debt(p) < 10,
          "Debt was suppressed by the existing hurt window");
      h.assertTrue(
          p.hurtTime == 3
              && p.hurtDuration == 8
              && p.invulnerableTime == 17
              && ((dev.cybernetics2077.mixin.LivingDamageMemory) p).cybernetics$lastHurt() == 40,
          "Payment created/replaced a hurt animation or invulnerability window");
      h.assertTrue(
          p.getDeltaMovement().equals(movement) && !p.hurtMarked,
          "Payment caused a knockback/impact");
      float hp = p.getHealth();
      h.assertTrue(
          !p.hurt(p.damageSources().generic(), 10) && p.getHealth() == hp,
          "Payment erased real attack immunity");
      p.invulnerableTime = 0;
      p.hurt(p.damageSources().generic(), 10);
      h.assertTrue(
          p.hurtTime > 0 && p.invulnerableTime > 0, "Normal attacks lost their feedback/immunity");
    } finally {
      p.discard();
    }
    h.succeed();
  }
}
