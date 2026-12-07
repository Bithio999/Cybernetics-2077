package dev.cybernetics2077.client.gorilla;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.*;
import dev.cybernetics2077.cyberware.MantisVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** The native humanoid shoulder animation stays attached to a real replacement hand. */
@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class GorillaMobLayer<T extends LivingEntity, M extends EntityModel<T>>
    extends RenderLayer<T, M> {
  public GorillaMobLayer(RenderLayerParent<T, M> parent) {
    super(parent);
  }

  @Override
  public void render(
      PoseStack p,
      MultiBufferSource buffers,
      int light,
      T mob,
      float limb,
      float amount,
      float partial,
      float age,
      float yaw,
      float pitch) {
    var state = CyberwareClient.state(mob.getId());
    if (mob.isInvisible()
        || !state.getBoolean("gorilla")
        || !(getParentModel() instanceof HumanoidModel<?> model)) return;
    var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(mob);
    var texture = renderer.getTextureLocation(mob);
    for (boolean left : new boolean[] {false, true}) {
      var part = left ? model.leftArm : model.rightArm;
      p.pushPose();
      float attackAge =
          (mob.level().getGameTime() - state.getLong("attack") + partial)
              * Math.max(.1f, state.getFloat("meleeRate"));
      var motion =
          GorillaMotion.arm(
              left,
              !left,
              false,
              1,
              attackAge,
              state.getInt("combo"),
              0,
              false,
              mob.tickCount + partial);
      boolean intrusion =
          dev.cybernetics2077.client.ultimate.UltimateVisuals.visualKind(mob) != null;
      if (intrusion) part.translateAndRotate(p);
      else {
        p.translate(part.x / 16, part.y / 16, part.z / 16);
        p.mulPose(
            new org.joml.Matrix4f()
                .rotateX((float) Math.toRadians(mob.getXRot()))
                .mul(GorillaArmRig.world(left, false, motion)));
      }
      NativeArmSkin.replacementArm(
          p,
          buffers.getBuffer(RenderType.entityCutoutNoCull(texture)),
          light,
          part,
          left,
          .395f,
          GorillaArmRig.elbow(motion),
          GorillaArmRig.ELBOW);
      p.mulPose(GorillaArmRig.elbow(motion));
      GorillaMesh.hardware(
          p,
          buffers,
          light,
          left,
          1,
          motion.trail(),
          dev.cybernetics2077.client.temporal.SandevistanTrails.capturing
              || Minecraft.getInstance()
                      .gameRenderer
                      .getMainCamera()
                      .getPosition()
                      .distanceToSqr(mob.position())
                  > 144,
          MantisVariant.of(state.getInt("gorillaVariant")),
          mob.tickCount + partial);
      p.popPose();
    }
  }

  private record Mask(LivingEntity entity, HumanoidModel<?> model, boolean left, boolean right) {
    void restore() {
      model.leftArm.visible = left;
      model.rightArm.visible = right;
    }
  }

  private static final java.util.Deque<Mask> MASKS = new java.util.ArrayDeque<>();

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void before(RenderLivingEvent.Pre<?, ?> e) {
    if (!dev.cybernetics2077.client.temporal.SandevistanTrails.capturing)
      while (!MASKS.isEmpty()) MASKS.pop().restore();
    if (e.getEntity() instanceof AbstractClientPlayer
        || !CyberwareClient.state(e.getEntity().getId()).getBoolean("gorilla")
        || !(e.getRenderer().getModel() instanceof HumanoidModel<?> model)) return;
    MASKS.push(new Mask(e.getEntity(), model, model.leftArm.visible, model.rightArm.visible));
    model.leftArm.visible = model.rightArm.visible = false;
  }

  @SubscribeEvent
  public static void after(RenderLivingEvent.Post<?, ?> e) {
    if (!MASKS.isEmpty() && MASKS.peek().entity == e.getEntity()) MASKS.pop().restore();
  }
}
