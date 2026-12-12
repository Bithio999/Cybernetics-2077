package dev.cybernetics2077.client.net;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Model-space construction only. Parts are built once, then posed as a single two-pass batch. */
final class RogueMesh {
  private record Vertex(float x, float y, float z, int color) {}

  private final ArrayList<Vertex> shell = new ArrayList<>(), light = new ArrayList<>();

  static Vector3f pt(double x, double y, double z) {
    return new Vector3f((float) x, (float) y, (float) z);
  }

  static Vector3f polar(double r, double angle, double z) {
    return pt(r * Math.cos(angle), r * Math.sin(angle), z);
  }

  static int shade(int c, double f) {
    return c & 0xff000000
        | Math.min(255, (int) ((c >> 16 & 255) * f)) << 16
        | Math.min(255, (int) ((c >> 8 & 255) * f)) << 8
        | Math.min(255, (int) ((c & 255) * f));
  }

  private static Vertex vertex(Vector3f p, int c) {
    return new Vertex(p.x, p.y, p.z, c);
  }

  private static void quad(
      ArrayList<Vertex> out, int color, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
    out.add(vertex(a, color));
    out.add(vertex(b, color));
    out.add(vertex(c, color));
    out.add(vertex(d, color));
  }

  void face(int color, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
    quad(shell, color, a, b, c, d);
  }

  // Varying vertex colour gives a continuous falloff across the unlit facets.
  void facet(int rimColor, int tipColor, Vector3f a, Vector3f b, Vector3f tip) {
    shell.add(vertex(a, rimColor));
    shell.add(vertex(b, rimColor));
    var apex = vertex(tip, tipColor);
    shell.add(apex);
    shell.add(apex);
  }

  // Connect two cross sections. Alternating facet values keep unlit Net surfaces readable.
  void join(int color, Vector3f[] front, Vector3f[] back) {
    for (int i = 0; i < front.length; i++) {
      int j = (i + 1) % front.length;
      double f = .83 + .23 * Math.sin((i + .5) * 2 * Math.PI / front.length) + (i % 2) * .14;
      int edge = shade(color, f * 1.25), base = shade(color, f * .65);
      shell.add(vertex(front[i], edge));
      shell.add(vertex(front[j], edge));
      shell.add(vertex(back[j], base));
      shell.add(vertex(back[i], base));
    }
  }

  void fan(int color, Vector3f center, Vector3f... rim) {
    for (int i = 0; i < rim.length; i++)
      facet(
          shade(color, .44 + (i % 3) * .25),
          shade(color, .98 + (i % 3) * .19),
          rim[i],
          rim[(i + 1) % rim.length],
          center);
  }

  void line(int color, double width, Vector3f... path) {
    for (int i = 1; i < path.length; i++) {
      var a = path[i - 1];
      var b = path[i];
      var dir = new Vector3f(b).sub(a);
      if (dir.lengthSquared() < 1e-10f) continue;
      dir.normalize();
      var side = new Vector3f(dir);
      if (Math.abs(dir.y) > .96) side.cross(1, 0, 0);
      else side.cross(0, 1, 0);
      side.normalize((float) width);
      ribbon(color, a, b, side);
      ribbon(color, a, b, dir.cross(side));
    }
  }

  private void ribbon(int color, Vector3f a, Vector3f b, Vector3f side) {
    quad(
        light,
        color,
        new Vector3f(a).add(side),
        new Vector3f(b).add(side),
        new Vector3f(b).sub(side),
        new Vector3f(a).sub(side));
  }

  void arc(int color, double r, double width, double z, double from, double to, int steps) {
    for (int i = 0; i < steps; i++) {
      double a = from + (to - from) * i / steps, b = from + (to - from) * (i + 1) / steps;
      quad(
          light,
          color,
          polar(r - width, a, z),
          polar(r + width, a, z),
          polar(r + width, b, z),
          polar(r - width, b, z));
    }
  }

  // Feathered emissive pool on a local XY plane. Depth-tested so it cannot shine through cover.
  void flare(int color, double x, double y, double z, double rx, double ry) {
    var center = vertex(pt(x, y, z), color);
    for (int i = 0; i < 16; i++) {
      double a = i * Math.PI / 8, b = (i + 1) * Math.PI / 8;
      light.add(center);
      light.add(vertex(pt(x + rx * Math.cos(a), y + ry * Math.sin(a), z), color & 0xffffff));
      light.add(vertex(pt(x + rx * Math.cos(b), y + ry * Math.sin(b), z), color & 0xffffff));
      light.add(center);
    }
  }

  static final class Batch {
    private static final class Part {
      final Matrix4f transform = new Matrix4f();
      RogueMesh mesh;
      float brightness;
    }

    private final ArrayList<Part> parts = new ArrayList<>();
    private int count;

    void add(PoseStack p, RogueMesh mesh) {
      add(p, mesh, 1);
    }

    void add(PoseStack p, RogueMesh mesh, float brightness) {
      if (count == parts.size()) parts.add(new Part());
      var part = parts.get(count++);
      part.transform.set(p.last().pose());
      part.mesh = mesh;
      part.brightness = brightness;
    }

    void draw(MultiBufferSource buffers) {
      emit(buffers.getBuffer(NetPolyMaterial.SOLID), false);
      emit(buffers.getBuffer(NetPolyMaterial.GLOW), true);
      count = 0;
    }

    private void emit(VertexConsumer out, boolean glow) {
      for (int i = 0; i < count; i++) {
        var part = parts.get(i);
        var vertices = glow ? part.mesh.light : part.mesh.shell;
        for (int j = 0; j < vertices.size(); j++) {
          var v = vertices.get(j);
          int c = v.color;
          if (glow && part.brightness != 1)
            c = (c & 0xffffff) | Math.min(255, (int) ((c >>> 24) * part.brightness)) << 24;
          out.addVertex(part.transform, v.x, v.y, v.z).setColor(c);
        }
      }
    }
  }
}
