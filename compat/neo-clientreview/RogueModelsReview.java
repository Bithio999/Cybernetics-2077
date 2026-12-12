package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.net.*;
import java.nio.file.*;
import java.util.Set;
import net.minecraft.client.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Native in-arena portraits. Only included in local review builds. */
final class RogueModelsReview {
  private static int time, waitTicks;
  private static volatile Throwable failure;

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

  private static void view(ServerPlayer p, Vec3 eye, Vec3 focus) {
    int x = NetRuntime.data(p).getInt("arenaX");
    p.teleportTo(p.serverLevel(), x + eye.x, eye.y - p.getEyeHeight(), eye.z, Set.of(), 0, 0);
    p.setNoGravity(true);
    p.setDeltaMovement(Vec3.ZERO);
    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, focus.add(x, 0, 0));
    NetNetwork.send(p);
  }

  private static boolean tracked(int kind) {
    var mc = Minecraft.getInstance();
    var nearby = mc.level.getEntitiesOfClass(RogueAI.class, mc.player.getBoundingBox().inflate(45));
    return nearby.stream().anyMatch(ai -> ai.kind() == kind);
  }

  private static void shot(Path out, String name, int kind) {
    var mc = Minecraft.getInstance();
    if (!tracked(kind)) throw new IllegalStateException("Missing avatar for " + name);
    Screenshot.grab(out.toFile(), name + ".png", mc.getMainRenderTarget(), m -> {});
  }

  public static void tick(int ignored, Path out) throws Exception {
    if (failure != null) throw new IllegalStateException("Rogue model review", failure);
    var mc = Minecraft.getInstance();
    if (mc.getOverlay() != null || mc.isPaused()) return;
    time++;
    if (time <= 20) {
      VoraxClientReview.tick(time, out);
      return;
    }
    if (time == 21) {
      org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1280, 720);
      mc.options.guiScale().set(2);
      mc.options.fov().set(65);
      mc.options.hideGui = true;
      mc.resizeDisplay();
    }
    var center = new Vec3(.5, 101.5, 244);
    if (time == 30 || time == 125) {
      int kind = time == 30 ? 0 : 1;
      server(
          p -> {
            TrialsClientReview.stage(p, kind);
            view(p, center.add(1, -1, -5.6), center);
          });
    }
    if (time == 68) shot(out, "palinode", 0);
    if (time == 84) shot(out, "palinode-beat", 0);
    if (time == 91) server(p -> view(p, new Vec3(10, 99, 239), center));
    if (time == 106) shot(out, "palinode-gallery", 0);
    if (time == 107) {
      mc.options.hideGui = false;
      dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(true);
    }
    if (time == 123) {
      shot(out, "palinode-scanner", 0);
      dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(false);
    }
    if (time == 140) mc.options.hideGui = true;
    if (time == 155) shot(out, "mercator", 1);
    if (time == 161)
      server(
          p -> {
            var s = NetRuntime.data(p);
            s.putBoolean("carrying", true);
            s.putInt("packetSymbol", 2);
            NetNetwork.send(p);
          });
    if (time == 177) shot(out, "mercator-packet", 1);
    if (time == 181) server(p -> view(p, new Vec3(-19, 98.6, 235), center));
    if (time == 194) shot(out, "mercator-lane", 1);
    if (time == 195) mc.options.hideGui = false;
    if (time == 207) shot(out, "mercator-hud", 1);
    if (time == 208) mc.options.hideGui = true;
    if (time == 212)
      server(
          p -> {
            TrialsClientReview.stage(p, 2);
            view(p, new Vec3(12, 103, 229), new Vec3(0, 103, 230));
          });
    if (time == 235)
      server(
          p -> {
            var s = NetRuntime.data(p);
            var pose = NetSerpent.pose(s, p.level().getGameTime());
            var f = pose.forward();
            var side = f.cross(new Vec3(0, 1, 0)).normalize();
            view(p, pose.eye().add(f.scale(6)).add(side.scale(-2)).add(0, 1, 0), pose.eye());
          });
    if (time == 247) shot(out, "vorax", 2);
    if (time == 251)
      server(
          p -> {
            var s = NetRuntime.data(p);
            NetSerpent.anchor(s, p.level().getGameTime());
            var pose = NetSerpent.pose(s, p.level().getGameTime());
            var f = pose.forward();
            var side = f.cross(new Vec3(0, 1, 0)).normalize();
            view(
                p,
                pose.eye().add(f.scale(2.5)).add(side.scale(-4)).add(0, 1, 0),
                pose.eye().subtract(f));
          });
    if (time == 264) shot(out, "vorax-held", 2);
    if (time == 272)
      server(
          p -> {
            var s = NetRuntime.data(p);
            var head = NetSerpent.pose(s, p.level().getGameTime()).eye();
            view(p, head.add(-4, 4, -10), head.add(-6, 0, 1));
          });
    if (time == 290) shot(out, "vorax-body", 2);
    if (time >= 295 && time < 595) motion(out, time - 295, center);
    if (time == 595) server(p -> NetRuntime.finish(p, "MODEL REVIEW"));
    if (time == 610) {
      mc.options.hideGui = false;
      Files.writeString(
          out.resolve("models-passed.txt"), "All three avatars tracked in separate arenas.\n");
      mc.stop();
    }
  }

  // Four seconds per avatar after a one-second streaming warmup, with no camera cuts within a shot.
  private static void motion(Path out, int elapsed, Vec3 center) {
    int kind = elapsed / 100, age = elapsed % 100;
    if (age == 0)
      server(
          p -> {
            TrialsClientReview.stage(p, kind);
            if (kind == 2) {
              view(p, new Vec3(9, 105, 219), new Vec3(5, 104.5, 231));
              // Plan the first patrol near this camera, not the staging overview above it.
              NetRuntime.data(p).putBoolean("encounterStarted", false);
              NetEncounter.start(p);
              NetNetwork.send(p);
            } else view(p, center.add(1, -1, -5.6), center);
          });
    // Chunk streaming can exceed the fixed warmup on a software renderer.
    if (age == 12 && !tracked(kind)) {
      if (++waitTicks > 160) throw new IllegalStateException("Avatar tracking timeout for " + kind);
      time--;
      return;
    }
    waitTicks = 0;
    if (kind == 1 && age == 50)
      server(
          p -> {
            var s = NetRuntime.data(p);
            s.putBoolean("carrying", true);
            NetNetwork.send(p);
          });
    if (kind == 2 && age == 86)
      server(
          p -> {
            NetSerpent.anchor(NetRuntime.data(p), p.level().getGameTime());
            NetNetwork.send(p);
          });
    if (age >= 20)
      shot(out.resolve("motion"), String.format("frame-%04d", kind * 80 + age - 20), kind);
  }

  private RogueModelsReview() {}
}
