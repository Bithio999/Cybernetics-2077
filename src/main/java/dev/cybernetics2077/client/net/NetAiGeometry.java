package dev.cybernetics2077.client.net;

import static dev.cybernetics2077.client.net.RogueMesh.*;
import static java.lang.Math.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.nbt.CompoundTag;
import org.joml.Vector3f;

/** Floating memory iris and suspended clearing house. Local front is -Z. */
final class NetAiGeometry {
  private static final int ICE = 0xff77efff,
      AZURE = 0xc235acfc,
      AMBER = 0xfffca33e,
      GOLD = 0xffffdc82;
  private static final RogueMesh LEAF = leaf(),
      SPLINTER = splinter(),
      PRISM = prism(),
      DIAL = dial(),
      BANK = bank(),
      PENDANT = pendant(),
      VAULT = vault(),
      BEAD = bead(),
      SEAL = seal();
  private static final RogueMesh[] SIGNS = {sign(0), sign(1), sign(2)};

  // Swept memory glass. Each plate curls out of the plane of the central prism.
  private static RogueMesh leaf() {
    var m = new RogueMesh();
    var a = pt(-.16, .87, -.12);
    var b = pt(-.48, 1.39, -.29);
    var c = pt(-.38, 1.94, -.22);
    var d = pt(.16, 2.48, .18);
    var e = pt(.12, 2.03, -.04);
    var f = pt(.54, 1.58, .02);
    var g = pt(.39, 1.19, .04);
    var h = pt(.12, .87, -.12);
    var mid = pt(-.08, 1.51, -.49);
    Vector3f[] rim = {a, b, c, d, e, f, g, h};
    m.facet(0xff11294b, 0xff126ea7, a, b, mid);
    m.facet(0xff114975, 0xff369ebb, b, c, mid);
    m.facet(0xff4887b7, 0xffa3fdfa, c, d, mid);
    m.facet(0xff8ae8ee, 0xff185184, d, e, mid);
    m.facet(0xff152a59, 0xff1b628e, e, f, mid);
    m.facet(0xff183b64, 0xff408cb1, f, g, mid);
    m.facet(0xff151f48, 0xff206a98, g, h, mid);
    m.facet(0xff284c87, 0xff5595b6, h, a, mid);
    m.fan(0xff14274d, pt(.04, 1.52, .34), rim);
    m.line(AZURE, .022, a, b, c, d);
    m.line(ICE, .012, d, e, mid, h);
    m.line(0x903dafdb, .012, f, g, h, a);
    m.line(0xb57be5ff, .009, b, mid, c);
    m.line(0x64a3bdff, .028, a, mid, d);
    var edge = new Vector3f(f).lerp(g, .4f);
    for (int i = 0; i < 5; i++) {
      float u = .18f + i * .132f;
      var from = new Vector3f(mid).lerp(edge, u).add(0, 0, -.035f);
      var to = new Vector3f(mid).lerp(f, u).add(0, 0, -.035f);
      m.line(0xaa869bff, .009, from, to);
    }
    m.flare(0x7322cdff, -.08, 1.51, -.5, .38, .38);
    // Printed parallel tracks and a punched index along the dark leading edge.
    for (int i = 0; i < 8; i++) {
      float v = .12f + i * .095f;
      var start = new Vector3f(mid).lerp(b, v).add(0, 0, -.012f);
      m.line(
          i == 3 ? ICE : 0x925afcff,
          .009,
          start,
          new Vector3f(start).add(.028f, -.047f * (i % 3 + 1), -.004f));
    }
    m.line(0xff9d8bff, .016, pt(.24, 1.11, .04), pt(.62, 1.56, .07), pt(.32, 1.92, .05));
    m.line(ICE, .022, pt(-.12, .94, -.22), pt(.04, .94, -.22));
    return m;
  }

  private static RogueMesh splinter() {
    var m = new RogueMesh();
    var a = pt(-.12, 1.56, .14);
    var b = pt(.05, 1.24, .03);
    var c = pt(.16, 1.71, .18);
    var d = pt(.04, 2.12, .38);
    m.fan(0xff494d97, pt(.02, 1.71, -.16), a, b, c, d);
    m.fan(0xff162744, pt(.02, 1.69, .4), a, b, c, d);
    m.line(0xd2819fff, .015, b, c, d, a);
    m.line(ICE, .018, pt(0, 2.23, .4), pt(0, 2.4, .47));
    return m;
  }

  private static RogueMesh prism() {
    var m = new RogueMesh();
    var top = pt(0, .78, 0);
    var bottom = pt(0, -.78, 0);
    for (int i = 0; i < 6; i++) {
      var a = polar(.45, i * PI / 3, 0);
      var b = polar(.45, (i + 1) * PI / 3, 0);
      a.set(a.x, 0, a.y);
      b.set(b.x, 0, b.y);
      m.face(i % 2 == 0 ? 0xff7fefee : 0xff2585b0, top, a, b, top);
      m.face(i % 2 == 0 ? 0xff355dae : 0xff192a64, bottom, a, b, bottom);
      m.line(0xcc85ffff, .014, top, a, bottom);
      m.line(0xffdcffff, .018, a, b);
    }
    return m;
  }

  private static RogueMesh dial() {
    var m = new RogueMesh();
    for (int i = 0; i < 6; i++) {
      double a = i * PI / 3;
      m.arc(0xa06ddaff, .744, .014, -.38, a + .06, a + .89, 12);
      m.arc(0x86518aca, 1.09, .013, -.28, a + .12, a + .61, 9);
      m.arc(0x804999d9, 2.19, .009, .38, a + .19, a + .84, 14);
      m.arc(0xbd8c99ff, 2.23, .018, .38, a + .19, a + .31, 3);
      for (int j = 0; j < 8; j++) {
        double angle = a + j * PI / 24;
        m.line(
            j == 0 ? ICE : 0x9064bdea,
            .012,
            polar(.81, angle, -.4),
            polar(j == 0 ? .98 : .87, angle, -.4));
      }
    }
    m.flare(0x904beaff, 0, 0, -.5, 1.05, 1.05);
    m.flare(0x984ff9ff, 0, 0, -.51, 1.6, .085);
    m.flare(0x714292ff, 0, 0, -.52, .09, 1.25);
    return m;
  }

  // The iris and the memory stations share a 16-tick flash and an 8-tick rest.
  static int memoryAt(int[] order, double elapsed, double duration) {
    if (elapsed < 0 || elapsed >= duration || elapsed % 24 >= 16) return -1;
    int index = (int) (elapsed / 24);
    return index < order.length ? order[index] : -1;
  }

  static void palinode(PoseStack p, Batch batch, CompoundTag s, double now, float t) {
    double since = now - s.getLong("demoStart");
    int[] order = s.getIntArray("order");
    int memory = memoryAt(order, since, s.getLong("demoUntil") - s.getLong("demoStart"));
    float beat = memory >= 0 ? (float) pow(sin(PI * (since % 24) / 16), 2) : 0;
    p.pushPose();
    p.mulPose(Axis.YP.rotation(t * .027f));
    float size = 1 + .14f * beat;
    p.scale(size, size, size);
    batch.add(p, PRISM);
    p.popPose();
    p.pushPose();
    p.mulPose(Axis.ZP.rotation(-t * .007f));
    batch.add(p, DIAL, .86f + .35f * beat);
    p.popPose();
    for (int i = 0; i < 6; i++) {
      float pulse = i == memory ? beat : 0;
      p.pushPose();
      p.mulPose(Axis.ZP.rotation((float) (i * PI / 3 + .12 * sin(t * .013))));
      p.translate(0, .055 * sin(t * .055 + i * PI / 3) + pulse * .3, -pulse * .15);
      p.mulPose(Axis.XP.rotation((float) (.16 * sin(t * .038 + i * PI / 3) - .31 * pulse)));
      batch.add(p, LEAF, .78f + pulse * .95f);
      p.popPose();
      p.pushPose();
      p.mulPose(Axis.ZP.rotation((float) ((i + .5) * PI / 3 + .12 * sin(t * .013))));
      p.translate(0, .14 * sin(t * .042 + i * PI / 3), .22);
      batch.add(p, SPLINTER);
      p.popPose();
    }
  }

  private static RogueMesh vault() {
    var m = new RogueMesh();
    Vector3f[] front = {
      pt(.86, .18, -.55),
      pt(.63, .98, -.55),
      pt(0, 1.28, -.55),
      pt(-.63, .98, -.55),
      pt(-.86, .18, -.55),
      pt(0, -1.23, -.55)
    };
    Vector3f[] waist = {
      pt(1.15, .21, 0),
      pt(.86, 1.21, 0),
      pt(0, 1.62, 0),
      pt(-.86, 1.21, 0),
      pt(-1.15, .21, 0),
      pt(0, -1.67, 0)
    };
    m.join(0xffbd7836, front, waist);
    m.fan(0xff14131e, pt(0, .25, -.62), front);
    m.fan(0xff6d3826, pt(0, .28, .96), waist);
    for (int i = 0; i < 6; i++) {
      m.line(0xc8f36d20, .015, waist[i], waist[(i + 1) % 6]);
      var corner = new Vector3f(front[i]).lerp(waist[i], .49f);
      var end = new Vector3f(front[(i + 1) % 6]).lerp(waist[(i + 1) % 6], .49f);
      m.line(0x94ff9935, .012, corner, new Vector3f(corner).lerp(end, .66f));
      m.line(GOLD, .016, front[i], front[(i + 1) % 6]);
    }
    for (int side = -1; side <= 1; side += 2) {
      m.line(
          AMBER,
          .016,
          pt(.51 * side, .81, -.59),
          pt(.67 * side, .18, -.59),
          pt(.17 * side, -.68, -.59));
      for (int j = 0; j < 6; j++) {
        double y = 1.08 - .113 * j, x = side * (.055 + .109 * j);
        m.line(0xa9ffb545, .015, pt(x, y + .14, -.59), pt(x, y + .22, -.59));
      }
    }
    for (int i = 0; i < 3; i++) {
      double y = -.59 - i * .145;
      m.line(GOLD, .019, pt(-.15 + i * .04, y, -.62), pt(.15 - i * .04, y, -.62));
    }
    m.flare(0x97ff750a, 0, -1.19, -.59, .44, .3);
    m.flare(0x5fff822b, 0, .26, -.68, .94, 1);
    return m;
  }

  // One scale of the ledger. Long gold rails carry the moving dark ceramic counters.
  private static RogueMesh bank() {
    var m = new RogueMesh();
    var a = pt(.74, .47, 0);
    var b = pt(1.17, 1.26, 0);
    var c = pt(2.74, 1.26, 0);
    var d = pt(2.4, .87, 0);
    var e = pt(1.35, .87, 0);
    m.fan(0xff925020, pt(1.43, 1.13, -.28), a, b, c, d, e);
    m.fan(0xff382330, pt(1.43, 1.13, .22), a, b, c, d, e);
    m.line(GOLD, .022, b, c, d);
    m.line(0x9dffae21, .021, pt(.79, .77, -.19), pt(1.11, 1.32, -.16), pt(1.22, 1.32, -.16));
    m.flare(0xb5ff8e21, 1.31, .87, -.17, .35, .32);
    m.flare(0xb5ff8e21, 2.34, .87, -.17, .35, .32);
    m.line(AMBER, .016, a, e, d);
    m.line(0xffefa45c, .022, pt(1.3, 1.34, 0), pt(2.42, 1.34, 0));
    for (int i = 0; i < 9; i++) {
      double x = 1.48 + .09 * i;
      m.line(0xb5ffc560, .014, pt(x, 1.02, -.285), pt(x + .07, 1.1, -.285));
    }
    for (double x : new double[] {1.31, 2.34}) {
      m.line(0xffb77039, .039, pt(x, .95, 0), pt(x, -.38, 0));
      m.line(GOLD, .011, pt(x, .89, -.041), pt(x, -.38, -.041));
    }
    for (int i = 0; i < 3; i++)
      m.line(0xff996640, .015, pt(1.31, .59 - i * .33, 0), pt(2.34, .59 - i * .33, 0));
    return m;
  }

  private static RogueMesh bead() {
    var m = new RogueMesh();
    var l = pt(-.12, 0, 0);
    var r = pt(.12, 0, 0);
    Vector3f[] edge = {pt(0, .155, 0), pt(0, 0, -.14), pt(0, -.155, 0), pt(0, 0, .14)};
    m.fan(0xffffca7b, l, edge);
    m.fan(0xffaf5f2e, r, edge);
    m.line(0xbaffc958, .013, edge[0], edge[1], edge[2]);
    return m;
  }

  private static RogueMesh pendant() {
    var m = new RogueMesh();
    // Suspended weight. Pivot is the bottom edge of the rail.
    var a = pt(-.59, 0, 0);
    var b = pt(.59, 0, 0);
    var c = pt(.42, -.24, 0);
    var d = pt(0, -.68, 0);
    var e = pt(-.42, -.24, 0);
    m.fan(0xffd58935, pt(0, -.19, -.37), a, b, c, d, e);
    m.fan(0xff864433, pt(0, -.19, .37), a, b, c, d, e);
    m.line(GOLD, .022, a, b);
    m.line(AMBER, .013, c, d, e);
    m.line(GOLD, .015, pt(-.42, -.168, -.219), pt(0, -.279, -.365), pt(.42, -.168, -.219));
    m.flare(0x95ff8c1c, 0, -.25, -.38, .54, .074);
    for (int j = -2; j <= 2; j++) {
      double x = j * .128, y = -1.17 + abs(j) * .17;
      m.line(0xb6fb8e41, .012, pt(x, -.32, 0), pt(x, y, 0));
      m.line(GOLD, .027, pt(x, y, 0), pt(x, y - .089, 0));
    }
    return m;
  }

  private static RogueMesh seal() {
    var m = new RogueMesh();
    for (int i = 0; i < 4; i++) {
      double a = i * PI / 2;
      m.arc(0xb7f59543, .526, .014, 0, a + .075, a + 1.48, 12);
      m.arc(GOLD, .569, .019, 0, a + .175, a + .41, 3);
      for (int j = 0; j < 6; j++) {
        double tick = a + .58 + j * .16;
        m.line(AMBER, .009, polar(.565, tick, 0), polar(.6, tick, 0));
      }
    }
    return m;
  }

  private static RogueMesh sign(int symbol) {
    var m = new RogueMesh();
    int sides = symbol == 1 ? 3 : 4;
    double start = symbol == 2 ? PI / 4 : PI / 2;
    int color =
        switch (symbol) {
          case 0 -> 0xff77e5e2;
          case 1 -> 0xffeab965;
          default -> 0xffe291d2;
        };
    m.arc(color, .379, .044, 0, start, start + 2 * PI, sides);
    m.arc((color & 0xffffff) | 0x99000000, .285, .009, 0, start, start + 2 * PI, sides);
    m.flare((color & 0xffffff) | 0x98000000, 0, 0, .01, .57, .57);
    return m;
  }

  static void mercator(PoseStack p, Batch batch, CompoundTag s, float t) {
    boolean carrying = s.getBoolean("carrying") && !s.getBoolean("done");
    batch.add(p, VAULT);
    p.pushPose();
    p.translate(0, .23, -.7);
    p.pushPose();
    p.mulPose(Axis.ZP.rotation(-t * .012f));
    batch.add(p, SEAL);
    p.popPose();
    if (carrying) batch.add(p, SIGNS[Math.floorMod(s.getInt("packetSymbol"), 3)]);
    else {
      p.mulPose(Axis.YP.rotation(t * .048f));
      p.scale(1.42f, 2.52f, 1.42f);
      batch.add(p, BEAD);
    }
    p.popPose();
    float tilt = (float) (.091 * sin(.044 * t) + .026 * sin(.092 * t));
    for (int side = -1; side <= 1; side += 2) {
      p.pushPose();
      p.mulPose(Axis.ZP.rotation(tilt));
      p.scale(side, 1, 1);
      batch.add(p, BANK);
      for (int j = 0; j < 3; j++) {
        // A pause at each end makes the rows settle like a mechanical register.
        double offset = .19 * tanh(3 * sin(t * .054 + side * j * 1.62 + side));
        p.pushPose();
        p.translate(1.825 + offset, .59 - j * .33, 0);
        for (int k = -1; k <= 1; k++) {
          p.pushPose();
          p.translate(k * .196, 0, 0);
          batch.add(p, BEAD);
          p.popPose();
        }
        p.popPose();
      }
      p.translate(1.825, -.38, 0);
      p.mulPose(Axis.ZP.rotation(-side * tilt * .84f));
      batch.add(p, PENDANT);
      p.popPose();
    }
  }

  private NetAiGeometry() {}
}
