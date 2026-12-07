package dev.cybernetics2077.mixin;

import dev.cybernetics2077.net.NetRuntime;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(LivingEntity.class)
abstract class NetMovementMixin {
  @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
  private Vec3 cybernetics$handshake(Vec3 input) {
    var self = (LivingEntity) (Object) this;
    if (NetRuntime.breaching(self)) {
      var v = self.getDeltaMovement();
      self.setDeltaMovement(0, v.y, 0);
      return Vec3.ZERO;
    }
    return input;
  }
}
