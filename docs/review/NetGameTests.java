package dev.cybernetics2077.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import dev.cybernetics2077.net.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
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
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    inv.setStackInSlot(
        CyberwareCategory.FACE.firstSlot(),
        new ItemStack(Cybernetics2077.OPTICS_TIERS.get(4).get()));
    inv.setStackInSlot(
        CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
        new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.TETRATRONIC, 5)));
    p.getData(dev.cybernetics2077.city.CityContent.ACCOUNT.get()).reputation(50);
    return p;
  }

  static BlockPos terminal(ServerPlayer p) {
    var pos = p.blockPosition().offset(0, 0, 2);
    p.serverLevel().setBlock(pos, NetContent.TERMINAL.get().defaultBlockState(), 3);
    p.serverLevel().setBlock(p.blockPosition().below(), Blocks.STONE.defaultBlockState(), 3);
    return pos;
  }

  static void linked(GameTestHelper h, ServerPlayer p) {
    if (p.level() == h.getLevel() && h.getLevel().getEntity(p.getUUID()) == null)
      h.getLevel().addNewPlayer(p);
    h.assertTrue(
        NetRuntime.enter(p, terminal(p)),
        "Could not enter Net: alive="
            + p.isAlive()
            + " removed="
            + p.isRemoved()
            + " level="
            + p.level().dimension()
            + " pos="
            + p.position());
  }

  static void cleanup(ServerPlayer p) {
    if (NetRuntime.active(p)) NetRuntime.finish(p, "TEST CLEANUP");
    p.discard();
  }

  @GameTest(template = "empty", batch = "netDimension", timeoutTicks = 200)
  public static void dimensionUsesBoundedDeterministicPlatformsWithoutNaturalSpawns(
      GameTestHelper h) {
    var net = h.getLevel().getServer().getLevel(NetContent.NET);
    h.assertTrue(net != null, "Net dimension missing");
    h.assertTrue(
        net.getChunkSource().getGenerator() instanceof NetChunkGenerator, "Wrong generator");
    net.getChunk(0, 0);
    net.getChunk(0, 7);
    h.assertTrue(
        net.getBlockState(new BlockPos(0, 96, 0)).is(Blocks.BLACK_CONCRETE)
            && net.getBlockState(new BlockPos(0, 97, -12)).is(NetContent.TERMINAL.get()),
        "Hub floor/terminal missing");
    h.assertTrue(
        NetChunkGenerator.at(0, 97, 116).is(NetContent.TERMINAL.get())
            && NetChunkGenerator.at(0, 97, 268).is(NetContent.CORE.get()),
        "Gate/archive not deterministic");
    h.assertTrue(
        NetChunkGenerator.at(500, 96, 500).isAir() && NetChunkGenerator.at(0, 93, 0).isAir(),
        "Unbounded floor generated");
    for (int i = 0; i < 3; i++)
      h.assertTrue(
          NetChunkGenerator.at(NetRules.RELAY_X[i], 97, NetRules.RELAY_Z[i])
              .is(NetContent.RELAY.get()),
          "Relay missing");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netProjection", timeoutTicks = 200)
  public static void linkLeavesOneOwnedBodyKeepsInventoryAndReturnsToOrigin(GameTestHelper h) {
    var p = player(h);
    var origin = p.position();
    var item = new ItemStack(Items.DIAMOND, 5);
    p.getInventory().setItem(0, item);
    linked(h, p);
    try {
      var s = p.getData(NetContent.SESSION.get()).data;
      var source = h.getLevel();
      var body = source.getEntity(s.getUUID("body"));
      h.assertTrue(
          body instanceof NetBody b && b.owner().equals(p.getUUID()), "Physical anchor missing");
      h.assertTrue(
          NetRuntime.inNet(p) && p.getInventory().getItem(0) == item, "Inventory copied/lost");
      h.assertTrue(!NetRuntime.enter(p, new BlockPos(0, 97, -12)), "Nested projection accepted");
      NetRuntime.finish(p, "TEST RETURN");
      h.assertTrue(
          p.level() == source
              && p.position().distanceToSqr(origin) < .01
              && !p.getData(NetContent.SESSION.get()).active()
              && body.isRemoved()
              && p.getInventory().getItem(0).getCount() == 5,
          "Origin/body/inventory not restored");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netPrerequisites", timeoutTicks = 200)
  public static void forgedEntryAndBreachRequestsCannotBypassEquipmentDistanceCredOrRelays(
      GameTestHelper h) {
    var p = player(h);
    var pos = terminal(p);
    try {
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(CyberwareCategory.FACE.firstSlot(), ItemStack.EMPTY);
      h.assertTrue(!NetRuntime.enter(p, pos), "No optics accepted");
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(
              CyberwareCategory.FACE.firstSlot(), new ItemStack(Cybernetics2077.OPTICS.get()));
      h.assertTrue(!NetRuntime.enter(p, pos.offset(100, 0, 0)), "Remote entry accepted");
      h.getLevel().addNewPlayer(p);
      h.assertTrue(NetRuntime.enter(p, pos), "Valid entry rejected");
      var s = p.getData(NetContent.SESSION.get()).data;
      NetRuntime.command(p, 3);
      h.assertTrue(s.getLong("breachEnd") == 0, "Remote gate request accepted");
      p.setPos(.5, 97, 114.5);
      NetRuntime.command(p, 3);
      h.assertTrue(s.getLong("breachEnd") == 0, "Missing relays accepted");
      s.putInt("relays", 7);
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(
              CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
              new ItemStack(Cybernetics2077.CYBERDECK.get()));
      NetRuntime.command(p, 3);
      h.assertTrue(s.getLong("breachEnd") == 0, "T1 breach accepted");
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(
              CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
              new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.TETRATRONIC, 5)));
      NetRuntime.command(p, 3);
      h.assertTrue(s.getLong("breachEnd") > p.level().getGameTime(), "Qualified breach rejected");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netRelays", timeoutTicks = 200)
  public static void relaysDebounceAndBreachDoesNotExtendOnDuplicateRequest(GameTestHelper h) {
    var p = player(h);
    linked(h, p);
    try {
      var s = p.getData(NetContent.SESSION.get()).data;
      for (int i = 0; i < 3; i++) {
        var at = new BlockPos(NetRules.RELAY_X[i], 97, NetRules.RELAY_Z[i]);
        p.setPos(at.getX() + .5, 97, at.getZ() - 1);
        NetRuntime.node(p, at);
        NetRuntime.node(p, at);
      }
      h.assertTrue(s.getInt("relays") == 7, "Repeated relays corrupted mask");
      p.setPos(.5, 97, 114.5);
      NetRuntime.command(p, 3);
      long end = s.getLong("breachEnd");
      NetRuntime.command(p, 3);
      h.assertTrue(
          s.getLong("breachEnd") == end && s.getInt("trace") == 1, "Breach duplicated or extended");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netBodyDamage", timeoutTicks = 200)
  public static void physicalDamageExtractsAndAppliesNormalDamageExactlyOnce(GameTestHelper h) {
    var p = player(h);
    linked(h, p);
    try {
      var s = p.getData(NetContent.SESSION.get()).data;
      var b = (NetBody) h.getLevel().getEntity(s.getUUID("body"));
      float hp = p.getHealth();
      h.assertTrue(
          b.hurt(h.getLevel().damageSources().generic(), 5), "Body damage did not forward");
      h.assertTrue(
          !NetRuntime.inNet(p)
              && !NetRuntime.active(p)
              && b.isRemoved()
              && Math.abs(p.getHealth() - (hp - 5)) < .01,
          "Damage doubled, lost, or did not eject");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netPersistence", timeoutTicks = 200)
  public static void recoveryCheckpointSurvivesAttachmentRoundTripAndReturnsSafely(
      GameTestHelper h) {
    var p = player(h);
    var at = p.position();
    linked(h, p);
    try {
      var saved = p.getData(NetContent.SESSION.get()).serializeNBT(p.registryAccess());
      var restored = new NetSession();
      restored.deserializeNBT(p.registryAccess(), saved);
      p.setData(NetContent.SESSION.get(), restored);
      NetRuntime.finish(p, "RECOVERY");
      h.assertTrue(
          !restored.active() && p.position().distanceToSqr(at) < .01, "Serialized origin lost");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netAvatarFatal", timeoutTicks = 200)
  public static void avatarFatalDamagePreservesLifeInventoryAndPhysicalWorld(GameTestHelper h) {
    var p = player(h);
    p.getInventory().setItem(0, new ItemStack(Items.EMERALD, 11));
    linked(h, p);
    try {
      p.setHealth(1);
      p.invulnerableTime = 0;
      p.hurt(p.damageSources().generic(), 1000);
      h.assertTrue(
          p.isAlive()
              && p.getHealth() > 0
              && !NetRuntime.inNet(p)
              && p.getInventory().getItem(0).getCount() == 11
              && !NetRuntime.active(p),
          "Avatar defeat caused actual death or lost gear");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netReward", timeoutTicks = 200)
  public static void negotiationAndCombatCannotDuplicateFirstClearReward(GameTestHelper h) {
    var p = player(h);
    linked(h, p);
    try {
      var s = p.getData(NetContent.SESSION.get()).data;
      p.setPos(.5, 97, 266.5);
      long before = p.getData(dev.cybernetics2077.city.CityContent.ACCOUNT.get()).eddies();
      NetRuntime.command(p, 4);
      h.assertTrue(!s.getBoolean("recovered"), "Missing echoes awarded archive");
      s.putInt("echoes", 7);
      NetRuntime.command(p, 4);
      NetRuntime.command(p, 4);
      NetRuntime.command(p, 5);
      h.assertTrue(
          p.getInventory().countItem(NetContent.AI_FRAGMENT.get()) == 1
              && p.getData(dev.cybernetics2077.city.CityContent.ACCOUNT.get()).eddies()
                  == before + 6000,
          "Reward duplicated/missing");
      NetRuntime.finish(p, "REPEAT");
      linked(h, p);
      NetRuntime.reward(p);
      h.assertTrue(
          p.getInventory().countItem(NetContent.AI_FRAGMENT.get()) == 1, "Reconnect farmed cipher");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netCipher", timeoutTicks = 200)
  public static void cipherIsPermanentSingleUseAndPersistsFutureAuthentication(GameTestHelper h) {
    var p = player(h);
    try {
      p.setItemInHand(
          net.minecraft.world.InteractionHand.MAIN_HAND,
          new ItemStack(NetContent.AI_FRAGMENT.get()));
      NetContent.AI_FRAGMENT.get().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
      h.assertTrue(
          p.getData(NetContent.SESSION.get()).data.getBoolean("integrated")
              && p.getMainHandItem().isEmpty(),
          "Cipher not integrated/consumed");
      linked(h, p);
      h.assertTrue(
          p.getData(NetContent.SESSION.get()).relays() == 7,
          "Integrated cipher did not preserve future authentication");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netCrossingPermission", timeoutTicks = 200)
  public static void crossingRejectsExpiredOffCenterAndUnfinishedHandshakes(GameTestHelper h) {
    var p = player(h);
    linked(h, p);
    try {
      var s = p.getData(NetContent.SESSION.get()).data;
      long now = p.level().getGameTime();
      p.setPos(.5, 97, 125.9);
      h.assertTrue(!NetRuntime.startCrossing(p), "Crossed without permission");
      s.putLong("window", now);
      h.assertTrue(!NetRuntime.startCrossing(p), "Expired window accepted");
      s.putLong("window", now + 600);
      s.putLong("breachEnd", now + 1);
      h.assertTrue(!NetRuntime.startCrossing(p), "Unfinished handshake accepted");
      s.putLong("breachEnd", 0);
      p.setPos(8, 97, 125.9);
      h.assertTrue(!NetRuntime.startCrossing(p), "Off-center crossing accepted");
      p.setPos(.5, 97, 127);
      NetRuntime.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
      h.assertTrue(
          s.getLong("crossEnd") == 0 && p.getZ() < 128,
          "Walking bypassed the explicit touch interaction");
      p.setPos(.5, 97, 125.9);
      h.assertTrue(
          NetRuntime.startCrossing(p) && NetRuntime.breaching(p),
          "Valid contact did not lock movement");
      long end = s.getLong("crossEnd");
      NetRuntime.startCrossing(p);
      h.assertTrue(s.getLong("crossEnd") == end, "Duplicate contact extended animation");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netSentinel", timeoutTicks = 200)
  public static void repeatedBreachesSpawnOneSentinelWhichCannotUnlockArchive(GameTestHelper h) {
    var p = player(h);
    linked(h, p);
    var level = p.serverLevel();
    level.setChunkForced(0, 6, true);
    h.runAfterDelay(
        10,
        () -> {
          var s = p.getData(NetContent.SESSION.get()).data;
          s.putInt("relays", 7);
          p.setPos(.5, 97, 114.5);
          for (int i = 0; i < 3; i++) {
            s.putLong("breachEnd", 0);
            NetRuntime.command(p, 3);
          }
          h.succeedWhen(
              () -> {
                var sentinel = NetRuntime.sentinel(p);
                h.assertTrue(
                    sentinel != null && sentinel.guardian() && sentinel.owner().equals(p.getUUID()),
                    "No owned sentinel after repeated breaches");
                try {
                  s.putLong("breachEnd", 0);
                  NetRuntime.command(p, 3);
                  h.assertTrue(NetRuntime.sentinel(p) == sentinel, "Sentinel duplicated");
                  NetRuntime.defeated(p, sentinel);
                  h.assertTrue(!s.getBoolean("defeated"), "Sentinel unlocked PALINODE archive");
                  NetRuntime.finish(p, "SENTINEL CLEANUP");
                  h.assertTrue(sentinel.isRemoved(), "Sentinel survived disconnect");
                } finally {
                  cleanup(p);
                  level.setChunkForced(0, 6, false);
                }
              });
        });
  }

  @GameTest(template = "empty", batch = "netExposure", timeoutTicks = 200)
  public static void exposureJamsCyberwareAndOverloadExtractsWithoutInventoryLoss(
      GameTestHelper h) {
    var p = player(h);
    linked(h, p);
    try {
      var s = p.getData(NetContent.SESSION.get()).data;
      p.setPos(.5, 97, 190);
      s.putBoolean("beyond", true);
      s.putFloat("corruption", 75);
      h.assertTrue(
          NetRuntime.jammed(p) && ExpansionRuntime.jammed(p),
          "Exposure did not reach shared cyberware jam gate");
      s.putFloat("corruption", 99.999f);
      p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
      float hp = p.getHealth();
      NetRuntime.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
      h.assertTrue(
          !NetRuntime.active(p)
              && !NetRuntime.inNet(p)
              && Math.abs(p.getHealth() - hp * .35f) < .01
              && p.getInventory().countItem(Items.DIAMOND) == 3
              && !NetRuntime.jammed(p),
          "Overload did not cleanly extract or jam persisted");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netEvade", timeoutTicks = 200)
  public static void palinodeCapturesAimThenDamagesOnlyInsideTheTelegraphedPattern(
      GameTestHelper h) {
    var p = player(h);
    linked(h, p);
    try {
      p.setPos(0, 97, 240);
      var ai = NetContent.ROGUE.get().create(p.serverLevel());
      ai.owner(p.getUUID());
      ai.moveTo(0, 100, 244, 0, 0);
      ai.hostile(true);
      p.serverLevel().addFreshEntity(ai);
      p.getData(NetContent.SESSION.get()).data.putUUID("rogue", ai.getUUID());
      float hp = p.getHealth();
      ai.tick();
      p.setPos(10, 97, 250);
      for (int i = 0; i < 39; i++) ai.tick();
      h.assertTrue(p.getHealth() == hp, "Captured aim followed an evading target");
      ai.hostile(true);
      p.invulnerableTime = 0;
      for (int i = 0; i < 40; i++) ai.tick();
      h.assertTrue(
          p.getHealth() < hp && p.getData(NetContent.SESSION.get()).corruption() >= 7,
          "Standing in warned lane did not take damage/exposure");
    } finally {
      cleanup(p);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "netObstructedOrigin", timeoutTicks = 200)
  public static void blockedOriginReturnsNearbyWithoutEditingTheObstruction(GameTestHelper h) {
    var p = player(h);
    var origin = p.blockPosition();
    linked(h, p);
    try {
      h.getLevel().setBlock(origin, Blocks.STONE.defaultBlockState(), 3);
      h.getLevel().setBlock(origin.above(), Blocks.STONE.defaultBlockState(), 3);
      NetRuntime.finish(p, "OBSTRUCTED RETURN");
      h.assertTrue(
          p.serverLevel() == h.getLevel()
              && h.getLevel().noCollision(p)
              && p.position().distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(origin))
                  < 64
              && h.getLevel().getBlockState(origin).is(Blocks.STONE),
          "Return suffocated, relocated excessively, or erased obstruction: "
              + p.position()
              + " source="
              + origin
              + " collision="
              + h.getLevel().noCollision(p));
    } finally {
      cleanup(p);
    }
    h.succeed();
  }
}
