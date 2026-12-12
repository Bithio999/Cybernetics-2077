package dev.cybernetics2077.client.net;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.net.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(
    modid = Cybernetics2077.ID,
    value = Dist.CLIENT,
    bus = EventBusSubscriber.Bus.MOD)
public final class NetEntityRenderers {
  @SubscribeEvent
  public static void register(EntityRenderersEvent.RegisterRenderers e) {
    e.registerEntityRenderer(NetContent.BODY.get(), BodyRenderer::new);
    e.registerEntityRenderer(NetContent.ROGUE.get(), RogueRenderer::new);
  }

  public static final class BodyRenderer
      extends HumanoidMobRenderer<NetBody, PlayerModel<NetBody>> {
    BodyRenderer(EntityRendererProvider.Context c) {
      super(
          c,
          new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false) {
            @Override
            public void setupAnim(NetBody e, float a, float b, float age, float yaw, float pitch) {
              super.setupAnim(e, a, 0, age, 0, 15);
              head.xRot = .45f;
              hat.copyFrom(head);
              leftArm.xRot = rightArm.xRot = -.9f;
              leftLeg.xRot = rightLeg.xRot = -1.4f;
              leftLeg.yRot = .1f;
              rightLeg.yRot = -.1f;
            }
          },
          .35f);
    }

    @Override
    public void render(
        NetBody e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      pose.pushPose();
      pose.translate(0, -.55, 0);
      super.render(e, yaw, partial, pose, buffers, light);
      pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(NetBody e) {
      var c = Minecraft.getInstance().getConnection();
      var info = c == null || e.owner() == null ? null : c.getPlayerInfo(e.owner());
      return info != null
          ? info.getSkin().texture()
          : DefaultPlayerSkin.get(e.owner() == null ? e.getUUID() : e.owner()).texture();
    }
  }

  public static final class RogueRenderer extends EntityRenderer<RogueAI> {
    private final RogueMesh.Batch batch = new RogueMesh.Batch();

    RogueRenderer(EntityRendererProvider.Context c) {
      super(c);
      shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(
        RogueAI e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
      var p = Minecraft.getInstance().player;
      return p != null
          && (!NetClient.state.getBoolean("arena")
              || Math.abs(e.getX() - NetClient.state.getInt("arenaX")) < 60)
          && (e.kind() == 2
              || (e.shouldRender(x, y, z) && f.isVisible(e.getBoundingBox().inflate(2.4))));
    }

    @Override
    protected boolean shouldShowName(RogueAI e) {
      return false;
    }

    @Override
    public ResourceLocation getTextureLocation(RogueAI e) {
      return Cybernetics2077.id("textures/item/rogue_ai_fragment.png");
    }

    @Override
    public void render(
        RogueAI e, float yaw, float partial, PoseStack p, MultiBufferSource buffers, int light) {
      var mc = Minecraft.getInstance();
      var s = NetClient.state;
      double now = e.level().getGameTime() + (double) partial;
      var rendered = e.getPosition(partial);
      if (e.kind() == 2 && NetClient.inside() && s.getBoolean("arena") && !e.guardian()) {
        VoraxModel.render(s, now, rendered, p, batch);
      } else {
        float t = e.tickCount + partial;
        double height = 1.45 + Math.sin(t * .036) * .09;
        p.pushPose();
        p.translate(0, height, 0);
        // The static avatars watch the runner. Their body yaw is often stale on a stationary mob.
        var toPlayer = mc.player.getEyePosition(partial).subtract(rendered).subtract(0, height, 0);
        if (toPlayer.horizontalDistanceSqr() > .01)
          p.mulPose(Axis.YP.rotation((float) Math.atan2(-toPlayer.x, -toPlayer.z)));
        p.mulPose(
            Axis.XP.rotation(
                (float)
                    Math.clamp(Math.atan2(toPlayer.y, toPlayer.horizontalDistance()), -.68, .68)));
        if (e.kind() == 0) NetAiGeometry.palinode(p, batch, s, now, t);
        else if (e.kind() == 1) NetAiGeometry.mercator(p, batch, s, t);
        else VoraxModel.isolated(p, batch, t);
        p.popPose();
      }
      batch.draw(buffers);
      super.render(e, yaw, partial, p, buffers, light);
    }
  }
}
