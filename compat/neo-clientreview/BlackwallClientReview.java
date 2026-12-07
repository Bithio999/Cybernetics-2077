package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import dev.cybernetics2077.net.*;
import java.nio.file.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Disposable real-dimension visual and lifecycle fixture. Never included by production builds. */
public final class BlackwallClientReview {
  private static volatile Throwable failure;
  private static int time;

  private static void server(java.util.function.Consumer<ServerPlayer> fn) {
    var mc = Minecraft.getInstance();
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                fn.accept(
                    mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));
              } catch (Throwable t) {
                failure = t;
              }
            });
  }

  private static void shot(Path out, String name) {
    Screenshot.grab(
        out.toFile(), name + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> {});
  }

  public static void tick(int t, Path out) throws Exception {
    if (failure != null) throw new IllegalStateException("Blackwall server review", failure);
    var mc = Minecraft.getInstance();
    if (mc.getOverlay() != null || mc.isPaused()) return;
    if (time == 279
        && dev.cybernetics2077.client.net.NetClient.state.getLong("breachEnd")
            >= mc.level.getGameTime() - 4) return;
    time++;
    if (time == 1) {
      Files.createDirectories(out);
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      mc.options.fov().set(70);
      mc.options.hideGui = false;
      mc.setScreen(null);
      server(
          p -> {
            if (NetRuntime.active(p)) NetRuntime.finish(p, "REVIEW RESET");
            p.setGameMode(GameType.SURVIVAL);
            p.getPersistentData().remove(UltimateHacks.DATA);
            p.teleportTo(p.server.overworld(), 0.5, 120, -2.5, java.util.Set.of(), 0, 0);
            p.setHealth(p.getMaxHealth());
            p.setNoGravity(false);
            p.removeAllEffects();
            p.setData(Cybernetics2077.AUGMENT_STATE, new AugmentState());
            p.setData(
                Cybernetics2077.PSYCHOSIS, new dev.cybernetics2077.psychosis.CyberpsychosisState());
            p.setData(NetContent.SESSION.get(), new NetSession());
            var inv = p.getData(Cybernetics2077.CYBERWARE);
            for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
            inv.setStackInSlot(
                CyberwareCategory.FACE.firstSlot(),
                new ItemStack(Cybernetics2077.OPTICS_TIERS.get(4).get()));
            inv.setStackInSlot(
                CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
                new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.TETRATRONIC, 5)));
            p.getData(dev.cybernetics2077.city.CityContent.ACCOUNT.get()).reputation(50);
            for (int x = -4; x <= 4; x++)
              for (int z = -5; z <= 5; z++)
                p.serverLevel()
                    .setBlock(new BlockPos(x, 119, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            p.serverLevel()
                .setBlock(
                    new BlockPos(0, 120, 0), NetContent.TERMINAL.get().defaultBlockState(), 3);
            p.setOnGround(true);
            CyberwareRuntime.broadcast(p);
            NetNetwork.open(p, new BlockPos(0, 120, 0));
          });
    }
    if (time == 30) shot(out, "neural-terminal-menu");
    if (time == 40) {
      mc.setScreen(null);
      server(
          p -> {
            if (!NetRuntime.enter(p, new BlockPos(0, 120, 0)))
              throw new IllegalStateException("Could not enter generated Net");
          });
    }
    if (time == 90) {
      if (!dev.cybernetics2077.client.net.NetClient.inside())
        throw new IllegalStateException("Client Net dimension unavailable");
      shot(out, "net-hub");
    }
    if (time == 105)
      server(
          p -> {
            p.teleportTo(p.serverLevel(), .5, 97, 103.5, java.util.Set.of(), 0, -12);
          });
    if (time == 135) {
      if (!dev.cybernetics2077.client.net.NetClient.ambiencePlaying())
        throw new IllegalStateException("Ambience loop not active");
      shot(out, "blackwall-approach");
    }
    if (time == 150)
      server(
          p -> {
            var s = p.getData(NetContent.SESSION.get()).data;
            s.putInt("relays", 7);
            p.teleportTo(p.serverLevel(), .5, 97, 113.5, java.util.Set.of(), 0, 0);
            NetRuntime.command(p, 3);
          });
    if (time == 180) shot(out, "blackwall-handshake");
    if (time == 205)
      mc.reloadResourcePacks()
          .whenComplete(
              (v, error) -> {
                if (error != null) failure = error;
              });
    if (time == 275 && !dev.cybernetics2077.client.net.NetClient.ambiencePlaying())
      throw new IllegalStateException("Ambience did not recover after resource reload");
    if (time == 280)
      server(
          p -> {
            p.teleportTo(p.serverLevel(), .5, 97, 125.9, java.util.Set.of(), 0, 0);
            if (!NetRuntime.startCrossing(p))
              throw new IllegalStateException("Touch crossing rejected");
          });
    if (time == 303) shot(out, "blackwall-contact");
    if (time == 325) shot(out, "blackwall-crossing");
    if (time == 370)
      server(
          p -> {
            if (p.getZ() <= 128 || !NetRuntime.active(p))
              throw new IllegalStateException("Crossing failed");
            p.teleportTo(p.serverLevel(), .5, 97, 232, java.util.Set.of(), 0, -8);
          });
    if (time == 400) shot(out, "old-net-palinode");
    if (time == 415)
      server(
          p -> {
            var ai = NetRuntime.rogue(p);
            if (ai == null) throw new IllegalStateException("No Palinode");
            ai.hostile(true);
          });
    if (time == 435)
      server(
          p -> {
            p.teleportTo(
                p.serverLevel(), p.getX(), p.getY(), p.getZ(), java.util.Set.of(), p.getYRot(), 22);
          });
    if (time == 440) shot(out, "palinode-attack");
    if (time == 448)
      server(
          p -> {
            p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), java.util.Set.of(), 180, 0);
          });
    if (time == 460) shot(out, "blackwall-return-view");
    if (time == 465)
      server(
          p -> {
            NetRuntime.finish(p, "REVIEW COMPLETE");
            if (p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD)
              throw new IllegalStateException("Return failed");
          });
    if (time == 490) {
      if (dev.cybernetics2077.client.net.NetScene.lastVertices < 32768
          || dev.cybernetics2077.client.net.NetScene.lastVertices > 50000)
        throw new IllegalStateException("Static mesh budget leaked across resource reload");
      if (dev.cybernetics2077.client.net.NetClient.inside())
        throw new IllegalStateException("Client stayed in Net");
      Files.writeString(
          out.resolve("passed.txt"),
          "PASS: real terminal, generated Net dimension, shader compilation, static GPU"
              + " lattice/wall, handshake/touch/crossing, rogue-AI spawn/attack, physical anchor"
              + " and restored origin dimension; ambience before/after resource reload and bounded"
              + " GPU meshes.\n");
      mc.stop();
    }
  }
}
