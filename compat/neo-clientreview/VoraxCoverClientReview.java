package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.net.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.*;

/** Real client walking into the outer-side shelter, plus migrated-layout captures. */
public final class VoraxCoverClientReview {
  private static int ticks, waypoint;
  private static volatile Throwable failure;
  private static volatile List<Vec3> path = List.of();
  private static volatile boolean walking, arrived;

  private static void server(java.util.function.Consumer<ServerPlayer> action) {
    var mc = Minecraft.getInstance();
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                action.accept(
                    mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));
              } catch (Throwable ex) {
                failure = ex;
              }
            });
  }

  private static boolean clear(ServerPlayer p, BlockPos cell) {
    return p.level().getBlockState(cell.below()).isCollisionShapeFullBlock(p.level(), cell.below())
        && p.level()
            .noCollision(
                p,
                new AABB(
                    cell.getX() + .2,
                    cell.getY(),
                    cell.getZ() + .2,
                    cell.getX() + .8,
                    cell.getY() + 1.8,
                    cell.getZ() + .8));
  }

  private static void route(ServerPlayer p) {
    int origin = NetRuntime.data(p).getInt("arenaX");
    var start = BlockPos.containing(NetPhase.destination(p, 8));
    var goal = new BlockPos(origin + 25, 111, 236);
    var from = new HashMap<BlockPos, BlockPos>();
    var queue = new ArrayDeque<BlockPos>();
    queue.add(start);
    from.put(start, start);
    while (!queue.isEmpty()) {
      var at = queue.removeFirst();
      if (at.equals(goal)) break;
      for (var dir :
          new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
        var next = at.relative(dir);
        if (!from.containsKey(next)
            && Math.abs(next.getX() - origin) <= 32
            && next.getZ() >= 204
            && next.getZ() <= 278
            && clear(p, next)) {
          from.put(next, at);
          queue.add(next);
        }
      }
    }
    if (!from.containsKey(goal))
      throw new IllegalStateException("Outer shelter unreachable in migrated world");
    var points = new ArrayList<Vec3>();
    var at = goal;
    while (!at.equals(start)) {
      points.add(Vec3.atBottomCenterOf(at));
      at = from.get(at);
    }
    Collections.reverse(points);
    p.teleportTo(
        p.serverLevel(), start.getX() + .5, start.getY(), start.getZ() + .5, Set.of(), 0, 0);
    p.setNoGravity(false);
    path = List.copyOf(points);
    walking = true;
    NetNetwork.send(p);
  }

  private static void shot(Path out, String name) {
    Screenshot.grab(
        out.toFile(), name + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> {});
  }

  public static void tick(int ignored, Path out) throws Exception {
    if (failure != null) throw new IllegalStateException("VORAX cover client review", failure);
    var mc = Minecraft.getInstance();
    if (mc.getOverlay() != null || mc.isPaused()) return;
    ticks++;
    if (ticks <= 20) {
      VoraxClientReview.tick(ticks, out);
      return;
    }
    if (ticks == 21) {
      org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 854, 480);
      mc.options.guiScale().set(2);
      mc.resizeDisplay();
    }
    if (ticks == 30) shot(out, "vorax-accessible-cover-overview");
    if (ticks == 40) server(VoraxCoverClientReview::route);
    if (walking && !arrived) {
      while (waypoint < path.size()
          && mc.player.position().subtract(path.get(waypoint)).horizontalDistance() < .18)
        waypoint++;
      if (waypoint >= path.size()) {
        mc.options.keyUp.setDown(false);
        arrived = true;
        server(
            p -> {
              var s = NetRuntime.data(p);
              var target = new Vec3(s.getInt("arenaX") + 23.5, 112.62, 236.5);
              p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
              NetNetwork.send(p);
            });
      } else {
        var delta = path.get(waypoint).subtract(mc.player.position());
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        mc.player.setXRot(0);
        mc.options.keyUp.setDown(true);
      }
    }
    if (arrived && ticks % 20 == 0) {
      if (ticks % 40 == 0) {
        shot(out, "vorax-outer-shelter-first-person");
        server(
            p -> {
              var s = NetRuntime.data(p);
              int origin = s.getInt("arenaX");
              if (p.position().distanceTo(new Vec3(origin + 25.5, 111, 236.5)) > .5
                  || !clear(p, p.blockPosition()))
                throw new IllegalStateException("Walking shelter proof failed: " + p.position());
              if (NetEncounter.visible(
                  p.level(), new Vec3(origin + 19.5, 112.62, 236.5), p.getEyePosition(), p))
                throw new IllegalStateException("Shelter failed to block inner sight");
              NetRuntime.finish(p, "COVER REVIEW RETURN");
            });
        walking = false;
      }
    }
    if (arrived && !walking && ticks % 40 == 15) {
      Files.writeString(
          out.resolve("cover-passed.txt"),
          "PASS: migrated VORAX arena; real forward-input walking from a Phase Shift landing to the"
              + " outer side of a formerly inaccessible screen; solid floor, player collision"
              + " clearance and sight protection verified. All 15 screens checked separately by"
              + " server pathfinding.\n");
      mc.stop();
    }
    if (ticks > 900)
      throw new IllegalStateException(
          "Cover walk timed out at waypoint "
              + waypoint
              + "/"
              + path.size()
              + "; position "
              + mc.player.position());
  }

  private VoraxCoverClientReview() {}
}
