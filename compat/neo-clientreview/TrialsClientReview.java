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
  private static int time, phase, age;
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

  private static void stage(ServerPlayer p, int kind) {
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
    var ai = NetRuntime.rogue(p);
    if (ai != null) ai.kind(kind);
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
    if (time >= 260 && phase == 0 && time % 14 == 0) {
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
      if (age == 70) ScannerClient.quickhack();
      if (age == 90)
        server(
            p -> check(NetRuntime.data(p).getBoolean("carrying"), "Actual packet pickup failed"));
      if (age == 100) {
        ScannerClient.KEY.setDown(false);
        server(TrialsClientReview::overview);
      }
      if (age == 115) shot(out, "mercator-carrying");
      if (age >= 130 && age % 14 == 0) {
        if (finished) {
          phase = 3;
          age = 0;
          finished = false;
        } else server(TrialsClientReview::drive);
      }
    } else if (phase == 3) {
      age++;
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
              check((s.getInt("inspectedMask") & 1) != 0, "VORAX automatic scan proof missing");
              check(
                  NetDeck.snapshot(p).getList("programs", 10).size() == 3, "VORAX Inspect remains");
              NetRuntime.finish(p, "REVIEW RETURN");
              p.setNoGravity(false);
              check(p.getInventory().countItem(Items.DIAMOND) == 7, "Inventory lost");
              for (var k : new ForbiddenKind[] {ForbiddenKind.PALINODE, ForbiddenKind.MERCATOR})
                check(
                    p.getInventory().countItem(ForbiddenContent.COMPONENTS.get(k).get()) == 1,
                    "Typed reward missing");
            });
      }
      if (age == 70) {
        Files.writeString(
            out.resolve("trials-passed.txt"),
            "PASS: real automatic scanner read and actual Link clicks, queued PALINODE 4/5/6"
                + " completion, MERCATOR pickup/matching deliveries, VORAX automatic scan proof, no"
                + " Inspect program, original inventory and both components returned. Test"
                + " positions arranged between uploads; not a manual difficulty benchmark.\n");
        mc.stop();
      }
    }
    if (time > 1800) throw new IllegalStateException("Trial review timed out");
  }

  private TrialsClientReview() {}
}
