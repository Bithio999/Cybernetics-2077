package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.city.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.forbidden.*;
import dev.cybernetics2077.net.*;
import java.nio.file.*;
import java.util.Set;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;

/** Disposable native contact-transfer and three distinct encounter walkthrough. */
public final class BlackwallClientReview {
  private static volatile Throwable failure;
  private static int time, serpentFrames;
  private static ServerPlayer crossingRunner;
  private static long crossingStart;
  private static volatile boolean contactVerified, arrivalVerified;

  // Chunk streaming can advance the client and integrated server at different rates.
  // Sample the two held poses on the same clock as NetRuntime.
  private static void observeCrossing(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
    var p = crossingRunner;
    if (p == null || p.server != event.getServer()) return;
    long elapsed = p.level().getGameTime() - crossingStart;
    try {
      if (elapsed == 30) {
        check(
            Math.abs(p.getZ() - 125.9) < .001 && !NetRuntime.data(p).getBoolean("arena")
                && NetRuntime.breaching(p),
            "Player walked through wall");
        contactVerified = true;
      }
      if (elapsed == 65) {
        check(
            NetRuntime.data(p).getBoolean("arena")
                && Math.abs(p.getZ() - 210.1) < .001
                && Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot() - 180)) < .1
                && NetRuntime.breaching(p),
            "Arrival did not retain hand on wall at z=" + p.getZ() + ", yaw=" + p.getYRot());
        arrivalVerified = true;
        crossingRunner = null;
      }
    } catch (Throwable t) {
      failure = t;
      crossingRunner = null;
    }
  }

  private static final BlockPos CHAIR = new BlockPos(0, 120, 0);

  private static void check(boolean v, String msg) {
    if (!v) throw new IllegalStateException(msg);
  }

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

  private static void select(int i) throws Exception {
    var f = dev.cybernetics2077.client.ui.ScannerClient.class.getDeclaredField("selectedProgram");
    f.setAccessible(true);
    f.setInt(null, i);
  }

  private static void tool(ServerPlayer p, int t, int i) {
    var v = NetEncounter.node(p, i);
    p.teleportTo(p.serverLevel(), v.x, v.y - 1, v.z - 2, Set.of(), 0, 0);
    NetEncounter.interact(p, t, i);
  }

  private static void aim(ServerPlayer p, int i) {
    var v = NetEncounter.node(p, i);
    p.setNoGravity(false);
    p.teleportTo(p.serverLevel(), v.x, v.y - 1, v.z - 3, Set.of(), 0, 0);
    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v);
    NetNetwork.send(p);
  }

  private static void stage(ServerPlayer p, int kind) {
    var s = NetRuntime.data(p);
    s.putInt("arenaX", 512 + (30 + kind) * 192);
    s.putInt("kind", kind);
    s.putBoolean("arena", true);
    s.putBoolean("done", false);
    s.putBoolean("encounterStarted", false);
    s.putLong("crossEnd", 0);
    int origin = s.getInt("arenaX");
    for (int cx = (origin - 32) >> 4; cx <= (origin + 32) >> 4; cx++)
      for (int cz = 12; cz <= 17; cz++) p.serverLevel().getChunk(cx, cz);
    var old = NetRuntime.rogue(p);
    if (old != null) old.discard();
    var ai = NetContent.ROGUE.get().create(p.serverLevel());
    ai.owner(p.getUUID());
    ai.kind(kind);
    ai.moveTo(origin + .5, 101, kind == 2 ? 269 : 244, 180, 0);
    ai.setInvulnerable(true);
    p.serverLevel().addFreshEntity(ai);
    s.putUUID("rogue", ai.getUUID());
    NetEncounter.start(p);
    p.teleportTo(p.serverLevel(), origin + .5, 97, 211, Set.of(), 0, -12);
    NetNetwork.send(p);
  }

  public static void tick(int ignored, Path out) throws Exception {
    if (failure != null) throw new IllegalStateException("Native Net review", failure);
    var mc = Minecraft.getInstance();
    if (mc.getOverlay() != null || mc.isPaused()) return;
    time++;
    if (time == 1) {
      Files.createDirectories(out);
      Files.createDirectories(out.resolve("crossing-frames"));
      Files.createDirectories(out.resolve("serpent-frames"));
      BlackwallSurfaceProbe.run(out);
      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
          BlackwallClientReview::observeCrossing);
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      mc.options.fov().set(70);
      mc.options.hideGui = false;
      check(
          dev.cybernetics2077.client.ui.CyberKeys.create(
                      "review_default", org.lwjgl.glfw.GLFW.GLFW_KEY_V)
                  .getKeyModifier()
              == net.neoforged.neoforge.client.settings.KeyModifier.NONE,
          "TaCZ changed default modifier");
      mc.setScreen(null);
      server(
          p -> {
            if (NetRuntime.active(p)) NetRuntime.finish(p, "RESET");
            p.setGameMode(GameType.SURVIVAL);
            p.getPersistentData().remove(UltimateHacks.DATA);
            p.teleportTo(p.server.overworld(), .5, 120, -4.5, Set.of(), 0, 16);
            p.setHealth(p.getMaxHealth());
            p.setNoGravity(false);
            p.removeAllEffects();
            p.setData(Cybernetics2077.AUGMENT_STATE, new AugmentState());
            p.setData(
                Cybernetics2077.PSYCHOSIS, new dev.cybernetics2077.psychosis.CyberpsychosisState());
            p.setData(NetContent.SESSION, new NetSession());
            p.setData(ForbiddenContent.STATE, new ForbiddenState());
            var inv = p.getData(Cybernetics2077.CYBERWARE);
            for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 7));
            p.getData(CityContent.ACCOUNT).setStreetCred(50);
            p.getData(CityContent.ACCOUNT).credit(500000);
            for (int x = -9; x <= 9; x++)
              for (int z = -8; z <= 7; z++)
                p.serverLevel()
                    .setBlock(new BlockPos(x, 119, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            for (var entity : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(20)))
              if (entity instanceof net.minecraft.world.entity.Mob
                  || entity instanceof net.minecraft.world.entity.item.ItemEntity) entity.discard();
            for (int x = -5; x <= 5; x++)
              for (int y = 120; y <= 124; y++)
                for (int z = -6; z <= 6; z++)
                  p.serverLevel()
                      .setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
            var s =
                NetContent.CHAIR
                    .get()
                    .defaultBlockState()
                    .setValue(NetrunningChair.FACING, Direction.SOUTH);
            p.serverLevel().setBlock(CHAIR, s, 3);
            p.serverLevel().setBlock(CHAIR.south(), s.setValue(NetrunningChair.FOOT, true), 3);
            p.setOnGround(true);
            CyberwareRuntime.broadcast(p);
          });
    }
    if (time == 20) server(p -> p.teleportTo(p.serverLevel(), 3.5, 120, 4.5, Set.of(), 140, 18));
    if (time == 28) shot(out, "netrunning-chair");
    if (time == 30) server(p -> NetNetwork.open(p, CHAIR));
    if (time == 50) shot(out, "chair-interface");
    if (time == 55) {
      mc.setScreen(null);
      server(
          p -> {
            check(NetRuntime.enter(p, CHAIR), "Gearless chair entry rejected");
            check(p.getInventory().isEmpty(), "Physical inventory entered Net");
            check(NetRuntime.data(p).contains("physical"), "No durable escrow");
            NetRuntime.data(p).putInt("kind", 0);
          });
    }

    if (time == 100) {
      check(dev.cybernetics2077.client.net.NetClient.inside(), "Net absent");
      server(p -> NetRuntime.command(p, 3));
    }
    if (time == 230)
      server(
          p -> {
            p.teleportTo(p.serverLevel(), .5, 97, 125.9, Set.of(), 0, 0);
            check(NetRuntime.startCrossing(p), "Touch rejected");
            crossingStart = NetRuntime.data(p).getLong("crossStart");
            crossingRunner = p;
          });
    if (time >= 230 && time < 330)
      shot(
          out.resolve("crossing-frames"), String.format(java.util.Locale.ROOT, "%04d", time - 230));
    if (!Boolean.getBoolean("cybernetics2077.membraneReview")) {
      if (time == 260) shot(out, "crossing-contact");
      if (time == 295) shot(out, "crossing-arrival");
    }
    if (time == 330) check(contactVerified && arrivalVerified, "Missing crossing samples");
    if (time == 335)
      server(
          p -> {
            check(NetRuntime.data(p).getFloat("integrity") == 100, "Crossing cost integrity");
            stage(p, 0);
          });
    if (time == 340)
      server(
          p -> {
            p.setNoGravity(true);
            p.teleportTo(
                p.serverLevel(),
                NetRuntime.data(p).getInt("arenaX") + .5,
                110,
                214,
                Set.of(),
                0,
                30);
          });
    if (time == 350) shot(out, "palinode-gallery");
    if (time == 355) server(p -> aim(p, NetRuntime.data(p).getIntArray("order")[0]));
    if (time == 360) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(true);
    if (time == 380) dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    if (time == 395)
      server(
          p ->
              check(
                  NetRuntime.data(p).getInt("inspected")
                      == NetRuntime.data(p).getIntArray("order")[0],
                  "Actual scanner failed Inspect"));
    if (time == 400) {
      shot(out, "palinode-scanner");
      select(2);
    }
    if (time == 410) dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    if (time == 430) {
      shot(out, "palinode-preserved");
      server(p -> check(NetRuntime.data(p).getInt("route") == 1, "Actual scanner failed Anchor"));
    }
    if (time == 435) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(false);
    if (time == 440)
      server(
          p -> {
            var s = NetRuntime.data(p);
            for (int round = 0; round < 3; round++) {
              s.putLong("demoUntil", p.level().getGameTime() - 1);
              s.putLong("anchorReady", 0);
              int[] order = s.getIntArray("order");
              tool(p, 2, order[0]);
              for (int i = 1; i < order.length; i++) tool(p, 1, order[i]);
            }
            check(
                s.getBoolean("done") && s.getInt("pendingComponents") == 1,
                "Archive completion failed");
            stage(p, 1);
          });
    if (time == 450)
      server(
          p -> {
            p.setNoGravity(true);
            p.teleportTo(
                p.serverLevel(),
                NetRuntime.data(p).getInt("arenaX") + .5,
                108,
                219,
                Set.of(),
                0,
                30);
          });
    if (time == 460) {
      shot(out, "mercator-vaults");
      server(p -> aim(p, 4));
    }
    if (time == 465) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(true);
    if (time == 482) {
      select(0);
      dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    }
    if (time == 500) shot(out, "mercator-ledger");
    if (time == 505) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(false);
    if (time == 510)
      server(
          p -> {
            var s = NetRuntime.data(p);
            for (int r = 0; r < 3; r++) {
              int good = s.getInt("goodNode");
              tool(p, 0, 4);
              tool(p, 0, good);
              s.putLong("anchorReady", 0);
              tool(p, 2, 4);
              tool(p, 1, 0);
              tool(p, 1, good);
            }
            check(
                s.getBoolean("done") && (s.getInt("pendingComponents") & 2) != 0,
                "Contracts failed");
            stage(p, 2);
          });
    if (time == 530) shot(out, "vorax-cover-route");
    if (time == 535)
      server(
          p -> {
            p.setNoGravity(true);
            p.teleportTo(
                p.serverLevel(),
                NetRuntime.data(p).getInt("arenaX") + .5,
                122,
                214,
                Set.of(),
                0,
                30);
          });
    if (time == 550) shot(out, "vorax-surveillance");

    if (time == 552 && serpentFrames < 240) {
      int frame = serpentFrames++;
      mc.options.hideGui = true;
      if (frame == 0)
        server(
            p -> {
              p.setNoGravity(true);
              p.teleportTo(
                  p.serverLevel(),
                  NetRuntime.data(p).getInt("arenaX") + 20,
                  115,
                  226,
                  Set.of(),
                  60,
                  15);
            });
      if (frame == 120)
        server(
            p ->
                p.teleportTo(
                    p.serverLevel(),
                    NetRuntime.data(p).getInt("arenaX") + 20,
                    119,
                    262,
                    Set.of(),
                    105,
                    20));
      server(
          p -> {
            var pose = NetEncounter.serpent(p);
            p.lookAt(
                net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                pose.eye().subtract(pose.forward().scale(4)));
          });
      shot(out.resolve("serpent-frames"), String.format(java.util.Locale.ROOT, "%04d", frame));
      if (frame == 110) shot(out, "vorax-serpent-profile");
      if (frame == 225) shot(out, "vorax-serpent-bridge");
      time--;
      return;
    }
    if (time == 552) mc.options.hideGui = false;
    if (time == 560)
      server(
          p -> {
            var pose = NetEncounter.serpent(p);
            var right =
                pose.forward().cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize();
            boolean placed = false;
            for (int side : new int[] {-1, 1})
              for (int rise : new int[] {0, 2, 4}) {
                if (placed) continue;
                var eye =
                    pose.eye()
                        .subtract(pose.forward().scale(6))
                        .add(right.scale(side * 6))
                        .add(0, rise, 0);
                var feet = eye.add(0, -p.getEyeHeight(), 0);
                if (!p.level().noCollision(p, p.getBoundingBox().move(feet.subtract(p.position())))
                    || !NetEncounter.visible(p.level(), eye, pose.eye(), p)) continue;
                p.setNoGravity(true);
                p.teleportTo(p.serverLevel(), feet.x, feet.y, feet.z, Set.of(), 0, 0);
                p.lookAt(
                    net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, pose.eye());
                NetNetwork.send(p);
                placed = true;
              }
            check(placed, "No clear moving-head view");
          });
    if (time >= 560 && time <= 620)
      server(
          p ->
              p.lookAt(
                  net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                  NetEncounter.serpent(p).eye()));
    if (time == 565) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(true);
    if (time == 580) {
      select(0);
      dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    }
    if (time == 595) {
      server(p -> check(NetRuntime.data(p).getInt("inspected") == 4, "Moving head Inspect failed"));
      select(2);
    }
    if (time == 600) dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    if (time == 620) {
      shot(out, "vorax-patrol-held");
      server(
          p ->
              check(
                  NetRuntime.data(p).getInt("anchorNode") == 4
                      && NetRuntime.data(p).getLong("anchorUntil") > p.level().getGameTime(),
                  "Moving head Anchor failed"));
    }
    if (time == 625) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(false);
    if (time == 627)
      server(
          p -> {
            var pose = NetEncounter.serpent(p);
            var at =
                pose.eye()
                    .subtract(pose.forward().scale(5))
                    .add(
                        pose.forward()
                            .cross(new net.minecraft.world.phys.Vec3(0, 1, 0))
                            .normalize()
                            .scale(12))
                    .add(0, 4, 0);
            p.teleportTo(p.serverLevel(), at.x, at.y - p.getEyeHeight(), at.z, Set.of(), 0, 0);
            p.lookAt(
                net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                pose.eye().subtract(pose.forward().scale(5)));
          });
    if (time == 630) mc.options.hideGui = true;
    if (time == 637) shot(out, "vorax-serpent-close");
    if (time == 639) mc.options.hideGui = false;
    if (time == 640)
      server(
          p -> {
            var s = NetRuntime.data(p);
            s.putLong("snakeHoldStart", -1);
            s.putLong("snakePaused", 0);
            s.putLong("anchorUntil", 0);
            for (int i = 0; i < 3; i++) {
              tool(p, 0, i);
              long now = p.level().getGameTime();
              for (int clock = 0; clock < 1400; clock += 10) {
                s.putLong("encounterStart", now - clock);
                if (!NetEncounter.spotted(p)) {
                  NetEncounter.interact(p, 1, i);
                  break;
                }
              }
            }
            check(s.getInt("disabled") == 7 && !s.getBoolean("done"), "Seal requirements failed");
            var cache = NetEncounter.node(p, 3);
            p.teleportTo(p.serverLevel(), cache.x, cache.y - 1, cache.z - 2, Set.of(), 0, 0);
            s.putLong("encounterStart", p.level().getGameTime());
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, cache);
            NetNetwork.send(p);
          });
    if (time == 650) shot(out, "vorax-cache-ready");
    if (time == 652) {
      select(1);
      dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(true);
    }
    if (time == 670) dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    if (time == 710) {
      dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(false);
      server(
          p ->
              check(
                  NetRuntime.data(p).getBoolean("done")
                      && NetRuntime.data(p).getInt("pendingComponents") == 7,
                  "Real scanner cache upload did not secure architecture"));
    }
    if (time == 712) shot(out, "vorax-extraction");
    if (time == 715)
      mc.reloadResourcePacks()
          .whenComplete(
              (v, t) -> {
                if (t != null) failure = t;
              });
    if (time == 740) {
      check(
          dev.cybernetics2077.client.net.NetScene.lastVertices < 160000,
          "Static mesh budget exceeded");
      server(
          p -> {
            NetRuntime.finish(p, "NATIVE REVIEW RETURN");
            check(
                p.level().dimension() == Level.OVERWORLD
                    && p.getInventory().countItem(Items.DIAMOND) == 7,
                "Physical inventory failed");
            for (var item : ForbiddenContent.COMPONENTS.values())
              check(
                  p.getInventory().countItem(item.get()) == 1,
                  "Typed component missing/duplicated");
          });
    }
    if (time == 760) {
      Files.writeString(
          out.resolve("passed.txt"),
          "PASS: contact transfer, all three encounters, vertical VORAX patrol and moving-head"
              + " scanner Inspect/Anchor, upper seals/cache, original inventory and all components"
              + " restored, resource reload.\n");
      mc.stop();
    }
  }

  private BlackwallClientReview() {}
}
