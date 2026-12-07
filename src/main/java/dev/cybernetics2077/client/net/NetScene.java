package dev.cybernetics2077.client.net;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.net.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.Matrix4f;

/** Four static GPU batches; surface detail is continuous shader work, never particle entities. */
@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class NetScene {
  private static VertexBuffer wall, floor, architecture;
  public static int lastVertices;

  private static VertexBuffer upload(boolean membrane) {
    try (var memory = new ByteBufferBuilder(4 * 1024 * 1024)) {
      var b =
          new BufferBuilder(
              memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      int count = 0;
      if (membrane) {
        for (int x = -512; x < 512; x += 4)
          for (int y = 96; y < 352; y += 8) {
            vertex(b, x, y, 128, x, y);
            vertex(b, x + 4, y, 128, x + 4, y);
            vertex(b, x + 4, y + 8, 128, x + 4, y + 8);
            vertex(b, x, y + 8, 128, x, y + 8);
            count += 4;
          }
      } else {
        vertex(b, -130, 97.012f, -64, -130, -64);
        vertex(b, -130, 97.012f, 320, -130, 320);
        vertex(b, 130, 97.012f, 320, 130, 320);
        vertex(b, 130, 97.012f, -64, 130, -64);
        count = 4;
      }
      var gpu = new VertexBuffer(VertexBuffer.Usage.STATIC);
      gpu.bind();
      gpu.upload(b.buildOrThrow());
      VertexBuffer.unbind();
      lastVertices += count;
      return gpu;
    }
  }

  private static void vertex(BufferBuilder b, float x, float y, float z, float u, float v) {
    b.addVertex(x, y, z).setUv(u, v).setColor(-1);
  }

  public static void reset() {
    if (wall != null) wall.close();
    if (floor != null) floor.close();
    if (architecture != null) architecture.close();
    wall = floor = architecture = null;
    lastVertices = 0;
  }

  private static void draw(
      VertexBuffer mesh,
      RenderType material,
      Matrix4f view,
      Matrix4f projection,
      int mode,
      float time,
      float contact,
      Vec3 eye) {
    material.setupRenderState();
    var s = NetMaterial.shader;
    s.safeGetUniform("NetTime").set(time);
    s.safeGetUniform("Mode").set((float) mode);
    s.safeGetUniform("Nearness").set((float) Math.exp(-Math.abs(eye.z - 128) / 24));
    s.safeGetUniform("Contact").set(contact);
    s.safeGetUniform("Eye").set((float) eye.x, (float) eye.y, (float) eye.z);
    mesh.bind();
    mesh.drawWithShader(view, projection, s);
    VertexBuffer.unbind();
    material.clearRenderState();
  }

  @SubscribeEvent
  public static void render(RenderLevelStageEvent e) {
    if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
        || !NetClient.inside()
        || NetMaterial.shader == null) return;
    var mc = Minecraft.getInstance();
    if (mc.player == null) return;
    if (wall == null) {
      wall = upload(true);
      floor = upload(false);
      architecture = buildArchitecture();
    }
    float time =
        (mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20f;
    var eye = e.getCamera().getPosition();
    var view =
        new Matrix4f(e.getModelViewMatrix())
            .translate((float) -eye.x, (float) -eye.y, (float) -eye.z);
    var state = NetClient.state;
    float contact = state.getLong("crossEnd") > mc.level.getGameTime() ? 1 : 0;
    draw(wall, NetMaterial.WALL, view, e.getProjectionMatrix(), 0, time, contact, eye);
    draw(wall, NetMaterial.GLOW, view, e.getProjectionMatrix(), 1, time, contact, eye);
    draw(floor, NetMaterial.GRID, view, e.getProjectionMatrix(), 2, time, 0, eye);
    draw(architecture, NetMaterial.GRID, view, e.getProjectionMatrix(), 3, time, 0, eye);
    telegraphs(e);
    landmarks(e);
    RenderSystem.setShaderColor(1, 1, 1, 1);
  }

  private static VertexBuffer buildArchitecture() {
    try (var memory = new ByteBufferBuilder(1024 * 1024)) {
      var b =
          new BufferBuilder(
              memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      for (int i = 0; i < NetChunkGenerator.SPIRE_X.length; i++) {
        float x = NetChunkGenerator.SPIRE_X[i],
            z = NetChunkGenerator.SPIRE_Z[i],
            top = NetChunkGenerator.SPIRE_TOP[i] + 1.03f;
        int color = z > 128 ? 0xffb32749 : 0xff246475;
        for (int side = 0; side < 4; side++)
          for (int rib = 0; rib <= 5; rib++) {
            float u = -5.53f + rib * 2.212f;
            float ax = side < 2 ? x + u : x + (side == 2 ? -5.53f : 5.53f),
                az = side < 2 ? z + (side == 0 ? -5.53f : 5.53f) : z + u;
            stroke(b, ax, 94, az, ax, top, az, .024f, color);
          }
        for (float y = 98; y <= top; y += 4) {
          float a = x - 5.53f, c = x + 5.53f, d = z - 5.53f, f = z + 5.53f;
          stroke(b, a, y, d, c, y, d, .032f, color);
          stroke(b, c, y, d, c, y, f, .032f, color);
          stroke(b, c, y, f, a, y, f, .032f, color);
          stroke(b, a, y, f, a, y, d, .032f, color);
        }
      }
      var gpu = new VertexBuffer(VertexBuffer.Usage.STATIC);
      gpu.bind();
      var mesh = b.buildOrThrow();
      lastVertices += mesh.drawState().vertexCount();
      gpu.upload(mesh);
      VertexBuffer.unbind();
      return gpu;
    }
  }

  private static void stroke(
      BufferBuilder b,
      float x,
      float y,
      float z,
      float a,
      float c,
      float d,
      float width,
      int color) {
    float dx = a - x, dy = c - y, dz = d - z;
    float len = (float) Math.sqrt(dx * dx + dz * dz);
    float nx = len > .001f ? -dz / len * width : width, nz = len > .001f ? dx / len * width : 0;
    point(b, x + nx, y, z + nz, color);
    point(b, a + nx, c, d + nz, color);
    point(b, a - nx, c, d - nz, color);
    point(b, x - nx, y, z - nz, color);
    float ny = dy == 0 ? width : 0;
    point(b, x, y + ny, z + width, color);
    point(b, a, c + ny, d + width, color);
    point(b, a, c - ny, d - width, color);
    point(b, x, y - ny, z - width, color);
  }

  private static void point(BufferBuilder b, float x, float y, float z, int color) {
    b.addVertex(x, y, z).setUv(0, 0).setColor(color);
  }

  private static void telegraphs(RenderLevelStageEvent e) {
    var mc = Minecraft.getInstance();
    var eye = e.getCamera().getPosition();
    var pose = new PoseStack();
    pose.translate(-eye.x, -eye.y, -eye.z);
    var out = mc.renderBuffers().bufferSource();
    var b = out.getBuffer(NetPolyMaterial.GLOW);
    var m = pose.last().pose();
    for (var entity : mc.level.entitiesForRendering())
      if (entity instanceof RogueAI ai && (ai.phase() == 1 || ai.phase() == 2)) {
        int period = ai.getHealth() < ai.getMaxHealth() * .5 ? 90 : 120,
            age = ai.pulseAge() % period;
        if (age < 1 || age > 51) continue;
        float charge = Math.min(1, age / 40f),
            fade = age <= 40 ? .18f + charge * .3f : (52 - age) / 12f;
        int tint = ((int) (fade * 255) << 24) | 0xff365d;
        float x = ai.targetX(), z = ai.targetZ(), y = 97.04f;
        if (ai.phase() == 1) {
          rectangle(b, m, x - 1.8f, y, z - 22, x + 1.8f, z + 22, (tint & 0xffffff) | 0x16000000);
          rectangle(b, m, x - 22, y, z - 1.8f, x + 22, z + 1.8f, (tint & 0xffffff) | 0x16000000);
          for (float edge : new float[] {-1.8f, 1.8f}) {
            rectangle(b, m, x + edge - .035f, y, z - 22, x + edge + .035f, z + 22, tint);
            rectangle(b, m, x - 22, y, z + edge - .035f, x + 22, z + edge + .035f, tint);
          }
        } else
          for (int i = 0; i < 96; i++) {
            double a = i * Math.PI / 48, c = (i + 1) * Math.PI / 48;
            float r = 5;
            b.addVertex(m, x + (float) Math.cos(a) * r, y, z + (float) Math.sin(a) * r)
                .setColor(tint);
            b.addVertex(m, x + (float) Math.cos(c) * r, y, z + (float) Math.sin(c) * r)
                .setColor(tint);
            b.addVertex(
                    m,
                    x + (float) Math.cos(c) * (r - .09f),
                    y,
                    z + (float) Math.sin(c) * (r - .09f))
                .setColor(tint);
            b.addVertex(
                    m,
                    x + (float) Math.cos(a) * (r - .09f),
                    y,
                    z + (float) Math.sin(a) * (r - .09f))
                .setColor(tint);
          }
      }
    out.endBatch(NetPolyMaterial.GLOW);
  }

  private static void rectangle(
      VertexConsumer b, Matrix4f m, float x, float y, float z, float a, float c, int color) {
    b.addVertex(m, x, y, z).setColor(color);
    b.addVertex(m, a, y, z).setColor(color);
    b.addVertex(m, a, y, c).setColor(color);
    b.addVertex(m, x, y, c).setColor(color);
  }

  private static void landmarks(RenderLevelStageEvent e) {
    var mc = Minecraft.getInstance();
    var eye = e.getCamera().getPosition();
    var pose = new PoseStack();
    pose.translate(-eye.x, -eye.y, -eye.z);
    for (int i = 0; i < 3; i++) {
      boolean beyond = NetClient.state.getBoolean("beyond");
      int x = beyond ? NetRuntime.echoX(i) : NetRules.RELAY_X[i],
          z = beyond ? NetRuntime.echoZ(i) : NetRules.RELAY_Z[i];
      int mask = NetClient.state.getInt(beyond ? "echoes" : "relays");
      label(
          e,
          pose,
          x + .5,
          98.6,
          z + .5,
          (mask & (1 << i)) != 0 ? "ECHO RETRIEVED" : "ECHO // 0" + (i + 1),
          beyond ? 0xffc286a5 : 0xff78bac7);
    }
    label(e, pose, .5, 98.7, 116.5, "BLACKWALL // INGRESS", 0xffc67695);
    label(e, pose, .5, 98.7, 186.5, "EMERGENCY EXTRACTION", 0xff78bac7);
    label(e, pose, .5, 98.7, 268.5, "PALINODE // ARCHIVE", 0xffc286a5);
  }

  private static void label(
      RenderLevelStageEvent e,
      PoseStack pose,
      double x,
      double y,
      double z,
      String text,
      int color) {
    var mc = Minecraft.getInstance();
    var eye = e.getCamera().getPosition();
    if (eye.distanceToSqr(new Vec3(x, y, z)) > 48 * 48) return;
    pose.pushPose();
    pose.translate(x, y, z);
    pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
    pose.scale(-.022f, -.022f, .022f);
    mc.font.drawInBatch(
        text,
        -mc.font.width(text) / 2f,
        0,
        color,
        false,
        pose.last().pose(),
        mc.renderBuffers().bufferSource(),
        net.minecraft.client.gui.Font.DisplayMode.NORMAL,
        0x60040c14,
        15728880);
    pose.popPose();
    mc.renderBuffers().bufferSource().endBatch();
  }

  @SubscribeEvent
  public static void fog(ViewportEvent.ComputeFogColor e) {
    if (NetClient.inside()) {
      e.setRed(.004f);
      e.setGreen(.006f);
      e.setBlue(.012f);
    }
  }

  @EventBusSubscriber(
      modid = Cybernetics2077.ID,
      value = Dist.CLIENT,
      bus = EventBusSubscriber.Bus.MOD)
  public static final class Setup {
    @SubscribeEvent
    public static void shaders(RegisterShadersEvent e) throws java.io.IOException {
      reset();
      NetMaterial.register(e);
    }

    @SubscribeEvent
    public static void dimension(RegisterDimensionSpecialEffectsEvent e) {
      e.register(
          Cybernetics2077.id("net"),
          new DimensionSpecialEffects(
              Float.NaN, false, DimensionSpecialEffects.SkyType.NONE, false, false) {
            @Override
            public Vec3 getBrightnessDependentFogColor(Vec3 c, float daylight) {
              return new Vec3(.004, .006, .012);
            }

            @Override
            public boolean isFoggyAt(int x, int z) {
              return false;
            }

            @Override
            public float[] getSunriseColor(float t, float partial) {
              return null;
            }
          });
    }
  }
}
