package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.net.*;
import java.nio.file.*;
import java.util.Set;
import net.minecraft.client.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Review the approach, fold motion and both sides of the crossing. Only included in local review
 * builds.
 */
final class MembraneReview {
  private static int time;
  private static volatile Throwable failure;
  private static boolean contact, arrival;

  // A slow client may execute several ticks between frames. Check the state of
  // the frame that actually reached the screen, independent of the test clock.
  static void rendered(Path out) {
    var mc = Minecraft.getInstance();
    if (time < 230 || time >= 330 || mc.level == null) return;
    var data = dev.cybernetics2077.client.net.NetClient.state;
    long now = mc.level.getGameTime();
    if (data.getLong("crossEnd") <= now) return;
    long elapsed = now - data.getLong("crossStart");
    if (!contact && !data.getBoolean("arena") && elapsed >= 22 && elapsed < 44) {
      shot(out, "crossing-contact");
      contact = true;
    }
    if (!arrival && data.getBoolean("arena") && elapsed >= 54 && elapsed < 74) {
      shot(out, "crossing-arrival");
      arrival = true;
    }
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

  private static void view(ServerPlayer p, Vec3 eye, Vec3 focus) {
    p.teleportTo(p.serverLevel(), eye.x, eye.y - p.getEyeHeight(), eye.z, Set.of(), 0, 0);
    p.setNoGravity(false);
    p.setDeltaMovement(Vec3.ZERO);
    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, focus);
    NetNetwork.send(p);
  }

  static void tick(int ignored, Path out) throws Exception {
    var mc = Minecraft.getInstance();
    if (failure != null) throw new IllegalStateException("Membrane review", failure);
    if (mc.getOverlay() != null || mc.isPaused()) return;
    time++;
    if (time == 1) {
      org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1280, 720);
      mc.options.guiScale().set(2);
      mc.resizeDisplay();
    }
    if (time <= 330) BlackwallClientReview.tick(time, out);
    if (time == 76) mc.options.hideGui = true;
    if (time == 92) {
      shot(out, "terminal");
      if (Boolean.getBoolean("cybernetics2077.wallFilm"))
        dev.cybernetics2077.client.net.WallFilm.capture(out);
    }
    if (time == 106) server(p -> view(p, new Vec3(.5, 98.62, 78), new Vec3(.5, 117, 128)));
    if (time == 127) shot(out, "front");
    if (time == 128) server(p -> view(p, new Vec3(8, 98.62, 110), new Vec3(-30, 120, 128)));
    if (time == 147) shot(out, "oblique");
    if (time == 148) server(p -> view(p, new Vec3(.5, 98.62, 121), new Vec3(35, 103, 128)));
    if (time == 166) shot(out, "edge");
    if (time == 167) server(p -> view(p, new Vec3(.5, 98.62, 113), new Vec3(28, 108, 78)));
    if (time == 182) shot(out, "spire");
    if (time == 183) server(p -> view(p, new Vec3(.5, 98.62, 110), new Vec3(31, 119, 128)));
    if (time == 203) shot(out, "right");
    if (time == 204) server(p -> view(p, new Vec3(.5, 98.62, 125.9), new Vec3(.5, 98.62, 128)));
    if (time == 223) shot(out, "close");
    if (time == 226) mc.options.hideGui = false;
    if (time == 331 && dev.cybernetics2077.client.net.NetScene.lastVertices >= 160000)
      throw new IllegalStateException("Static vertex budget exceeded");
    if (time == 331) server(p -> NetRuntime.finish(p, "WALL REVIEW"));
    if (time == 352) {
      if (!contact || !arrival) throw new IllegalStateException("Missing rendered contact pose");
      checkFibres(out, "crossing-contact");
      checkFibres(out, "crossing-arrival");
      Files.writeString(out.resolve("passed.txt"), "Membrane and crossing complete.");
      mc.stop();
    }
  }

  // Sample blue contrast to the right of the hand. When the destination floor
  // clipped across the frame only the top quarter retained the blue-white ribs.
  private static void checkFibres(Path out, String shot) throws Exception {
    var frame =
        javax.imageio.ImageIO.read(out.resolve("screenshots").resolve(shot + ".png").toFile());
    double upper = contrast(frame, .05, .18), lower = contrast(frame, .61, .91);
    if (upper < 3 || lower < upper * .5)
      throw new IllegalStateException(
          "Missing membrane in " + shot + " (" + upper + ", " + lower + ")");
  }

  private static double contrast(java.awt.image.BufferedImage frame, double from, double to) {
    int left = (int) (frame.getWidth() * .69), right = (int) (frame.getWidth() * .90);
    double total = 0;
    int rows = 0;
    for (int y = (int) (frame.getHeight() * from); y < frame.getHeight() * to; y += 3) {
      double sum = 0, sq = 0;
      for (int x = left; x < right; x++) {
        int blue = frame.getRGB(x, y) & 255;
        sum += blue;
        sq += blue * blue;
      }
      double mean = sum / (right - left);
      total += Math.sqrt(Math.max(0, sq / (right - left) - mean * mean));
      rows++;
    }
    return total / rows;
  }

  private static void shot(Path out, String name) {
    Screenshot.grab(
        out.toFile(), name + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> {});
  }
}
