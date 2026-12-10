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
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      mc.options.fov().set(70);
      mc.options.hideGui = false;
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
      check(dev.cybernetics2077.client.net.NetClient.inside(), "Client dimension missing");
      check(dev.cybernetics2077.client.net.NetClient.ambiencePlaying(), "Net ambience absent");
      shot(out, "blackwall-ingress");
      server(p -> NetRuntime.command(p, 3));
    }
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
    if (time == 350) shot(out, "palinode-archive");
    if (time == 355)
      server(
          p -> {
            var s = NetRuntime.data(p);
            int[] order = s.getIntArray("order");
            tool(p, 0, order[0]);
            tool(p, 2, order[0]);
            view(p);
          });
    if (time == 375) shot(out, "palinode-source-anchored");
    if (time == 380)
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
    if (time == 405) {
      shot(out, "palinode-component-secured");
      mc.reloadResourcePacks()
          .whenComplete(
              (v, error) -> {
                if (error != null) failure = error;
              });
    }
    if (time == 413)
      check(
          dev.cybernetics2077.client.net.NetClient.ambiencePlaying(),
          "Ambience did not resume after reload");
    if (time == 415)
      server(
          p -> {
            stage(p, ForbiddenKind.MERCATOR);
            tool(p, 1, 0);
            tool(p, 1, NetRuntime.data(p).getInt("goodNode"));
            tool(p, 0, NetRuntime.data(p).getInt("goodNode"));
            view(p);
          });
    if (time == 445) shot(out, "mercator-signed-ledger");
    if (time == 450)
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
    if (time == 459)
      server(
          p -> {
            var s = NetRuntime.data(p);
            p.teleportTo(p.serverLevel(), s.getInt("arenaX") + 8, 97, 219, Set.of(), 0, 16);
          });
    if (time == 475) shot(out, "vorax-prediction");
    if (time == 510)
      server(
          p -> {
            check(
                NetRuntime.data(p).getLong("exposedUntil") > p.level().getGameTime(),
                "Frozen prediction did not expose");
            view(p);
          });
    if (time == 520) shot(out, "vorax-exposed-thread");
    if (time == 530)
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
    if (time == 565) shot(out, "forbidden-fabrication");
    if (time == 575)
      server(
          p -> {
            check(
                ((RipperdocMenu) p.containerMenu).clickMenuButton(p, 4000),
                "Native fabrication failed");
          });
    if (time == 595) shot(out, "forbidden-fabricated");
    if (time == 610) {
      mc.setScreen(null);
      server(p -> p.closeContainer());
    }
    if (time == 625) {
      check(!dev.cybernetics2077.client.net.NetClient.inside(), "Client failed return");
      check(
          dev.cybernetics2077.client.net.NetScene.lastVertices > 32000
              && dev.cybernetics2077.client.net.NetScene.lastVertices < 55000,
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
