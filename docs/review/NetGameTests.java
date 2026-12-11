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
    NetEncounter.interact(p, tool, node);
  }

  @GameTest(template = "empty", batch = "netDimension")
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
          NetChunkGenerator.at(x, NetArena.floor(NetArena.kind(x), 0, 275) + 1, 275)
              .is(NetContent.TERMINAL.get()),
          "Private exit absent");
      h.assertTrue(NetChunkGenerator.at(x + 60, 96, 240).isAir(), "Arena floor unbounded");
    }
    h.assertTrue(NetChunkGenerator.at(500, 96, 500).isAir(), "Unbounded terrain");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netProjection")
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

  @GameTest(template = "empty", batch = "netStats")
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

  @GameTest(template = "empty", batch = "netPrerequisites")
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

  @GameTest(template = "empty", batch = "netBodyDamage")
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

  @GameTest(template = "empty", batch = "netPersistence")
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

  @GameTest(template = "empty", batch = "netAvatarFatal")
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

  @GameTest(template = "empty", batch = "netCrossingPermission")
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

  @GameTest(template = "empty", batch = "netIsolation")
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

  @GameTest(template = "empty", batch = "netPalinode")
  public static void palinodeRequiresAnchoredOrderedReconstructionAndRewardsOnlyOnReturn(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.PALINODE);
    try {
      var s = NetRuntime.data(p);
      for (int round = 0; round < 3; round++) {
        s.putLong("demoUntil", p.level().getGameTime() - 1);
        var order = s.getIntArray("order");
        tool(p, 1, order[1]);
        h.assertTrue(s.getInt("progress") == round, "Unanchored route accepted");
        tool(p, 0, order[0]);
        h.assertTrue(s.getString("verified").contains("SOURCE"), "Inspection missing");
        s.putLong("anchorReady", 0);
        tool(p, 2, order[0]);
        for (int i = 1; i < order.length; i++) tool(p, 1, order[i]);
        h.assertTrue(s.getInt("progress") == round + 1, "Valid route rejected");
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

  @GameTest(template = "empty", batch = "netMercator")
  public static void mercatorTruthDiffersFromClaimsAndRevisedTransactionsRequireAnchoredLedger(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      var s = NetRuntime.data(p);
      for (int round = 0; round < 3; round++) {
        int good = s.getInt("goodNode");
        tool(p, 1, 0);
        tool(p, 1, good);
        h.assertTrue(s.getInt("progress") == round, "Unread terms accepted");
        tool(p, 0, 4);
        tool(p, 0, good);
        h.assertTrue(s.getString("verified").contains("YOU"), "Signed recipient hidden");
        tool(p, 1, 0);
        tool(p, 1, good);
        h.assertTrue(s.getInt("progress") == round, "Live unanchored terms accepted");
        s.putLong("anchorReady", 0);
        tool(p, 2, 4);
        tool(p, 1, 0);
        tool(p, 1, good);
        h.assertTrue(s.getInt("progress") == round + 1, "Signed transaction rejected");
      }
      h.assertTrue(s.getBoolean("done") && s.getInt("pendingComponents") == 2, "Wrong reward");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netVorax")
  public static void voraxRequiresInspectedUnseenSealsAtDifferentHeightsAndCacheExtraction(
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

  @GameTest(template = "empty", batch = "netToolRange")
  public static void toolsRejectRemoteAndInvalidNodesAndWrongMercatorTransferDamagesIntegrity(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      var s = NetRuntime.data(p);
      p.setPos(s.getInt("arenaX"), 97, 200);
      NetEncounter.interact(p, 0, 3);
      h.assertTrue(s.getString("verified").isEmpty(), "Remote tool accepted");
      int wrong = s.getInt("goodNode") % 3 + 1;
      tool(p, 0, 4);
      tool(p, 0, wrong);
      s.putLong("anchorReady", 0);
      tool(p, 2, 4);
      tool(p, 1, 0);
      tool(p, 1, wrong);
      h.assertTrue(
          s.getFloat("integrity") == 78 && s.getInt("progress") == 0,
          "Siphon consequences missing");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netObstructedOrigin")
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

  @GameTest(template = "empty", batch = "netChairBreak")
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

  @GameTest(template = "empty", batch = "netFreshEncounter")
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

  @GameTest(template = "empty", batch = "netVirtualDeck", timeoutTicks = 100)
  public static void virtualDeckUploadsInspectAndAnchorWithoutEnablingPhysicalEquipment(
      GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.PALINODE);
    var s = NetRuntime.data(p);
    int source = s.getIntArray("order")[0];
    aim(p, source);
    h.assertTrue(NetDeck.enqueue(p, 0), "Inspect could not queue");
    h.assertTrue(s.getInt("inspected") == -1, "Upload executed before its duration");
    h.runAfterDelay(
        7,
        () -> {
          NetDeck.tick(p);
          h.assertTrue(
              s.getInt("inspected") == source && !s.getString("verified").isEmpty(),
              "Inspect upload did not resolve");
          s.putLong("netUploadReady", 0);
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
                          && NetDeck.snapshot(p).getList("programs", 10).size() == 3,
                      "Virtual deck enabled physical items");
                } finally {
                  cleanup(p);
                }
                h.succeed();
              });
        });
  }

  @GameTest(template = "empty", batch = "netVirtualQueue")
  public static void virtualDeckEnforcesRangeRamDebounceAndThreeQueuedUploads(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      var s = NetRuntime.data(p);
      h.assertTrue(!NetDeck.enqueue(p, 99), "Invalid program accepted");
      aim(p, 0);
      s.putFloat("netRam", 0);
      h.assertTrue(!NetDeck.enqueue(p, 1) && NetDeck.enqueue(p, 0), "RAM gate/free Inspect wrong");
      h.assertTrue(!NetDeck.enqueue(p, 1), "Upload debounce bypassed");
      for (int i = 1; i < 3; i++) {
        s.putLong("netUploadReady", 0);
        aim(p, i);
        h.assertTrue(NetDeck.enqueue(p, 0), "Queue slot rejected");
      }
      s.putLong("netUploadReady", 0);
      aim(p, 3);
      h.assertTrue(
          !NetDeck.enqueue(p, 0) && s.getList("netUploads", 10).size() == 3, "Queue cap bypassed");
      s.remove("netUploads");
      p.setPos(s.getInt("arenaX") + 70, 97, 240);
      h.assertTrue(!NetDeck.enqueue(p, 0), "Remote upload accepted");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netVirtualInterrupt", timeoutTicks = 60)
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

  @GameTest(template = "empty", batch = "netScenery")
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

  @GameTest(template = "empty", batch = "netVirtualCover")
  public static void virtualUploadsCannotSelectAProcessThroughSolidCover(GameTestHelper h) {
    var p = player(h);
    encounter(h, p, ForbiddenKind.MERCATOR);
    try {
      aim(p, 0);
      var node = NetEncounter.node(p, 0);
      var cover = BlockPos.containing(node.x, 98, node.z - 2);
      p.serverLevel().setBlock(cover, Blocks.STONE.defaultBlockState(), 3);
      h.assertTrue(
          !NetDeck.enqueue(p, 0) && NetRuntime.data(p).getList("netUploads", 10).isEmpty(),
          "Upload passed through solid cover");
      p.serverLevel().setBlock(cover, Blocks.AIR.defaultBlockState(), 3);
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netPillarMigration")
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

  @GameTest(template = "empty", batch = "netContactTransfer")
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

  @GameTest(template = "empty", batch = "netSurveillanceCover")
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
      // The raised bridge is a real ceiling over a traversable lower route.
      int x = s.getInt("arenaX");
      h.assertTrue(
          p.level().getBlockState(new BlockPos(x, 107, 250)).is(Blocks.POLISHED_DEEPSLATE)
              && p.level().getBlockState(new BlockPos(x, 103, 250)).isAir(),
          "Underpass is filled or has no overhead deck");
      h.assertTrue(
          p.level()
              .noCollision(
                  p, new net.minecraft.world.phys.AABB(x - .3, 101, 249.7, x + .3, 102.8, 250.3)),
          "Lower bridge passage blocks a player");
      h.assertTrue(
          !NetEncounter.visible(
              p.level(),
              new net.minecraft.world.phys.Vec3(x, 112, 250),
              new net.minecraft.world.phys.Vec3(x, 102.6, 250),
              p),
          "Upper deck does not occlude vertical sight");
      var clips = new java.util.LinkedHashSet<String>();
      for (int clock = 0; clock < 1400; clock += 4) {
        var at = NetSerpent.pose(clock).eye();
        for (double dx : new double[] {-.7, 0, .7})
          for (double dy : new double[] {-.6, 0, .6})
            for (double dz : new double[] {-.7, 0, .7}) {
              var cell = BlockPos.containing(x + at.x + dx, at.y + dy, at.z + dz);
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

  @GameTest(template = "empty", batch = "netSnakeHold")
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

  @GameTest(template = "empty", batch = "netSnakeInterrupt")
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

  @GameTest(template = "empty", batch = "netFullReward")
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

  @GameTest(template = "empty", batch = "netCacheUpload", timeoutTicks = 100)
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

  @GameTest(template = "empty", batch = "netHeldRecovery", timeoutTicks = 80)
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
}
