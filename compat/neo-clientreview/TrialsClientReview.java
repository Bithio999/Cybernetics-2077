package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.client.ui.ScannerClient;
import dev.cybernetics2077.forbidden.*;
import dev.cybernetics2077.net.*;
import java.nio.file.*;
import java.util.Set;
import net.minecraft.client.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Native scanner/network and queued-completion fixture. Player positions are arranged between
 * uploads.
 */
public final class TrialsClientReview {
  private static int time, phase, age, rowsSeen, captureAt, resumeAt;
  private static volatile Throwable failure;
  private static volatile boolean finished;

  private static void check(boolean b, String text) {
    if (!b) throw new IllegalStateException(text);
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

  private static void aim(ServerPlayer p, int node) {
    var v = NetEncounter.node(p, node);
    p.teleportTo(p.serverLevel(), v.x, v.y - 1, v.z - 3, Set.of(), 0, 0);
    p.setNoGravity(true);
    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v);
    NetNetwork.send(p);
  }

  private static void overview(ServerPlayer p) {
    double x = NetEncounter.origin(p);
    p.teleportTo(
        p.serverLevel(),
        x + 27,
        117,
        NetRuntime.data(p).getInt("kind") == 1 ? 215 : 225,
        Set.of(),
        0,
        0);
    p.setNoGravity(true);
    p.lookAt(
        net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new Vec3(x, 100, 247));
    NetNetwork.send(p);
  }

  static void stage(ServerPlayer p, int kind) {
    var previous = NetRuntime.rogue(p);
    if (previous != null) previous.discard();
    var s = NetRuntime.data(p);
    s.putInt("kind", kind);
    s.putInt("arenaX", 512 + (30 + kind) * 192);
    s.putBoolean("done", false);
    s.putBoolean("encounterStarted", false);
    int x = s.getInt("arenaX");
    for (int cx = (x - 32) >> 4; cx <= (x + 32) >> 4; cx++)
      for (int cz = 12; cz <= 17; cz++) {
        p.serverLevel().getChunk(cx, cz);
        NetScenery.migrate(p.serverLevel(), new net.minecraft.world.level.ChunkPos(cx, cz));
      }
    overview(p);
    NetEncounter.start(p);
    // Each arena is 192 blocks apart. Spawn the avatar in this arena, as beginArena does.
    var ai = NetContent.ROGUE.get().create(p.serverLevel());
    ai.kind(kind);
    ai.owner(p.getUUID());
    ai.setInvulnerable(true);
    ai.moveTo(x + .5, 100, 244, 180, 0);
    p.serverLevel().addFreshEntity(ai);
    s.putUUID("rogue", ai.getUUID());
    NetNetwork.send(p);
  }

  private static void drive(ServerPlayer p) {
    var s = NetRuntime.data(p);
    if (s.getBoolean("done")) {
      finished = true;
      return;
    }
    if (!s.getList("netUploads", 10).isEmpty()) return;
    if (s.getInt("kind") == 0) {
      if (p.level().getGameTime() < s.getLong("demoUntil")) return;
      int node = s.getIntArray("order")[s.getInt("route")];
      aim(p, node);
      NetDeck.enqueue(p, 1);
    } else {
      int dest = 0;
      if (s.getBoolean("carrying"))
        for (int i = 0; i < 3; i++)
          if (s.getIntArray("symbols")[i] == s.getInt("packetSymbol")) dest = i + 1;
      aim(p, dest);
      NetDeck.enqueue(p, 1);
    }
  }

  public static void tick(int ignored, Path out) throws Exception {
    var mc = Minecraft.getInstance();
    if (failure != null) throw new IllegalStateException("Trial client review", failure);
    if (mc.getOverlay() != null || mc.isPaused()) return;
    time++;
    if (time <= 20) {
      VoraxClientReview.tick(time, out);
      return;
    }
    if (time == 21) {
      org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 854, 480);
      mc.options.guiScale().set(2);
      mc.resizeDisplay();
    }
    if (time == 25) server(p -> stage(p, 0));
    if (time == 80) shot(out, "palinode-replay");
    if (time == 160)
      server(
          p -> {
            int first = NetRuntime.data(p).getIntArray("order")[0];
            aim(p, first);
            NetEncounter.interact(p, 2, first);
          });
    if (time == 180) ScannerClient.KEY.setDown(true);
    if (time == 200) shot(out, "automatic-scanner-read");
    if (time == 205) ScannerClient.quickhack();
    if (time == 225)
      server(
          p -> {
            var s = NetRuntime.data(p);
            check(
                s.getInt("route") == 1 && !s.getString("verified").isEmpty(),
                "Automatic scan / real Link failed");
            check(
                NetDeck.snapshot(p).getList("programs", 10).size() == 2,
                "Inspect remains in tool list");
          });
    if (time == 230) ScannerClient.KEY.setDown(false);
    if (time == 235)
      server(
          p -> {
            var s = NetRuntime.data(p);
            s.putLong("anchorUntil", 0);
            s.putLong("waveHoldStart", -1);
            s.putLong("wavePaused", 0);
            s.putLong("waveEpoch", p.level().getGameTime() - 90);
            overview(p);
          });
    if (time == 245) shot(out, "palinode-corruption-wave");
    if (time == 255)
      server(
          p -> {
            var s = NetRuntime.data(p);
            long now = p.level().getGameTime();
            s.putLong("waveEpoch", now - 86);
            s.putLong("wavePaused", 0);
            s.putLong("waveHoldStart", now);
            s.putLong("anchorUntil", now + 100);
            double x = NetEncounter.origin(p);
            p.teleportTo(p.serverLevel(), x - 2, 103, 239, Set.of(), 0, 0);
            p.lookAt(
                net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new Vec3(x - 9, 99, 231.6));
            NetNetwork.send(p);
          });
    if (time == 267) shot(out, "palinode-cover-shadow");
    if (time == 275)
      server(
          p -> {
            double x = NetEncounter.origin(p);
            p.teleportTo(p.serverLevel(), x - 9, 97, 232.2, Set.of(), 0, 0);
            p.lookAt(
                net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                new Vec3(x - 9, 98.5, 229));
            check(
                NetEncounter.waveBlocked(p.level(), p.getEyePosition(), p),
                "Sheltered preview is not protected");
            NetNetwork.send(p);
          });
    if (time == 290) shot(out, "palinode-sheltered");
    if (time == 305)
      server(
          p -> {
            var s = NetRuntime.data(p);
            s.putLong("anchorUntil", 0);
            s.putLong("waveHoldStart", -1);
            overview(p);
          });
    if (time >= 320 && phase == 0 && time % 14 == 0) {
      if (finished) {
        phase = 1;
        age = 0;
        finished = false;
      } else server(TrialsClientReview::drive);
    }
    if (phase == 1) {
      age++;
      if (age == 15) shot(out, "palinode-restored");
      if (age == 35) {
        server(p -> stage(p, 1));
        phase = 2;
        age = 0;
      }
    } else if (phase == 2) {
      age++;
      if (age == 20) shot(out, "mercator-routes");
      if (age == 30) server(p -> aim(p, 0));
      if (age == 40) ScannerClient.KEY.setDown(true);
      if (age == 65) shot(out, "mercator-packet-data");
      if (age == 70)
        check(dev.cybernetics2077.client.net.NetClient.touch(), "Context Use not captured");
      if (age == 90)
        server(
            p -> check(NetRuntime.data(p).getBoolean("carrying"), "Actual packet pickup failed"));
      if (age == 100) {
        ScannerClient.KEY.setDown(false);
        server(TrialsClientReview::overview);
      }
      if (age == 115) shot(out, "mercator-carrying");
      int progress = dev.cybernetics2077.client.net.NetClient.state.getInt("progress");
      if (age >= 120 && progress > rowsSeen && progress < 3) {
        rowsSeen = progress;
        server(TrialsClientReview::overview);
        captureAt = age + 10;
        resumeAt = age + 25;
      }
      if (age == captureAt) shot(out, "mercator-gate-row-" + (rowsSeen + 1));
      if (age >= 130 && age >= resumeAt && age % 14 == 0) {
        if (finished) {
          phase = 3;
          age = 0;
          finished = false;
        } else server(TrialsClientReview::drive);
      }
    } else if (phase == 3) {
      age++;
      if (age == 1) server(TrialsClientReview::overview);
      if (age == 15) shot(out, "mercator-delivered");
      if (age == 35) {
        server(
            p -> {
              stage(p, 2);
              aim(p, 0);
            });
        phase = 4;
        age = 0;
      }
    } else if (phase == 4) {
      age++;
      if (age == 20) ScannerClient.KEY.setDown(true);
      if (age == 45) shot(out, "vorax-automatic-seal-read");
      if (age == 50) {
        ScannerClient.KEY.setDown(false);
        server(
            p -> {
              var s = NetRuntime.data(p);
              check((s.getInt("inspectedMask") & 1) != 0, "VORAX scan proof missing");
              check(NetDeck.snapshot(p).getList("programs", 10).size() == 3, "Wrong VORAX tools");
              double x = NetEncounter.origin(p);
              p.teleportTo(p.serverLevel(), x + 27, 160, 219, Set.of(), 0, 0);
              p.lookAt(
                  net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                  new Vec3(x, 123, 247));
              NetNetwork.send(p);
            });
      }
      if (age == 65) shot(out, "vorax-thin-cover");
      if (age == 72)
        server(
            p -> {
              var v = NetEncounter.node(p, 5);
              p.teleportTo(p.serverLevel(), v.x, v.y - p.getEyeHeight(), v.z + 33, Set.of(), 0, 0);
              p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v);
              NetNetwork.send(p);
            });
      if (age == 80) ScannerClient.KEY.setDown(true);
      if (age == 103) shot(out, "phase-shift-33m");
      if (age == 105)
        check(dev.cybernetics2077.client.net.NetClient.touch(), "Phase context Use missing");
      if (age == 126) shot(out, "phase-shift-complete");
      if (age == 130) {
        ScannerClient.KEY.setDown(false);
        server(
            p -> {
              var s = NetRuntime.data(p);
              check(
                  p.position().distanceTo(NetPhase.destination(p, 5)) < .05,
                  "Actual 33m Phase failed");
              check(
                  s.getCompound("toolFeedback").getString("status").equals("COMPLETE"),
                  "Phase acknowledgement missing");
              NetRuntime.finish(p, "REVIEW RETURN");
              p.setNoGravity(false);
              check(p.getInventory().countItem(Items.DIAMOND) == 7, "Inventory lost");
              for (var k : new ForbiddenKind[] {ForbiddenKind.PALINODE, ForbiddenKind.MERCATOR})
                check(
                    p.getInventory().countItem(ForbiddenContent.COMPONENTS.get(k).get()) == 1,
                    "Typed reward missing");
            });
      }
      if (age == 150) {
        Files.writeString(
            out.resolve("trials-passed.txt"),
            "PASS: real automatic scanner read and actual Link clicks, queued PALINODE 4/5/6"
                + " completion and visible cover shadow, MERCATOR contextual pickup/matching"
                + " deliveries and progressive gates, actual 33m Phase Shift with acknowledgement,"
                + " VORAX automatic scan proof, no Inspect program, original inventory and both"
                + " components returned. Test positions arranged between uploads; not a manual"
                + " difficulty benchmark.\n");
        mc.stop();
      }
    }
    if (time > 1800) throw new IllegalStateException("Trial review timed out");
  }

  private TrialsClientReview() {}
}
