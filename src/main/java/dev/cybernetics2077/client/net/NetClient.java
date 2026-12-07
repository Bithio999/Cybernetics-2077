package dev.cybernetics2077.client.net;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.net.*;
import net.minecraft.client.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class NetClient {
  public static CompoundTag state = new CompoundTag();
  public static final KeyMapping KEY =
      dev.cybernetics2077.client.ui.CyberKeys.create("net_uplink", GLFW.GLFW_KEY_K);
  private static Object level;
  private static long arrived;
  private static NetHum sound;
  private static long lastSoundAttempt;

  public static boolean ambiencePlaying() {
    return sound != null && Minecraft.getInstance().getSoundManager().isActive(sound);
  }

  public static boolean inside() {
    var mc = Minecraft.getInstance();
    return mc.level != null && mc.level.dimension() == NetContent.NET;
  }

  public static boolean locked(LivingEntity e) {
    return e == Minecraft.getInstance().player
        && inside()
        && (state.getLong("breachEnd") > e.level().getGameTime()
            || state.getLong("crossEnd") > e.level().getGameTime());
  }

  public static void receive(CompoundTag next) {
    var mc = Minecraft.getInstance();
    boolean was = state.getBoolean("active");
    state = next;
    if (next.getBoolean("open"))
      mc.setScreen(new dev.cybernetics2077.client.ui.NetAccessScreen(next.getString("screen")));
    else if (mc.screen instanceof dev.cybernetics2077.client.ui.NetAccessScreen
        && was != next.getBoolean("active")) mc.setScreen(null);
  }

  public static boolean touch() {
    var mc = Minecraft.getInstance();
    if (!inside() || mc.player == null) return false;
    var p = mc.player;
    if (locked(p)) return true;
    if (Math.abs(p.getZ() - 128) > 3
        || Math.abs(p.getX()) > 5
        || Math.abs(p.getY() - 97) > 2
        || state.getLong("window") <= mc.level.getGameTime()) return false;
    double direction = 128 - p.getZ();
    if (p.getLookAngle().z * direction <= .3) return false;
    send(20);
    return true;
  }

  public static void send(int action) {
    PacketDistributor.sendToServer(new NetNetwork.Command(action));
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post e) {
    var mc = Minecraft.getInstance();
    if (mc.level == null) {
      state = new CompoundTag();
      level = null;
      if (sound != null) sound.stopLoop();
      sound = null;
      return;
    }
    if (level != mc.level) {
      level = mc.level;
      arrived = mc.level.getGameTime();
      if (!inside()) {
        if (sound != null) sound.stopLoop();
        sound = null;
      }
    }
    while (KEY.consumeClick()) if (inside()) send(0);
    if (inside()
        && (sound == null
            || sound.isStopped()
            || !ambiencePlaying() && mc.level.getGameTime() - lastSoundAttempt > 40)) {
      if (sound != null) sound.stopLoop();
      sound = new NetHum();
      lastSoundAttempt = mc.level.getGameTime();
      mc.getSoundManager().play(sound);
    }
  }

  @SubscribeEvent
  public static void hud(RenderGuiEvent.Post e) {
    var mc = Minecraft.getInstance();
    if (!inside() || mc.player == null || mc.screen != null) return;
    var g = e.getGuiGraphics();
    int w = g.guiWidth(), h = g.guiHeight();
    long t = mc.level.getGameTime();
    float partial = mc.getTimer().getGameTimeDeltaPartialTick(false),
        cor = state.getFloat("corruption");
    boolean scan = dev.cybernetics2077.client.ui.ScannerClient.active();
    if (!scan) {
      String title = state.getBoolean("beyond") ? "OLD NET // UNTRUSTED" : "LOCAL NET // ANCHORED";
      g.fill(8, 8, 8 + mc.font.width(title) + 12, 29, 0xc0091119);
      g.fill(8, 8, 10, 29, state.getBoolean("beyond") ? 0xfff25678 : 0xff64b9c4);
      g.drawString(mc.font, title, 15, 15, 0xffb0c6cd, false);
      String text = "NEURAL EXPOSURE  " + (int) cor + "%";
      g.drawString(
          mc.font,
          text,
          w - mc.font.width(text) - 12,
          12,
          cor >= 70 ? 0xffef5c76 : 0xff98b0bd,
          false);
      g.fill(w - 112, 25, w - 12, 27, 0xff14212b);
      g.fill(w - 112, 25, w - 112 + (int) cor, 27, cor >= 70 ? 0xffed5573 : 0xff55b7c2);
      g.drawString(
          mc.font,
          KEY.getTranslatedKeyMessage().getString() + "  UPLINK / DISCONNECT",
          12,
          h - 46,
          0xff587582,
          false);
      if (!state.getBoolean("beyond")) {
        int mask = state.getInt("relays");
        String row = "AUTHENTICATION ECHOES  " + Integer.bitCount(mask) + " / 3";
        g.drawString(mc.font, row, (w - mc.font.width(row)) / 2, 37, 0xff708e9c, false);
      } else {
        String row = "PALINODE ECHOES  " + Integer.bitCount(state.getInt("echoes")) + " / 3";
        g.drawString(mc.font, row, (w - mc.font.width(row)) / 2, 37, 0xffa8748c, false);
      }
    }
    if (state.getLong("breachEnd") > t) {
      float p = Math.clamp((t + partial - state.getLong("breachStart")) / 120f, 0, 1);
      String text = "BLACKWALL // HANDSHAKE  " + (int) (100 * p) + "%";
      g.fill(w / 2 - 102, h / 2 + 36, w / 2 + 102, h / 2 + 59, 0xdd08080f);
      g.drawString(mc.font, text, (w - mc.font.width(text)) / 2, h / 2 + 42, 0xfff4a3c3, false);
      g.fill(w / 2 - 96, h / 2 + 55, w / 2 - 96 + (int) (192 * p), h / 2 + 57, 0xffdd567f);
    }
    if (state.getLong("window") > t
        && Math.abs(mc.player.getZ() - 128) < 4
        && state.getLong("crossEnd") <= t) {
      String text = "[USE] TOUCH THE BLACKWALL";
      g.drawString(mc.font, text, (w - mc.font.width(text)) / 2, h / 2 + 29, 0xffe0b5ca, false);
    }
    if (state.getLong("crossEnd") > t) {
      float q = Math.clamp((t + partial - state.getLong("crossStart")) / 80f, 0, 1);
      float band = (float) Math.exp(-Math.pow((q - .28) / .045, 2));
      int alpha = (int) (band * 145);
      if (alpha > 0) g.fill(0, h / 2 - 1, w, h / 2 + 1, (alpha << 24) | 0xf02c55);
      float layers = (float) Math.sin(Math.PI * Math.clamp((q - .35) / .5, 0, 1));
      for (int i = 0; i < 36; i++) {
        int x = i * w / 36 + (int) (Math.sin(i * .7 + q * 20) * 8 * layers);
        int a = (int) (layers * (i % 3 == 0 ? 48 : 14));
        g.fill(x, 0, x + Math.max(1, w / 96), h, (a << 24) | 0x569ab2);
      }
      float blackout = (float) Math.exp(-Math.pow((q - .74) / .085, 2));
      if (blackout > .02) g.fill(0, 0, w, h, ((int) (blackout * 245) << 24) | 0x100208);
    }
    if (cor > 40) {
      float strength = (cor - 40) / 60f;
      for (int i = 0; i < 5; i++) {
        int y = Math.floorMod((int) t * 9 + i * 67, h);
        int alpha = (int) (22 * strength);
        g.fill(0, y, w, y + 1, (alpha << 24) | 0xc52853);
      }
      if (cor >= 70)
        g.drawString(
            mc.font, "SIGNAL INTEGRITY LOST // CYBERWARE INTERFERENCE", 12, 54, 0xffd86683, false);
    }
    double entrance = Math.clamp((t + partial - arrived) / 32., 0, 1);
    if (entrance < 1) g.fill(0, 0, w, h, ((int) (255 * (1 - entrance)) << 24) | 0x010307);
  }

  @EventBusSubscriber(
      modid = Cybernetics2077.ID,
      value = Dist.CLIENT,
      bus = EventBusSubscriber.Bus.MOD)
  public static final class Setup {
    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
      e.register(KEY);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
      e.enqueueWork(
          () -> {
            NetNetwork.receiver = NetClient::receive;
            NetRuntime.clientJammed =
                l ->
                    l == Minecraft.getInstance().player
                        && inside()
                        && state.getFloat("corruption") >= 70;
            NetRuntime.clientFrozen = NetClient::locked;
          });
    }
  }

  private NetClient() {}
}
