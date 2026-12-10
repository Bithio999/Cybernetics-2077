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
import org.joml.*;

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
    private static final float PHI = (1 + (float) java.lang.Math.sqrt(5)) / 2;
    private static final float[][] V = {
      {-1, PHI, 0},
      {1, PHI, 0},
      {-1, -PHI, 0},
      {1, -PHI, 0},
      {0, -1, PHI},
      {0, 1, PHI},
      {0, -1, -PHI},
      {0, 1, -PHI},
      {PHI, 0, -1},
      {PHI, 0, 1},
      {-PHI, 0, -1},
      {-PHI, 0, 1}
    };
    private static final int[][] F = {
      {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4}, {11, 10, 2},
      {10, 7, 6}, {7, 1, 8}, {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5},
      {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
    };

    RogueRenderer(EntityRendererProvider.Context c) {
      super(c);
      shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(RogueAI e) {
      return Cybernetics2077.id("textures/item/rogue_ai_fragment.png");
    }

    private static void q(
        VertexConsumer b, Matrix4f m, Vector3f a, Vector3f c, Vector3f d, Vector3f e, int color) {
      for (var v : new Vector3f[] {a, c, d, e}) b.addVertex(m, v.x, v.y, v.z).setColor(color);
    }

    private static Vector3f v(int i, float size) {
      return new Vector3f(V[i][0], V[i][1], V[i][2]).normalize(size);
    }

    private static void ico(VertexConsumer b, Matrix4f m, float size, int color, boolean facets) {
      for (int i = 0; i < F.length; i++) {
        var a = v(F[i][0], size);
        var c = v(F[i][1], size);
        var d = v(F[i][2], size);
        if (facets) q(b, m, a, c, d, d, color);
        else
          for (var edge : new Vector3f[][] {{a, c}, {c, d}, {d, a}}) {
            var normal = new Vector3f(edge[0]).cross(edge[1]).normalize(.012f);
            q(
                b,
                m,
                new Vector3f(edge[0]).sub(normal),
                new Vector3f(edge[1]).sub(normal),
                new Vector3f(edge[1]).add(normal),
                new Vector3f(edge[0]).add(normal),
                color);
          }
      }
    }

    @Override
    public void render(
        RogueAI e, float yaw, float partial, PoseStack p, MultiBufferSource buffers, int light) {
      float t = e.tickCount + partial;
      int accent =
          (dev.cybernetics2077.forbidden.ForbiddenKind.byIndex(e.kind()).color & 0xffffff)
              | 0xc0000000;
      p.pushPose();
      p.translate(0, 1.5 + java.lang.Math.sin(t * .025) * .12, 0);
      p.mulPose(Axis.YP.rotation(t * .008f));
      p.mulPose(Axis.ZP.rotation(.19f));
      ico(buffers.getBuffer(NetPolyMaterial.SOLID), p.last().pose(), .7f, 0xfa05070d, true);
      ico(buffers.getBuffer(NetPolyMaterial.GLOW), p.last().pose(), .72f, accent, false);
      p.pushPose();
      p.mulPose(Axis.YP.rotation(-t * .019f));
      p.mulPose(Axis.XP.rotation(.7f));
      ico(
          buffers.getBuffer(NetPolyMaterial.GLOW),
          p.last().pose(),
          1.06f,
          accent & 0x65ffffff,
          false);
      p.popPose();
      if (e.kind() == 0) {
        for (int axis = 0; axis < 3; axis++) {
          p.pushPose();
          p.mulPose(Axis.XP.rotation(axis * 1.05f));
          p.mulPose(Axis.ZP.rotation(axis * .7f + t * .003f));
          var b = buffers.getBuffer(NetPolyMaterial.GLOW);
          for (int i = 0; i < 96; i++) {
            if (i % 16 >= 11) continue;
            float a = i * (float) (java.lang.Math.PI * 2 / 96) + t * .006f,
                c = a + (float) (java.lang.Math.PI * 2 / 96);
            float r = 1.24f + axis * .11f;
            q(
                b,
                p.last().pose(),
                new Vector3f(
                    (float) java.lang.Math.cos(a) * r, -.008f, (float) java.lang.Math.sin(a) * r),
                new Vector3f(
                    (float) java.lang.Math.cos(c) * r, -.008f, (float) java.lang.Math.sin(c) * r),
                new Vector3f(
                    (float) java.lang.Math.cos(c) * r, .008f, (float) java.lang.Math.sin(c) * r),
                new Vector3f(
                    (float) java.lang.Math.cos(a) * r, .008f, (float) java.lang.Math.sin(a) * r),
                accent);
          }
          p.popPose();
        }

      } else if (e.kind() == 1) {
        for (int i = 0; i < 5; i++) {
          p.pushPose();
          float a = i * (float) (java.lang.Math.PI * 2 / 5) - t * .003f;
          p.translate(
              java.lang.Math.cos(a) * 1.55,
              java.lang.Math.sin(t * .015 + i) * .22,
              java.lang.Math.sin(a) * 1.55);
          p.mulPose(Axis.YP.rotation(-a));
          var b = buffers.getBuffer(NetPolyMaterial.GLOW);
          for (int j = 0; j < 5; j++) {
            float y = -.45f + j * .19f;
            q(
                b,
                p.last().pose(),
                new Vector3f(-.34f, y, 0),
                new Vector3f(.34f, y, 0),
                new Vector3f(.34f, y + .024f, 0),
                new Vector3f(-.34f, y + .024f, 0),
                accent);
          }
          q(
              buffers.getBuffer(NetPolyMaterial.SOLID),
              p.last().pose(),
              new Vector3f(-.4f, -.55f, .01f),
              new Vector3f(.4f, -.55f, .01f),
              new Vector3f(.4f, .55f, .01f),
              new Vector3f(-.4f, .55f, .01f),
              0xe0111015);
          p.popPose();
        }
      } else {
        var b = buffers.getBuffer(NetPolyMaterial.GLOW);
        for (int i = 0; i < 8; i++) {
          p.pushPose();
          p.mulPose(Axis.YP.rotation(i * (float) java.lang.Math.PI / 4 + t * .002f));
          p.mulPose(Axis.ZP.rotation(i % 2 == 0 ? .5f : -.5f));
          q(
              b,
              p.last().pose(),
              new Vector3f(.4f, -.14f, 0),
              new Vector3f(2.15f, 0, 0),
              new Vector3f(.4f, .14f, 0),
              new Vector3f(.4f, .14f, 0),
              accent);
          p.popPose();
        }
      }
      for (int i = 0; i < 6; i++) {
        p.pushPose();
        float a = (float) (i * java.lang.Math.PI / 3) + t * .004f;
        p.translate(
            java.lang.Math.cos(a) * 1.65,
            java.lang.Math.sin(t * .018 + i) * .4,
            java.lang.Math.sin(a) * 1.65);
        p.mulPose(Axis.XP.rotation(t * .021f));
        ico(buffers.getBuffer(NetPolyMaterial.GLOW), p.last().pose(), .17f, accent, false);
        p.popPose();
      }
      p.popPose();
      super.render(e, yaw, partial, p, buffers, light);
    }
  }
}
