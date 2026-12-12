package dev.cybernetics2077.client.net;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;

final class NetPolyMaterial extends RenderStateShard {
  static final RenderType GLOW = make("net_construct_glow", true),
      SOLID = make("net_construct_shell", false);

  static RenderType make(String id, boolean glow) {
    return RenderType.create(
        id,
        DefaultVertexFormat.POSITION_COLOR,
        VertexFormat.Mode.QUADS,
        65536,
        false,
        false,
        RenderType.CompositeState.builder()
            .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
            .setTransparencyState(glow ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setDepthTestState(LEQUAL_DEPTH_TEST)
            .setWriteMaskState(glow ? COLOR_WRITE : COLOR_DEPTH_WRITE)
            .createCompositeState(false));
  }

  private NetPolyMaterial() {
    super("net_construct", () -> {}, () -> {});
  }
}
