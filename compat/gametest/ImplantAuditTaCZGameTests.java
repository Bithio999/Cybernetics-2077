package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.cyberware.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class ImplantAuditTaCZGameTests {
  @GameTest(template = "empty", batch = "auditGunOptics", timeoutTicks = 80)
  public static void sentryHighlightsAnOrdinaryUnchromedMobArmedWithATaCZGun(GameTestHelper h)
      throws Exception {
    var p = TacZGameTests.player(h);
    TacZGameTests.equip(p, Augment.SENTRY, 5, 0);
    var mob = h.spawn(EntityType.HUSK, new BlockPos(2, 90, 5));
    mob.setNoAi(true);
    mob.setNoGravity(true);
    var builder =
        Class.forName("com.tacz.guns.api.item.builder.GunItemBuilder")
            .getMethod("create")
            .invoke(null);
    TacZGameTests.call(builder, "setId", ResourceLocation.parse("tacz:ak47"));
    mob.setItemSlot(
        EquipmentSlot.MAINHAND,
        (ItemStack) TacZGameTests.call(builder, "build", p.registryAccess()));
    h.runAfterDelay(
        (int) (4 - h.getLevel().getGameTime() % 4),
        () -> {
          h.assertTrue(
              AugmentRuntime.action(p, 10)
                  && AugmentRuntime.state(p).highlights.containsKey(mob.getId()),
              "Sentry missed TaCZ-armed mob");
          mob.discard();
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "auditGunDamage", timeoutTicks = 80)
  public static void nativeGunPreEventAndLivingDamageApplyMechatronicBonusExactlyOnce(
      GameTestHelper h) throws Exception {
    var p = TacZGameTests.player(h);
    TacZGameTests.equip(p, Augment.MECHATRONIC_CORE, 5, 0);
    var target = h.spawn(EntityType.IRON_GOLEM, new BlockPos(4, 90, 4));
    target.setNoAi(true);
    target.getAttribute(Attributes.ARMOR).setBaseValue(0);
    var bullet = TacZGameTests.bullet(h, p);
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
    float hp = target.getHealth();
    var source =
        new DamageSource(
            h.getLevel()
                .registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.ARROW),
            bullet,
            p);
    target.hurt(source, base);
    h.assertTrue(
        Math.abs(hp - target.getHealth() - 14) < .01,
        "TaCZ/Living pipeline omitted or doubled Mechatronic bonus");
    target.discard();
    h.succeed();
  }
}
