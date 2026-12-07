package dev.cybernetics2077.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cybernetics2077.client.ultimate.UltimateVisuals;
import dev.cybernetics2077.deck.QuickhackKind;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class UltimateHumanoidMixin {
  @Inject(
      method =
          "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V",
              shift = At.Shift.AFTER))
  private void cybernetics$intrusion(
      LivingEntity entity,
      float yaw,
      float partial,
      PoseStack pose,
      MultiBufferSource buffers,
      int light,
      CallbackInfo ci) {
    if (!(((LivingEntityRenderer<?, ?>) (Object) this).getModel()
        instanceof HumanoidModel<?> model)) return;
    if (!entity.isAlive()) return;
    var kind = UltimateVisuals.visualKind(entity);
    if (kind == null) return;
    float f = UltimateVisuals.amount(entity, partial);
    if (kind == QuickhackKind.SUICIDE) {
      var arm = entity.getMainArm() == HumanoidArm.LEFT ? model.leftArm : model.rightArm;
      var rest = entity.getMainArm() == HumanoidArm.LEFT ? model.rightArm : model.leftArm;
      rest.xRot *= 1 - f;
      rest.yRot *= 1 - f;
      rest.zRot *= 1 - f;
      float side = entity.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
      arm.xRot = arm.xRot * (1 - f) - 1.95f * f;
      arm.yRot = arm.yRot * (1 - f) + side * .8f * f;
      arm.zRot = arm.zRot * (1 - f) + side * .18f * f;
      model.head.xRot = model.head.xRot * (1 - f) + .25f * f;
    } else if (kind == QuickhackKind.SYSTEM_COLLAPSE) {
      model.head.xRot = model.head.xRot * (1 - f) + .55f * f;
      model.leftArm.xRot *= 1 - f;
      model.rightArm.xRot *= 1 - f;
      model.leftLeg.xRot *= 1 - f;
      model.rightLeg.xRot *= 1 - f;
    }
  }
}
