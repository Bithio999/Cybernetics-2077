package dev.cybernetics2077.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.cyberware.ExpansionRuntime;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Deferred wounds use the real damage/death pipeline without presenting another attack. */
@Mixin(LivingEntity.class)
public abstract class DeferredWoundMixin {
  @Unique
  private static final ThreadLocal<Boolean> cybernetics$quiet =
      ThreadLocal.withInitial(() -> false);

  @WrapMethod(method = "hurt")
  private boolean cybernetics$deferredWound(
      DamageSource source, float amount, Operation<Boolean> original) {
    var e = (LivingEntity) (Object) this;
    boolean quiet =
        source
                .typeHolder()
                .unwrapKey()
                .map(k -> k.location().equals(Cybernetics2077.id("delayed_wound")))
                .orElse(false)
            && ExpansionRuntime.extra(e).getBoolean("payingDebt");
    boolean previous = cybernetics$quiet.get();
    cybernetics$quiet.set(quiet);
    int invul = e.invulnerableTime, hurt = e.hurtTime, duration = e.hurtDuration;
    float last = ((LivingDamageMemory) e).cybernetics$lastHurt();
    float healthBefore = e.getHealth();
    try {
      if (quiet) e.invulnerableTime = 0;
      return original.call(source, amount);
    } finally {
      if (quiet) {
        // A genuine revival may grant protection inside die(); keep it, but add none for this
        // payment.
        e.invulnerableTime = Math.max(invul, e.invulnerableTime);
        e.hurtTime = hurt;
        e.hurtDuration = duration;
        ((LivingDamageMemory) e).cybernetics$lastHurt(last);
        if (e instanceof net.minecraft.server.level.ServerPlayer p
            && p.getHealth() != healthBefore) {
          ((DeferredHealthAccess) p).cybernetics$quietHealth(p.getHealth());
          net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(
              p,
              new dev.cybernetics2077.combat.CyberwareNetwork.QuietHealth(
                  p.getId(), p.getHealth()));
        }
      }
      cybernetics$quiet.set(previous);
    }
  }

  @ModifyExpressionValue(
      method = "hurt",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;getPostAttackInvulnerabilityTicks()I"))
  private int cybernetics$noNewImmunity(int ticks) {
    return cybernetics$quiet.get() ? 0 : ticks;
  }

  @WrapOperation(
      method = "hurt",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/world/level/Level;broadcastDamageEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
  private void cybernetics$noDamagePacket(
      Level level, Entity e, DamageSource source, Operation<Void> original) {
    if (!cybernetics$quiet.get()) original.call(level, e, source);
  }

  @WrapOperation(
      method = "hurt",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
  private void cybernetics$noKnockback(
      LivingEntity e, double strength, double x, double z, Operation<Void> original) {
    if (!cybernetics$quiet.get()) original.call(e, strength, x, z);
  }

  @WrapOperation(
      method = "hurt",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/world/entity/LivingEntity;indicateDamage(DD)V"))
  private void cybernetics$noFlinch(LivingEntity e, double x, double z, Operation<Void> original) {
    if (!cybernetics$quiet.get()) original.call(e, x, z);
  }

  @WrapOperation(
      method = "hurt",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/world/entity/LivingEntity;playHurtSound(Lnet/minecraft/world/damagesource/DamageSource;)V"))
  private void cybernetics$noHurtSound(
      LivingEntity e, DamageSource source, Operation<Void> original) {
    if (!cybernetics$quiet.get()) original.call(e, source);
  }

  @WrapOperation(
      method = "hurt",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;markHurt()V"))
  private void cybernetics$noImpact(LivingEntity e, Operation<Void> original) {
    if (!cybernetics$quiet.get()) original.call(e);
  }
}
