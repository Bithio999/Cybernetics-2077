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
  private static long arrived, nextUse;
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
    if (state.getLong("connected") != next.getLong("connected")
        || state.getInt("arenaX") != next.getInt("arenaX")) nextUse = 0;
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
    if (state.getBoolean("arena")) {
      if (!state.getBoolean("active")
          || state.getBoolean("done")
          || !state.getBoolean("encounterStarted")) return false;
      if (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
          && mc.level.getBlockState(hit.getBlockPos()).getBlock() instanceof NetNodeBlock)
        return false;
      long now = mc.level.getGameTime();
      if (now >= nextUse) {
        nextUse = now + 5;
        send(45);
      }
      return true;
    }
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

  @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
  public static void music(SelectMusicEvent e) {
    // MusicManager stops its current track and retries the normal selection after departure.
    if (inside()) e.overrideMusic(null);
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post e) {
    var mc = Minecraft.getInstance();
    if (mc.level == null) {
      state = new CompoundTag();
      level = null;
      NetFields.reset();
      if (sound != null) sound.stopLoop();
      sound = null;
      return;
    }
    if (level != mc.level) {
      level = mc.level;
      NetFields.reset();
      arrived = mc.level.getGameTime();
      if (!inside()) {
        if (sound != null) {
          sound.stopLoop();
          // Cancel a pending handshake or transfer if the player disconnected mid-cue.
          for (var cue :
              new NetSound[] {
                NetSound.BLACKWALL_BREACH, NetSound.BLACKWALL_TOUCH, NetSound.BLACKWALL_TRANSFER
              }) mc.getSoundManager().stop(cue.event().getLocation(), null);
        }
        sound = null;
      }
    }
    if (inside() && mc.player != null && !mc.isPaused())
      NetFields.gateAudio(state, mc.level.getGameTime());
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
    if (!inside() || mc.player == null || mc.screen != null || mc.options.hideGui) return;
    var g = e.getGuiGraphics();
    int w = g.guiWidth(), h = g.guiHeight();
    long t = mc.level.getGameTime();
    float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
    if (state.getLong("crossEnd") <= t) {
      dev.cybernetics2077.client.ui.NetHud.render(g, state);
      dev.cybernetics2077.client.ui.NetHud.context(g, state);
    }
    if (state.getLong("breachEnd") > t) {
      float p = Math.clamp((t + partial - state.getLong("breachStart")) / 120f, 0, 1);
      dev.cybernetics2077.client.ui.NetHud.prompt(
          g, "NEURAL AUTHENTICATION // " + (int) (100 * p) + "%", p);
    }
    if (state.getLong("window") > t
        && Math.abs(mc.player.getZ() - 128) < 4
        && state.getLong("crossEnd") <= t) {
      dev.cybernetics2077.client.ui.NetHud.prompt(
          g,
          mc.options.keyUse.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT)
              + " // TOUCH THE MEMBRANE",
          -1);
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
    double entrance = Math.clamp((t + partial - arrived) / 32., 0, 1);
    if (entrance < 1) g.fill(0, 0, w, h, ((int) (255 * (1 - entrance)) << 24) | 0x010307);
  }

  @SubscribeEvent
  public static void layer(RenderGuiLayerEvent.Pre e) {
    if (inside()) {
      var id = e.getName();
      String path = id.getPath();
      if (java.util.Set.of(
              "hotbar",
              "player_health",
              "armor_level",
              "food_level",
              "air_level",
              "experience_bar",
              "experience_level",
              "selected_item_name",
              "effects")
          .contains(path)) e.setCanceled(true);
    }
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
            NetRuntime.clientJammed = l -> l == Minecraft.getInstance().player && inside();
            NetRuntime.clientFrozen = NetClient::locked;
          });
    }
  }

  private NetClient() {}
}
