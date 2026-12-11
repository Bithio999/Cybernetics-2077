package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.forbidden.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class ForbiddenTacZGameTests {
  private static float nativeHit(
      GameTestHelper h, ServerPlayer p, LivingEntity target, Projectile bullet) throws Exception {
    var pre =
        TacZGameTests.event(
            "common.EntityHurtByGunEvent$Pre",
            bullet,
            target,
            p,
            Cybernetics2077.id("test"),
            Cybernetics2077.id("test"),
            10f,
            null,
            false,
            1f,
            LogicalSide.SERVER);
    TacZGameTests.post(pre);
    float base = ((Number) TacZGameTests.call(pre, "getBaseAmount")).floatValue();
    var source =
        new DamageSource(
            h.getLevel()
                .registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.ARROW),
            bullet,
            p);
    float before = target.getHealth();
    target.invulnerableTime = 0;
    target.hurt(source, base);
    return before - target.getHealth();
  }

  @GameTest(template = "empty", batch = "forbiddenGunPursuit")
  public static void nativeGunPipelineBuildsPursuitWithoutDuplicatingRoundBonuses(GameTestHelper h)
      throws Exception {
    var p = TacZGameTests.player(h);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            ForbiddenKind.VORAX.category.firstSlot(),
            new ItemStack(ForbiddenContent.IMPLANTS.get(ForbiddenKind.VORAX).get()));
    var target = h.spawn(EntityType.HUSK, new BlockPos(2, 90, 5));
    target.setNoAi(true);
    target.setNoGravity(true);
    target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
    target.setHealth(1000);
    target.getAttribute(Attributes.ARMOR).setBaseValue(0);
    try {
      AugmentRuntime.state(p).scanUntil = p.level().getGameTime() + 12;
      p.lookAt(
          net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
          target.getEyePosition());
      h.assertTrue(
          ForbiddenRuntime.designate(p, target.getId()), "Gun prey could not be designated");
      for (int i = 0; i < 3; i++) {
        var bullet = TacZGameTests.bullet(h, p);
        h.assertTrue(
            Math.abs(nativeHit(h, p, target, bullet) - (10 + i)) < .01,
            "TaCZ pursuit omitted/doubled bonus at " + i);
        bullet.discard();
      }
    } finally {
      target.discard();
      p.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "forbiddenGunEcho", timeoutTicks = 60)
  public static void nativeGunDamageEchoesOnceAfterDefenseWithoutDuplicatingPreEvent(
      GameTestHelper h) throws Exception {
    var p = TacZGameTests.player(h);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            ForbiddenKind.PALINODE.category.firstSlot(),
            new ItemStack(ForbiddenContent.IMPLANTS.get(ForbiddenKind.PALINODE).get()));
    var target = h.spawn(EntityType.HUSK, new BlockPos(2, 90, 5));
    target.setNoAi(true);
    target.setNoGravity(true);
    target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
    target.setHealth(1000);
    target.getAttribute(Attributes.ARMOR).setBaseValue(0);
    var bullet = TacZGameTests.bullet(h, p);
    h.assertTrue(
        Math.abs(nativeHit(h, p, target, bullet) - 10) < .01, "Initial native round changed");
    h.runAfterDelay(
        9,
        () -> {
          ForbiddenRuntime.tick(p);
          h.assertTrue(
              Math.abs(target.getHealth() - 985) < .01, "Native round echo missing or doubled");
          h.runAfterDelay(
              10,
              () -> {
                try {
                  ForbiddenRuntime.tick(p);
                  h.assertTrue(Math.abs(target.getHealth() - 985) < .01, "Native echo recursed");
                } finally {
                  target.discard();
                  bullet.discard();
                  p.discard();
                }
                h.succeed();
              });
        });
  }
}
