package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.city.*;
import dev.cybernetics2077.client.ui.ScannerClient;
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
import net.minecraft.world.phys.Vec3;

/** Disposable native traversal, prediction, moving-head scan and reward regression. */
public final class VoraxClientReview {
  private static int time, frames;
  private static volatile Throwable failure;
  private static final BlockPos CHAIR = new BlockPos(0, 120, 0);

  private static void check(boolean b, String s) {
    if (!b) throw new IllegalStateException(s);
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
    var f = ScannerClient.class.getDeclaredField("selectedProgram");
    f.setAccessible(true);
    f.setInt(null,Math.max(0,i-1));
  }

  private static void camera(ServerPlayer p, Vec3 local, Vec3 look) {
    double origin = NetEncounter.origin(p);
    p.teleportTo(p.serverLevel(), local.x + origin, local.y, local.z, Set.of(), 0, 0);
    p.setNoGravity(true);
    p.setDeltaMovement(Vec3.ZERO);
    p.lookAt(
        net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, look.add(origin, 0, 0));
    NetNetwork.send(p);
  }

  public static void tick(int ignored, Path out) throws Exception {
    if (failure != null) throw new IllegalStateException("VORAX native review", failure);
    var mc = Minecraft.getInstance();
    if (mc.getOverlay() != null || mc.isPaused()) return;
    time++;
    if (time == 1) {
      Files.createDirectories(out.resolve("motion"));
      mc.setScreen(null);
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      mc.options.fov().set(80);
      mc.options.hideGui = false;
      server(
          p -> {
            if (NetRuntime.active(p)) NetRuntime.finish(p, "RESET");
            p.setGameMode(GameType.SURVIVAL);
            p.setNoGravity(false);
            p.removeAllEffects();
            p.setHealth(p.getMaxHealth());
            p.setData(NetContent.SESSION, new NetSession());
            p.setData(Cybernetics2077.AUGMENT_STATE, new AugmentState());
            p.setData(
                Cybernetics2077.PSYCHOSIS, new dev.cybernetics2077.psychosis.CyberpsychosisState());
            p.setData(ForbiddenContent.STATE, new ForbiddenState());
            var inv = p.getData(Cybernetics2077.CYBERWARE);
            for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 7));
            p.getData(CityContent.ACCOUNT).setStreetCred(50);
            p.teleportTo(p.server.overworld(), .5, 120, -3.5, Set.of(), 0, 0);
            for (int x = -3; x <= 3; x++)
              for (int z = -5; z <= 4; z++) {
                p.serverLevel()
                    .setBlock(new BlockPos(x, 119, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                for (int y = 120; y <= 124; y++)
                  p.serverLevel()
                      .setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
              }
            var chair =
                NetContent.CHAIR
                    .get()
                    .defaultBlockState()
                    .setValue(NetrunningChair.FACING, Direction.SOUTH);
            p.serverLevel().setBlock(CHAIR, chair, 3);
            p.serverLevel().setBlock(CHAIR.south(), chair.setValue(NetrunningChair.FOOT, true), 3);
          });
    }
    if (time == 15)
      server(
          p -> {
            check(NetRuntime.enter(p, CHAIR), "Chair rejected");
            var s = NetRuntime.data(p);
            s.putBoolean("arena", true);
            s.putInt("kind", 2);
            s.putInt("arenaX", 512 + 65 * 192);
            s.putBoolean("encounterStarted", false);
            s.putLong("crossEnd", 0);
            int origin = s.getInt("arenaX");
            for (int cx = (origin - 32) >> 4; cx <= (origin + 32) >> 4; cx++)
              for (int cz = 12; cz <= 17; cz++) {
                p.serverLevel().getChunk(cx, cz);
                NetScenery.migrate(p.serverLevel(), new ChunkPos(cx, cz));
              }
            var ai = NetContent.ROGUE.get().create(p.serverLevel());
            ai.owner(p.getUUID());
            ai.kind(2);
            ai.setInvulnerable(true);
            ai.moveTo(origin, 103, 230, 0, 0);
            p.serverLevel().addFreshEntity(ai);
            s.putUUID("rogue", ai.getUUID());
            NetEncounter.start(p);
            camera(p, new Vec3(26, 148, 246), new Vec3(-8, 120, 248));
          });
    if (Boolean.getBoolean("cybernetics2077.encounterHudReview") && time >= 65) {
      hudReview(out);
      return;
    }
    if (time == 65) shot(out, "vorax-cylindrical-arena");
    if (time == 70)
      server(
          p -> {
            var at = VoraxArena.landing(0);
            camera(p, at, VoraxArena.anchor(3));
          });
    if (time == 90) {
      select(3);
      ScannerClient.KEY.setDown(true);
    }
    if (time == 112) shot(out, "phase-shift-scanner");
    if (time == 116) ScannerClient.quickhack();
    if (time == 140) {
      server(
          p ->
              check(
                  p.position().distanceTo(NetPhase.destination(p, 8)) < .1,
                  "Actual scanner Phase Shift did not arrive: "
                      + NetRuntime.data(p).getString("info")));
      shot(out, "phase-arrival");
    }
    if (time == 145) ScannerClient.KEY.setDown(false);
    if (time == 150)
      server(
          p -> {
            var at = VoraxArena.landing(3);
            camera(p, at, new Vec3(-5, 111, 247));
          });
    if (time >= 175 && time < 375) {
      shot(out.resolve("motion"), String.format("frame-%04d", frames++));
    }
    if (time == 240) shot(out, "vorax-hunting");
    if (time == 380)
      server(
          p -> {
            var pose = NetEncounter.serpent(p);
            var chain = NetSerpent.chain(NetRuntime.data(p), p.level().getGameTime());
            Vec3 centre = chain[0].lerp(chain[chain.length - 1], .5);
            Vec3 side = pose.forward().cross(new Vec3(0, 1, 0)).normalize();
            if (side.lengthSqr() < .1) side = new Vec3(1, 0, 0);
            camera(p, centre.add(side.scale(14)).add(0, 3, 0), centre);
          });
    if (time == 390) mc.options.hideGui = true;
    if (time == 400) shot(out, "vorax-articulated-body");
    if (time == 409) mc.options.hideGui = false;
    if (time == 410)
      server(
          p -> {
            var pose = NetEncounter.serpent(p);
            var local = pose.eye().subtract(new Vec3(NetEncounter.origin(p), 0, 0));
            var side = pose.forward().cross(new Vec3(0, 1, 0)).normalize();
            if (side.lengthSqr() < .1) side = new Vec3(1, 0, 0);
            camera(p, local.add(side.scale(12)).add(0, 1, 0), local);
          });
    if (time >= 425 && time < 465)
      mc.player.lookAt(
          net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
          NetEncounter.position(
              dev.cybernetics2077.client.net.NetClient.state, 4, mc.level.getGameTime()));
    if (time == 425) {
      select(2);
      ScannerClient.KEY.setDown(true);
    }
    if (time == 445) ScannerClient.quickhack();
    if (time == 465) {
      server(
          p ->
              check(
                  NetRuntime.data(p).getLong("anchorUntil") > p.level().getGameTime(),
                  "Moving-head Anchor failed"));
      shot(out, "vorax-held");
    }
    if (time == 470) ScannerClient.KEY.setDown(false);
    if (time == 475)
      server(
          p -> {
            var s = NetRuntime.data(p);
            s.putLong("snakeHoldStart", -1);
            s.putLong("snakePaused", 0);
            s.putLong("anchorUntil", 0);
            s.remove("snakeCurve");
            s.remove("snakeNext");
            s.putLong("encounterStart", p.level().getGameTime());
            NetSerpent.tick(p);
            for (int i = 0; i < 3; i++) {
              var v = NetEncounter.node(p, i);
              camera(
                  p,
                  new Vec3(v.x - NetEncounter.origin(p), v.y - 1, v.z - 2),
                  v.subtract(new Vec3(NetEncounter.origin(p), 0, 0)));
              s.putLong("scanReady",0);NetEncounter.interact(p, 0, i);
              NetEncounter.interact(p, 1, i);
            }
            check(
                s.getInt("disabled") == 7 && !s.getBoolean("done"),
                "Seal release bypassed or failed");
            var cache = NetEncounter.node(p, 3);
            camera(
                p,
                new Vec3(cache.x - NetEncounter.origin(p), cache.y - 1, cache.z - 2),
                cache.subtract(new Vec3(NetEncounter.origin(p), 0, 0)));
          });
    if (time == 490) {
      select(1);
      ScannerClient.KEY.setDown(true);
    }
    if (time == 510) ScannerClient.quickhack();
    if (time == 550) {
      ScannerClient.KEY.setDown(false);
      server(p -> check(NetRuntime.data(p).getBoolean("done"), "Final cache upload failed"));
    }
    if (time == 560) shot(out, "vorax-architecture-secured");
    if (time == 565)
      mc.reloadResourcePacks()
          .whenComplete(
              (v, t) -> {
                if (t != null) failure = t;
              });
    if (time == 595)
      server(
          p -> {
            check(
                dev.cybernetics2077.client.net.NetScene.lastVertices < 160000,
                "Mesh budget exceeded");
            NetRuntime.finish(p, "NATIVE RETURN");
            p.setNoGravity(false);
            check(
                p.level().dimension() == Level.OVERWORLD
                    && p.getInventory().countItem(Items.DIAMOND) == 7
                    && p.getInventory()
                            .countItem(ForbiddenContent.COMPONENTS.get(ForbiddenKind.VORAX).get())
                        == 1,
                "Inventory/component return failed");
          });
    if (time == 615) {
      Files.writeString(
          out.resolve("passed.txt"),
          "PASS: cylindrical five-deck arena; actual scanner Phase Shift; moving spline serpent,"
              + " Anchor; three seals plus real cache upload; typed reward/inventory return;"
              + " resource reload; bounded mesh.\n"
              + "Frames: "
              + frames
              + "\n");
      mc.stop();
    }
  }

  /**
   * Rendering fixture seeds progress snapshots; it does not claim encounter completion coverage.
   */
  private static void hudReview(Path out) throws Exception {
    var mc = Minecraft.getInstance();
    int step = time - 65;
    int kind = step / 160, local = step % 160;
    if (kind < 3 && local == 0)
      server(
          p -> {
            var s = NetRuntime.data(p);
            s.putInt("kind", kind);
            s.putInt("arenaX", 512 + (30 + kind) * 192);
            s.putBoolean("done", false);
            s.putBoolean("encounterStarted", false);
            s.putLong("crossEnd", 0);
            int origin = s.getInt("arenaX");
            for (int cx = (origin - 32) >> 4; cx <= (origin + 32) >> 4; cx++)
              for (int cz = 12; cz <= 17; cz++) p.serverLevel().getChunk(cx, cz);
            camera(p, new Vec3(24, 121, 239), new Vec3(0, 106, 251));
            NetEncounter.start(p);
            var ai = NetRuntime.rogue(p);
            if (ai != null) ai.kind(kind);
            s.putString("speech", "");
            s.putString("info", "");
            NetNetwork.send(p);
          });
    if (kind < 3 && (local == 35 || local == 70 || local == 105))
      server(
          p -> {
            var s = NetRuntime.data(p);
            int progress = local / 35;
            s.putInt("progress", progress);
            s.putInt("alarm", 0);
            if (kind == 2) s.putInt("disabled", (1 << progress) - 1);
            else if (progress == 3) s.putBoolean("done", true);
            NetNetwork.send(p);
          });
    if (kind < 3 && (local == 25 || local == 60 || local == 95 || local == 130))
      shot(out, new String[] {"palinode", "mercator", "vorax"}[kind] + "-" + (local / 35));
    if (step == 480)
      server(
          p -> {
            var s = NetRuntime.data(p);
            s.putBoolean("done", true);
            NetNetwork.send(p);
          });
    if (step == 500) shot(out, "vorax-secured");
    if (step == 505) {
      org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 960, 720);
      mc.options.guiScale().set(3);
      mc.resizeDisplay();
    }
    if (step == 520) shot(out, "boss-bar-small");
    if (step == 525)
      server(
          p -> {
            NetRuntime.finish(p, "HUD REVIEW RETURN");
            p.setNoGravity(false);
          });
    if (step == 540) {
      Files.writeString(
          out.resolve("hud-passed.txt"),
          "PASS: Native HUD progress snapshots at 0/1/2/3 for all three AIs; VORAX"
              + " empty-but-unsecured and secured states; 320x240 GUI. No encounter logic"
              + " changes.\n");
      mc.stop();
    }
  }

  private VoraxClientReview() {}
}
