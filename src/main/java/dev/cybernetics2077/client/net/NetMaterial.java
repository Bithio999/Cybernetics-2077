package dev.cybernetics2077.client.net;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.cybernetics2077.Cybernetics2077;
import net.minecraft.client.renderer.*;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

final class NetMaterial extends RenderStateShard {
  static ShaderInstance shader, fieldShader;
  static final RenderType WALL = type("blackwall_membrane", false),
      GLOW = type("blackwall_filaments", true),
      GRID = type("net_lattice", true);

  private static RenderType type(String id, boolean glow) {
    return RenderType.create(
        id,
        DefaultVertexFormat.POSITION_TEX_COLOR,
        com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
        262144,
        false,
        true,
        RenderType.CompositeState.builder()
            .setShaderState(new ShaderStateShard(() -> shader))
            .setTransparencyState(glow ? ADDITIVE_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setDepthTestState(LEQUAL_DEPTH_TEST)
            .setWriteMaskState(glow ? COLOR_WRITE : COLOR_DEPTH_WRITE)
            .createCompositeState(false));
  }

  static final RenderType FIELD =
      RenderType.create(
          "net_hazard",
          DefaultVertexFormat.POSITION_TEX_COLOR,
          com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
          131072,
          false,
          false,
          RenderType.CompositeState.builder()
              .setShaderState(new ShaderStateShard(() -> fieldShader))
              .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
              .setCullState(NO_CULL)
              .setDepthTestState(LEQUAL_DEPTH_TEST)
              .setWriteMaskState(COLOR_WRITE)
              .createCompositeState(false));

  static void register(RegisterShadersEvent e) throws java.io.IOException {
    e.registerShader(
        new ShaderInstance(
            e.getResourceProvider(),
            Cybernetics2077.id("net_hazard"),
            DefaultVertexFormat.POSITION_TEX_COLOR),
        s -> fieldShader = s);
    e.registerShader(
        new ShaderInstance(
            e.getResourceProvider(),
            Cybernetics2077.id("blackwall"),
            DefaultVertexFormat.POSITION_TEX_COLOR),
        s -> shader = s);
  }

  private NetMaterial() {
    super("net_material", () -> {}, () -> {});
  }
}
