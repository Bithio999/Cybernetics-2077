package dev.cybernetics2077.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.forbidden.*;
import dev.cybernetics2077.net.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class NetGameTests {
  static ServerPlayer player(GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    // FakePlayer's default listener suppresses teleport positions. Restore the native listener's
    // positional behavior with a private in-memory connection and discard only outbound packets.
    var connection =
        new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
    try {
      var field = net.minecraft.network.Connection.class.getDeclaredField("channel");
      field.setAccessible(true);
      field.set(connection, new io.netty.channel.embedded.EmbeddedChannel());
    } catch (ReflectiveOperationException ex) {
      throw new IllegalStateException(ex);
    }
    p.connection =
        new net.minecraft.server.network.ServerGamePacketListenerImpl(
            h.getLevel().getServer(),
            connection,
            p,
            net.minecraft.server.network.CommonListenerCookie.createInitial(
                p.getGameProfile(), false)) {
          @Override
          public void send(net.minecraft.network.protocol.Packet<?> packet) {}

          @Override
          public void send(
              net.minecraft.network.protocol.Packet<?> packet,
              net.minecraft.network.PacketSendListener listener) {}
        };
    p.setPos(p.getX(), 300, p.getZ());
    p.getData(dev.cybernetics2077.city.CityContent.ACCOUNT.get()).reputation(50);
    return p;
  }

  static BlockPos terminal(ServerPlayer p) {
    var pos = p.blockPosition().offset(0, 0, 2);
    var level = p.serverLevel();
    level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
    level.setBlock(pos.north().below(), Blocks.STONE.defaultBlockState(), 3);
    var s = NetContent.CHAIR.get().defaultBlockState();
    level.setBlock(pos, s, 3);
    level.setBlock(pos.north(), s.setValue(NetrunningChair.FOOT, true), 3);
    level.setBlock(p.blockPosition().below(), Blocks.STONE.defaultBlockState(), 3);
    return pos;
  }

  static void linked(GameTestHelper h, ServerPlayer p) {
    if (h.getLevel().getEntity(p.getUUID()) == null) h.getLevel().addNewPlayer(p);
    h.assertTrue(NetRuntime.enter(p, terminal(p)), "Chair link failed: " + p.position());
  }

  static void cleanup(ServerPlayer p) {
    if (NetRuntime.active(p)) NetRuntime.finish(p, "TEST CLEANUP");
    p.discard();
  }

  static void encounter(GameTestHelper h, ServerPlayer p, ForbiddenKind kind) {
    linked(h, p);
    var s = NetRuntime.data(p);
    s.putBoolean("arena", true);
    s.putInt("kind", kind.ordinal());
    s.putInt("arenaX", 512 + (30 + kind.ordinal()) * 192);
    for (int cx = (s.getInt("arenaX") - 32) >> 4; cx <= (s.getInt("arenaX") + 32) >> 4; cx++)
      for (int cz = 12; cz <= 17; cz++) p.serverLevel().getChunk(cx, cz);
    p.teleportTo(p.serverLevel(), s.getInt("arenaX") + .5, 97, 241, Set.of(), 0, 0);
    NetEncounter.start(p);
  }

  static void tool(ServerPlayer p, int tool, int node) {
    var v = NetEncounter.node(p, node);
    p.setPos(v.x, v.y - 1, v.z - 2);
    if (tool == 0) NetRuntime.data(p).putLong("scanReady", 0);
    NetEncounter.interact(p, tool, node);
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netDimension")
  public static void privatePlatformsGenerateDeterministicallyAndStayBounded(GameTestHelper h) {
    var level = h.getLevel().getServer().getLevel(NetContent.NET);
    h.assertTrue(
        level != null && level.getChunkSource().getGenerator() instanceof NetChunkGenerator,
        "Dimension absent");
    for (int x : new int[] {704, 896, 1088}) {
      level.getChunk(x >> 4, 13);
      h.assertTrue(
          level
              .getBlockState(new BlockPos(x, NetArena.floor(NetArena.kind(x), 0, 210), 210))
              .is(Blocks.BLACK_CONCRETE),
          "Private floor absent");
      h.assertTrue(
          NetChunkGenerator.at(
                  x,
                  NetArena.kind(x) == 2 ? 153 : NetArena.floor(NetArena.kind(x), 0, 275) + 1,
                  NetArena.kind(x) == 2 ? 273 : 275)
              .is(NetContent.TERMINAL.get()),
          "Private exit absent");
      h.assertTrue(NetChunkGenerator.at(x + 60, 96, 240).isAir(), "Arena floor unbounded");
    }
    h.assertTrue(NetChunkGenerator.at(500, 96, 500).isAir(), "Unbounded terrain");
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netProjection")
  public static void gearlessChairEntryEscrowsInventoryAndDisablesAllImplants(GameTestHelper h) {
    var p = player(h);
    p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
    p.getInventory().armor.set(0, new ItemStack(Items.DIAMOND_BOOTS));
    p.getInventory().offhand.set(0, new ItemStack(Items.SHIELD));
    AugmentGameTests.equip(p, Augment.REINFORCED_TENDONS, 5, 0);
    AugmentGameTests.equip(p, Augment.MILITECH_APOGEE, 5, 0);
    AugmentRuntime.state(p).sandyEnd = p.level().getGameTime() + 10000;

    linked(h, p);
    try {
      var s = NetRuntime.data(p);
      var body = h.getLevel().getEntity(s.getUUID("body"));
      h.assertTrue(
          body instanceof NetBody && p.getInventory().isEmpty(), "Body/empty avatar missing");
      h.assertTrue(
          !CyberwareRuntime.usable(p)
              && !dev.cybernetics2077.temporal.Sandevistan.active(p)
              && ExpansionRuntime.disabled(p)
              && AugmentRuntime.tier(p, Augment.REINFORCED_TENDONS) == 0
              && CyberwareRuntime.deck(p).isEmpty(),
          "Cyberware active in Net");
      h.assertTrue(
          !NetRuntime.snapshot(p).contains("physical"), "Private inventory sent to client");
      NetRuntime.finish(p, "RETURN");
      h.assertTrue(
          p.getInventory().countItem(Items.DIAMOND) == 5
              && p.getInventory().armor.get(0).is(Items.DIAMOND_BOOTS)
              && p.getOffhandItem().is(Items.SHIELD)
              && body.isRemoved(),
          "Inventory/body recovery failed");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netStats")
  public static void bodyStatsEffectsAttributesAndExperienceSurviveProjection(GameTestHelper h) {
    var p = player(h);
    var attr = p.getAttribute(Attributes.ATTACK_DAMAGE);
    var permanent = Cybernetics2077.id("net_test_permanent");
    var transientId = Cybernetics2077.id("net_test_transient");
    attr.addPermanentModifier(
        new AttributeModifier(permanent, 3, AttributeModifier.Operation.ADD_VALUE));
    attr.addTransientModifier(
        new AttributeModifier(transientId, 4, AttributeModifier.Operation.ADD_VALUE));
    p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 600, 1));
    p.getFoodData().setFoodLevel(12);
    p.experienceLevel = 27;
    p.totalExperience = 900;
    p.experienceProgress = .4f;
    p.setHealth(37);
    double before = attr.getValue();
    linked(h, p);
    try {
      h.assertTrue(
          p.getHealth() == 20
              && !p.hasEffect(MobEffects.DIG_SPEED)
              && p.experienceLevel == 0
              && attr.getValue() != before,
          "Physical stats leaked");
      NetRuntime.finish(p, "RETURN");
      h.assertTrue(
          Math.abs(p.getHealth() - 37) < .01
              && p.getMaxHealth() == 100
              && p.hasEffect(MobEffects.DIG_SPEED)
              && p.getFoodData().getFoodLevel() == 12
              && p.experienceLevel == 27
              && p.totalExperience == 900
              && Math.abs(attr.getValue() - before) < .001
              && attr.hasModifier(permanent)
              && attr.hasModifier(transientId),
          "Stats were not fully restored");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netPrerequisites")
  public static void remoteTerminalAndLowCredBreachRejectedButChairNeedsNoCyberdeck(
      GameTestHelper h) {
    var p = player(h);
    var pos = terminal(p);
    h.getLevel().setBlock(pos.offset(5, 0, 0), NetContent.TERMINAL.get().defaultBlockState(), 3);
    try {
      h.assertTrue(
          !NetRuntime.enter(p, pos.offset(5, 0, 0)) && !NetRuntime.enter(p, pos.offset(100, 0, 0)),
          "Nonchair entry accepted");
      h.getLevel().addNewPlayer(p);
      h.assertTrue(NetRuntime.enter(p, pos), "Gearless chair rejected");
      var s = NetRuntime.data(p);
      p.setPos(.5, 97, 100);
      NetRuntime.command(p, 3);
      p.setPos(.5, 97, 113.5);
      p.getData(dev.cybernetics2077.city.CityContent.ACCOUNT).setStreetCred(49);
      NetRuntime.command(p, 3);
      h.assertTrue(s.getLong("breachEnd") == 0, "Low cred accepted");
      p.getData(dev.cybernetics2077.city.CityContent.ACCOUNT).setStreetCred(50);
      NetRuntime.command(p, 3);
      long end = s.getLong("breachEnd");
      NetRuntime.command(p, 3);
      h.assertTrue(
          end > p.level().getGameTime() && end == s.getLong("breachEnd"),
          "Handshake missing/extended");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netBodyDamage")
  public static void physicalDamageRestoresBodyThenAppliesNormalDamageOnce(GameTestHelper h) {
    var p = player(h);
    p.setHealth(80);
    linked(h, p);
    try {
      var b = (NetBody) h.getLevel().getEntity(NetRuntime.data(p).getUUID("body"));
      h.assertTrue(b.hurt(h.getLevel().damageSources().generic(), 5), "Body hit rejected");
      h.assertTrue(
          !NetRuntime.active(p)
              && !NetRuntime.inNet(p)
              && Math.abs(p.getHealth() - 75) < .01
              && b.isRemoved(),
          "Body damage lost/doubled");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netPersistence")
  public static void savedEscrowRecoversExactlyOnceAndQuarantinesReceivedItems(GameTestHelper h) {
    var p = player(h);
    p.getInventory().setItem(0, new ItemStack(Items.EMERALD, 11));
    linked(h, p);
    try {
      p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 2));
      NetProjection.sanitize(p);
      h.assertTrue(p.getInventory().isEmpty(), "Injected item usable");
      var original = NetRuntime.data(p);
      original.putInt("pendingComponents", 1);
      var restored = new NetSession();
      restored.deserializeNBT(
          p.registryAccess(), p.getData(NetContent.SESSION).serializeNBT(p.registryAccess()));
      p.setData(NetContent.SESSION, restored);
      NetRuntime.finish(p, "RECOVER");
      NetProjection.restore(p);
      h.assertTrue(
          p.getInventory().countItem(Items.EMERALD) == 11
              && p.getInventory().countItem(Items.DIAMOND) == 2
              && p.getInventory()
                      .countItem(ForbiddenContent.COMPONENTS.get(ForbiddenKind.PALINODE).get())
                  == 1
              && !restored.data.contains("physical"),
          "Recovery duplicated/lost inventory or component");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netAvatarFatal")
  public static void avatarExhaustionPreservesPhysicalHealthAndInventory(GameTestHelper h) {
    var p = player(h);
    p.getInventory().setItem(0, new ItemStack(Items.EMERALD, 11));
    p.setHealth(73);
    linked(h, p);
    try {
      NetRuntime.damage(p, 100);
      h.assertTrue(
          p.isAlive()
              && !NetRuntime.active(p)
              && !NetRuntime.inNet(p)
              && p.getHealth() == 73
              && p.getInventory().countItem(Items.EMERALD) == 11,
          "Digital defeat damaged physical character");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netCrossingPermission")
  public static void crossingRejectsExpiredOffCenterAndUnfinishedHandshakes(GameTestHelper h) {
    var p = player(h);
    linked(h, p);
    try {
      var s = NetRuntime.data(p);
      long n = p.level().getGameTime();
      p.setPos(.5, 97, 125.9);
      h.assertTrue(!NetRuntime.startCrossing(p), "No permission accepted");
      s.putLong("window", n);
      h.assertTrue(!NetRuntime.startCrossing(p), "Expired accepted");
      s.putLong("window", n + 600);
      s.putLong("breachEnd", n + 1);
      h.assertTrue(!NetRuntime.startCrossing(p), "Unfinished handshake accepted");
      s.putLong("breachEnd", 0);
      p.setPos(8, 97, 125.9);
      h.assertTrue(!NetRuntime.startCrossing(p), "Offcenter accepted");
      p.setPos(.5, 97, 125.9);
      h.assertTrue(NetRuntime.startCrossing(p) && NetRuntime.breaching(p), "Valid touch rejected");
      long end = s.getLong("crossEnd");
      NetRuntime.startCrossing(p);
      h.assertTrue(end == s.getLong("crossEnd"), "Crossing extended");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netIsolation")
  public static void concurrentLinksAllocateSeparateOwnedArenas(GameTestHelper h) {
    var a = player(h);
    var b = player(h);
    b.setPos(b.getX() + 8, 300, b.getZ());
    linked(h, a);
    linked(h, b);
    try {
      h.assertTrue(
          NetRuntime.data(a).getInt("arenaX") != NetRuntime.data(b).getInt("arenaX"),
          "Arena collision");
    } finally {
      cleanup(a);
      cleanup(b);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netPalinode")
  public static void palinodeRequiresOrderedRecallAndRewardsOnlyOnReturn(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.PALINODE);
    try {
      var s = NetRuntime.data(p);
      for (int round = 0; round < 3; round++) {
        s.putLong("demoUntil", p.level().getGameTime() - 1);
        int[] order = s.getIntArray("order");
        h.assertTrue(order.length == 4 + round, "Incorrect memory difficulty");
        tool(p, 1, (order[0] + 1) % 6);
        h.assertTrue(
            s.getInt("route") == 0 && s.getInt("progress") == round, "Wrong link advanced");
        for (int node : order) tool(p, 1, node);
        h.assertTrue(s.getInt("progress") == round + 1, "Valid sequence rejected");
      }
      tool(p, 1, 0);
      NetRuntime.reward(p);
      h.assertTrue(
          s.getInt("pendingComponents") == 1 && p.getInventory().isEmpty(),
          "Reward duplicated or physical loot in Net");
      NetRuntime.finish(p, "RETURN");
      h.assertTrue(
          p.getInventory().countItem(ForbiddenContent.COMPONENTS.get(ForbiddenKind.PALINODE).get())
              == 1,
          "No typed component");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netMercator")
  public static void mercatorRequiresMatchingCarriedPacketsForThreeDeliveries(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      var s = NetRuntime.data(p);
      for (int round = 0; round < 3; round++) {
        int[] symbols = s.getIntArray("symbols");
        int good = 1;
        for (int i = 0; i < 3; i++) if (symbols[i] == s.getInt("packetSymbol")) good = i + 1;
        tool(p, 1, good);
        h.assertTrue(s.getInt("progress") == round, "Delivery without packet accepted");
        tool(p, 1, 0);
        h.assertTrue(s.getBoolean("carrying"), "Packet not collected");
        tool(p, 1, good % 3 + 1);
        h.assertTrue(
            s.getInt("progress") == round && s.getBoolean("carrying"),
            "Wrong terminal consumed packet");
        tool(p, 1, good);
        h.assertTrue(s.getInt("progress") == round + 1, "Matching packet rejected");
      }
      h.assertTrue(s.getBoolean("done") && s.getInt("pendingComponents") == 2, "Wrong reward");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netVorax")
  public static void voraxRequiresScannedUnseenSealsAtDifferentHeightsAndCacheExtraction(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      for (int i = 0; i < 3; i++) {
        tool(p, 1, i);
        h.assertTrue(s.getInt("progress") == i, "Unread seal linked");
        tool(p, 0, i);
        // Choose a real patrol phase in which this seal is outside sight, not a bypass flag.
        boolean linked = false;
        long now = p.level().getGameTime();
        for (int clock = 0; clock < 1400; clock += 10) {
          s.putLong("encounterStart", now - clock);
          if (!NetEncounter.spotted(p)) {
            NetEncounter.interact(p, 1, i);
            linked = s.getInt("progress") == i + 1;
            break;
          }
        }
        h.assertTrue(linked, "No unseen upload opportunity at seal " + i);
      }
      h.assertTrue(!s.getBoolean("done"), "Seals granted reward without cache");
      var v = NetEncounter.node(p, 3);
      p.setPos(v.x, v.y - 1, v.z - 2);
      long now = p.level().getGameTime();
      for (int clock = 0; clock < 1400; clock += 10) {
        s.putLong("encounterStart", now - clock);
        if (!NetEncounter.spotted(p)) {
          NetEncounter.interact(p, 1, 3);
          break;
        }
      }
      h.assertTrue(
          s.getBoolean("done") && s.getInt("pendingComponents") == 4, "Cache reward missing");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netToolRange")
  public static void toolsRejectRemoteAndInvalidNodesAndWrongMercatorTransferDamagesIntegrity(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      var s = NetRuntime.data(p);
      p.setPos(s.getInt("arenaX"), 97, 200);
      NetEncounter.interact(p, 0, 3);
      h.assertTrue(s.getString("verified").isEmpty(), "Remote tool accepted");
      int correct = 1;
      for (int i = 0; i < 3; i++)
        if (s.getIntArray("symbols")[i] == s.getInt("packetSymbol")) correct = i + 1;
      tool(p, 1, 0);
      tool(p, 1, correct % 3 + 1);
      h.assertTrue(
          s.getFloat("integrity") == 82 && s.getInt("progress") == 0,
          "Siphon consequences missing");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netObstructedOrigin")
  public static void blockedOriginReturnsNearbyWithoutErasingTheObstruction(GameTestHelper h) {
    var p = player(h);
    var origin = p.blockPosition();
    linked(h, p);
    try {
      h.getLevel().setBlock(origin, Blocks.STONE.defaultBlockState(), 3);
      h.getLevel().setBlock(origin.above(), Blocks.STONE.defaultBlockState(), 3);
      NetRuntime.finish(p, "RETURN");
      h.assertTrue(
          p.serverLevel() == h.getLevel()
              && h.getLevel().noCollision(p)
              && p.position().distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(origin))
                  < 64
              && h.getLevel().getBlockState(origin).is(Blocks.STONE),
          "Unsafe return");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netChairBreak")
  public static void breakingEitherChairHalfDropsOneItemAndRemovesThePair(GameTestHelper h) {
    var p = player(h);
    try {
      var pos = terminal(p);
      h.assertTrue(p.gameMode.destroyBlock(pos.north()), "Foot could not break");
      h.assertTrue(
          p.level().getBlockState(pos).isAir() && p.level().getBlockState(pos.north()).isAir(),
          "Orphan chair left behind");
      var drops =
          p.serverLevel()
              .getEntitiesOfClass(
                  net.minecraft.world.entity.item.ItemEntity.class,
                  new net.minecraft.world.phys.AABB(pos).inflate(3));
      int count = 0;
      for (var item : drops)
        if (item.getItem().is(NetContent.CHAIR_ITEM.get())) {
          count += item.getItem().getCount();
          item.discard();
        }
      h.assertTrue(count == 1, "Foot breaking duplicated/lost chair: " + count);
      pos = terminal(p);
      p.gameMode.destroyBlock(pos);
      drops =
          p.serverLevel()
              .getEntitiesOfClass(
                  net.minecraft.world.entity.item.ItemEntity.class,
                  new net.minecraft.world.phys.AABB(pos).inflate(3));
      count = 0;
      for (var item : drops)
        if (item.getItem().is(NetContent.CHAIR_ITEM.get())) {
          count += item.getItem().getCount();
          item.discard();
        }
      h.assertTrue(count == 1, "Head breaking duplicated/lost chair");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netFreshEncounter")
  public static void aNewLinkCannotReuseAnOldExposedThreadOrScheduledPrediction(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      s.putLong("exposedUntil", p.level().getGameTime() + 1000);
      s.putLong("impactAt", p.level().getGameTime() + 1);
      s.putBoolean("pinnedAttack", true);
      s.putInt("predictionNode", 3);
      s.putBoolean("encounterStarted", false);
      NetEncounter.start(p);
      tool(p, 1, 0);
      h.assertTrue(
          s.getInt("progress") == 0
              && s.getLong("impactAt") == 0
              && s.getLong("exposedUntil") == 0
              && !s.getBoolean("pinnedAttack"),
          "Old encounter state leaked into fresh link");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  static void aim(ServerPlayer p, int node) {
    var v = NetEncounter.node(p, node);
    p.setPos(v.x, v.y - 1, v.z - 4);
    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v);
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netVirtualDeck",
      timeoutTicks = 100)
  public static void scannerReadsForFreeAndDeckUploadsAnchorWithoutPhysicalEquipment(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.PALINODE);
    var s = NetRuntime.data(p);
    int source = s.getIntArray("order")[0];
    aim(p, source);
    NetRuntime.command(p, 44);
    h.assertTrue(
        s.getInt("inspected") == source
            && !s.getString("verified").isEmpty()
            && s.getList("netUploads", 10).isEmpty()
            && s.getFloat("netRam") == 8,
        "Automatic scan did not reveal data for free");
    h.assertTrue(!NetDeck.enqueue(p, 0), "Removed Inspect tool still queues");
    h.runAfterDelay(
        7,
        () -> {
          NetDeck.tick(p);
          h.assertTrue(
              s.getInt("inspected") == source && !s.getString("verified").isEmpty(),
              "Automatic read did not persist");
          s.putLong("netUploadReady", 0);
          s.putLong("demoUntil", p.level().getGameTime() - 1);
          h.assertTrue(
              NetDeck.enqueue(p, 2) && s.getFloat("netRam") == 6, "Anchor did not reserve two RAM");
          h.runAfterDelay(
              13,
              () -> {
                try {
                  NetDeck.tick(p);
                  h.assertTrue(
                      s.getInt("anchorNode") == source
                          && s.getLong("anchorUntil") > p.level().getGameTime(),
                      "Anchor upload did not resolve");
                  h.assertTrue(
                      CyberwareRuntime.deck(p).isEmpty()
                          && p.getInventory().isEmpty()
                          && NetDeck.snapshot(p).getList("programs", 10).size() == 2,
                      "Virtual deck enabled physical items");
                } finally {
                  cleanup(p);
                }
                h.succeed();
              });
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netVirtualQueue")
  public static void virtualDeckEnforcesRangeRamDebounceAndThreeQueuedUploads(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      var s = NetRuntime.data(p);
      h.assertTrue(!NetDeck.enqueue(p, 99), "Invalid program accepted");
      aim(p, 0);
      s.putFloat("netRam", 0);
      h.assertTrue(
          !NetDeck.enqueue(p, 1) && !NetDeck.enqueue(p, 0), "RAM/removed tool guard failed");
      NetRuntime.command(p, 44);
      h.assertTrue(!s.getString("verified").isEmpty(), "Zero-RAM scanner failed");
      s.putFloat("netRam", 8);
      h.assertTrue(NetDeck.enqueue(p, 1), "First link rejected");
      h.assertTrue(!NetDeck.enqueue(p, 1), "Debounce bypassed");
      for (int i = 1; i < 3; i++) {
        s.putLong("netUploadReady", 0);
        aim(p, i);
        h.assertTrue(NetDeck.enqueue(p, 1), "Queue slot rejected");
      }
      s.putLong("netUploadReady", 0);
      aim(p, 3);
      h.assertTrue(
          !NetDeck.enqueue(p, 1) && s.getList("netUploads", 10).size() == 3, "Queue cap bypassed");
      s.remove("netUploads");
      p.setPos(s.getInt("arenaX") + 70, 97, 240);
      h.assertTrue(!NetDeck.enqueue(p, 1), "Remote upload accepted");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netVirtualInterrupt",
      timeoutTicks = 60)
  public static void interruptedUploadRefundsReservedRamAndCannotAffectRemoteProcesses(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    var s = NetRuntime.data(p);
    aim(p, 0);
    NetDeck.enqueue(p, 1);
    p.setPos(s.getInt("arenaX") + 40, 97, 240);
    h.runAfterDelay(
        9,
        () -> {
          try {
            NetDeck.tick(p);
            h.assertTrue(
                s.getInt("sourceNode") == -1
                    && s.getFloat("netRam") == 8
                    && s.getList("netUploads", 10).isEmpty(),
                "Interrupted upload affected process/lost reservation");
          } finally {
            cleanup(p);
          }
          h.succeed();
        });
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netScenery")
  public static void obsoleteRelaysAreRemovedFromExistingChunksAndUnrelatedBlocksArePreserved(
      GameTestHelper h) {
    var l = h.getLevel().getServer().getLevel(NetContent.NET);
    var relay = new BlockPos(-24, 97, 24);
    l.setBlock(relay, NetContent.RELAY.get().defaultBlockState(), 3);
    l.setBlock(relay.below(), Blocks.BLACK_CONCRETE.defaultBlockState(), 3);
    var chest = relay.offset(1, 0, 0);
    l.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
    NetScenery.migrate(l, new net.minecraft.world.level.ChunkPos(relay));
    h.assertTrue(
        l.getBlockState(relay).isAir()
            && l.getBlockState(relay.below()).isAir()
            && l.getBlockState(chest).is(Blocks.CHEST),
        "Scenery migration left obsolete apparatus or removed unrelated data");
    h.assertTrue(
        NetChunkGenerator.at(0, 97, 116).is(NetContent.TERMINAL.get())
            && NetChunkGenerator.at(-24, 97, 24).isAir()
            && NetChunkGenerator.at(0, 97, 268).isAir(),
        "Generator still emits obsolete nodes");
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netVirtualCover")
  public static void virtualUploadsCannotSelectAProcessThroughSolidCover(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      aim(p, 0);
      var node = NetEncounter.node(p, 0);
      var cover = BlockPos.containing(node.x, 98, node.z - 2);
      p.serverLevel().setBlock(cover, Blocks.STONE.defaultBlockState(), 3);
      NetRuntime.command(p, 44);
      h.assertTrue(
          NetRuntime.data(p).getInt("inspected") == -1
              && NetRuntime.data(p).getList("netUploads", 10).isEmpty(),
          "Automatic read passed through solid cover");
      p.serverLevel().setBlock(cover, Blocks.AIR.defaultBlockState(), 3);
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netPillarMigration")
  public static void foregroundPillarsAreRemovedInOldChunksAndRemainingSpiresAreComplete(
      GameTestHelper h) {
    var l = h.getLevel().getServer().getLevel(NetContent.NET);
    // This coordinate was part of the tall right-hand foreground pillar in 0.37.
    var old = new BlockPos(38, 120, 110);
    l.setBlock(old, Blocks.DEEPSLATE_TILES.defaultBlockState(), 3);
    NetScenery.migrate(l, new ChunkPos(old));
    h.assertTrue(l.getBlockState(old).isAir(), "Old foreground pillar survived migration");
    for (int x : new int[] {-38, 38}) {
      for (int y = 97; y <= 144; y++)
        for (int dx = -5; dx <= 5; dx++)
          for (int dz = -5; dz <= 5; dz++)
            h.assertTrue(
                NetChunkGenerator.at(x + dx, y, 110 + dz).isAir(),
                "Generator obstructs the wall with a foreground pillar");
      h.assertTrue(
          NetChunkGenerator.at(x, 118, 78).is(Blocks.SEA_LANTERN),
          "Remaining spire lost its luminous crown");
      h.assertTrue(
          NetChunkGenerator.at(x + 5, 105, 78).is(Blocks.DEEPSLATE_TILES)
              && NetChunkGenerator.at(x - 5, 105, 78).is(Blocks.DEEPSLATE_TILES)
              && NetChunkGenerator.at(x, 105, 83).is(Blocks.DEEPSLATE_TILES)
              && NetChunkGenerator.at(x, 105, 73).is(Blocks.DEEPSLATE_TILES),
          "Remaining spire has an incomplete shell");
    }
    h.assertTrue(
        NetChunkGenerator.at(704, 96, 240).is(Blocks.BLACK_CONCRETE),
        "Courtyard cleanup altered private arena pillars");
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netContactTransfer")
  public static void crossingHoldsContactThenTransfersWithHandStillActive(GameTestHelper h) {
    var p = player(h);
    linked(h, p);
    try {
      var s = NetRuntime.data(p);
      long n = p.level().getGameTime();
      s.putLong("window", n + 600);
      p.setPos(.5, 97, 125.9);
      h.assertTrue(NetRuntime.startCrossing(p), "Touch rejected");
      s.putLong("crossStart", n - 30);
      s.putLong("crossEnd", n + 50);
      NetRuntime.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
      h.assertTrue(
          Math.abs(p.getZ() - 125.9) < .001 && !s.getBoolean("arena"),
          "Avatar walked into the membrane");
      s.putLong("crossStart", n - 49);
      s.putLong("crossEnd", n + 31);
      NetRuntime.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
      h.assertTrue(
          s.getBoolean("arena")
              && Math.abs(p.getZ() - 210.1) < .001
              && Math.abs(p.getYRot() - 180) < .01
              && s.getLong("crossEnd") > n
              && !s.getBoolean("encounterStarted"),
          "Transfer lost wall contact or began encounter before releasing hand");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netSurveillanceCover")
  public static void serpentUsesRealThreeDimensionalCoverAndDoesNotClipItsRoute(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      long now = p.level().getGameTime();
      // A close exposed target is seen; the same ray is blocked by a physical wall.
      s.putLong("encounterStart", now);
      var pose = NetEncounter.serpent(p);
      var aim = pose.eye().add(pose.forward().scale(3));
      p.setPos(aim.x, aim.y - p.getEyeHeight(), aim.z);
      h.assertTrue(NetEncounter.spotted(p), "Visible intruder not detected");
      var mid = pose.eye().lerp(p.getEyePosition(), .5);
      var block = BlockPos.containing(mid);
      var old = p.level().getBlockState(block);
      p.serverLevel().setBlock(block, Blocks.STONE.defaultBlockState(), 3);
      h.assertTrue(!NetEncounter.spotted(p), "Patrol saw through solid cover");
      p.serverLevel().setBlock(block, old, 3);
      int x = s.getInt("arenaX");
      var landing = VoraxArena.landing(6);
      var deck = BlockPos.containing(x + landing.x, VoraxArena.height(2), landing.z);
      h.assertTrue(p.level().getBlockState(deck).is(Blocks.BLACK_CONCRETE), "Upper ring absent");
      h.assertTrue(
          !NetEncounter.visible(
              p.level(),
              Vec3.atCenterOf(deck).add(0, 3, 0),
              Vec3.atCenterOf(deck).add(0, -3, 0),
              p),
          "Deck does not block sight");
      var clips = new java.util.LinkedHashSet<String>();
      p.setPos(x, 153, 270);
      for (int clock = 0; clock < 900; clock++) {
        s.putLong("encounterStart", now - clock);
        NetSerpent.tick(p);
        for (var at : NetSerpent.chain(s, now)) {
          h.assertTrue(Math.hypot(at.x, at.z - 246) < 21, "Serpent left open hunting shaft");
          var cell = BlockPos.containing(x + at.x, at.y, at.z);
          if (!p.level().getBlockState(cell).getCollisionShape(p.level(), cell).isEmpty()
              && clips.size() < 20) clips.add(clock + "/" + cell);
        }
      }
      h.assertTrue(clips.isEmpty(), "Serpent head clips terrain: " + clips);
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netSnakeHold")
  public static void anchoringSerpentAccumulatesPausesAndResumesContinuously(GameTestHelper h) {
    var s = new net.minecraft.nbt.CompoundTag();
    s.putLong("snakeHoldStart", -1);
    s.putLong("encounterStart", 0);
    NetSerpent.anchor(s, 200);
    h.assertTrue(
        NetSerpent.clock(s, 359) == 200 && NetSerpent.clock(s, 361) == 201, "First hold jumps");
    NetSerpent.anchor(s, 450);
    h.assertTrue(
        NetSerpent.clock(s, 600) == 290 && NetSerpent.clock(s, 611) == 291,
        "Repeated hold jumps/rewinds");
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netSnakeInterrupt")
  public static void aDetectedSealUploadCannotResolveAndRefundsItsRam(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      var v = NetEncounter.node(p, 0);
      p.setPos(v.x, v.y - 1, v.z - 2);
      s.putInt("inspectedMask", 1);
      s.putFloat("netRam", 7);
      var q = new net.minecraft.nbt.CompoundTag();
      q.putInt("kind", 1);
      q.putInt("target", 0);
      q.putInt("cost", 1);
      q.putLong("finish", p.level().getGameTime());
      q.putBoolean("interrupted", true);
      var queue = new net.minecraft.nbt.ListTag();
      queue.add(q);
      s.put("netUploads", queue);
      NetDeck.tick(p);
      h.assertTrue(
          s.getInt("progress") == 0
              && s.getFloat("netRam") == 8
              && s.getList("netUploads", 10).isEmpty(),
          "Interrupted seal applied/lost RAM");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netFullReward")
  public static void completedVoraxSurvivesAFullCreativeInventoryOnReturn(GameTestHelper h) {
    var p = player(h);
    p.setGameMode(GameType.CREATIVE);
    for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      for (int i = 0; i < 3; i++) {
        tool(p, 0, i);
        boolean linked = false;
        for (int clock = 0; clock < 1400; clock += 10) {
          s.putLong("encounterStart", p.level().getGameTime() - clock);
          tool(p, 1, i);
          if (s.getInt("progress") == i + 1) {
            linked = true;
            break;
          }
        }
        h.assertTrue(linked, "Seal could not be released");
      }
      for (int clock = 0; clock < 1400; clock += 10) {
        s.putLong("encounterStart", p.level().getGameTime() - clock);
        tool(p, 1, 3);
        if (s.getBoolean("done")) break;
      }
      h.assertTrue(
          s.getBoolean("done") && s.getInt("pendingComponents") == 4, "VORAX was not completed");
      NetRuntime.finish(p, "RETURN");
      h.assertTrue(p.getInventory().countItem(Items.STONE) == 2304, "Physical inventory lost");
      h.assertTrue(
          s.getInt("pendingComponents") == 4,
          "Completed architecture disappeared when the physical inventory was full");
      h.assertTrue(
          !NetRuntime.enter(p, terminal(p)) && s.getInt("pendingComponents") == 4,
          "A new link erased an unclaimed component");
      var reloaded = new NetSession();
      reloaded.deserializeNBT(
          p.registryAccess(), p.getData(NetContent.SESSION).serializeNBT(p.registryAccess()));
      p.setData(NetContent.SESSION, reloaded);
      p.getInventory().setItem(0, ItemStack.EMPTY);
      h.assertTrue(
          NetProjection.deliverPending(p), "Free slot did not accept secured architecture");
      NetProjection.restore(p);
      h.assertTrue(
          p.getInventory().countItem(ForbiddenContent.COMPONENTS.get(ForbiddenKind.VORAX).get())
                  == 1
              && !NetProjection.hasPending(p),
          "Reload/repeated recovery duplicated or lost the component");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netCacheUpload",
      timeoutTicks = 100)
  public static void upperCacheScannerUploadSecuresAndReturnsTheVoraxComponent(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    var s = NetRuntime.data(p);
    for (int i = 0; i < 3; i++) {
      tool(p, 0, i);
      for (int clock = 0; clock < 1400; clock += 10) {
        s.putLong("encounterStart", p.level().getGameTime() - clock);
        tool(p, 1, i);
        if (s.getInt("progress") == i + 1) break;
      }
    }
    h.assertTrue(
        s.getInt("disabled") == 7 && !s.getBoolean("done"), "Seal phase is not extraction");
    s.putLong("encounterStart", p.level().getGameTime());
    var cache = NetEncounter.node(p, 3);
    p.setPos(cache.x, cache.y - 1, cache.z - 2);
    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, cache);
    h.assertTrue(
        NetEncounter.targeted(p) == 3 && !NetEncounter.spotted(p),
        "Cache is not a reachable unseen scanner target");
    h.assertTrue(NetDeck.enqueue(p, 1), "Final cache upload was rejected");
    for (int i = 1; i <= 33; i++) h.runAfterDelay(i, () -> NetDeck.tick(p));
    h.runAfterDelay(
        34,
        () -> {
          try {
            h.assertTrue(
                s.getBoolean("done")
                    && s.getInt("pendingComponents") == 4
                    && s.getBoolean("recovered"),
                "Final upload did not secure VORAX architecture");
            NetRuntime.finish(p, "RETURN");
            h.assertTrue(
                p.getInventory()
                        .countItem(ForbiddenContent.COMPONENTS.get(ForbiddenKind.VORAX).get())
                    == 1,
                "Extracted cache did not deliver after disconnect");
          } finally {
            cleanup(p);
          }
          h.succeed();
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netHeldRecovery",
      timeoutTicks = 80)
  public static void fullSurvivalInventoryKeepsComponentsAndReceivedItemsUntilSpaceOpens(
      GameTestHelper h) {
    var p = player(h);
    for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
    linked(h, p);
    var s = NetRuntime.data(p);
    s.putInt("pendingComponents", 4);
    p.getInventory().setItem(0, new ItemStack(Items.EMERALD, 10));
    NetRuntime.finish(p, "RETURN");
    h.assertTrue(
        s.getInt("pendingComponents") == 4 && !s.getList("receivedItems", 10).isEmpty(),
        "Full inventory dropped or deleted recovery items");
    p.getInventory().setItem(0, ItemStack.EMPTY);
    for (int i = 1; i <= 20; i++)
      h.runAfterDelay(
          i, () -> NetRuntime.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p)));
    h.runAfterDelay(
        21,
        () -> {
          try {
            h.assertTrue(
                p.getInventory()
                            .countItem(ForbiddenContent.COMPONENTS.get(ForbiddenKind.VORAX).get())
                        == 1
                    && s.getInt("pendingComponents") == 0,
                "Automatic component delivery failed");
            p.getInventory().setItem(1, ItemStack.EMPTY);
            h.assertTrue(
                NetProjection.deliverPending(p) && p.getInventory().countItem(Items.EMERALD) == 10,
                "Buffered recovery item lost");
            h.assertTrue(
                !NetProjection.deliverPending(p) && !NetProjection.hasPending(p),
                "Repeated delivery duplicated rewards");
          } finally {
            cleanup(p);
          }
          h.succeed();
        });
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netPhaseGraph")
  public static void phaseNodesConnectEveryDeckAndAllLandingsHaveSolidSupport(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      var seen = new java.util.HashSet<Integer>();
      var queue = new java.util.ArrayDeque<Integer>();
      queue.add(0);
      int reached = 0;
      boolean exit = false;
      // Walk connected floor cells between anchors, then test each actual sight/range-limited hop.
      while (!queue.isEmpty()) {
        int i = queue.removeFirst();
        if (!seen.add(i)) continue;
        var at = NetPhase.destination(p, 5 + i);
        p.setPos(at.x, at.y, at.z);
        h.assertTrue(p.level().noCollision(p, p.getBoundingBox()), "Obstructed landing " + i);
        h.assertTrue(
            p.level()
                .getBlockState(p.blockPosition().below())
                .isCollisionShapeFullBlock(p.level(), p.blockPosition().below()),
            "Unsupported pad " + i);
        int level = i / 3;
        var walked = new java.util.HashSet<BlockPos>();
        var walk = new java.util.ArrayDeque<BlockPos>();
        walk.add(p.blockPosition());
        while (!walk.isEmpty()) {
          var cell = walk.removeFirst();
          if (!walked.add(cell)) continue;
          if (!p.level()
                  .getBlockState(cell.below())
                  .isCollisionShapeFullBlock(p.level(), cell.below())
              || !p.level()
                  .noCollision(
                      p,
                      new net.minecraft.world.phys.AABB(
                          cell.getX() + .2,
                          cell.getY(),
                          cell.getZ() + .2,
                          cell.getX() + .8,
                          cell.getY() + 1.8,
                          cell.getZ() + .8))) continue;
          p.setPos(cell.getX() + .5, cell.getY(), cell.getZ() + .5);
          for (int j = 0; j < 15; j++)
            if (!seen.contains(j) && NetPhase.valid(p, 5 + j, false)) queue.add(j);
          for (int j = 0; j < 4; j++)
            if (p.distanceToSqr(NetEncounter.node(p, j)) < 49 && NetEncounter.reachable(p, j))
              reached |= 1 << j;
          if (level == 4 && p.distanceToSqr(s.getInt("arenaX") + .5, 153, 273.5) < 16) exit = true;
          for (var dir :
              new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            var next = cell.relative(dir);
            if (Math.abs(next.getX() - s.getInt("arenaX")) <= 30
                && next.getZ() >= 216
                && next.getZ() <= 276
                && !walked.contains(next)) walk.add(next);
          }
        }
      }
      h.assertTrue(seen.size() == 15, "Phase graph disconnected: " + seen);
      h.assertTrue(
          reached == 15 && exit, "Seals/cache/exit disconnected from traversal graph: " + reached);
      h.assertTrue(
          NetDeck.snapshot(p).getList("programs", 10).size() == 3, "Traversal program missing");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netCoverAccess")
  public static void everyCoverHasReachableSpaceOnBothSidesAndAroundItsEnds(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      int origin = NetRuntime.data(p).getInt("arenaX");
      for (int level = 0; level < VoraxArena.LEVELS; level++) {
        int y = VoraxArena.height(level) + 1;
        var visited = new HashSet<BlockPos>();
        var reachable = new HashSet<BlockPos>();
        var walk = new ArrayDeque<BlockPos>();
        for (int bay = 0; bay < 3; bay++)
          walk.add(BlockPos.containing(NetPhase.destination(p, 5 + level * 3 + bay)));
        while (!walk.isEmpty()) {
          var cell = walk.removeFirst();
          if (!visited.add(cell)) continue;
          if (Math.abs(cell.getX() - origin) > 32 || cell.getZ() < 204 || cell.getZ() > 278)
            continue;
          if (!p.level()
                  .getBlockState(cell.below())
                  .isCollisionShapeFullBlock(p.level(), cell.below())
              || !p.level()
                  .noCollision(
                      p,
                      new net.minecraft.world.phys.AABB(
                          cell.getX() + .2,
                          y,
                          cell.getZ() + .2,
                          cell.getX() + .8,
                          y + 1.8,
                          cell.getZ() + .8))) continue;
          reachable.add(cell);
          for (var dir :
              new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST})
            walk.add(cell.relative(dir));
        }
        var remaining = new HashSet<BlockPos>();
        for (int x = -32; x <= 32; x++)
          for (int z = 204; z <= 278; z++)
            if (VoraxArena.cover(level, x, z)) remaining.add(new BlockPos(origin + x, y, z));
        int screens = 0;
        while (!remaining.isEmpty()) {
          var group = new ArrayList<BlockPos>();
          var pending = new ArrayDeque<BlockPos>();
          pending.add(remaining.iterator().next());
          while (!pending.isEmpty()) {
            var cell = pending.removeFirst();
            if (!remaining.remove(cell)) continue;
            group.add(cell);
            for (var dir :
                new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST})
              pending.add(cell.relative(dir));
          }
          screens++;
          h.assertTrue(group.size() == 3, "Clipped cover on deck " + level + ": " + group);
          boolean alongZ = group.stream().map(BlockPos::getX).distinct().count() == 1;
          int cx = group.stream().mapToInt(BlockPos::getX).sum() / 3,
              cz = group.stream().mapToInt(BlockPos::getZ).sum() / 3;
          int tx = alongZ ? 0 : 1, tz = alongZ ? 1 : 0, nx = alongZ ? 1 : 0, nz = alongZ ? 0 : 1;
          for (var cell : group) {
            h.assertTrue(
                reachable.contains(cell.offset(nx, 0, nz))
                    && reachable.contains(cell.offset(-nx, 0, -nz)),
                "Inaccessible front/back on deck " + level + ": " + cell);
            h.assertTrue(
                p.level().getBlockState(cell).is(Blocks.DEEPSLATE_TILES),
                "Cover absent in generated world");
          }
          var middle = new BlockPos(cx, y, cz);
          for (int sign : new int[] {-1, 1})
            h.assertTrue(
                reachable.contains(middle.offset(nx * sign * 2, 0, nz * sign * 2))
                    && reachable.contains(middle.offset(tx * sign * 2, 0, tz * sign * 2)),
                "Screen traps a player against edge or gap on deck " + level + ": " + middle);
          var inside = new Vec3(cx + .5 - nx * 4, y + 1.62, cz + .5 - nz * 4);
          var outside = new Vec3(cx + .5 + nx, y + 1.62, cz + .5 + nz);
          h.assertTrue(
              !NetEncounter.visible(p.level(), inside, outside, p),
              "Reachable cover no longer blocks sight");
        }
        h.assertTrue(screens == 3, "Missing cover on deck " + level);
      }
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netPhaseUpload",
      timeoutTicks = 70)
  public static void phaseShiftUsesTheScannerQueueAndPreservesIntegrity(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    var s = NetRuntime.data(p);
    var from = NetPhase.destination(p, 5);
    p.setPos(from.x, from.y, from.z);
    s.putFloat("integrity", 48);
    var target = NetEncounter.node(p, 8);
    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
    h.assertTrue(
        NetEncounter.targeted(p) == 8 && NetDeck.enqueue(p, 3),
        "Valid scanner Phase Shift rejected: " + s.getString("info"));
    h.assertTrue(s.getFloat("netRam") == 6, "Incorrect Phase Shift RAM");
    for (int i = 1; i <= 13; i++) h.runAfterDelay(i, () -> NetDeck.tick(p));
    h.runAfterDelay(
        14,
        () -> {
          try {
            h.assertTrue(
                p.position().distanceTo(NetPhase.destination(p, 8)) < .01, "Wrong arrival");
            h.assertTrue(s.getFloat("integrity") == 48, "Teleport changed integrity");
            h.assertTrue(!NetPhase.valid(p, 5, false), "Phase cooldown bypassed");
            s.putLong("phaseReady", 0);
            h.assertTrue(
                !NetPhase.valid(p, 4, false) && !NetPhase.valid(p, 100, false),
                "Invalid node accepted");
            var blocked = BlockPos.containing(NetPhase.destination(p, 5));
            p.serverLevel().setBlock(blocked, Blocks.STONE.defaultBlockState(), 3);
            h.assertTrue(!NetPhase.valid(p, 5, false), "Blocked arrival accepted");
            p.serverLevel().setBlock(blocked, Blocks.AIR.defaultBlockState(), 3);
          } finally {
            cleanup(p);
          }
          h.succeed();
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netSerpentSearch")
  public static void spottingPreservesMotionAndSearchesTheLastSeenPosition(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      long now = p.level().getGameTime();
      var before = NetSerpent.pose(s, now);
      NetSerpent.notice(p);
      var after = NetSerpent.pose(s, now);
      h.assertTrue(
          before.eye().distanceTo(after.eye()) < .00001
              && before.forward().dot(after.forward()) > .999,
          "Alert snapped motion");
      double seenY = s.getDouble("snakeSeenY");
      p.setPos(p.getX(), 153, p.getZ());
      NetSerpent.tick(p);
      h.assertTrue(
          s.getDouble("snakeSeenY") == seenY && s.getLong("snakeAlertUntil") == now + 120,
          "Search memory followed an unseen player");
      var predicted = NetRuntime.snapshot(p);
      var server = NetSerpent.pose(s, now + 10);
      var client = NetSerpent.pose(predicted, now + 10);
      h.assertTrue(
          server.eye().distanceTo(client.eye()) < .000001
              && server.forward().dot(client.forward()) > .99999,
          "Client pursuit differs from server");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netPhaseBlocked")
  public static void aBlockedPhaseArrivalRefundsTheUploadAndOldOuterWallsMigrateAway(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      var from = NetPhase.destination(p, 5);
      p.setPos(from.x, from.y, from.z);
      var target = NetEncounter.node(p, 8);
      p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
      h.assertTrue(NetDeck.enqueue(p, 3), "Phase upload rejected");
      var blocked = BlockPos.containing(NetPhase.destination(p, 8));
      p.serverLevel().setBlock(blocked, Blocks.STONE.defaultBlockState(), 3);
      s.getList("netUploads", 10).getCompound(0).putLong("finish", p.level().getGameTime());
      NetDeck.tick(p);
      h.assertTrue(
          p.position().distanceTo(from) < .01
              && s.getFloat("netRam") == 8
              && s.getLong("phaseReady") == 0,
          "Blocked arrival moved/charged the player");
      p.serverLevel().setBlock(blocked, Blocks.AIR.defaultBlockState(), 3);
      var oldWall = new BlockPos(s.getInt("arenaX") + 30, 130, 246);
      p.serverLevel().setBlock(oldWall, Blocks.DEEPSLATE_TILES.defaultBlockState(), 3);
      NetScenery.migrate(p.serverLevel(), new ChunkPos(oldWall));
      h.assertTrue(
          p.level().getBlockState(oldWall).isAir(), "Old cylinder wall survived migration");
      for (int y = 98; y < 164; y++)
        h.assertTrue(VoraxArena.at(30, y, 246).isAir(), "Arena is enclosed by a solid outer wall");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netReplay")
  public static void replayResetsOnlyTheAttemptAndScanningNeverRevealsItsOrder(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.PALINODE);
    try {
      var s = NetRuntime.data(p);
      var order = s.getIntArray("order").clone();
      s.putInt("route", 2);
      tool(p, 0, order[0]);
      h.assertTrue(
          s.getInt("route") == 2 && !s.getString("verified").contains("step"),
          "Scan changed/revealed the sequence");
      tool(p, 1, 6);
      h.assertTrue(
          s.getInt("route") == 0
              && s.getInt("progress") == 0
              && java.util.Arrays.equals(order, s.getIntArray("order"))
              && s.getLong("demoUntil") > p.level().getGameTime(),
          "Replay rerolled/advanced the trial");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netWaveCover")
  public static void corruptionDamagesExposedAvatarsButNearbyCoverBlocksIt(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.PALINODE);
    try {
      var s = NetRuntime.data(p);
      long n = p.level().getGameTime();
      s.putLong("demoUntil", n - 1);
      s.putLong("waveEpoch", n - 86);
      s.putFloat("integrity", 100);
      p.setPos(NetEncounter.origin(p) - 9, 97, 232);
      NetTrials.tick(p);
      h.assertTrue(s.getFloat("integrity") == 100, "Wave ignored cover");
      p.setPos(NetEncounter.origin(p) - 6.5, 97, 232);
      NetTrials.tick(p);
      h.assertTrue(s.getFloat("integrity") == 78, "Exposed avatar escaped wave");
      s.putLong("anchorReady", 0);
      NetTrials.interact(p, 2, 1);
      h.assertTrue(
          NetTrials.waveClock(s, n) == NetTrials.waveClock(s, n + 200),
          "Anchor did not hold the wave");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netDeliveryDrain")
  public static void packetDrainIsQuietAndReturningThePacketStopsItsCost(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      var s = NetRuntime.data(p);
      tool(p, 1, 0);
      s.putFloat("integrity", 100);
      s.putLong("deliveryClock", p.level().getGameTime() - 20);
      s.putLong("hitUntil", 0);
      NetTrials.tick(p);
      h.assertTrue(
          Math.abs(s.getFloat("integrity") - 97) < .001 && s.getLong("hitUntil") == 0,
          "Packet cost wrong/flashing");
      tool(p, 1, 0);
      s.putLong("deliveryClock", p.level().getGameTime() - 20);
      NetTrials.tick(p);
      h.assertTrue(
          Math.abs(s.getFloat("integrity") - 97) < .001 && !s.getBoolean("carrying"),
          "Returned packet still drains");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netGateAnchor")
  public static void closedGateCanBeScannedAndAnchoredWithoutTrappingThePlayer(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      var s = NetRuntime.data(p);
      s.putLong("encounterStart", p.level().getGameTime() - 150);
      NetTrials.openExitGates(p);
      var gate = NetEncounter.node(p, 4);
      p.setPos(gate.x, 97, gate.z - 5);
      p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, gate);
      NetRuntime.command(p, 44);
      h.assertTrue(s.getInt("inspected") == 4, "Closed forcefield hid its own control");
      NetEncounter.interact(p, 2, 4);
      h.assertTrue(
          p.level().getBlockState(BlockPos.containing(gate.x, 98, 236)).isAir()
              && s.getLong("anchorUntil") > p.level().getGameTime(),
          "Anchor failed to open gate");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netProgressiveGates")
  public static void deliveriesAddGateRowsAndCompletedSymbolsStayAtTheExit(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      var s = NetRuntime.data(p);
      for (int round = 0; round < 3; round++) {
        h.assertTrue(NetEncounter.count(p) == 7 + round * 3, "Wrong active gate count");
        s.putLong("encounterStart", p.level().getGameTime() - 150);
        NetTrials.openExitGates(p);
        for (int row = 0; row < 3; row++) {
          int index = 4 + row * 3;
          var at = NetEncounter.node(p, index);
          boolean closed =
              p.level()
                  .getBlockState(BlockPos.containing(at.x, 98, at.z))
                  .is(Blocks.RED_STAINED_GLASS);
          h.assertTrue(closed == (row <= round), "Inactive gate or missing gate row " + row);
          if (row <= round) {
            p.setPos(at.x, 97, at.z - 5);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
            h.assertTrue(NetEncounter.targeted(p) == index, "Closed row hid its control");
          }
        }
        int dest = 1;
        for (int i = 0; i < 3; i++)
          if (s.getIntArray("symbols")[i] == s.getInt("packetSymbol")) dest = i + 1;
        tool(p, 1, 0);
        tool(p, 1, dest);
      }
      h.assertTrue(
          s.getBoolean("done") && NetEncounter.node(p, 1).z == 270.5,
          "Completed symbol moved behind exit");
      for (int gate = 4; gate < 13; gate++) {
        var v = NetEncounter.node(p, gate);
        h.assertTrue(
            p.level().getBlockState(BlockPos.containing(v.x, 98, v.z)).isAir(),
            "Exit gate not open");
      }
      h.assertTrue(NetEncounter.name(1, 7).equals("GATE 2.A"), "Express relay remains");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netPhaseRange")
  public static void phaseTargetsRemainSelectableBeyondTheOldRangeButStopAt34(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      var node = NetEncounter.node(p, 5);
      p.setPos(node.x, node.y - p.getEyeHeight(), node.z - 33);
      p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, node);
      h.assertTrue(
          NetPhase.RANGE == 34 && NetEncounter.targeted(p) == 5 && NetPhase.valid(p, 5, false),
          "34-block range still constrained by scanner/reach");
      h.assertTrue(NetDeck.enqueue(p, 3), "Distant phase node failed queue");
      NetDeck.cancel(p);
      p.setPos(node.x, node.y - p.getEyeHeight(), node.z - 34.1);
      h.assertTrue(
          NetEncounter.targeted(p) != 5 && !NetPhase.valid(p, 5, false),
          "Phase exceeded 34 blocks");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", templateNamespace = "cybernetics2077_net", batch = "netWatchDrain")
  public static void surveillanceDrainsOnlyWhileSeenWithoutDamageFlashesOrTrace(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.VORAX);
    try {
      var s = NetRuntime.data(p);
      long now = p.level().getGameTime();
      var pose = NetEncounter.serpent(p);
      var at = pose.eye().add(pose.forward().scale(4));
      p.setPos(at.x, at.y - p.getEyeHeight(), at.z);
      h.assertTrue(NetEncounter.spotted(p), "Fixture outside cone");
      s.putLong("watchClock", now - 1);
      s.putLong("hitUntil", 0);
      NetEncounter.tick(p);
      h.assertTrue(
          Math.abs(s.getFloat("integrity") - 99.7) < .001
              && s.getLong("hitUntil") == 0
              && s.getBoolean("spotted")
              && !s.contains("alarm"),
          "Surveillance not a quiet steady drain");
      at = pose.eye().subtract(pose.forward().scale(4));
      p.setPos(at.x, at.y - p.getEyeHeight(), at.z);
      s.putLong("watchClock", now - 1);
      NetEncounter.tick(p);
      h.assertTrue(
          !NetEncounter.spotted(p)
              && Math.abs(s.getFloat("integrity") - 99.7) < .001
              && !s.getBoolean("spotted"),
          "Unseen avatar still drains");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netContextTools",
      timeoutTicks = 35)
  public static void contextualUseChoosesTheCorrectToolAndAcknowledgesItsResult(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    var s = NetRuntime.data(p);
    aim(p, 0);
    NetRuntime.command(p, 45);
    h.assertTrue(
        s.getList("netUploads", 10).size() == 1
            && s.getCompound("toolFeedback").getString("status").equals("QUEUED"),
        "Context use failed to queue Link");
    h.runAfterDelay(
        9,
        () -> {
          NetDeck.tick(p);
          h.assertTrue(
              s.getBoolean("carrying")
                  && s.getCompound("toolFeedback").getString("status").equals("COMPLETE"),
              "Successful link has no acknowledgement");
          var v = NetEncounter.node(p, 4);
          p.setPos(v.x, 97, v.z - 5);
          p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v);
          NetRuntime.command(p, 45);
          h.assertTrue(
              s.getList("netUploads", 10).getCompound(0).getInt("kind") == 2,
              "Gate context chose Link rather than Anchor");
        });
    h.runAfterDelay(
        23,
        () -> {
          try {
            NetDeck.tick(p);
            h.assertTrue(
                s.getLong("anchorUntil") > p.level().getGameTime()
                    && s.getCompound("toolFeedback").getString("status").equals("COMPLETE"),
                "Anchor has no success feedback");
            s.putLong("netUploadReady", 0);
            NetDeck.enqueue(p, 1);
            h.assertTrue(
                s.getCompound("toolFeedback").getString("status").equals("REJECTED")
                    && s.getCompound("toolFeedback").getString("message").contains("Anchor"),
                "Wrong tool silently failed");
          } finally {
            cleanup(p);
          }
          h.succeed();
        });
  }

  @GameTest(
      template = "empty",
      templateNamespace = "cybernetics2077_net",
      batch = "netReplayQueue",
      timeoutTicks = 50)
  public static void replayCancelsAndRefundsLaterUploadsWithoutApplyingAnOldAnchor(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.PALINODE);
    var s = NetRuntime.data(p);
    s.putLong("demoUntil", p.level().getGameTime() - 1);
    aim(p, 6);
    h.assertTrue(NetDeck.enqueue(p, 1), "Replay could not queue");
    s.putLong("netUploadReady", 0);
    p.lookAt(
        net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, NetEncounter.node(p, 0));
    h.assertTrue(NetDeck.enqueue(p, 2), "Anchor behind replay could not queue");
    h.runAfterDelay(
        9,
        () -> {
          NetDeck.tick(p);
          h.assertTrue(
              s.getList("netUploads", 10).isEmpty()
                  && s.getFloat("netRam") >= 7
                  && s.getLong("anchorUntil") == 0,
              "Replay retained/charged a stale upload");
        });
    h.runAfterDelay(
        25,
        () -> {
          try {
            NetDeck.tick(p);
            h.assertTrue(
                s.getLong("anchorUntil") == 0 && s.getInt("route") == 0,
                "Old anchor executed after replay");
          } finally {
            cleanup(p);
          }
          h.succeed();
        });
  }
}
