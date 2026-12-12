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

/** Static GPU meshes. Fold motion, filaments and shed light are animated on the GPU. */
@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class NetScene {
  private static VertexBuffer wall,
      floor,
      architecture,
      sky,
      fragments,
      touch,
      stageFloor,
      stageFrame;
  private static int stageKind = -1, stageVertices;
  public static int lastVertices;

  private static VertexBuffer upload(boolean membrane) {
    try (var memory = new ByteBufferBuilder(4 * 1024 * 1024)) {
      var b =
          new BufferBuilder(
              memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      if (membrane) {
        // Mirror a single subdivision schedule. Every strip shares its edge vertices.
        for (int side : new int[] {-1, 1})
          for (int u = 0; u < 512; ) {
            int step = u < 64 ? 1 : u < 96 ? 2 : u < 160 ? 4 : 16;
            float x = side * u, next = side * (u + step);
            for (int y = 96; y < 192; ) {
              int dy = y < 160 ? 1 : 4;
              vertex(b, x, y, 128, x, y);
              vertex(b, next, y, 128, next, y);
              vertex(b, next, y + dy, 128, next, y + dy);
              vertex(b, x, y + dy, 128, x, y + dy);
              y += dy;
            }
            u += step;
          }
      } else {
        vertex(b, -44, 97.012f, 64, -44, 64);
        vertex(b, -44, 97.012f, 145, -44, 145);
        vertex(b, 45, 97.012f, 145, 45, 145);
        vertex(b, 45, 97.012f, 64, 45, 64);
      }
      return uploadMesh(b);
    }
  }

  private static void vertex(BufferBuilder b, float x, float y, float z, float u, float v) {
    b.addVertex(x, y, z).setUv(u, v).setColor(-1);
  }

  public static void reset() {
    if (sky != null) sky.close();
    if (fragments != null) fragments.close();
    if (touch != null) touch.close();
    sky = fragments = touch = null;
    if (wall != null) wall.close();
    if (floor != null) floor.close();
    if (architecture != null) architecture.close();
    if (stageFloor != null) stageFloor.close();
    if (stageFrame != null) stageFrame.close();
    stageFloor = stageFrame = null;
    stageKind = -1;
    stageVertices = 0;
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
    s.safeGetUniform("Contact").set(contact);
    s.safeGetUniform("Eye").set((float) eye.x, (float) eye.y, (float) eye.z);
    mesh.bind();
    mesh.drawWithShader(view, projection, s);
    VertexBuffer.unbind();
    material.clearRenderState();
  }

  static void exterior(Matrix4f view, Matrix4f projection, float time, float contact, Vec3 eye) {
    draw(wall, NetMaterial.WALL, view, projection, 0, time, contact, eye);
    // Draw the far background after the opaque membrane so it can be depth rejected.
    draw(sky, NetMaterial.GRID, view, projection, 5, time, 0, eye);
    draw(wall, NetMaterial.GLOW, view, projection, 1, time, contact, eye);
    draw(fragments, NetMaterial.GLOW, view, projection, 6, time, 0, eye);
    draw(floor, NetMaterial.GRID, view, projection, 2, time, 0, eye);
    draw(architecture, NetMaterial.GRID, view, projection, 3, time, 0, eye);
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
      sky = atmosphere(false);
      fragments = atmosphere(true);
      try (var memory = new ByteBufferBuilder(128)) {
        var b =
            new BufferBuilder(
                memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        vertex(b, -1, -1, 0, -1, -1);
        vertex(b, 1, -1, 0, 1, -1);
        vertex(b, 1, 1, 0, 1, 1);
        vertex(b, -1, 1, 0, -1, 1);
        touch = uploadMesh(b);
      }
    }
    float time =
        (mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false)) / 20f;
    var eye = e.getCamera().getPosition();
    var view =
        new Matrix4f(e.getModelViewMatrix())
            .translate((float) -eye.x, (float) -eye.y, (float) -eye.z);
    var state = NetClient.state;
    float contact =
        state.getLong("crossEnd") > mc.level.getGameTime()
            ? Math.clamp(
                (mc.level.getGameTime()
                        - state.getLong("crossStart")
                        + e.getPartialTick().getGameTimeDeltaPartialTick(false))
                    / NetRules.CROSS_TICKS,
                0,
                1)
            : 0;
    if (state.getLong("crossEnd") > mc.level.getGameTime()
        && mc.options.getCameraType().isFirstPerson()) {
      // Keep the surface registered to the reaching hand while the far chunks stream in.
      // The server holds the camera 2.1 blocks from the wall on either side of the transfer.
      boolean beyond = state.getBoolean("arena");
      double x = mc.player.getX() - (beyond ? state.getInt("arenaX") : 0);
      var heldEye = new Vec3(Math.clamp(x, -3.5, 3.5), 98.62, beyond ? 130.1 : 125.9);
      draw(touch, NetMaterial.WALL, view, e.getProjectionMatrix(), 7, time, contact, heldEye);
    } else if (!state.getBoolean("arena")) {
      exterior(view, e.getProjectionMatrix(), time, contact, eye);
    } else {
      float origin = state.getInt("arenaX");
      var shifted = new Matrix4f(view).translate(origin, 0, 0);
      var local = eye.subtract(origin, 0, 0);
      int kind = state.getInt("kind");
      if (stageKind != kind) {
        if (stageFloor != null) stageFloor.close();
        if (stageFrame != null) stageFrame.close();
        lastVertices -= stageVertices;
        int before = lastVertices;
        stageFloor = buildStage(kind, false);
        stageFrame = buildStage(kind, true);
        stageVertices = lastVertices - before;
        stageKind = kind;
      }
      draw(stageFloor, NetMaterial.GRID, shifted, e.getProjectionMatrix(), 4, time, 0, local);
      draw(stageFrame, NetMaterial.GRID, shifted, e.getProjectionMatrix(), 3, time, 0, local);
      // On arrival the same membrane is still in front of the touching hand, facing back.
      var boundary = new Matrix4f(shifted).translate(0, 0, 80);
      var boundaryEye = local.subtract(0, 0, 80);
      draw(
          wall, NetMaterial.WALL, boundary, e.getProjectionMatrix(), 0, time, contact, boundaryEye);
      draw(
          wall, NetMaterial.GLOW, boundary, e.getProjectionMatrix(), 1, time, contact, boundaryEye);

      draw(fragments, NetMaterial.GLOW, boundary, e.getProjectionMatrix(), 6, time, 0, boundaryEye);
      if (kind <= 1)
        NetFields.render(
            state,
            mc.level.getGameTime() + (double) e.getPartialTick().getGameTimeDeltaPartialTick(false),
            shifted,
            e.getProjectionMatrix(),
            local);
      processes(e);
    }
    RenderSystem.setShaderColor(1, 1, 1, 1);
  }

  private static VertexBuffer buildStage(int kind, boolean frame) {
    try (var memory = new ByteBufferBuilder(2 * 1024 * 1024)) {
      var b =
          new BufferBuilder(
              memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      int color = dev.cybernetics2077.forbidden.ForbiddenKind.byIndex(kind).color;
      if (kind == 2) towerStage(b, frame, color);
      else
        for (int x = -28; x <= 28; x++)
          for (int z = 204; z <= 277; z++) {
            if (!NetArena.contains(kind, x, z)) continue;
            float y = NetArena.floor(kind, x, z) + 1.025f;
            if (!frame) {
              vertex(b, x, y, z, x, z);
              vertex(b, x, y, z + 1, x, z + 1);
              vertex(b, x + 1, y, z + 1, x + 1, z + 1);
              vertex(b, x + 1, y, z, x + 1, z);
            } else {
              if (!NetArena.contains(kind, x - 1, z)) stroke(b, x, y, z, x, y, z + 1, .035f, color);
              if (!NetArena.contains(kind, x + 1, z))
                stroke(b, x + 1, y, z, x + 1, y, z + 1, .035f, color);
              if (!NetArena.contains(kind, x, z - 1)) stroke(b, x, y, z, x + 1, y, z, .035f, color);
              if (!NetArena.contains(kind, x, z + 1))
                stroke(b, x, y, z + 1, x + 1, y, z + 1, .035f, color);
              if (NetArena.cover(kind, x, z)) {
                if (!NetArena.cover(kind, x, z - 1))
                  stroke(
                      b,
                      x,
                      (kind == 0 ? y + 4 : 103.04f),
                      z,
                      x + 1,
                      (kind == 0 ? y + 4 : 103.04f),
                      z,
                      .045f,
                      color);
                if (!NetArena.cover(kind, x, z + 1))
                  stroke(
                      b,
                      x,
                      (kind == 0 ? y + 4 : 103.04f),
                      z + 1,
                      x + 1,
                      (kind == 0 ? y + 4 : 103.04f),
                      z + 1,
                      .045f,
                      color);
                if (!NetArena.cover(kind, x - 1, z))
                  stroke(
                      b,
                      x,
                      (kind == 0 ? y + 4 : 103.04f),
                      z,
                      x,
                      (kind == 0 ? y + 4 : 103.04f),
                      z + 1,
                      .045f,
                      color);
                if (!NetArena.cover(kind, x + 1, z))
                  stroke(
                      b,
                      x + 1,
                      (kind == 0 ? y + 4 : 103.04f),
                      z,
                      x + 1,
                      (kind == 0 ? y + 4 : 103.04f),
                      z + 1,
                      .045f,
                      color);
              }
            }
          }
      return uploadMesh(b);
    }
  }

  private static void towerStage(BufferBuilder b, boolean frame, int color) {
    for (int level = 0; level < VoraxArena.LEVELS; level++) {
      float y = VoraxArena.height(level) + 1.025f;
      for (int x = -30; x <= 30; x++)
        for (int z = 204; z <= 277; z++)
          if (VoraxArena.deck(level, x, z)) {
            if (!frame) {
              vertex(b, x, y, z, x, z);
              vertex(b, x, y, z + 1, x, z + 1);
              vertex(b, x + 1, y, z + 1, x + 1, z + 1);
              vertex(b, x + 1, y, z, x + 1, z);
            } else {
              if (!VoraxArena.deck(level, x - 1, z)) stroke(b, x, y, z, x, y, z + 1, .045f, color);
              if (!VoraxArena.deck(level, x + 1, z))
                stroke(b, x + 1, y, z, x + 1, y, z + 1, .045f, color);
              if (!VoraxArena.deck(level, x, z - 1)) stroke(b, x, y, z, x + 1, y, z, .045f, color);
              if (!VoraxArena.deck(level, x, z + 1))
                stroke(b, x, y, z + 1, x + 1, y, z + 1, .045f, color);
            }
          }
      if (frame)
        for (int arc = 0; arc < 120; arc++) {
          double a = arc * Math.PI / 60, c = (arc + 1) * Math.PI / 60;
          stroke(
              b,
              (float) Math.cos(a) * 28.9f,
              y + 2,
              (float) Math.sin(a) * 28.9f + 246,
              (float) Math.cos(c) * 28.9f,
              y + 2,
              (float) Math.sin(c) * 28.9f + 246,
              .055f,
              0xff587d92);
        }
    }
    if (frame)
      for (int rib = 0; rib < 12; rib++) {
        double a = rib * Math.PI / 6;
        float x = (float) Math.cos(a) * 28.9f, z = (float) Math.sin(a) * 28.9f + 246;
        stroke(b, x, 97, z, x, 164, z, .075f, 0xffb04a73);
      }
  }

  private static VertexBuffer atmosphere(boolean debris) {
    try (var memory = new ByteBufferBuilder(512 * 1024)) {
      var b =
          new BufferBuilder(
              memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      if (debris) {
        // Each quad carries one rest position. The shader samples the same moving
        // surface as the wall, then carries the fragment outward from that crest.
        var random = new java.util.Random(2077);
        for (int i = 0; i < 3600; i++) {
          float x = random.nextFloat() * 160 - 80, y = 99 + random.nextFloat() * 65;
          vertex(b, x, y, 128, -1, -1);
          vertex(b, x, y, 128, 1, -1);
          vertex(b, x, y, 128, 1, 1);
          vertex(b, x, y, 128, -1, 1);
        }
      } else {
        // A directional background at the far plane. Actual geometry occludes the dust.
        for (int axis = 0; axis < 3; axis++)
          for (int sign : new int[] {-1, 1}) {
            float[] c = new float[3];
            c[axis] = sign;
            for (int j = 0; j < 4; j++) {
              c[(axis + 1) % 3] = j == 0 || j == 3 ? -1 : 1;
              c[(axis + 2) % 3] = j < 2 ? -1 : 1;
              vertex(b, c[0], c[1], c[2], 0, 0);
            }
          }
      }
      return uploadMesh(b);
    }
  }

  private static VertexBuffer buildArchitecture() {
    try (var memory = new ByteBufferBuilder(4096)) {
      var b =
          new BufferBuilder(
              memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      for (int i = 0; i < NetChunkGenerator.SPIRE_X.length; i++) {
        float x = NetChunkGenerator.SPIRE_X[i] + .5f, z = NetChunkGenerator.SPIRE_Z[i] + .5f;
        if (z > 144) continue;
        float h = NetChunkGenerator.SPIRE_TOP[i] + 1.02f - 97;
        for (int side = 0; side < 4; side++) {
          float nx = side == 0 ? -1 : side == 1 ? 1 : 0, nz = side == 2 ? -1 : side == 3 ? 1 : 0;
          float cx = x + nx * 5.525f, cz = z + nz * 5.525f;
          for (int j = 0; j < 4; j++) {
            float u = j == 0 || j == 3 ? -5.525f : 5.525f, v = j < 2 ? 0 : h;
            vertex(b, cx + nz * u, 97 + v, cz - nx * u, u, v);
          }
        }
      }
      return uploadMesh(b);
    }
  }

  private static VertexBuffer uploadMesh(BufferBuilder b) {
    var gpu = new VertexBuffer(VertexBuffer.Usage.STATIC);
    gpu.bind();
    var mesh = b.buildOrThrow();
    lastVertices += mesh.drawState().vertexCount();
    gpu.upload(mesh);
    VertexBuffer.unbind();
    return gpu;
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
    long since = now - state.getLong("demoStart");
    int demo =
        kind == 0
            ? NetAiGeometry.memoryAt(
                order, since, state.getLong("demoUntil") - state.getLong("demoStart"))
            : -1;
    for (int i = 0; i < NetEncounter.count(state); i++) {
      var v =
          NetEncounter.position(
              state, i, now + e.getPartialTick().getGameTimeDeltaPartialTick(false));
      if (kind == 2 && i == NetSerpent.HEAD) continue;
      float x = (float) v.x, z = (float) v.z, y = (float) v.y;
      boolean anchor = state.getInt("anchorNode") == i && state.getLong("anchorUntil") > now;
      int tint = anchor || demo == i ? 0xffdfffff : (color & 0xffffff) | 0xd0000000;
      if (kind == 0 && i == 6) {
        line(out, m, x - .7f, y - .8f, z, x - .7f, y + .8f, z, .07f, 0xff72dce8);
        line(out, m, x - .7f, y + .8f, z, x + .7f, y, z, .07f, 0xff72dce8);
        line(out, m, x + .7f, y, z, x - .7f, y - .8f, z, .07f, 0xff72dce8);
        ring(out, m, x, y - 1, z, 1.3f, .04f, 0xff72dce8);
      } else if (kind == 0) {
        // Fragmented archive pages, not the transaction cards or surveillance lenses.
        for (int leaf = 0; leaf < 3; leaf++) {
          float yy = y + leaf * .25f;
          line(out, m, x - .8f, yy, z, x, yy + .2f, z + .3f, .045f, tint);
          line(out, m, x, yy + .2f, z + .3f, x + .8f, yy, z, .045f, tint);
        }
        ring(out, m, x, y - .85f, z, 1.25f, .045f, tint);
        if (i == demo) {
          line(out, m, x, y, z, x, y + 6, z, .10f, tint);
          ring(out, m, x, y, z, 1.7f, .08f, tint);
        }
      } else if (kind == 1) {
        if (i < 4) {
          int[] symbols = state.getIntArray("symbols");
          int symbol =
              i == 0 ? state.getInt("packetSymbol") : symbols.length == 3 ? symbols[i - 1] : i - 1;
          packetSymbol(out, m, x, y, z, symbol, 1);
          ring(out, m, x, y - 1, z, 1.15f, .035f, tint);
        }
      } else if (i >= VoraxArena.FIRST_NODE) {
        phaseNode(out, m, state, i, x, y, z, t);
      } else if (i == 3) {
        ring(out, m, x, y, z, 1.5f, .07f, state.getInt("disabled") == 7 ? 0xff87ffe3 : 0xff8b2c43);
        for (int r = 0; r < 3; r++) ring(out, m, x, y + r * .4f, z, 1.2f - r * .25f, .045f, tint);
      } else {
        boolean released = (state.getInt("disabled") & 1 << i) != 0;
        int sealColor = released ? 0xff79f0db : tint;
        for (int side = 0; side < 4; side++) {
          double a = side * Math.PI / 2, b = a + Math.PI / 2;
          line(
              out,
              m,
              x + (float) Math.cos(a) * .8f,
              y,
              z + (float) Math.sin(a) * .8f,
              x + (float) Math.cos(b) * .8f,
              y,
              z + (float) Math.sin(b) * .8f,
              .06f,
              sealColor);
          line(
              out,
              m,
              x,
              y + .8f,
              z,
              x + (float) Math.cos(a) * .8f,
              y,
              z + (float) Math.sin(a) * .8f,
              .04f,
              sealColor);
        }
        ring(out, m, x, y - .8f, z, 1.1f, .05f, sealColor);
      }
      if (anchor)
        for (int r = 0; r < 3; r++) ring(out, m, x, y - .5f + r * .5f, z, 1.2f, .04f, 0xff8ef3ed);
    }
    acknowledgement(out, m, state, now);
    if (kind == 2 && !state.getBoolean("done"))
      serpentVision(out, m, state, now + e.getPartialTick().getGameTimeDeltaPartialTick(false));
    if (kind == 0 && order.length > 1) {
      int count =
          state.getLong("demoUntil") > now
              ? Math.clamp((int) (since / 24) + 1, 0, order.length)
              : state.getInt("route");
      for (int i = 1; i < count; i++) route(out, m, origin, kind, order[i - 1], order[i], t, color);
    }
    buffers.endBatch(NetPolyMaterial.GLOW);
  }

  private static void acknowledgement(
      VertexConsumer out, Matrix4f m, net.minecraft.nbt.CompoundTag s, long now) {
    var f = s.getCompound("toolFeedback");
    int node = f.getInt("node");
    if (!f.contains("until")
        || f.getLong("until") <= now
        || node < 0
        || node >= NetEncounter.count(s)) return;
    var at = NetEncounter.position(s, node, now);
    float age = (now - f.getLong("at")) / 50f;
    boolean ok = f.getString("status").equals("COMPLETE"),
        queued = f.getString("status").equals("QUEUED");
    int tint = ok ? 0xff8bf5d5 : queued ? 0xff8fdde8 : 0xfffa6a79;
    ring(out, m, (float) at.x, (float) at.y - .8f, (float) at.z, 1.3f + age * .6f, .04f, tint);
    if (ok)
      for (int i = 0; i < 4; i++) {
        double a = i * Math.PI / 2;
        float x = (float) at.x + (float) Math.cos(a) * 1.5f,
            z = (float) at.z + (float) Math.sin(a) * 1.5f;
        line(out, m, x, (float) at.y - .2f, z, x, (float) at.y + .8f, z, .04f, tint);
      }
  }

  private static void packetSymbol(
      VertexConsumer out, Matrix4f m, float x, float y, float z, int symbol, float scale) {
    int sides = symbol == 1 ? 3 : 4;
    double offset = symbol == 2 ? Math.PI / 4 : Math.PI / 2;
    int color = new int[] {0xff77e5e2, 0xffeab965, 0xffe291d2}[Math.floorMod(symbol, 3)];
    for (int i = 0; i < sides; i++) {
      double a = offset + i * Math.PI * 2 / sides, b = offset + (i + 1) * Math.PI * 2 / sides;
      line(
          out,
          m,
          x + (float) Math.cos(a) * scale,
          y + (float) Math.sin(a) * scale,
          z,
          x + (float) Math.cos(b) * scale,
          y + (float) Math.sin(b) * scale,
          z,
          .065f,
          color);
    }
  }

  private static void phaseNode(
      VertexConsumer out,
      Matrix4f m,
      net.minecraft.nbt.CompoundTag s,
      int index,
      float x,
      float y,
      float z,
      float time) {
    int n = index - VoraxArena.FIRST_NODE;
    double a = VoraxArena.angle(n / 3, n % 3);
    float tx = (float) -Math.sin(a),
        tz = (float) Math.cos(a),
        rx = (float) Math.cos(a),
        rz = (float) Math.sin(a);
    long now = Minecraft.getInstance().level.getGameTime();
    boolean arrival =
        s.getInt("phaseNode") == index
            && s.getLong("phaseAt") > 0
            && now - s.getLong("phaseAt") < 20;
    int tint = arrival ? 0xfff3a0ed : 0xff62e8eb;
    // Two segmented vertical iris rails, a moving address cursor, and deck-mounted braces.
    for (int layer = 0; layer < 2; layer++)
      for (int j = 0; j < 48; j++) {
        if (j % 12 >= 10) continue;
        double q = j * Math.PI / 24, r = (j + 1) * Math.PI / 24;
        float radius = layer == 0 ? 1.22f : 1.48f;
        float depth = layer * .1f;
        line(
            out,
            m,
            x + tx * (float) Math.cos(q) * radius + rx * depth,
            y + (float) Math.sin(q) * radius,
            z + tz * (float) Math.cos(q) * radius + rz * depth,
            x + tx * (float) Math.cos(r) * radius + rx * depth,
            y + (float) Math.sin(r) * radius,
            z + tz * (float) Math.cos(r) * radius + rz * depth,
            .035f,
            layer == 0 ? tint : 0x7058a6bf);
      }
    for (int side : new int[] {-1, 1}) {
      line(
          out,
          m,
          x + tx * side * 1.5f,
          y - 1,
          z + tz * side * 1.5f,
          x + rx * 4 + tx * side,
          y - 2.45f,
          z + rz * 4 + tz * side,
          .055f,
          0xff7c9fa9);
      line(
          out,
          m,
          x + tx * side * 1.5f,
          y + 1,
          z + tz * side * 1.5f,
          x + tx * side * 1.5f,
          y - 1,
          z + tz * side * 1.5f,
          .065f,
          tint);
    }
    float cursor = (float) Math.sin(time * 1.7 + n) * .65f;
    line(
        out,
        m,
        x - tx * .48f,
        y + cursor,
        z - tz * .48f,
        x + tx * .48f,
        y + cursor,
        z + tz * .48f,
        .06f,
        tint);
    for (int digit = 0; digit <= n / 3; digit++)
      line(
          out,
          m,
          x + tx * (digit * .2f - .4f),
          y + 1.85f,
          z + tz * (digit * .2f - .4f),
          x + tx * (digit * .2f - .4f),
          y + 2.05f,
          z + tz * (digit * .2f - .4f),
          .04f,
          tint);
    var landing = VoraxArena.landing(n);
    ring(
        out,
        m,
        (float) (landing.x + s.getInt("arenaX")),
        (float) landing.y + .04f,
        (float) landing.z,
        arrival ? 2.4f : 1.1f,
        .035f,
        tint);
  }

  private static void serpentVision(
      VertexConsumer out, Matrix4f m, net.minecraft.nbt.CompoundTag s, double now) {
    var mc = Minecraft.getInstance();
    var pose = NetSerpent.pose(s, now);
    var eye = pose.eye().add(s.getInt("arenaX"), 0, 0);
    var f = pose.forward();
    var right = f.cross(new Vec3(0, 1, 0)).normalize();
    var up = right.cross(f).normalize();
    boolean held = s.getLong("anchorUntil") > now;
    int color = held ? 0x9072f5ed : 0x90ff557c;
    Vec3 first = null, previous = null;
    for (int i = 0; i <= 20; i++) {
      double a = i * Math.PI * 2 / 20;
      var direction =
          f.scale(Math.cos(NetSerpent.HALF_ANGLE))
              .add(right.scale(Math.cos(a) * Math.sin(NetSerpent.HALF_ANGLE)))
              .add(up.scale(Math.sin(a) * Math.sin(NetSerpent.HALF_ANGLE)));
      var end = eye.add(direction.scale(NetSerpent.RANGE));
      var hit =
          mc.level.clip(
              new net.minecraft.world.level.ClipContext(
                  eye,
                  end,
                  net.minecraft.world.level.ClipContext.Block.COLLIDER,
                  net.minecraft.world.level.ClipContext.Fluid.NONE,
                  mc.player));
      var at = hit.getLocation();
      if (i % 5 == 0)
        line(
            out,
            m,
            (float) eye.x,
            (float) eye.y,
            (float) eye.z,
            (float) at.x,
            (float) at.y,
            (float) at.z,
            .025f,
            color);
      if (previous != null) {
        line(
            out,
            m,
            (float) previous.x,
            (float) previous.y,
            (float) previous.z,
            (float) at.x,
            (float) at.y,
            (float) at.z,
            .04f,
            color);
        int fill = held ? 0x0872f5ed : 0x08ff557c;
        out.addVertex(m, (float) eye.x, (float) eye.y, (float) eye.z).setColor(fill);
        out.addVertex(m, (float) previous.x, (float) previous.y, (float) previous.z).setColor(fill);
        out.addVertex(m, (float) at.x, (float) at.y, (float) at.z).setColor(fill);
        out.addVertex(m, (float) eye.x, (float) eye.y, (float) eye.z).setColor(fill);
      }
      previous = at;
    }
  }

  private static void route(
      VertexConsumer b, Matrix4f m, int origin, int kind, int from, int to, float t, int color) {
    var start = NetArena.node(kind, from, origin);
    var end = NetArena.node(kind, to, origin);
    float x = (float) start.x, z = (float) start.z, a = (float) end.x, c = (float) end.z;
    for (int k = 0; k < 24; k++) {
      float p = k / 24f, q = (k + 1) / 24f;
      line(
          b,
          m,
          x + (a - x) * p,
          (float) (start.y + (end.y - start.y) * p) + .2f + (float) Math.sin(Math.PI * p) * 1.4f,
          z + (c - z) * p,
          x + (a - x) * q,
          (float) (start.y + (end.y - start.y) * q) + .2f + (float) Math.sin(Math.PI * q) * 1.4f,
          z + (c - z) * q,
          .018f,
          (color & 0xffffff) | 0x70000000);
    }
    float p = (t * .5f) % 1;
    float px = x + (a - x) * p,
        pz = z + (c - z) * p,
        y = (float) (start.y + (end.y - start.y) * p) + .2f + (float) Math.sin(Math.PI * p) * 1.4f;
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

  @SubscribeEvent
  public static void privateFog(ViewportEvent.RenderFog e) {
    if (NetClient.inside() && NetClient.state.getBoolean("arena")) {
      e.setNearPlaneDistance(48);
      e.setFarPlaneDistance(90);
      e.setFogShape(com.mojang.blaze3d.shaders.FogShape.SPHERE);
      e.setCanceled(true);
    }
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
