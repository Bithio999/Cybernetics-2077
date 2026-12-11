package dev.cybernetics2077.client.net;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Three independent silhouettes, cached topology and articulated transforms. No particles/entities.
 */
final class NetAiGeometry {
  private record Vertex(float x, float y, float z, int color) {}

  private static final class Mesh {
    final List<Vertex> solid = new ArrayList<>(), glow = new ArrayList<>();

    void face(boolean light, int color, float... v) {
      var out = light ? glow : solid;
      for (int i = 0; i < 12; i += 3) out.add(new Vertex(v[i], v[i + 1], v[i + 2], color));
    }

    void box(float x, float y, float z, float a, float b, float c, int color) {
      face(false, color, x, y, z, a, y, z, a, b, z, x, b, z);
      face(false, color, a, y, c, x, y, c, x, b, c, a, b, c);
      face(false, shade(color, .7f), x, y, c, x, y, z, x, b, z, x, b, c);
      face(false, shade(color, .85f), a, y, z, a, y, c, a, b, c, a, b, z);
      face(false, shade(color, 1.15f), x, b, z, a, b, z, a, b, c, x, b, c);
      face(false, shade(color, .6f), x, y, c, a, y, c, a, y, z, x, y, z);
    }

    void beam(float x, float y, float z, float a, float b, float c, float width, int color) {
      var dir = new Vector3f(a - x, b - y, c - z);
      var side = new Vector3f(dir).cross(0, 1, 0);
      if (side.lengthSquared() < .001) side.set(width, 0, 0);
      else side.normalize(width);
      var up = new Vector3f(dir).cross(side).normalize(width);
      for (var v : new Vector3f[] {side, up})
        face(
            true, color, x + v.x, y + v.y, z + v.z, a + v.x, b + v.y, c + v.z, a - v.x, b - v.y,
            c - v.z, x - v.x, y - v.y, z - v.z);
    }

    void rim(float x, float y, float z, float a, float b, float c, int color) {
      beam(x, y, z, a, y, z, .012f, color);
      beam(a, y, z, a, b, z, .012f, color);
      beam(a, b, z, x, b, z, .012f, color);
      beam(x, b, z, x, y, z, .012f, color);
      beam(x, y, c, a, y, c, .012f, color);
      beam(a, y, c, a, b, c, .012f, color);
      beam(a, b, c, x, b, c, .012f, color);
      beam(x, b, c, x, y, c, .012f, color);
      beam(x, y, z, x, y, c, .012f, color);
      beam(a, y, z, a, y, c, .012f, color);
      beam(x, b, z, x, b, c, .012f, color);
      beam(a, b, z, a, b, c, .012f, color);
    }

    void draw(PoseStack p, MultiBufferSource buffers) {
      emit(solid, buffers.getBuffer(NetPolyMaterial.SOLID), p.last().pose());
      emit(glow, buffers.getBuffer(NetPolyMaterial.GLOW), p.last().pose());
    }
  }

  private static int shade(int c, float m) {
    return c & 0xff000000
        | Math.min(255, (int) ((c >> 16 & 255) * m)) << 16
        | Math.min(255, (int) ((c >> 8 & 255) * m)) << 8
        | Math.min(255, (int) ((c & 255) * m));
  }

  private static void emit(List<Vertex> list, VertexConsumer b, Matrix4f m) {
    for (var v : list) b.addVertex(m, v.x, v.y, v.z).setColor(v.color);
  }

  private static Mesh page() {
    var m = new Mesh();
    m.box(-.5f, -.8f, -.06f, .5f, .8f, .06f, 0xff24434e);
    m.rim(-.5f, -.8f, -.06f, .5f, .8f, .06f, 0xff8bcfd4);
    for (int i = 0; i < 9; i++) {
      float y = -.6f + i * .14f;
      m.beam(-.36f, y, -.07f, i % 3 == 0 ? .15f : .36f, y, -.07f, .009f, 0xb06bd5df);
    }
    return m;
  }

  private static Mesh archive() {
    var m = new Mesh();
    m.box(-.2f, -1.1f, -.12f, .2f, .65f, .12f, 0xff345463);
    m.rim(-.2f, -1.1f, -.12f, .2f, .65f, .12f, 0xff76c8d4);
    // A serene, faceted mask above the unfolding archive, with a readable brow and eye slits.
    m.box(-.31f, .67f, -.23f, .31f, 1.37f, .18f, 0xff77969f);
    m.box(-.25f, .76f, -.25f, .25f, 1.29f, -.23f, 0xff163447);
    m.beam(-.23f, 1.12f, -.26f, -.06f, 1.12f, -.26f, .018f, 0xffc7ffff);
    m.beam(.06f, 1.12f, -.26f, .23f, 1.12f, -.26f, .018f, 0xffc7ffff);
    m.beam(-.09f, .87f, -.26f, .09f, .87f, -.26f, .009f, 0xff91c4cf);
    for (int i = 0; i < 5; i++) {
      float y = -1.4f - i * .13f;
      m.beam(-.18f, y, 0, .18f, y, 0, .012f, 0x909fe2de);
    }
    return m;
  }

  private static Mesh ledger() {
    var m = new Mesh();
    int brass = 0xff6b5136, glow = 0xffe9bd74;
    for (float x : new float[] {-1, 1}) {
      m.box(x - .10f, -1.6f, -.10f, x + .10f, 1.6f, .10f, brass);
      m.rim(x - .1f, -1.6f, -.1f, x + .1f, 1.6f, .1f, glow);
    }
    for (float y : new float[] {-1.5f, 1.5f})
      m.box(-1.15f, y - .12f, -.12f, 1.15f, y + .12f, .12f, brass);
    for (int j = 0; j < 5; j++) {
      float y = -1 + j * .5f;
      m.beam(-.9f, y, 0, .9f, y, 0, .012f, 0xffad8b53);
      for (int i = 0; i < 3; i++) {
        float x = -.65f + i * .48f;
        m.box(x - .08f, y - .09f, -.10f, x + .08f, y + .09f, .1f, 0xffbca479);
      }
    }
    return m;
  }

  private static Mesh contract() {
    var m = new Mesh();
    m.box(-.28f, -.4f, -.04f, .28f, .4f, .04f, 0xff2f2a27);
    m.rim(-.28f, -.4f, -.04f, .28f, .4f, .04f, 0xffcfac6b);
    for (int i = 0; i < 5; i++)
      m.beam(-.18f, -.26f + i * .12f, -.05f, .15f, -.26f + i * .12f, -.05f, .008f, 0xffe6c582);
    return m;
  }

  private static Mesh skull() {
    var m = new Mesh();
    int shell = 0xff4b3544, red = 0xffff6987;
    // Wedge-shaped predator head: broad rear armor narrows into a forward snout.
    m.face(
        false, shell, -.95f, .32f, .65f, .95f, .32f, .65f, .58f, .15f, -.85f, -.58f, .15f, -.85f);
    m.face(
        false,
        0xff281c2c,
        -.95f,
        -.35f,
        .65f,
        -.58f,
        -.22f,
        -.85f,
        .58f,
        -.22f,
        -.85f,
        .95f,
        -.35f,
        .65f);
    m.face(
        false,
        0xff352b39,
        -.95f,
        .32f,
        .65f,
        -.58f,
        .15f,
        -.85f,
        -.58f,
        -.22f,
        -.85f,
        -.95f,
        -.35f,
        .65f);
    m.face(
        false,
        0xff684151,
        .95f,
        .32f,
        .65f,
        .95f,
        -.35f,
        .65f,
        .58f,
        -.22f,
        -.85f,
        .58f,
        .15f,
        -.85f);
    m.face(
        false,
        0xff211a28,
        -.58f,
        .15f,
        -.85f,
        .58f,
        .15f,
        -.85f,
        .58f,
        -.22f,
        -.85f,
        -.58f,
        -.22f,
        -.85f);
    m.beam(-.48f, .02f, -.87f, .48f, .02f, -.87f, .028f, red);
    for (float side : new float[] {-1, 1}) {
      m.beam(side * .9f, .3f, .6f, side * .55f, .16f, -.8f, .012f, 0xffae4c70);
      for (int i = 0; i < 4; i++)
        m.box(
            side * .65f - .045f,
            .31f + i * .03f,
            .45f - i * .24f,
            side * .65f + .045f,
            .45f + i * .03f,
            .54f - i * .24f,
            0xffab7182);
    }
    return m;
  }

  private static Mesh jaw() {
    var m = new Mesh();
    m.box(-.1f, -.13f, -.65f, .1f, .13f, .5f, 0xff563847);
    m.beam(0, 0, .5f, 0, 0, -.65f, .018f, 0xffff4c73);
    m.beam(0, 0, -.65f, -.16f, .05f, -.9f, .018f, 0xffff9daf);
    return m;
  }

  private static Mesh limb() {
    var m = new Mesh();
    m.box(-.055f, -.055f, 0, .055f, .055f, 1.1f, 0xff4c394c);
    m.beam(0, -.07f, 0, 0, -.07f, 1.1f, .011f, 0xffe66a98);
    m.rim(-.055f, -.055f, 0, .055f, .055f, .18f, 0xffa65683);
    return m;
  }

  private static final Mesh PAGE = page(),
      ARCHIVE = archive(),
      LEDGER = ledger(),
      CONTRACT = contract(),
      SKULL = skull(),
      JAW = jaw(),
      LIMB = limb();

  static void render(int kind, float t, boolean attack, PoseStack p, MultiBufferSource b) {
    if (kind == 0) {
      ARCHIVE.draw(p, b);
      for (int side : new int[] {-1, 1})
        for (int i = 0; i < 4; i++) {
          p.pushPose();
          p.translate(side * (.48 + i * .14), -.1, 0);
          p.mulPose(
              Axis.ZP.rotation(side * (.18f + i * .18f + (float) Math.sin(t * .012 + i) * .04f)));
          p.mulPose(Axis.YP.rotation(side * (.3f + i * .14f)));
          PAGE.draw(p, b);
          p.popPose();
        }
    } else if (kind == 1) {
      p.pushPose();
      p.mulPose(Axis.YP.rotation(t * .004f));
      LEDGER.draw(p, b);
      p.popPose();
      p.pushPose();
      p.mulPose(Axis.YP.rotation((float) Math.PI / 2 - t * .003f));
      p.scale(.78f, .78f, .78f);
      LEDGER.draw(p, b);
      p.popPose();
      for (int i = 0; i < 6; i++) {
        float a = i * (float) Math.PI / 3 + t * .005f;
        p.pushPose();
        p.translate(Math.cos(a) * 1.7, Math.sin(t * .018 + i) * .25, Math.sin(a) * 1.7);
        p.mulPose(Axis.YP.rotation(-a));
        CONTRACT.draw(p, b);
        p.popPose();
      }
    } else {
      p.mulPose(Axis.XP.rotation(-.15f));
      SKULL.draw(p, b);
      for (int side : new int[] {-1, 1}) {
        p.pushPose();
        p.translate(side * .6, -.25, -.45);
        p.mulPose(
            Axis.YP.rotation(
                side * (.25f + (attack ? .32f : .08f) + (float) Math.sin(t * .025) * .04f)));
        JAW.draw(p, b);
        p.popPose();
        for (int i = 0; i < 3; i++) {
          p.pushPose();
          p.translate(side * .68, -.2, .2 + i * .35);
          p.mulPose(Axis.YP.rotation(side * (1.1f + i * .24f)));
          p.mulPose(Axis.XP.rotation(.18f + (float) Math.sin(t * .035 + i) * .08f));
          LIMB.draw(p, b);
          p.translate(0, 0, 1.1);
          p.mulPose(Axis.XP.rotation(.75f + (float) Math.sin(t * .03 + i) * .15f));
          LIMB.draw(p, b);
          p.popPose();
        }
      }
    }
  }

  private static Mesh vertebra(int light) {
    var m = new Mesh();
    for (int side = 0; side < 8; side++) {
      double a = side * Math.PI / 4, b = (side + 1) * Math.PI / 4;
      float x = (float) Math.cos(a),
          y = (float) Math.sin(a),
          u = (float) Math.cos(b),
          v = (float) Math.sin(b);
      m.face(
          false,
          shade(0xff4a3048, .6f + side * .075f),
          x,
          y,
          .32f,
          u,
          v,
          .32f,
          u * .88f,
          v * .88f,
          -.32f,
          x * .88f,
          y * .88f,
          -.32f);
      m.beam(x, y, .32f, u, v, .32f, .018f, light);
      m.beam(x * .88f, y * .88f, -.32f, u * .88f, v * .88f, -.32f, .012f, light);
      if (side % 2 == 0) m.beam(x, y, .32f, x * .88f, y * .88f, -.32f, .012f, light);
    }
    m.face(false, 0xffb36b8b, -.12f, .88f, .25f, 0, 1.48f, .4f, .12f, .88f, .25f, 0, .92f, -.25f);
    m.beam(0, .98f, -.25f, 0, 1.48f, .4f, .018f, light);
    return m;
  }

  private static final Mesh VERTEBRA = vertebra(0xffe25a85), HELD_VERTEBRA = vertebra(0xff72f5ed);

  static void serpent(
      net.minecraft.nbt.CompoundTag session,
      double now,
      int origin,
      net.minecraft.world.phys.Vec3 rendered,
      boolean held,
      float alarm,
      PoseStack p,
      MultiBufferSource b) {
    double clock = dev.cybernetics2077.net.NetSerpent.clock(session, now);
    var chain = dev.cybernetics2077.net.NetSerpent.chain(session, now);
    for (int i = dev.cybernetics2077.net.NetSerpent.SEGMENTS - 1; i >= 0; i--) {
      var at = chain[i];
      var before = chain[Math.max(0, i - 1)];
      var after = chain[Math.min(chain.length - 1, i + 1)];
      var direction =
          i == 0
              ? dev.cybernetics2077.net.NetSerpent.pose(session, now).forward()
              : before.subtract(after).normalize();
      p.pushPose();
      p.translate(origin + at.x - rendered.x, at.y - rendered.y, at.z - rendered.z);
      p.mulPose(
          new org.joml.Quaternionf()
              .rotationTo(
                  new Vector3f(0, 0, -1),
                  new Vector3f((float) direction.x, (float) direction.y, (float) direction.z)));
      if (i == 0) {
        p.translate(0, 0, .87);
        SKULL.draw(p, b);
        for (int side : new int[] {-1, 1}) {
          p.pushPose();
          p.translate(side * .48, -.23, -.3);
          p.mulPose(Axis.YP.rotation(side * (.24f + alarm * .002f)));
          JAW.draw(p, b);
          p.popPose();
        }
      } else {
        float radius =
            (float)
                (.62
                        * Math.pow(
                            1 - i / (double) (dev.cybernetics2077.net.NetSerpent.SEGMENTS + 1), .55)
                    + .06);
        p.mulPose(Axis.ZP.rotation((float) Math.sin(clock * .025 - i * .2) * .12f));
        p.scale(radius, radius, 1);
        (held ? HELD_VERTEBRA : VERTEBRA).draw(p, b);
      }
      p.popPose();
    }
  }

  private NetAiGeometry() {}
}
