package dev.cybernetics2077.cyberware;

import dev.cybernetics2077.Cybernetics2077;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;

/** Vanilla poison has no attacker; retain the effect source without weakening unrelated magic. */
@EventBusSubscriber(modid = Cybernetics2077.ID)
public final class PoisonAttribution {
  @SubscribeEvent
  public static void applied(MobEffectEvent.Added event) {
    if (!(event.getEntity().level() instanceof ServerLevel)
        || !event.getEffectInstance().is(MobEffects.POISON)) return;
    var x = ExpansionRuntime.extra(event.getEntity());
    if (event.getEffectSource() instanceof LivingEntity owner)
      x.putUUID("poisonOwner", owner.getUUID());
    else x.remove("poisonOwner");
  }

  @SubscribeEvent
  public static void incoming(LivingIncomingDamageEvent event) {
    if (!(event.getEntity().level() instanceof ServerLevel level)
        || !event.getSource().is(net.neoforged.neoforge.common.NeoForgeMod.POISON_DAMAGE)) return;
    LivingEntity owner =
        event.getSource().getEntity() instanceof LivingEntity living ? living : null;
    var x = ExpansionRuntime.extra(event.getEntity());
    if (owner == null
        && event.getEntity().hasEffect(MobEffects.POISON)
        && x.hasUUID("poisonOwner")
        && level.getEntity(x.getUUID("poisonOwner")) instanceof LivingEntity living) owner = living;
    if (owner != null) {
      float amount = event.getAmount();
      if (event.getSource().getEntity() == null)
        amount *= ExpansionRuntime.targetDamageMultiplier(owner, event.getEntity(), true);
      if (AugmentRuntime.tier(owner, Augment.BLACK_MAMBA) > 0) amount *= .1f;
      event.setAmount(amount);
    }
  }

  private PoisonAttribution() {}
}
