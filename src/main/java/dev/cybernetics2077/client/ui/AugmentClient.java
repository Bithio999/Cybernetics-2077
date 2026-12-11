package dev.cybernetics2077.client.ui;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.CyberwareClient;
import dev.cybernetics2077.combat.CyberwareNetwork;
import dev.cybernetics2077.cyberware.AugmentRuntime;
import net.minecraft.client.*;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class AugmentClient {
  public static final KeyMapping BERSERK = key("berserk", GLFW.GLFW_KEY_I),
      PUMP = key("blood_pump", GLFW.GLFW_KEY_H),
      CAMO = key("optical_camo", GLFW.GLFW_KEY_C),
      RESERVE = key("carry_reserve", GLFW.GLFW_KEY_B),
      FACEPLATE = key("faceplate", GLFW.GLFW_KEY_J);
  private static boolean jumpDown, charging;
  private static Object level;

  private static KeyMapping key(String id, int code) {
    return CyberKeys.create(id, code);
  }

  public static void action(int id) {
    PacketDistributor.sendToServer(new CyberwareNetwork.Action(id));
  }

  public static boolean highlighted(Entity entity) {
    var m = Minecraft.getInstance();
    if (m.level == null || m.player == null || entity == null || !entity.isAlive()) return false;
    for (var tag : CyberwareClient.own().getList("highlights", 10)) {
      var mark = (net.minecraft.nbt.CompoundTag) tag;
      if (mark.getInt("id") == entity.getId() && mark.getLong("until") > m.level.getGameTime())
        return true;
    }
    for (var raw : CyberwareClient.own().getCompound("forbidden").getList("reveals", 10)) {
      var n = (net.minecraft.nbt.CompoundTag) raw;
      if (n.getInt("id") == entity.getId()
          && n.getLong("until") > m.level.getGameTime()
          && (ScannerClient.active() || n.getBoolean("marked"))) return true;
    }
    return false;
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post e) {
    var m = Minecraft.getInstance();
    if (level != m.level || m.screen != null) {
      charging = false;
      jumpDown = m.options.keyJump.isDown();
      level = m.level;
    }
    if (m.player == null || m.screen != null) return;
    while (BERSERK.consumeClick()) action(5);
    while (PUMP.consumeClick()) action(6);
    while (CAMO.consumeClick()) action(7);
    while (RESERVE.consumeClick()) action(20);
    while (FACEPLATE.consumeClick()) action(21);
  }

  @SubscribeEvent
  public static void movement(MovementInputUpdateEvent e) {
    var m = Minecraft.getInstance();
    if (e.getEntity() != m.player || m.player == null || m.screen != null) return;
    boolean down = m.options.keyJump.isDown();
    var data = CyberwareClient.own();
    if (data.getInt("legTier") > 0 && !m.player.getAbilities().flying && !m.player.isPassenger()) {
      if (data.getBoolean("ankles")) {
        if (down && m.player.onGround() && !m.player.isInWater() && !m.player.onClimbable()) {
          if (!charging) {
            charging = true;
            action(9);
          }
          e.getInput().jumping = false;
        } else if (charging && !down) {
          charging = false;
          action(12);
          e.getInput().jumping = false;
        } else if (!m.player.onGround()) charging = false;
      } else if (down
          && !jumpDown
          && !m.player.onGround()
          && !m.player.isInWater()
          && !m.player.onClimbable()) action(8);
    }
    jumpDown = down;
  }

  @SubscribeEvent
  public static void hud(RenderGuiEvent.Post e) {
    var m = Minecraft.getInstance();
    if (m.player == null
        || m.screen != null
        || m.options.hideGui
        || ScannerClient.hudMotion().lens() > 0) return;
    CooldownDock.render(e.getGuiGraphics(), CyberwareClient.own(), m.level.getGameTime());
  }

  @EventBusSubscriber(
      modid = Cybernetics2077.ID,
      value = Dist.CLIENT,
      bus = EventBusSubscriber.Bus.MOD)
  public static final class Setup {
    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
      e.register(BERSERK);
      e.register(PUMP);
      e.register(CAMO);
      e.register(RESERVE);
      e.register(FACEPLATE);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
      e.enqueueWork(
          () -> {
            dev.cybernetics2077.cyberware.ExpansionRuntime.client =
                entity -> CyberwareClient.state(entity.getId()).getCompound("expansion");
            dev.cybernetics2077.cyberware.AugmentExpansion.clientLynx =
                p -> CyberwareClient.state(p.getId()).getInt("lynxTier");
            AugmentRuntime.clientCamo =
                p ->
                    CyberwareClient.state(p.getId()).getBoolean("camo")
                        && p.level().getGameTime()
                            < CyberwareClient.state(p.getId()).getLong("camoEnd");
            AugmentRuntime.clientBerserk =
                p ->
                    CyberwareClient.state(p.getId()).getBoolean("berserk")
                        && p.level().getGameTime()
                            < CyberwareClient.state(p.getId()).getLong("berserkEnd");
          });
    }
  }

  private AugmentClient() {}
}
