package dev.cybernetics2077.client.monowire;

import com.mojang.blaze3d.vertex.*;
import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.*;
import java.io.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

/** Cached Blender hardware and a bounded analytical emissive filament. No simulated entities. */
public final class MonowireMesh extends RenderStateShard {
  private static final RenderType METAL =
      RenderType.create(
          "monowire_hardware",
          DefaultVertexFormat.NEW_ENTITY,
          VertexFormat.Mode.TRIANGLES,
          131072,
          false,
          false,
          RenderType.CompositeState.builder()
              .setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
              .setTextureState(
                  new TextureStateShard(
                      net.minecraft.resources.ResourceLocation.withDefaultNamespace(
                          "textures/block/white_concrete.png"),
                      false,
                      false))
              .setCullState(NO_CULL)
              .setLightmapState(LIGHTMAP)
              .setOverlayState(OVERLAY)
              .createCompositeState(true));
  private static final RenderType FILAMENT =
      RenderType.create(
          "monowire_filament",
          DefaultVertexFormat.POSITION_COLOR,
          VertexFormat.Mode.QUADS,
          65536,
          false,
          true,
          RenderType.CompositeState.builder()
              .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
              .setTransparencyState(LIGHTNING_TRANSPARENCY)
              .setCullState(NO_CULL)
              .setWriteMaskState(COLOR_WRITE)
              .setDepthTestState(LEQUAL_DEPTH_TEST)
              .createCompositeState(false));
  private static final Map<Boolean, Map<String, float[]>> MODELS = new HashMap<>();

  public static void reload() {
    MODELS.clear();
  }

  private static Map<String, float[]> model(boolean far) {
    return MODELS.computeIfAbsent(
        far,
        k -> {
          try (var raw =
                  Minecraft.getInstance()
                      .getResourceManager()
                      .getResourceOrThrow(
                          Cybernetics2077.id("meshes/monowire/" + (k ? "far" : "near") + ".wmesh"))
                      .open();
              var in = new DataInputStream(raw)) {
            if (in.readInt() != 0x57495245 || in.readInt() != 1 || in.readInt() != 6)
              throw new IOException("Invalid wire model");
            var map = new LinkedHashMap<String, float[]>();
            for (int i = 0; i < 6; i++) {
              String name = in.readUTF();
              int count = in.readInt();
              if (count < 3 || count > 60000 || count % 3 != 0)
                throw new IOException("Invalid wire mesh size");
              float[] v = new float[count * 9];
              for (int n = 0; n < v.length; n++) {
                v[n] = in.readFloat();
                if (!Float.isFinite(v[n])) throw new IOException("Nonfinite mesh");
              }
              map.put(name, v);
            }
            return map;
          } catch (IOException e) {
            throw new IllegalStateException("Cannot load Monowire model", e);
          }
        });
  }

  public static void arm(
      PoseStack p,
      MultiBufferSource buffers,
      int light,
      AbstractClientPlayer player,
      boolean left,
      MantisMotion.Pose pose,
      boolean far) {
    arm(p, buffers, light, player, left, pose, far, new org.joml.Matrix4f());
  }

  public static void arm(
      PoseStack p,
      MultiBufferSource buffers,
      int light,
      AbstractClientPlayer player,
      boolean left,
      MantisMotion.Pose pose,
      boolean far,
      org.joml.Matrix4f upperWarp) {
    NativeArmSkin.cyberarm(
        p,
        buffers.getBuffer(RenderType.entityCutoutNoCull(player.getSkin().texture())),
        light,
        player,
        left,
        MantisRig.elbow(pose),
        upperWarp);
    p.pushPose();
    p.mulPose(MantisRig.elbow(pose));
    hardware(
        p,
        buffers,
        light,
        pose.ready(),
        pose.trail(),
        far,
        dev.cybernetics2077.cyberware.MantisVariant.of(
            CyberwareClient.state(player.getId()).getInt("wireVariant")));
    p.popPose();
  }

  public static void hardware(
      PoseStack p,
      MultiBufferSource buffers,
      int light,
      float deployment,
      float stroke,
      boolean far,
      dev.cybernetics2077.cyberware.MantisVariant variant) {
    var out = buffers.getBuffer(METAL);
    for (var e : model(far).entrySet()) {
      if (java.util.Set.of("thermal", "electrical", "toxic").contains(e.getKey())
          && !e.getKey().equals(variant.id)) continue;
      p.pushPose();
      if (e.getKey().equals("cap")) p.translate(0, -.012 * deployment, .016 * deployment);
      if (e.getKey().equals("spool")) {
        p.translate(0, .445, .175);
        p.mulPose(new org.joml.Quaternionf().rotationZ((deployment * 2 + stroke * 7)));
        p.translate(0, -.445, -.175);
      }
      float[] v = e.getValue();
      for (int i = 0; i < v.length; i += 9)
        out.addVertex(p.last(), v[i], v[i + 1], v[i + 2])
            .setColor(v[i + 6], v[i + 7], v[i + 8], 1)
            .setUv(.5f, .5f)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(p.last(), v[i + 3], v[i + 4], v[i + 5]);
      p.popPose();
    }
  }

  public static Vector3f port(org.joml.Matrix4f frame, MantisMotion.Pose pose) {
    return new org.joml.Matrix4f(frame)
        .mul(MantisRig.elbow(pose))
        .transformPosition(new Vector3f(0, .544f, .17f));
  }

  private static void quad(
      PoseStack p,
      VertexConsumer out,
      Vector3f a,
      Vector3f b,
      Vector3f side,
      float width,
      int rgb,
      float alpha) {
    float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, blue = (rgb & 255) / 255f;
    out.addVertex(p.last(), a.x + side.x * width, a.y + side.y * width, a.z + side.z * width)
        .setColor(r, g, blue, alpha);
    out.addVertex(p.last(), b.x + side.x * width, b.y + side.y * width, b.z + side.z * width)
        .setColor(r, g, blue, alpha);
    out.addVertex(p.last(), b.x - side.x * width, b.y - side.y * width, b.z - side.z * width)
        .setColor(r, g, blue, alpha);
    out.addVertex(p.last(), a.x - side.x * width, a.y - side.y * width, a.z - side.z * width)
        .setColor(r, g, blue, alpha);
  }

  public static void wire(
      PoseStack p,
      MultiBufferSource buffers,
      Vector3f a,
      Vector3f b,
      float age,
      int combo,
      float charge,
      float time,
      float ready,
      int rgb,
      boolean far,
      float reach) {
    wire(
        p,
        buffers,
        a,
        b,
        age,
        combo,
        charge,
        time,
        ready,
        rgb,
        far,
        reach,
        null,
        new org.joml.Matrix4f(),
        time / 20.0);
  }

  public static void wire(
      PoseStack p,
      MultiBufferSource buffers,
      Vector3f a,
      Vector3f b,
      float age,
      int combo,
      float charge,
      float time,
      float ready,
      int rgb,
      boolean far,
      float reach,
      WireDynamics dynamics,
      org.joml.Matrix4f space,
      double seconds) {
    if (ready <= .001f) return;
    var out = buffers.getBuffer(FILAMENT);
    var solved =
        dynamics == null
            ? null
            : dynamics.sample(space, a, b, age, combo, charge, time, reach, seconds);
    int segments = far ? 20 : 64;
    Vector3f previous =
        solved == null ? WireCurve.point(0, a, b, age, combo, charge, time, reach) : solved[0];
    for (int i = 1; i <= segments; i++) {
      float t = i / (float) segments;
      var next =
          solved == null
              ? WireCurve.point(t, a, b, age, combo, charge, time, reach)
              : WireDynamics.interpolate(solved, t);
      var d = new Vector3f(next).sub(previous).normalize();
      var side = new Vector3f(d).cross(0, 0, 1);
      if (side.lengthSquared() < .001) side.set(1, 0, 0);
      else side.normalize();
      float pulse = 1 + .12f * (float) Math.sin(t * 20 - time * .3f);
      if (!far) quad(p, out, previous, next, side, .013f * pulse, rgb, .075f * ready);
      quad(p, out, previous, next, side, .0045f, rgb, .75f * ready);
      quad(p, out, previous, next, side, .0016f, 0xfff9e3, ready);
      var perpendicular = new Vector3f(side).cross(d).normalize();
      quad(p, out, previous, next, perpendicular, .002f, rgb, .8f * ready);
      previous = next;
    }
  }

  private MonowireMesh() {
    super("monowire", () -> {}, () -> {});
  }
}
