package dev.cybernetics2077.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.cybernetics2077.client.ultimate.UltimateVisuals;
import dev.cybernetics2077.deck.QuickhackKind;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class UltimateCollapseMixin {
  @Inject(method = "setupRotations", at = @At("TAIL"))
  private void cybernetics$collapse(
      LivingEntity entity,
      PoseStack pose,
      float age,
      float yaw,
      float partial,
      float scale,
      CallbackInfo ci) {
    if (entity.isAlive() && UltimateVisuals.visualKind(entity) == QuickhackKind.SYSTEM_COLLAPSE) {
      float f = UltimateVisuals.amount(entity, partial);
      pose.translate(0, .15f * f, 0);
      pose.mulPose(Axis.ZP.rotationDegrees(90 * f));
    }
  }
}
