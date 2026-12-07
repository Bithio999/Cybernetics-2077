package dev.cybernetics2077.client.net;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.cybernetics2077.Cybernetics2077;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.*;

/**
 * The native skin/arm stays rigid; the membrane's foreground interlace supplies the split image.
 */
@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class NetReach {
  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void hand(RenderHandEvent e) {
    var mc = Minecraft.getInstance();
    if (!NetClient.inside()
        || mc.player == null
        || NetClient.state.getLong("crossEnd") <= mc.level.getGameTime()) return;
    e.setCanceled(true);
    if (e.getHand() != InteractionHand.MAIN_HAND) return;
    float q =
        (mc.level.getGameTime() + e.getPartialTick() - NetClient.state.getLong("crossStart")) / 80f;
    float f = java.lang.Math.clamp(q / .34f, 0, 1);
    f = f * f * (3 - 2 * f);
    float retreat = java.lang.Math.clamp((q - .84f) / .16f, 0, 1);
    f *= 1 - retreat * retreat * (3 - 2 * retreat);
    var root = new Vector3f(-.36f, -1.6f + 1.0f * f, -.42f - .10f * f);
    var direction = new Vector3f(.10f, .88f, -.4f).normalize();
    var rotation = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), direction);
    var p = e.getPoseStack();
    p.pushPose();
    p.translate(root.x, root.y, root.z);
    p.mulPose(rotation);
    p.translate(-5 / 16f, -2 / 16f, 0);
    try {
      RenderSystem.setShaderColor(.95f, .32f, .45f, 1);
      var r = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(mc.player);
      r.renderLeftHand(p, e.getMultiBufferSource(), 15728640, mc.player);
    } finally {
      RenderSystem.setShaderColor(1, 1, 1, 1);
      p.popPose();
    }
  }
}
