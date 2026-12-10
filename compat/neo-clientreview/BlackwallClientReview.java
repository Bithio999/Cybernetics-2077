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

/**
 * Native rendering, real player escrow/checkpoint, tools, crossing and fabrication. Disposable
 * save.
 */
public final class BlackwallClientReview {
  private static volatile Throwable failure;
  private static int time;
  private static int wallFrames;
  private static int doc;
  private static final BlockPos CHAIR = new BlockPos(0, 120, 0);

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

  private static void check(boolean value, String what) {
    if (!value) throw new IllegalStateException(what);
  }

  private static void shot(Path out, String name) {
    Screenshot.grab(
        out.toFile(), name + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> {});
  }

  private static void pillarPhoto(ServerPlayer p, double x, double z, double cx) {
    p.setNoGravity(true);
    p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    double dx = cx - x, dz = 78.5 - z;
    float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
    float pitch = (float) -Math.toDegrees(Math.atan2(108 - 101.62, Math.hypot(dx, dz)));
    p.teleportTo(p.serverLevel(), x, 100, z, Set.of(), yaw, pitch);
  }

  private static void view(ServerPlayer p) {
    p.teleportTo(
        p.serverLevel(), NetRuntime.data(p).getInt("arenaX") + .5, 97, 212.5, Set.of(), 0, -4);
    NetNetwork.send(p);
  }

  private static void tool(ServerPlayer p, int tool, int node) {
    var v = NetEncounter.node(p, node);
    p.setPos(v.x, 97, v.z - 3);
    NetEncounter.interact(p, tool, node);
  }

  private static void aim(ServerPlayer p, int i) {
    var v = NetEncounter.node(p, i);
    p.teleportTo(p.serverLevel(), v.x, 97, v.z - 5, Set.of(), 0, 0);
    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v);
    NetNetwork.send(p);
  }

  private static void select(int i) throws Exception {
    var f = dev.cybernetics2077.client.ui.ScannerClient.class.getDeclaredField("selectedProgram");
    f.setAccessible(true);
    f.setInt(null, i);
  }

  private static void stage(ServerPlayer p, ForbiddenKind kind) {
    var s = NetRuntime.data(p);
    s.putInt("kind", kind.ordinal());
    s.putBoolean("encounterStarted", false);
    s.putBoolean("done", false);
    s.putInt("inspected", -1);
    s.putString("verified", "");
    s.putInt("offerVersion", 0);
    s.putLong("anchorReady", 0);
    s.putLong("exposedUntil", 0);
    s.putLong("impactAt", 0);
    s.putLong("attackAt", p.level().getGameTime() + 100);
    s.putInt("predictionNode", 0);
    var ai = NetRuntime.rogue(p);
    if (ai != null) ai.kind(kind.ordinal());
    NetEncounter.start(p);
    view(p);
  }

  public static void tick(int ignored, Path out) throws Exception {
    if (failure != null) throw new IllegalStateException("Native Forbidden review", failure);
    var mc = Minecraft.getInstance();
    if (mc.getOverlay() != null || mc.isPaused()) return;
    time++;
    if (time % 5 == 0)
      server(
          p -> {
            try {
              Files.writeString(
                  out.resolve("states.txt"),
                  time
                      + " pos="
                      + p.position()
                      + " below="
                      + p.level().getBlockState(p.blockPosition().below())
                      + " integrity="
                      + NetRuntime.data(p).getFloat("integrity")
                      + "\n",
                  StandardOpenOption.CREATE,
                  StandardOpenOption.APPEND);
            } catch (Exception ex) {
              throw new IllegalStateException(ex);
            }
          });
    if (time == 1) {
      Files.createDirectories(out);
      Files.createDirectories(out.resolve("wall-frames"));
      BlackwallSurfaceProbe.run(out);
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
    // Thirty real-time seconds, fixed frontal and oblique views. No synthetic time jumps.
    if (time == 111 && wallFrames < 600) {
      int frame = wallFrames++;
      mc.options.hideGui = true;
      if (frame == 0) server(p -> p.teleportTo(p.serverLevel(), .5, 97, 94, Set.of(), 0, -23));
      if (frame == 300)
        server(p -> p.teleportTo(p.serverLevel(), -43, 97, 105, Set.of(), -20, -35));
      shot(out.resolve("wall-frames"), String.format(java.util.Locale.ROOT, "%04d", frame));
      if (frame == 290) shot(out, "blackwall-frontal");
      if (frame == 590) shot(out, "blackwall-oblique");
      time--;
      return;
    }
    if (time == 111) {
      mc.options.hideGui = false;
      server(
          p -> {
            p.teleportTo(p.serverLevel(), .5, 97, 113.5, Set.of(), 0, -20);
            NetRuntime.command(p, 3);
          });
    }
    // Opposite corners expose all four sides of both remaining courtyard pillars.
    if (time == 112) {
      mc.options.hideGui = true;
      server(p -> pillarPhoto(p, -23, 61, -37.5));
    }
    if (time == 123) shot(out, "pillar-left-front-east");
    if (time == 125) server(p -> pillarPhoto(p, -53, 96, -37.5));
    if (time == 136) shot(out, "pillar-left-back-west");
    if (time == 138) server(p -> pillarPhoto(p, 53, 61, 38.5));
    if (time == 149) shot(out, "pillar-right-front-east");
    if (time == 151) server(p -> pillarPhoto(p, 23, 96, 38.5));
    if (time == 162) shot(out, "pillar-right-back-west");
    if (time == 164) {
      mc.options.hideGui = false;
      server(
          p -> {
            p.setNoGravity(false);
            p.teleportTo(p.serverLevel(), .5, 97, 112, Set.of(), 0, -20);
          });
    }
    if (time == 90) server(p -> p.teleportTo(p.serverLevel(), .5, 97, 70.5, Set.of(), 0, -10));
    if (time == 100) {
      check(dev.cybernetics2077.client.net.NetClient.inside(), "Client dimension missing");
      check(dev.cybernetics2077.client.net.NetClient.ambiencePlaying(), "Net ambience absent");
      shot(out, "blackwall-ingress");
      server(
          p -> {
            p.teleportTo(p.serverLevel(), .5, 97, 113.5, Set.of(), 0, 0);
            NetRuntime.command(p, 3);
          });
    }
    if (time == 110)
      server(
          p -> {
            p.teleportTo(p.serverLevel(), .5, 97, 112, Set.of(), 0, -20);
          });
    if (time == 130) shot(out, "blackwall-pressure-1");
    if (time == 170) shot(out, "blackwall-pressure-2");
    if (time == 210) shot(out, "blackwall-pressure-3");
    if (time == 145) shot(out, "blackwall-authentication");
    if (time == 235)
      server(
          p -> {
            p.teleportTo(p.serverLevel(), .5, 97, 125.9, Set.of(), 0, 0);
            check(NetRuntime.startCrossing(p), "Authorized crossing failed");
          });
    if (time == 265) shot(out, "blackwall-contact");
    if (time == 285) shot(out, "blackwall-transition");
    if (time == 330) {
      server(
          p -> {
            check(
                NetEncounter.inside(p) && NetRuntime.rogue(p) != null,
                "Private AI encounter absent");
            check(p.getInventory().isEmpty(), "Inventory leaked");
            check(
                NetRuntime.data(p).getFloat("integrity") == 100,
                "Crossing incorrectly cost integrity");
            view(p);
          });
    }
    if (time == 335)
      server(
          p ->
              p.teleportTo(
                  p.serverLevel(),
                  NetRuntime.data(p).getInt("arenaX") + .5,
                  97,
                  237,
                  Set.of(),
                  0,
                  -22));
    if (time == 350) shot(out, "palinode-archive");
    if (time == 355)
      server(
          p -> {
            int source = NetRuntime.data(p).getIntArray("order")[0];
            aim(p, source);
          });
    if (time == 360) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(true);
    if (time == 382) dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    if (time == 396)
      server(
          p ->
              check(
                  NetRuntime.data(p).getInt("inspected")
                      == NetRuntime.data(p).getIntArray("order")[0],
                  "Scanner Inspect upload failed"));
    if (time == 400) shot(out, "net-scanner-inspect");
    if (time == 404) {
      select(2);
      dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    }
    if (time == 409) shot(out, "net-anchor-upload");
    if (time == 420)
      server(
          p ->
              check(
                  NetRuntime.data(p).getLong("anchorUntil") > p.level().getGameTime(),
                  "Scanner Anchor upload failed"));
    if (time == 425)
      server(
          p -> {
            var s = NetRuntime.data(p);
            p.teleportTo(p.serverLevel(), s.getInt("arenaX") + .5, 97, 241, Set.of(), 0, 0);
            p.lookAt(
                net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                NetEncounter.node(p, s.getIntArray("order")[1]));
          });
    if (time == 438) {
      select(1);
      dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    }
    if (time == 452) {
      shot(out, "net-linked-process");
      server(p -> check(NetRuntime.data(p).getInt("route") == 2, "Scanner Link upload failed"));
    }
    if (time == 455) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(false);
    if (time == 460)
      server(
          p -> {
            var s = NetRuntime.data(p);
            for (int round = 0; round < 3; round++) {
              s.putLong("demoUntil", p.level().getGameTime() - 1);
              s.putLong("anchorReady", 0);
              int[] order = s.getIntArray("order");
              tool(p, 2, order[0]);
              for (int i = 1; i < 4; i++) tool(p, 1, order[i]);
            }
            check(
                s.getBoolean("done") && s.getInt("pendingComponents") == 1,
                "PALINODE route/reward failed");
            view(p);
          });
    if (time == 485) {
      shot(out, "palinode-component-secured");
      mc.reloadResourcePacks()
          .whenComplete(
              (v, error) -> {
                if (error != null) failure = error;
              });
    }
    if (time == 493)
      check(
          dev.cybernetics2077.client.net.NetClient.ambiencePlaying(),
          "Ambience did not resume after reload");
    if (time == 495)
      server(
          p -> {
            stage(p, ForbiddenKind.MERCATOR);
            tool(p, 1, 0);
            tool(p, 1, NetRuntime.data(p).getInt("goodNode"));
            tool(p, 0, NetRuntime.data(p).getInt("goodNode"));
            view(p);
          });
    if (time == 510)
      server(
          p ->
              p.teleportTo(
                  p.serverLevel(),
                  NetRuntime.data(p).getInt("arenaX") + .5,
                  97,
                  237,
                  Set.of(),
                  0,
                  -22));
    if (time == 525) shot(out, "mercator-signed-ledger");
    if (time == 530)
      server(
          p -> {
            stage(p, ForbiddenKind.VORAX);
            var s = NetRuntime.data(p);
            p.setPos(s.getInt("arenaX") + .5, 97, 240);
            tool(p, 0, 0);
            p.setPos(s.getInt("arenaX") + .5, 97, 240);
            NetEncounter.interact(p, 2, 0);
            s.putLong("attackAt", p.level().getGameTime() + 1);
          });
    if (time == 539)
      server(
          p -> {
            var s = NetRuntime.data(p);
            p.teleportTo(p.serverLevel(), s.getInt("arenaX") + 8, 97, 219, Set.of(), 0, 16);
          });
    if (time == 555) shot(out, "vorax-prediction");
    if (time == 590)
      server(
          p -> {
            check(
                NetRuntime.data(p).getLong("exposedUntil") > p.level().getGameTime(),
                "Frozen prediction did not expose");
            view(p);
          });
    if (time == 590)
      server(
          p ->
              p.teleportTo(
                  p.serverLevel(),
                  NetRuntime.data(p).getInt("arenaX") + .5,
                  97,
                  237,
                  Set.of(),
                  0,
                  -22));
    if (time == 600) shot(out, "vorax-exposed-thread");
    if (time == 610)
      server(
          p -> {
            NetRuntime.finish(p, "REVIEW RETURN");
            check(
                p.level().dimension() == Level.OVERWORLD
                    && p.getInventory().countItem(Items.DIAMOND) == 7
                    && p.getInventory()
                            .countItem(
                                ForbiddenContent.COMPONENTS.get(ForbiddenKind.PALINODE).get())
                        == 1,
                "Physical restoration/component delivery failed");
            var npc = CityContent.RIPPERDOC.get().create(p.serverLevel());
            npc.moveTo(p.getX() + 1, p.getY(), p.getZ(), 90, 0);
            npc.setNoAi(true);
            npc.setNoGravity(true);
            p.serverLevel().addFreshEntity(npc);
            doc = npc.getId();
            p.getInventory()
                .setItem(2, new ItemStack(ForbiddenFabrication.base(ForbiddenKind.PALINODE)));
            p.openMenu(
                new net.minecraft.world.SimpleMenuProvider(
                    (id, inv, player) -> new RipperdocMenu(id, inv, doc),
                    net.minecraft.network.chat.Component.literal("RIPPERDOC")),
                b -> b.writeVarInt(doc));
            ((RipperdocMenu) p.containerMenu).clickMenuButton(p, 12);
          });
    if (time == 645) shot(out, "forbidden-fabrication");
    if (time == 655)
      server(
          p -> {
            check(
                ((RipperdocMenu) p.containerMenu).clickMenuButton(p, 4000),
                "Native fabrication failed");
          });
    if (time == 675) shot(out, "forbidden-fabricated");
    if (time == 690) {
      mc.setScreen(null);
      server(p -> p.closeContainer());
    }
    if (time == 705) {
      check(!dev.cybernetics2077.client.net.NetClient.inside(), "Client failed return");
      check(
          dev.cybernetics2077.client.net.NetScene.lastVertices > 32000
              && dev.cybernetics2077.client.net.NetScene.lastVertices < 100000,
          "Static mesh budget leaked across reload");
      Files.writeString(
          out.resolve("passed.txt"),
          "PASS: native chair interface, gearless entry, physical player checkpoint, empty"
              + " inventory, Blackwall authentication/contact/crossing, private PALINODE"
              + " reconstruction/reward, MERCATOR signed claims, VORAX frozen-prediction evasion,"
              + " original inventory and typed component restored, ripperdoc fabrication; shader"
              + " and static geometry rendered.\n");
      mc.stop();
    }
  }
}
