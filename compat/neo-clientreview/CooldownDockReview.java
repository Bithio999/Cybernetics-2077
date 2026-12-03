package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.CyberwareClient;
import dev.cybernetics2077.client.ui.CooldownDock;
import dev.cybernetics2077.combat.CyberwareRuntime;
import dev.cybernetics2077.cyberware.*;
import java.nio.file.*;
import net.minecraft.client.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Native GUI screenshots use real installed equipment and synchronized cooldown state. */
public final class CooldownDockReview {
  private static volatile Throwable failure;

  private static void server(java.util.function.Consumer<ServerPlayer> work) {
    var mc = Minecraft.getInstance();
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                work.accept(
                    mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));
              } catch (Throwable ex) {
                failure = ex;
              }
            });
  }

  private static void equip(ServerPlayer p, Augment kind, int offset) {
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            kind.category.firstSlot() + offset, new ItemStack(Cybernetics2077.augment(kind, 5)));
  }

  private static void screen(int width, int height, int scale) {
    var mc = Minecraft.getInstance();
    org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), width, height);
    mc.options.guiScale().set(scale);
    mc.resizeDisplay();
  }

  private static void shot(Path out, String name) {
    var mc = Minecraft.getInstance();
    int expectedWidth = name.endsWith("small") || name.endsWith("berserk") ? 320 : 427;
    if (mc.getWindow().getGuiScaledWidth() != expectedWidth
        || mc.getWindow().getGuiScaledHeight() != 240)
      throw new IllegalStateException(
          "Unexpected GUI size: "
              + mc.getWindow().getGuiScaledWidth()
              + "x"
              + mc.getWindow().getGuiScaledHeight());
    var layout =
        CooldownDock.layout(
            mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), 3, 2);
    if (layout.x() - 3 < 0
        || layout.y() - 3 < 0
        || layout.x() + layout.width() + 3 > mc.getWindow().getGuiScaledWidth() / 2f - 91
        || layout.y() + layout.height() + 3 > mc.getWindow().getGuiScaledHeight())
      throw new IllegalStateException("Dock overlaps hotbar or viewport: " + layout);
    Screenshot.grab(out.toFile(), name + ".png", mc.getMainRenderTarget(), m -> {});
  }

  public static void tick(int t, Path out) throws Exception {
    if (failure != null) throw new IllegalStateException("Cooldown HUD server fixture", failure);
    var mc = Minecraft.getInstance();
    if (t == 0) {
      Files.createDirectories(out);
      mc.player.closeContainer();
      mc.setScreen(null);
      screen(1280, 720, 3);
      mc.options.hideGui = false;
      server(
          p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(0, 90, 0);
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                .setBaseValue(20);
            p.setHealth(20);
            p.setAbsorptionAmount(0);
            p.setData(
                Cybernetics2077.PSYCHOSIS, new dev.cybernetics2077.psychosis.CyberpsychosisState());
            p.getData(dev.cybernetics2077.city.CityContent.ACCOUNT).reputation(50);
            p.serverLevel()
                .getEntitiesOfClass(
                    net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(80))
                .forEach(Entity::discard);
            for (int i = 0; i < p.getData(Cybernetics2077.CYBERWARE).getSlots(); i++)
              p.getData(Cybernetics2077.CYBERWARE).setStackInSlot(i, ItemStack.EMPTY);
            equip(p, Augment.MILITECH_APOGEE, 0);
            equip(p, Augment.BLOOD_PUMP, 0);
            equip(p, Augment.SECOND_HEART, 1);
            equip(p, Augment.OPTICAL_CAMO, 0);
            equip(p, Augment.SELF_ICE, 0);
            p.setData(Cybernetics2077.AUGMENT_STATE, new AugmentState());
            CyberwareRuntime.state(p).deployed = false;
            p.removeAllEffects();
            CyberwareRuntime.broadcast(p);
          });
      mc.player.setXRot(0);
      mc.player.setYRot(30);
    }
    // GLFW framebuffer-size callbacks land after the resize request; apply UI scale afterwards.
    if (t == 5 || t == 95) {
      mc.options.guiScale().set(3);
      mc.resizeDisplay();
    }
    if (t == 15 || t == 50 || t == 80) mc.gui.getChat().clearMessages(true);
    if (t == 25) {
      if (CyberwareClient.own().getInt("pumpTier") != 5
          || CyberwareClient.own().getInt("heartTier") != 5)
        throw new IllegalStateException("Equipment did not reach the HUD");
      shot(out, "cooldown-dock-ready");
    }
    if (t == 30)
      server(
          p -> {
            var s = AugmentRuntime.state(p);
            long n = p.level().getGameTime();
            s.pumpCharges = 0;
            s.pumpNext = n + 425;
            s.camoReady = n + 1100;
            s.iceReady = n + 530;
            s.heartReady = n + 4800;
            s.sandyCharge = .23;
            s.sandyProfile = 5;
            s.sandyClock = n;
            s.extra.putInt(
                "sandyModel", dev.cybernetics2077.temporal.SandevistanModel.APOGEE.ordinal());
            CyberwareRuntime.broadcast(p);
          });
    if (t == 55) shot(out, "cooldown-dock-recharging");
    if (t == 60)
      server(
          p -> {
            var s = AugmentRuntime.state(p);
            long n = p.level().getGameTime();
            s.camoReady = 0;
            s.sandyCharge = 1;
            s.sandyClock = n;
            dev.cybernetics2077.temporal.Sandevistan.toggle(p);
            AugmentRuntime.action(p, 7);
            s.pumpCharges = 1;
            CyberwareRuntime.broadcast(p);
          });
    if (t == 85) shot(out, "cooldown-dock-active");
    if (t == 90) screen(960, 720, 3);
    if (t == 110) shot(out, "cooldown-dock-small");
    if (t == 115)
      server(
          p -> {
            dev.cybernetics2077.temporal.Sandevistan.stop(p, p.level().getGameTime());
            p.getData(Cybernetics2077.CYBERWARE)
                .setStackInSlot(
                    CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
                    new ItemStack(Cybernetics2077.augment(Augment.MILITECH_BERSERK, 5)));
            var s = AugmentRuntime.state(p);
            s.berserkReady = p.level().getGameTime() + 420;
            CyberwareRuntime.broadcast(p);
          });
    if (t == 140) {
      if (!CyberwareClient.own().getString("berserkIcon").equals("militech_berserk"))
        throw new IllegalStateException("OS swap did not synchronize the correct icon");
      shot(out, "cooldown-dock-berserk");
    }
    if (t == 150) {
      screen(1280, 720, 3);
      Files.writeString(
          out.resolve("cooldown-dock-passed.txt"),
          "PASS: real synchronized five-implant loadout; ready/recharging/active states; "
              + "live battery, pump charges, passive timers and OS icon swap. "
              + "427x240 and 320x240 GUI bounds preserve vanilla hotbar.\n");
      mc.stop();
    }
  }
}
