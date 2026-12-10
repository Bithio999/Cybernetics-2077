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

  public record ProcessLabel(float x, float y, String text, int color) {}

  public static final java.util.List<ProcessLabel> labels = new java.util.ArrayList<>();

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
    s.safeGetUniform("Signal")
        .set((float) (NetClient.state.getBoolean("arena") ? NetClient.state.getInt("kind") : -1));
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
    labels.clear();
    float contact = state.getLong("crossEnd") > mc.level.getGameTime() ? 1 : 0;
    if (!state.getBoolean("arena")) {
      draw(wall, NetMaterial.WALL, view, e.getProjectionMatrix(), 0, time, contact, eye);
      draw(wall, NetMaterial.GLOW, view, e.getProjectionMatrix(), 1, time, contact, eye);
      draw(floor, NetMaterial.GRID, view, e.getProjectionMatrix(), 2, time, 0, eye);
    } else {
      float origin = state.getInt("arenaX");
      var shifted = new Matrix4f(view).translate(origin, 0, 0);
      var local = eye.subtract(origin, 0, 0);
      draw(floor, NetMaterial.GRID, shifted, e.getProjectionMatrix(), 4, time, 0, local);
      draw(architecture, NetMaterial.GRID, shifted, e.getProjectionMatrix(), 3, time, 0, local);
      processes(e);
      var projection = new Matrix4f(e.getProjectionMatrix()).mul(view);
      int kind = state.getInt("kind");
      for (int i = 0; i < 4; i++) {
        String label = NetEncounter.letter(i);
        if (kind == 1) label += " / " + (i == 0 ? "INTAKE" : i == 3 ? "LEDGER" : "ENDPOINT");
        else if (kind == 2 && i == state.getInt("predictionNode"))
          label +=
              " / "
                  + (state.getLong("exposedUntil") > mc.level.getGameTime()
                      ? "EXPOSED"
                      : "PREDICTION");
        project(
            projection,
            origin + NetEncounter.NODE_X[i] + .5f,
            100.4f,
            NetEncounter.NODE_Z[i] + .5f,
            label,
            dev.cybernetics2077.forbidden.ForbiddenKind.byIndex(kind).color);
      }
      project(projection, origin + .5f, 99, 268.5f, "RETURN", 0xff88cad5);
    }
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

  private static void processes(RenderLevelStageEvent e) {
    var mc = Minecraft.getInstance();
    var state = NetClient.state;
    var eye = e.getCamera().getPosition();
    var pose = new PoseStack();
    pose.translate(-eye.x, -eye.y, -eye.z);
    var buffers = mc.renderBuffers().bufferSource();
    var out = buffers.getBuffer(NetPolyMaterial.GLOW);
    var m = pose.last().pose();
    long now = mc.level.getGameTime();
    float t = (now + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20f;
    int origin = state.getInt("arenaX"), kind = state.getInt("kind");
    int color = dev.cybernetics2077.forbidden.ForbiddenKind.byIndex(kind).color;
    int[] order = state.getIntArray("order");
    int demo =
        state.getLong("demoUntil") > now && order.length == 4
            ? order[Math.clamp((int) ((now - (state.getLong("demoUntil") - 80)) / 20), 0, 3)]
            : -1;
    for (int i = 0; i < 4; i++) {
      float x = origin + NetEncounter.NODE_X[i] + .5f, z = NetEncounter.NODE_Z[i] + .5f, y = 98.1f;
      boolean anchored = state.getLong("anchorUntil") > now && state.getInt("anchorNode") == i,
          exposed =
              kind == 2
                  && state.getLong("exposedUntil") > now
                  && state.getInt("predictionNode") == i;
      int tint = (color & 0xffffff) | 0xb0000000;
      if (i == demo || anchored || exposed) tint = 0xffdcfaff;
      for (int k = 0; k < 4; k++) {
        double a = Math.PI / 2 * k + Math.PI / 4, b = a + Math.PI / 2;
        float r = .78f;
        line(
            out,
            m,
            x + (float) Math.cos(a) * r,
            y,
            z + (float) Math.sin(a) * r,
            x + (float) Math.cos(b) * r,
            y,
            z + (float) Math.sin(b) * r,
            .025f,
            tint);
        line(
            out,
            m,
            x + (float) Math.cos(a) * r,
            y,
            z + (float) Math.sin(a) * r,
            x,
            y + 1.2f,
            z,
            .018f,
            tint);
        line(
            out,
            m,
            x + (float) Math.cos(a) * r,
            y,
            z + (float) Math.sin(a) * r,
            x,
            y - .7f,
            z,
            .018f,
            tint);
      }
      ring(out, m, x, 97.04f, z, 1.3f, .025f, (color & 0xffffff) | 0x70000000);
      if (anchored)
        for (int k = 0; k < 3; k++) ring(out, m, x, y - .4f + k * .4f, z, 1.05f, .035f, 0xc098f5eb);
      if (i == demo)
        ring(out, m, x, y + .3f, z, 1.6f + (float) Math.sin(t * 3) * .1f, .04f, 0xb0d8ffff);
    }
    if (kind == 0 && order.length == 4) {
      int count =
          state.getLong("demoUntil") > now
              ? Math.clamp((int) ((now - (state.getLong("demoUntil") - 80)) / 20) + 1, 0, 4)
              : state.getInt("route");
      for (int i = 1; i < count; i++) route(out, m, origin, order[i - 1], order[i], t, color);
    }
    if (kind == 1 && state.getInt("sourceNode") == 0) {
      for (int i = 1; i <= 2; i++)
        route(out, m, origin, 0, i, t, state.getLong("badFlowUntil") > now ? 0xffec4b6e : color);
    }
    if (kind == 2) {
      boolean warning = state.getLong("impactAt") > now, flash = state.getLong("flashUntil") > now;
      if (warning || flash) {
        float x = (float) state.getDouble("aimX"), z = (float) state.getDouble("aimZ"), y = 97.045f;
        int tint = warning ? 0xfff6cf80 : 0xffffffff;
        if (state.getInt("pattern") == 1) {
          rect(out, m, x - 1.8f, y, z - 22, x + 1.8f, z + 22, 0x38ffb65a);
          rect(out, m, x - 22, y, z - 1.8f, x + 22, z + 1.8f, 0x38ffb65a);
          for (float edge : new float[] {-1.8f, 1.8f}) {
            rect(out, m, x + edge - .075f, y, z - 22, x + edge + .075f, z + 22, tint);
            rect(out, m, x - 22, y, z + edge - .075f, x + 22, z + edge + .075f, tint);
          }
        } else {
          ring(out, m, x, y, z, 5, .08f, tint);
          ring(out, m, x, y, z, 4.75f, .025f, 0x70f6cf80);
        }
        // A bounded wire avatar marks the prediction, anchored in world coordinates.
        for (float side : new float[] {-.3f, .3f}) {
          line(out, m, x + side, 97.1f, z, x + side, 98.5f, z, .018f, 0x805ce7e6);
          line(out, m, x + side, 98.45f, z, x - side, 98.45f, z, .018f, 0x805ce7e6);
        }
        ring(out, m, x, 98.7f, z, .22f, .02f, 0x805ce7e6);
      }
    }
    buffers.endBatch(NetPolyMaterial.GLOW);
  }

  private static void route(
      VertexConsumer b, Matrix4f m, int origin, int from, int to, float t, int color) {
    float x = origin + NetEncounter.NODE_X[from] + .5f,
        z = NetEncounter.NODE_Z[from] + .5f,
        a = origin + NetEncounter.NODE_X[to] + .5f,
        c = NetEncounter.NODE_Z[to] + .5f;
    for (int k = 0; k < 24; k++) {
      float p = k / 24f, q = (k + 1) / 24f;
      line(
          b,
          m,
          x + (a - x) * p,
          98.2f + (float) Math.sin(Math.PI * p) * 1.4f,
          z + (c - z) * p,
          x + (a - x) * q,
          98.2f + (float) Math.sin(Math.PI * q) * 1.4f,
          z + (c - z) * q,
          .018f,
          (color & 0xffffff) | 0x70000000);
    }
    float p = (t * .5f) % 1;
    float px = x + (a - x) * p,
        pz = z + (c - z) * p,
        y = 98.2f + (float) Math.sin(Math.PI * p) * 1.4f;
    line(b, m, px - .12f, y, pz, px + .12f, y, pz, .07f, 0xffe2ffff);
  }

  private static void line(
      VertexConsumer b,
      Matrix4f m,
      float x,
      float y,
      float z,
      float a,
      float c,
      float d,
      float width,
      int color) {
    var v = new org.joml.Vector3f(a - x, c - y, d - z);
    if (v.lengthSquared() < .0001) return;
    var side = new org.joml.Vector3f(v).cross(0, 1, 0);
    if (side.lengthSquared() < .0001) side.set(width, 0, 0);
    else side.normalize(width);
    b.addVertex(m, x + side.x, y + side.y, z + side.z).setColor(color);
    b.addVertex(m, a + side.x, c + side.y, d + side.z).setColor(color);
    b.addVertex(m, a - side.x, c - side.y, d - side.z).setColor(color);
    b.addVertex(m, x - side.x, y - side.y, z - side.z).setColor(color);
  }

  private static void ring(
      VertexConsumer b,
      Matrix4f m,
      float x,
      float y,
      float z,
      float radius,
      float width,
      int color) {
    for (int i = 0; i < 64; i++) {
      double a = i * Math.PI / 32, c = (i + 1) * Math.PI / 32;
      line(
          b,
          m,
          x + (float) Math.cos(a) * radius,
          y,
          z + (float) Math.sin(a) * radius,
          x + (float) Math.cos(c) * radius,
          y,
          z + (float) Math.sin(c) * radius,
          width,
          color);
    }
  }

  private static void rect(
      VertexConsumer b, Matrix4f m, float x, float y, float z, float a, float c, int color) {
    b.addVertex(m, x, y, z).setColor(color);
    b.addVertex(m, a, y, z).setColor(color);
    b.addVertex(m, a, y, c).setColor(color);
    b.addVertex(m, x, y, c).setColor(color);
  }

  private static void project(Matrix4f matrix, float x, float y, float z, String text, int color) {
    var clip = new org.joml.Vector4f(x, y, z, 1).mul(matrix);
    if (clip.w <= 0) return;
    float sx = clip.x / clip.w * .5f + .5f, sy = .5f - clip.y / clip.w * .5f;
    if (sx > .02f && sx < .98f && sy > .12f && sy < .68f)
      labels.add(new ProcessLabel(sx, sy, text, color));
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
