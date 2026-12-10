package dev.cybernetics2077.client.ui;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.CyberwareClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

/** Bounded HUD interference; no random targeting data or permanent changes to mouse input. */
@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class CyberpsychosisClient {
  private static long lastGunEpisode = Long.MIN_VALUE, lastGunPulse = -1;
  private static Object gunLevel;
  private static final float WOBBLE_SCALE = .40f;

  @SubscribeEvent
  public static void gunReflex(ClientTickEvent.Post e) {
    var m = Minecraft.getInstance();
    if (m.player == null || m.level == null || m.screen != null || m.isPaused()) return;
    var state = CyberwareClient.own().getCompound("psychosis");
    long start = state.getLong("episodeStart"), now = m.level.getGameTime();
    if (stage() < 2 || now < start || now >= state.getLong("episodeEnd")) return;
    if (gunLevel != m.level || start != lastGunEpisode) {
      gunLevel = m.level;
      lastGunEpisode = start;
      lastGunPulse = -1;
    }
    long pulse = (now - start) / 10;
    // Tick-only, monotonic pulses: render partials/time resync must not re-fire an older pulse.
    if (pulse <= lastGunPulse) return;
    lastGunPulse = pulse;
    if (!dev.cybernetics2077.compat.TacZCompat.gun(m.player.getMainHandItem())) return;
    try {
      // One native trigger, with its normal ammo, draw/reload, fire-mode and server validation.
      var api = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
      var operator =
          api.getMethod("fromLocalPlayer", net.minecraft.client.player.LocalPlayer.class)
              .invoke(null, m.player);
      api.getMethod("shoot").invoke(operator);
    } catch (ReflectiveOperationException ex) {
      org.slf4j.LoggerFactory.getLogger("Cybernetics2077")
          .warn("Native TaCZ reflex trigger unavailable", ex);
    }
  }

  public static int stage() {
    if (dev.cybernetics2077.client.net.NetClient.inside()) return 0;
    return CyberwareClient.own().getCompound("psychosis").getInt("stage");
  }

  private static double clock() {
    var m = Minecraft.getInstance();
    return m.level == null
        ? 0
        : m.level.getGameTime() + m.getTimer().getGameTimeDeltaPartialTick(false);
  }

  private static float episode() {
    var t = CyberwareClient.own().getCompound("psychosis");
    double duration = t.getLong("episodeEnd") - t.getLong("episodeStart");
    double x = (clock() - t.getLong("episodeStart")) / Math.max(1, duration);
    return x < 0 || x > 1 ? 0 : (float) Math.sin(x * Math.PI);
  }

  public static float scannerShift(boolean y) {
    return stage()
        * episode()
        * WOBBLE_SCALE
        * (float) Math.sin(clock() * (y ? .8 : 1.1))
        * (y ? 2.8f : 7f);
  }

  @SubscribeEvent
  public static void camera(ViewportEvent.ComputeCameraAngles e) {
    var m = Minecraft.getInstance();
    if (m.player == null || m.screen != null || m.isPaused()) return;
    float intensity = stage() * episode() * WOBBLE_SCALE;
    e.setRoll(e.getRoll() + (float) Math.sin(clock() * .8) * intensity * 1.5f);
    e.setYaw(e.getYaw() + (float) Math.sin(clock() * 1.2) * intensity * .65f);
    e.setPitch(e.getPitch() + (float) Math.cos(clock() * .9) * intensity * .45f);
  }

  private static int hash(int n) {
    n ^= n >>> 16;
    n *= 0x7feb352d;
    n ^= n >>> 15;
    n *= 0x846ca68b;
    return n ^ n >>> 16;
  }

  public static void scannerNoise(GuiGraphics g, float opacity) {
    int stage = stage();
    if (stage == 0 || opacity <= 0) return;
    float w = g.guiWidth(), h = g.guiHeight(), motor = episode();
    var c = new CyberCanvas(g, opacity);
    int salt = CyberwareClient.own().getCompound("psychosis").getInt("salt");
    int frame = (int) (clock() * .35);
    int count = stage == 1 ? 90 : stage == 2 ? 360 : 720;
    for (int i = 0; i < count; i++) {
      int a = hash(i * 683 + frame * 31 + salt), b = hash(a);
      float x = (a & 65535) / 65535f * w, y = (b & 65535) / 65535f * h;
      c.rect(x, y, (i % 9 == 0 ? 2 : .6f), .5f, ((18 + stage * 21) << 24) | 0x91c1c8);
    }
    for (int i = 0; i < stage * 6; i++) {
      int n = hash(frame / 2 + i * 191 + salt);
      float y = (n & 65535) / 65535f * h;
      c.rect(0, y, w, .6f, ((16 + stage * 6) << 24) | 0xa7cbd0);
      if (motor > .3 && i < stage) {
        c.rect(w * .66f, y + 2, w * .29f, 3 + stage, 0x9906090e);
        c.rect(w * .66f + 3, y + 2, w * .11f, .7f, 0x80ff4451);
      }
    }
    if (stage >= 2 && motor > .2f) {
      var veil = c.fade(motor * (stage == 3 ? .72f : .35f));
      veil.rect(0, 0, w, h, 0xc00b1019);
      veil.rect(0, h * .44f, w, h * .12f, 0x70201b25);
    }
    float x = w * .68f, y = h * .13f;
    c.rect(x - 3, y - 3, w * .25f, 14, 0xb0080d14);
    c.rect(x - 3, y - 3, 1.5f, 14, 0xffff4857);
    c.body(
        stage == 1
            ? "NEURAL LOAD // SIGNAL NOISE"
            : stage == 2 ? "NEURAL DESYNC // MOTOR FAULT" : "CYBERPSYCHOSIS // SIGNAL FAILURE",
        x + 3,
        y,
        Math.max(5, w / 160),
        0xffff6672);
  }

  @SubscribeEvent
  public static void hud(RenderGuiEvent.Post e) {
    var m = Minecraft.getInstance();
    if (m.player == null
        || m.level == null
        || m.screen != null
        || m.options.hideGui
        || stage() == 0
        || ScannerClient.hudMotion().lens() > .01) return;
    var g = e.getGuiGraphics();
    var t = CyberwareClient.own().getCompound("psychosis");
    int seconds = t.getInt("seconds"), stage = stage();
    float x = g.guiWidth() - 173;
    CyberBatch.begin();
    try {
      var c = new CyberCanvas(g, 1);
      int color = stage == 1 ? 0xffe9b65c : 0xffff4857;
      c.rect(x, 8, 165, 34, 0xbb070c13);
      c.rect(x, 8, 2, 34, color);
      c.text("CYBERPSYCHOSIS // " + stage, x + 8, 12, 8, color);
      c.body(
          stage == 3
              ? "FULL DETERIORATION // PERMANENT"
              : "NEXT STAGE "
                  + String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60),
          x + 8,
          23,
          7,
          0xffd0dce1);
      c.body(
          stage == 3
              ? "IMPLANTS LOCKED"
              : (stage == 1 ? "REVERSIBLE" : "IMPLANTS LOCKED")
                  + " / "
                  + t.getInt("dosesLeft")
                  + " DOSES LEFT",
          x + 8,
          33,
          6,
          0xff8ba5b1);
    } finally {
      CyberBatch.flush(g);
    }
  }

  private CyberpsychosisClient() {}
}
