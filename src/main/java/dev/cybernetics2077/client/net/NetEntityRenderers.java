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
          && (e.kind() == 2 || super.shouldRender(e, f, x, y, z));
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
      if (e.kind() == 2
          && NetClient.inside()
          && NetClient.state.getBoolean("arena")
          && !e.guardian()) {
        var mc = Minecraft.getInstance();
        var s = NetClient.state;
        double now = mc.level.getGameTime() + partial;
        var rendered =
            new net.minecraft.world.phys.Vec3(
                net.minecraft.util.Mth.lerp(partial, e.xOld, e.getX()),
                net.minecraft.util.Mth.lerp(partial, e.yOld, e.getY()),
                net.minecraft.util.Mth.lerp(partial, e.zOld, e.getZ()));
        NetAiGeometry.serpent(
            dev.cybernetics2077.net.NetSerpent.clock(s, now),
            s.getInt("arenaX"),
            rendered,
            s.getLong("anchorUntil") > now,
            s.getInt("alarm"),
            p,
            buffers);
        return;
      }
      float t = e.tickCount + partial;
      p.pushPose();
      p.translate(0, 1.45 + java.lang.Math.sin(t * .018) * .09, 0);
      p.mulPose(Axis.YP.rotationDegrees(180 - yaw));
      NetAiGeometry.render(e.kind(), t, e.phase() == 1 || e.phase() == 2, p, buffers);
      p.popPose();
      super.render(e, yaw, partial, p, buffers, light);
    }
  }
}
