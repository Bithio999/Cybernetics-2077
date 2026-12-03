package dev.cybernetics2077.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.mob.MobImplants;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keep native NPC attack/enchantment logic while giving elemental blades their actual damage type.
 */
@Mixin(Mob.class)
abstract class MobCyberarmDamageMixin {
  @ModifyExpressionValue(
      method = "doHurtTarget",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/world/damagesource/DamageSources;mobAttack(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/damagesource/DamageSource;"))
  private DamageSource cybernetics$variant(DamageSource vanilla) {
    var mob = (Mob) (Object) this;
    if (!MobImplants.supported(mob) || ExpansionRuntime.disabled(mob)) return vanilla;
    var stack =
        mob.getData(Cybernetics2077.CYBERWARE).getStackInSlot(CyberwareCategory.ARMS.firstSlot());
    return stack.getItem() instanceof MantisBladesItem blades
            && blades.variant() != MantisVariant.PHYSICAL
        ? blades.variant().source(mob)
        : vanilla;
  }
}
