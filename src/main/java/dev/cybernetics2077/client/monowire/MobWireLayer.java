package dev.cybernetics2077.client.monowire;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cybernetics2077.client.mantis.CyberwareClient;
import dev.cybernetics2077.cyberware.MantisVariant;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.*;
import org.joml.*;

public final class MobWireLayer<T extends LivingEntity, M extends EntityModel<T>>
    extends RenderLayer<T, M> {
  public MobWireLayer(RenderLayerParent<T, M> parent) {
    super(parent);
  }

  @Override
  public void render(
      PoseStack p,
      MultiBufferSource buffers,
      int light,
      T mob,
      float swing,
      float amount,
      float partial,
      float age,
      float yaw,
      float pitch) {
    var data = CyberwareClient.state(mob.getId());
    if (mob.isInvisible()
        || !data.getBoolean("monowire")
        || !(getParentModel() instanceof ArmedModel armed)) return;
    var inverse = new Matrix4f(p.last().pose()).invert();
    Vector3f a = null, b = null;
    for (var arm : HumanoidArm.values()) {
      p.pushPose();
      armed.translateToHand(arm, p);
      p.translate(0, -.625, 0);
      MonowireMesh.hardware(
          p,
          buffers,
          light,
          1,
          mob.getAttackAnim(partial),
          true,
          MantisVariant.of(data.getInt("wireVariant")));
      var anchor =
          new Matrix4f(inverse)
              .mul(p.last().pose())
              .transformPosition(new Vector3f(0, .544f, .17f));
      if (arm == HumanoidArm.LEFT) a = anchor;
      else b = anchor;
      p.popPose();
    }
    if (dev.cybernetics2077.client.temporal.SandevistanTrails.capturing) return;
    p.pushPose();
    p.scale(1, -1, 1);
    a.y = -a.y;
    b.y = -b.y;
    float motion = mob.getAttackAnim(partial) * 14;
    MonowireMesh.wire(
        p,
        buffers,
        a,
        b,
        motion == 0 ? 100 : motion,
        data.getInt("wireCombo"),
        0,
        mob.tickCount + partial,
        1,
        dev.cybernetics2077.cyberware.MonowireItem.filamentColor(
            MantisVariant.of(data.getInt("wireVariant"))),
        true,
        6);
    p.popPose();
  }
}
