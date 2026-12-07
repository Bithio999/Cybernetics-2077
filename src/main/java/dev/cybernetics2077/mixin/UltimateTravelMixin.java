package dev.cybernetics2077.mixin;

import dev.cybernetics2077.combat.UltimateHacks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(LivingEntity.class)
abstract class UltimateTravelMixin {
  @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
  private Vec3 cybernetics$shutdown(Vec3 input) {
    var self = (LivingEntity) (Object) this;
    if (UltimateHacks.incapacitated(self)) {
      UltimateHacks.immobilize(self);
      return Vec3.ZERO;
    }
    return input;
  }
}
