package dev.cybernetics2077.client.net;

import static dev.cybernetics2077.client.net.RogueMesh.*;
import static java.lang.Math.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.cybernetics2077.net.NetSerpent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** VORAX's scanner lens sits exactly on the vision origin. The whole skull extends behind it. */
final class VoraxModel {
  private static final VoraxModel HUNTING =
      new VoraxModel(0xffff305c, 0xffff9c9a, 0xff8a2947, 0xff451b35);
  private static final VoraxModel HELD =
      new VoraxModel(0xff30edec, 0xffc1ffff, 0xff267984, 0xff1e364d);
  private final RogueMesh head = new RogueMesh(),
      fang = new RogueMesh(),
      hood = new RogueMesh(),
      scale = new RogueMesh(),
      signal = new RogueMesh(),
      tail = new RogueMesh();

  private static Vector3f[] section(double x, double y, double z) {
    Vector3f[] rim = new Vector3f[8];
    for (int i = 0; i < 8; i++) {
      double a = (i + .5) * PI / 4;
      rim[i] = pt(x * cos(a), y * sin(a), z);
    }
    return rim;
  }

  private VoraxModel(int light, int highlight, int enamel, int shadow) {
    var nose = section(.48, .32, .065);
    var brow = section(.96, .52, .79);
    var nape = section(.81, .54, 1.52);
    head.fan(0xff211827, pt(0, 0, .04), nose);
    head.join(shadow, nose, brow);
    head.join(enamel, brow, nape);
    head.fan(shadow, pt(0, 0, 1.74), nape);
    head.arc(light, .197, .028, .017, 0, 2 * PI, 12);
    head.flare(light, 0, 0, .014, .54, .33);
    head.line(highlight, .046, pt(0, -.136, 0), pt(0, .136, 0));
    // Layered brow, thermal vents, and paired eye slits visible outside the cone.
    for (int side = -1; side <= 1; side += 2) {
      var tip = pt(0, .26, .018);
      var cheek = pt(side * .6, .16, .24);
      var horn = pt(side * 1.09, .72, 1.44);
      var ridge = pt(0, .62, 1.09);
      head.fan(enamel, pt(side * .49, .56, .69), tip, cheek, horn, ridge);
      head.line(light, .024, tip, cheek, horn);
      head.line(shade(highlight, .82), .014, tip, pt(side * .49, .56, .69), horn);
      head.line(
          light,
          .017,
          pt(side * .24, .38, .18),
          pt(side * .45, .534, .49),
          pt(side * .69, .58, .72));
      head.line(shade(highlight, .64), .014, horn, ridge, tip);
      var eye = pt(side * .45, .031, .084);
      head.line(light, .066, eye, pt(side * .8, .19, .56), pt(side * .98, .24, .96));
      head.line(highlight, .017, eye, pt(side * .8, .19, .56));
      var lip = pt(side * .45, -.115, .108);
      var jaw = pt(side * .57, -.37, .32);
      var ear = pt(side * .944, -.085, .83);
      head.facet(0xff1b0f28, shade(enamel, 1.2), lip, ear, jaw);
      head.line(light, .012, lip, jaw, pt(side * .81, -.33, .8));
      for (int i = 0; i < 4; i++) {
        double z = .7 + .167 * i;
        head.line(light, .023, pt(side * .91, -.125, z), pt(side * .81, -.33, z + .1));
      }
    }
    var root = pt(.14, -.05, 0);
    var hook = pt(.11, -.24, -.64);
    var tooth = pt(-.03, -.73, -.95);
    var lip = pt(-.12, .014, -.58);
    fang.fan(0xffada7b9, pt(.22, -.22, -.54), root, hook, tooth, lip);
    fang.fan(enamel, pt(-.11, -.14, -.4), root, hook, tooth, lip);
    fang.line(light, .023, root, hook, tooth);
    fang.line(shadow, .038, hook, pt(.02, -.59, -.86));
    fang.line(highlight, .014, tooth, lip);
    // Three nested swept plates make a flared cobra hood, rooted in the cheek.
    for (int i = 0; i < 3; i++) {
      double y = .32 - .325 * i, z = .23 * i;
      var a = pt(0, y, .02 + z);
      var b = pt(.37, y + .22, .32 + z);
      var c = pt(.97 - .12 * i, y + .42 - .22 * i, 1.13 + z);
      var d = pt(.48, y - .12, .96 + z);
      var e = pt(0, y - .24, .12 + z);
      hood.fan(enamel, pt(.48, y + .02, .42 + z), a, b, c, d, e);
      hood.fan(shadow, pt(.25, y, .83 + z), a, b, c, d, e);
      hood.line(light, .017, a, b, c);
      hood.line(0xb3808aa4, .01, pt(.48, y + .02, .42 + z), c);
      hood.line(shade(highlight, .69), .016, c, d, e);
    }

    var inset = section(.72, .72, -.42);
    var plate = section(1, .96, -.22);
    var edge = section(.96, .94, .235);
    var socket = section(.70, .7, .437);
    scale.join(enamel, inset, plate);
    scale.join(shadow, plate, edge);
    scale.join(0xff23192d, edge, socket);
    scale.fan(shadow, pt(0, 0, -.42), inset);
    scale.fan(shadow, pt(0, 0, .437), socket);
    for (int i = 0; i < 8; i++) {
      int j = (i + 1) % 8;
      scale.line(shade(light, .67), .016, plate[i], plate[j]);
      if (i % 2 == 0) {
        var peak = polar(1.18, (i + 1) * PI / 4, .39);
        scale.fan(enamel, peak, plate[i], plate[j], edge[j], edge[i]);
        scale.line(light, .014, plate[i], peak, plate[j]);
      }
    }
    var crest = pt(0, 1.42, .52);
    scale.fan(enamel, crest, plate[1], plate[2], edge[2], edge[1]);
    scale.line(highlight, .016, pt(0, .91, -.2), crest);
    for (int side = -1; side <= 1; side += 2) {
      var a = pt(side * .938, .22, -.17);
      var b = pt(side * 1.02, 0, .13);
      var c = pt(side * .938, -.22, -.17);
      scale.line(shade(light, .52), .021, a, b, c);
      signal.line(highlight, .051, a, b, c);
    }
    for (int i = 0; i < 8; i += 2) signal.line(light, .032, edge[i], edge[i + 1]);
    var point = pt(0, 0, 1.65);
    tail.fan(enamel, point, plate);
    tail.fan(shadow, pt(0, 0, -.48), plate);
    for (int i = 0; i < 8; i += 2) tail.line(highlight, .019, plate[i], point);
  }

  private void skull(PoseStack p, Batch batch, float clock, boolean alert) {
    batch.add(p, head, alert ? 1.25f : 1);
    for (int side = -1; side <= 1; side += 2) {
      p.pushPose();
      p.scale(side, 1, 1);
      p.pushPose();
      p.translate(.7, -.16, .74);
      p.mulPose(Axis.XP.rotation((float) (.048 * sin(clock * .087) - (alert ? .21 : 0))));
      batch.add(p, fang);
      p.popPose();
      p.translate(.68, 0, .67);
      p.mulPose(Axis.YP.rotation((float) (-.17 + .065 * sin(clock * .065) + (alert ? .25 : 0))));
      batch.add(p, hood);
      p.popPose();
    }
  }

  static void render(CompoundTag s, double now, Vec3 rendered, PoseStack p, Batch batch) {
    boolean held = s.getLong("anchorUntil") > now;
    var model = held ? HELD : HUNTING;
    boolean alert = s.getBoolean("spotted") && !held;
    float clock = (float) NetSerpent.clock(s, now);
    var chain = NetSerpent.chain(s, now);
    var forward = NetSerpent.pose(s, now).forward();
    var up = new Vector3f(0, 1, 0);
    var dir = new Vector3f();
    var orientation = new Quaternionf();
    for (int i = 0; i < chain.length; i++) {
      // Carry the local up vector along the spine to avoid a roll flip when diving.
      var tangent = i == 0 ? forward : chain[i - 1].subtract(chain[min(i + 1, chain.length - 1)]);
      if (tangent.lengthSqr() < 1e-8) tangent = forward;
      dir.set((float) tangent.x, (float) tangent.y, (float) tangent.z).normalize();
      orient(orientation, dir, up);
      if (i == 1) continue; // first link is inside the skull
      var at = chain[i];
      p.pushPose();
      p.translate(s.getInt("arenaX") + at.x - rendered.x, at.y - rendered.y, at.z - rendered.z);
      p.mulPose(orientation);
      if (i == 0) model.skull(p, batch, clock, alert);
      else {
        float radius = (float) (.72 * pow(1 - i / (double) chain.length, .55) + .075);
        p.mulPose(Axis.ZP.rotation((float) sin(clock * .043 - i * .41) * .135f));
        p.scale(radius, radius, 1);
        double wave = .5 + .5 * cos(clock * (alert ? .41 : .17) - i * .67);
        batch.add(p, i == chain.length - 1 ? model.tail : model.scale, (float) (.64 + .35 * wave));
        if (wave > .6 && i < chain.length - 1)
          batch.add(p, model.signal, (float) ((wave - .6) * 2.5));
      }
      p.popPose();
    }
  }

  static void orient(Quaternionf orientation, Vector3f dir, Vector3f up) {
    if (abs(dir.dot(up)) > .999f) {
      if (abs(dir.z) < .9f) up.set(0, 0, 1);
      else up.set(1, 0, 0);
    }
    orientation.identity().lookAlong(dir, up).conjugate();
    orientation.transformUnitPositiveY(up);
  }

  static void isolated(PoseStack p, Batch batch, float t) {
    HUNTING.skull(p, batch, t, false);
  }
}
