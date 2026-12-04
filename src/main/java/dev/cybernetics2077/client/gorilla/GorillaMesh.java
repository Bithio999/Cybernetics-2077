package dev.cybernetics2077.client.gorilla;

import com.mojang.blaze3d.vertex.*;
import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.*;
import dev.cybernetics2077.cyberware.MantisVariant;
import java.io.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;

/** Cached Blender meshes with rigid, hierarchical phalanges. No per-frame mesh generation. */
public final class GorillaMesh extends RenderStateShard {
  private static final RenderType METAL =
      RenderType.create(
          "gorilla_hardware",
          DefaultVertexFormat.NEW_ENTITY,
          VertexFormat.Mode.TRIANGLES,
          262144,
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
                          Cybernetics2077.id("meshes/gorilla/" + (k ? "far" : "near") + ".gmesh"))
                      .open();
              var in = new DataInputStream(raw)) {
            if (in.readInt() != 0x474f5241 || in.readInt() != 1)
              throw new IOException("Invalid Gorilla mesh");
            int groups = in.readInt();
            if (groups < 1 || groups > 64) throw new IOException("Invalid Gorilla groups");
            var map = new LinkedHashMap<String, float[]>();
            for (int i = 0; i < groups; i++) {
              var name = in.readUTF();
              int count = in.readInt();
              if (count < 3 || count > 60000 || count % 3 != 0)
                throw new IOException("Invalid Gorilla vertex count");
              float[] v = new float[count * 9];
              for (int j = 0; j < v.length; j++) {
                v[j] = in.readFloat();
                if (!Float.isFinite(v[j])) throw new IOException("Nonfinite Gorilla vertex");
              }
              map.put(name, v);
            }
            return map;
          } catch (IOException e) {
            throw new IllegalStateException("Cannot load Gorilla Arms", e);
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
      float grip,
      boolean far) {
    NativeArmSkin.cyberarm(
        p,
        buffers.getBuffer(RenderType.entityCutoutNoCull(player.getSkin().texture())),
        light,
        player,
        left,
        GorillaArmRig.elbow(pose),
        .395f,
        GorillaArmRig.ELBOW);
    p.pushPose();
    p.mulPose(GorillaArmRig.elbow(pose));
    hardware(
        p,
        buffers,
        light,
        left,
        grip,
        pose.extension() * .6f + pose.trail(),
        far,
        MantisVariant.of(CyberwareClient.state(player.getId()).getInt("gorillaVariant")),
        player.tickCount);
    p.popPose();
  }

  public static void hardware(
      PoseStack p,
      MultiBufferSource buffers,
      int light,
      boolean left,
      float grip,
      float pressure,
      boolean far,
      MantisVariant variant,
      float clock) {
    p.pushPose();
    if (left) p.scale(-1, 1, 1);
    var out = buffers.getBuffer(METAL);
    for (var entry : model(far).entrySet()) {
      String name = entry.getKey();
      if (Set.of("thermal", "electrical", "toxic").contains(name) && !name.equals(variant.id))
        continue;
      p.pushPose();
      if (name.startsWith("f") && name.length() == 4) {
        int finger = name.charAt(1) - '0', joint = name.charAt(3) - '0';
        p.mulPose(GorillaRig.finger(finger, joint, Math.clamp(grip - finger * .008f, 0, 1)));
      } else if (name.startsWith("thumb")) {
        var m =
            new Matrix4f()
                .translate(-.133f, .431f, .045f)
                .rotateZ((float) Math.toRadians(-42 * grip))
                .rotateX((float) Math.toRadians(28 * grip));
        if (name.endsWith("1"))
          m.translate(-.017f, .064f, .010f)
              .rotateZ((float) Math.toRadians(-25 * grip))
              .rotateX((float) Math.toRadians(45 * grip))
              .translate(.150f, -.495f, -.055f);
        else m.translate(.133f, -.431f, -.045f);
        p.mulPose(m);
      } else if (name.equals("piston")) p.translate(0, -.016 * Math.clamp(pressure, 0, 1), 0);
      else if (name.equals("dorsal")) p.translate(0, 0, -.007 * Math.clamp(pressure, 0, 1));
      float[] v = entry.getValue();
      for (int i = 0; i < v.length; i += 9)
        out.addVertex(p.last(), v[i], v[i + 1], v[i + 2])
            .setColor(v[i + 6], v[i + 7], v[i + 8], 1)
            .setUv(.5f, .5f)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(p.last(), v[i + 3], v[i + 4], v[i + 5]);
      p.popPose();
    }
    // Small local emission around the knuckle seams; the mechanism remains the focus.
    if (variant != MantisVariant.PHYSICAL
        && !dev.cybernetics2077.client.temporal.SandevistanTrails.capturing) {
      var glow = buffers.getBuffer(RenderType.lightning());
      int rgb = variant.color;
      for (int i = 0; i < 4; i++) {
        p.pushPose();
        p.mulPose(GorillaRig.finger(i, 0, grip));
        float x = -.084f + i * .056f;
        float wobble = (float) Math.sin(clock * .13f + i * 2) * .003f;
        float y = .51f + (variant == MantisVariant.THERMAL ? wobble : 0),
            z = -.051f + GorillaRig.FINGER_Z;
        float width = variant == MantisVariant.ELECTRICAL ? .003f : .005f;
        quad(p, glow, x - .018f, y - width, z, x + .018f, y + width + wobble, z, rgb, .42f);
        p.popPose();
      }
    }
    p.popPose();
  }

  private static void quad(
      PoseStack p,
      VertexConsumer out,
      float x,
      float y,
      float z,
      float X,
      float Y,
      float Z,
      int rgb,
      float a) {
    float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
    out.addVertex(p.last(), x, y, z).setColor(r, g, b, a);
    out.addVertex(p.last(), x, Y, Z).setColor(r, g, b, a);
    out.addVertex(p.last(), X, Y, Z).setColor(r, g, b, a);
    out.addVertex(p.last(), X, y, z).setColor(r, g, b, a);
  }

  private GorillaMesh() {
    super("gorilla", () -> {}, () -> {});
  }
}
