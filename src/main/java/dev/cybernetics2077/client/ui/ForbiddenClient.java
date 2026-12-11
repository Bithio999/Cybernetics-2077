package dev.cybernetics2077.client.ui;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.CyberwareClient;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Bounded optical labels and desynchronization noise, with no camera/input manipulation. */
@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class ForbiddenClient {
  private static final Matrix4f view = new Matrix4f(), projection = new Matrix4f();
  private static Vec3 camera = Vec3.ZERO;
  private static boolean captured;

  @SubscribeEvent
  public static void capture(RenderLevelStageEvent e) {
    if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
    view.set(e.getModelViewMatrix());
    projection.set(e.getProjectionMatrix());
    camera = e.getCamera().getPosition();
    captured = true;
  }

  @SubscribeEvent
  public static void hud(RenderGuiEvent.Post e) {
    var mc = Minecraft.getInstance();
    if (mc.player == null
        || mc.level == null
        || mc.screen != null
        || mc.options.hideGui
        || !captured) return;
    var s = CyberwareClient.own().getCompound("forbidden");
    long now = mc.level.getGameTime();
    var g = e.getGuiGraphics();
    int w = g.guiWidth(), h = g.guiHeight();
    if (s.getLong("palBacklash") > now && now >= s.getLong("palEnd") && ScannerClient.active()) {
      // A sparse, briefly doubled readout suggests an imperfect stored memory, without shaking the
      // view.
      if (now % 40 < 5) {
        g.fill(0, h / 3, w, h / 3 + 1, 0x3067d9e7);
        g.fill(w / 3, h * 2 / 3, w, h * 2 / 3 + 2, 0x28f2536b);
        g.drawString(mc.font, "MEMORY DESYNC // +25% DAMAGE TAKEN", 9, 9, 0xfff16b89, false);
        int seen = 0;
        for (var target :
            mc.level.getEntitiesOfClass(
                LivingEntity.class,
                mc.player.getBoundingBox().inflate(24),
                t -> t != mc.player && t.isAlive())) {
          if (++seen > 8) break;
          var at = project(target.getBoundingBox().getCenter(), w, h);
          if (at != null) {
            int x = (int) at.x, y = (int) at.y;
            g.renderOutline(x - 6, y - 13, 13, 27, 0x6672dce8);
            g.renderOutline(x - 3, y - 13, 13, 27, 0x55f16b89);
          }
        }
      }
    }
    if (!s.getBoolean("installed") || s.getInt("kind") != 2) return;
    int count = 0;
    for (var raw : s.getList("reveals", 10)) {
      var mark = (CompoundTag) raw;
      if (mark.getLong("until") <= now || !(ScannerClient.active() || mark.getBoolean("marked")))
        continue;
      var target = mc.level.getEntity(mark.getInt("id"));
      if (target == null
          || ScannerClient.active() && ScannerClient.focusedEntity() == target.getId()) continue;
      var at =
          project(
              target
                  .getPosition(mc.getTimer().getGameTimeDeltaPartialTick(false))
                  .add(0, target.getBbHeight() + .85, 0),
              w,
              h);
      if (at == null || ++count > 12) continue;
      String text =
          String.format(
              java.util.Locale.ROOT,
              "%.0f/%.0f HP · %.0fm",
              mark.getFloat("hp"),
              mark.getFloat("maxHp"),
              mc.player.distanceTo(target));
      if (mark.getBoolean("marked")) text = "PREY +" + s.getInt("preyHits") * 10 + "% / " + text;
      float scale = .65f;
      int tw = (int) Math.ceil(mc.font.width(text) * scale);
      int x = Math.clamp((int) at.x - tw / 2, 3, Math.max(3, w - tw - 3));
      int y = Math.clamp((int) at.y, 3, h - 13);
      // Keep world labels out of both opaque scanner panels and the central target's own readout.
      if (ScannerClient.active() && (x < w * .35 || x + tw > w * .70 || y < h * .23 || y > h * .75))
        continue;
      g.fill(x - 2, y - 2, x + tw + 2, y + 8, 0xc0080c14);
      g.pose().pushPose();
      g.pose().translate(x, y, 0);
      g.pose().scale(scale, scale, 1);
      g.drawString(mc.font, text, 0, 0, mark.getBoolean("marked") ? 0xfff16b89 : 0xff9cb8c8, false);
      g.pose().popPose();
    }
  }

  private static Vector4f project(Vec3 p, int w, int h) {
    p = p.subtract(camera);
    var clip = new Vector4f((float) p.x, (float) p.y, (float) p.z, 1).mul(view).mul(projection);
    if (clip.w <= 0) return null;
    clip.div(clip.w);
    if (Math.abs(clip.x) > 1 || Math.abs(clip.y) > 1 || clip.z < -1 || clip.z > 1) return null;
    return new Vector4f((clip.x + 1) * w / 2, (1 - clip.y) * h / 2, 0, 1);
  }

  private ForbiddenClient() {}
}
