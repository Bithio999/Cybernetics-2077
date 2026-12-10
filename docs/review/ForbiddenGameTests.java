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
        Math.abs(p.getHealth() - 90) < .01 && Math.abs(ForbiddenRuntime.debt(p) - 10) < .01,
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
                    Math.abs(p.getHealth() - 80) < .02 && ForbiddenRuntime.debt(p) < .0001,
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

  @GameTest(template = "empty", batch = "forbiddenPrediction")
  public static void predictionEvadesOnceThenDoublesOnlyNextMeleeAndCannotResetBySwapping(
      GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.VORAX);
    var mob = target(h, p);
    try {
      p.hurt(mob.damageSources().mobAttack(mob), 20);
      h.assertTrue(
          p.getHealth() == 100 && ForbiddenRuntime.state(p).getBoolean("counter"),
          "First attack not evaded");
      long ready = ForbiddenRuntime.state(p).getLong("predictionReady");
      p.hurt(mob.damageSources().mobAttack(mob), 20);
      h.assertTrue(p.getHealth() == 80, "Cooldown allowed second dodge");
      mob.hurt(p.damageSources().playerAttack(p), 10);
      h.assertTrue(
          mob.getHealth() == 980 && !ForbiddenRuntime.state(p).getBoolean("counter"),
          "Counter not doubled/consumed");
      mob.invulnerableTime = 0;
      mob.hurt(p.damageSources().playerAttack(p), 10);
      h.assertTrue(mob.getHealth() == 970, "Counter repeated");
      var inv = p.getData(Cybernetics2077.CYBERWARE);
      inv.setStackInSlot(ForbiddenKind.VORAX.category.firstSlot(), ItemStack.EMPTY);
      ForbiddenRuntime.tick(p);
      inv.setStackInSlot(
          ForbiddenKind.VORAX.category.firstSlot(),
          new ItemStack(ForbiddenContent.IMPLANTS.get(ForbiddenKind.VORAX).get()));
      h.assertTrue(
          ready == ForbiddenRuntime.state(p).getLong("predictionReady"), "Swap reset dodge timer");
    } finally {
      clean(p, mob);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenCooldownRecovery")
  public static void predictionUsesTheSharedCyberwareCooldownRegistry(GameTestHelper h) {
    var p = equipped(h, ForbiddenKind.VORAX);
    var mob = target(h, p);
    try {
      p.hurt(mob.damageSources().mobAttack(mob), 10);
      long now = p.level().getGameTime();
      CyberwareCooldowns.reduce(p, .5);
      h.assertTrue(
          ForbiddenRuntime.state(p).getLong("predictionReady") == now + 150,
          "Cooldown recovery skipped Forbidden implant");
    } finally {
      clean(p, mob);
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
}
