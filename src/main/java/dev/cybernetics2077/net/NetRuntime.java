package dev.cybernetics2077.net;

import dev.cybernetics2077.*;
import dev.cybernetics2077.city.CityContent;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.CyberdeckItem;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-owned projection, recovery checkpoint, breach, and encounter state. */
@EventBusSubscriber(modid = Cybernetics2077.ID)
public final class NetRuntime {
  private static final TicketType<UUID> ANCHOR =
      TicketType.create("cybernetics2077_neural_anchor", Comparator.comparing(UUID::toString), 200);
  public static java.util.function.Predicate<LivingEntity> clientFrozen = e -> false;

  public static boolean breaching(LivingEntity e) {
    return e.level().isClientSide
        ? clientFrozen.test(e)
        : e instanceof ServerPlayer p
            && inNet(p)
            && active(p)
            && (p.getData(NetContent.SESSION.get()).data.getLong("breachEnd")
                    > p.level().getGameTime()
                || p.getData(NetContent.SESSION.get()).data.getLong("crossEnd")
                    > p.level().getGameTime());
  }

  public static java.util.function.Predicate<LivingEntity> clientJammed = e -> false;

  public static ServerPlayer player(ServerLevel level, UUID id) {
    var p = level.getServer().getPlayerList().getPlayer(id);
    if (p != null) return p;
    for (var l : level.getServer().getAllLevels())
      if (l.getEntity(id) instanceof ServerPlayer found && !found.isRemoved()) return found;
    return null;
  }

  public static boolean inNet(Entity p) {
    return p.level().dimension() == NetContent.NET;
  }

  public static boolean active(ServerPlayer p) {
    return p.getData(NetContent.SESSION.get()).active();
  }

  public static boolean jammed(LivingEntity e) {
    return e.level().isClientSide
        ? clientJammed.test(e)
        : e instanceof ServerPlayer p
            && active(p)
            && p.getData(NetContent.SESSION.get()).corruption() >= 70;
  }

  public static int deckTier(ServerPlayer p) {
    var stack = CyberwareRuntime.deck(p);
    return stack.getItem() instanceof CyberdeckItem d ? d.tier().level : 0;
  }

  public static int cred(ServerPlayer p) {
    return p.getData(CityContent.ACCOUNT.get()).streetCred();
  }

  public static CompoundTag snapshot(ServerPlayer p) {
    var n = p.getData(NetContent.SESSION.get());
    var s = n.data;
    var t = new CompoundTag();
    t.putBoolean("active", n.active());
    t.putInt("deckTier", deckTier(p));
    t.putInt("cred", cred(p));
    t.putInt("relays", s.getInt("relays"));
    t.putFloat("corruption", n.corruption());
    t.putInt("echoes", s.getInt("echoes"));
    t.putBoolean("recovered", n.archiveRecovered());
    t.putBoolean("rewarded", s.getBoolean("rewarded"));
    t.putLong("time", p.level().getGameTime());
    t.putLong("breachStart", s.getLong("breachStart"));
    t.putLong("breachEnd", s.getLong("breachEnd"));
    t.putLong("window", s.getLong("window"));
    t.putLong("crossStart", s.getLong("crossStart"));
    t.putLong("crossEnd", s.getLong("crossEnd"));
    t.putInt("trace", s.getInt("trace"));
    t.putString("screen", s.getString("screen"));
    t.putBoolean("defeated", s.getBoolean("defeated"));
    t.putBoolean("beyond", inNet(p) && p.getZ() > NetRules.WALL);
    t.putBoolean("combat", rogue(p) != null && rogue(p).hostile());
    return t;
  }

  public static void message(ServerPlayer p, String value) {
    p.displayClientMessage(Component.literal(value), true);
  }

  public static boolean enter(ServerPlayer p, BlockPos terminal) {
    if (active(p)
        || inNet(p)
        || !p.isAlive()
        || p.isSpectator()
        || p.isPassenger()
        || p.isSleeping()
        || deckTier(p) < 1
        || !dev.cybernetics2077.scanner.ScannerNetwork.installed(p)
        || UltimateHacks.incapacitated(p)) return false;
    if (p.distanceToSqr(Vec3.atCenterOf(terminal)) > 36
        || !p.level().getBlockState(terminal).is(NetContent.TERMINAL.get())) return false;
    var netLevel = p.server.getLevel(NetContent.NET);
    if (netLevel == null) {
      message(p, "The Net dimension is unavailable.");
      return false;
    }
    var s = p.getData(NetContent.SESSION.get()).data;
    s.putString("origin", p.level().dimension().location().toString());
    s.putDouble("x", p.getX());
    s.putDouble("y", p.getY());
    s.putDouble("z", p.getZ());
    s.putFloat("yaw", p.getYRot());
    s.putFloat("pitch", p.getXRot());
    s.putBoolean("active", true);
    s.putBoolean("beyond", false);
    s.putInt("relays", s.getBoolean("integrated") ? 7 : 0);
    s.putInt("echoes", 0);
    s.putFloat("corruption", 0);
    s.putLong("breachStart", 0);
    s.putLong("breachEnd", 0);
    s.putLong("window", 0);
    s.putLong("crossStart", 0);
    s.putLong("crossEnd", 0);
    s.putInt("trace", 0);
    s.putBoolean("recovered", false);
    s.putBoolean("defeated", false);
    s.putBoolean("sentinelSpawned", false);
    s.putLong("connected", netLevel.getGameTime());
    var body = NetContent.BODY.get().create(p.serverLevel());
    body.owner(p.getUUID());
    body.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
    body.setCustomName(Component.literal(p.getGameProfile().getName() + " // LINKED"));
    body.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
        .setBaseValue(p.getMaxHealth());
    body.setHealth(p.getHealth());
    if (!p.serverLevel().addFreshEntity(body)) {
      s.putBoolean("active", false);
      return false;
    }
    for (var mob :
        p.serverLevel()
            .getEntitiesOfClass(
                net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(32)))
      if (mob.getTarget() == p) mob.setTarget(body);
    s.putUUID("body", body.getUUID());
    p.serverLevel()
        .getChunkSource()
        .addRegionTicket(ANCHOR, new ChunkPos(body.blockPosition()), 2, p.getUUID());
    p.closeContainer();
    p.teleportTo(netLevel, 0.5, 97, -5.5, Set.of(), 0, 0);
    p.setDeltaMovement(Vec3.ZERO);
    p.fallDistance = 0;
    NetNetwork.send(p);
    message(p, "NEURAL LINK ESTABLISHED  //  Neural Uplink: emergency extraction");
    return true;
  }

  public static void finish(ServerPlayer p, String reason) {
    var s = p.getData(NetContent.SESSION.get()).data;
    if (!s.getBoolean("active")) return;
    s.putBoolean("active", false);
    ServerLevel level =
        p.server.getLevel(
            ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION,
                ResourceLocation.tryParse(s.getString("origin")) == null
                    ? Level.OVERWORLD.location()
                    : ResourceLocation.parse(s.getString("origin"))));
    if (level == null) level = p.server.overworld();
    if (s.hasUUID("body")) {
      var b = level.getEntity(s.getUUID("body"));
      if (b != null) b.discard();
    }
    level
        .getChunkSource()
        .removeRegionTicket(
            ANCHOR,
            new ChunkPos(BlockPos.containing(s.getDouble("x"), s.getDouble("y"), s.getDouble("z"))),
            2,
            p.getUUID());
    var ai = rogue(p);
    if (ai != null) ai.discard();
    var sentinel = sentinel(p);
    if (sentinel != null) sentinel.discard();
    Vec3 destination = new Vec3(s.getDouble("x"), s.getDouble("y"), s.getDouble("z"));
    if (!Double.isFinite(destination.x)
        || !Double.isFinite(destination.y)
        || !Double.isFinite(destination.z)) {
      level = p.server.overworld();
      destination = Vec3.atBottomCenterOf(level.getSharedSpawnPos().above());
    }
    level.getChunk(BlockPos.containing(destination));
    if (!level.noCollision(p, p.getBoundingBox().move(destination.subtract(p.position())))) {
      boolean found = false;
      var base = BlockPos.containing(destination);
      for (int dy = 0; dy <= 5 && !found; dy++)
        for (int dx = -3; dx <= 3 && !found; dx++)
          for (int dz = -3; dz <= 3 && !found; dz++) {
            var trial = base.offset(dx, dy, dz);
            var v = Vec3.atBottomCenterOf(trial);
            if (!level
                    .getBlockState(trial.below())
                    .getCollisionShape(level, trial.below())
                    .isEmpty()
                && level.noCollision(p, p.getBoundingBox().move(v.subtract(p.position())))) {
              destination = v;
              found = true;
            }
          }
      if (!found) {
        level = p.server.overworld();
        destination = Vec3.atBottomCenterOf(level.getSharedSpawnPos().above());
      }
    }
    p.teleportTo(
        level,
        destination.x,
        destination.y,
        destination.z,
        Set.of(),
        s.getFloat("yaw"),
        s.getFloat("pitch"));
    p.setDeltaMovement(Vec3.ZERO);
    p.fallDistance = 0;
    s.remove("body");
    s.remove("rogue");
    s.remove("sentinel");
    NetNetwork.send(p);
    message(p, reason);
  }

  public static RogueAI rogue(ServerPlayer p) {
    var s = p.getData(NetContent.SESSION.get()).data;
    var l = p.server.getLevel(NetContent.NET);
    return l != null && s.hasUUID("rogue") && l.getEntity(s.getUUID("rogue")) instanceof RogueAI ai
        ? ai
        : null;
  }

  public static RogueAI sentinel(ServerPlayer p) {
    var s = p.getData(NetContent.SESSION.get()).data;
    var l = p.server.getLevel(NetContent.NET);
    return l != null
            && s.hasUUID("sentinel")
            && l.getEntity(s.getUUID("sentinel")) instanceof RogueAI ai
        ? ai
        : null;
  }

  private static void attention(ServerPlayer p) {
    var s = p.getData(NetContent.SESSION.get()).data;
    if (s.getInt("trace") < 3 || s.getBoolean("sentinelSpawned")) return;
    var ai = NetContent.ROGUE.get().create(p.serverLevel());
    ai.owner(p.getUUID());
    ai.guardian(true);
    ai.moveTo(0, 100, 110, 0, 0);
    if (p.serverLevel().addFreshEntity(ai)) {
      s.putUUID("sentinel", ai.getUUID());
      s.putBoolean("sentinelSpawned", true);
      message(p, "BLACKWALL // DEFENSIVE CONSTRUCT DISPATCHED");
    }
  }

  public static void node(ServerPlayer p, BlockPos pos) {
    if (!inNet(p) || !active(p) || p.distanceToSqr(Vec3.atCenterOf(pos)) > 36) return;
    var s = p.getData(NetContent.SESSION.get()).data;
    if (pos.getX() == 0 && pos.getZ() == -12) {
      finish(p, "NEURAL LINK CLOSED");
      return;
    }
    for (int i = 0; i < 3; i++)
      if (pos.getX() == NetRules.RELAY_X[i] && pos.getZ() == NetRules.RELAY_Z[i]) {
        s.putInt("relays", NetRules.encodedRelays(s.getInt("relays"), i));
        message(p, "AUTHENTICATION ECHO " + Integer.bitCount(s.getInt("relays")) + " / 3");
        NetNetwork.send(p);
        return;
      }
    if (pos.getX() == 0 && pos.getZ() == 116) {
      s.putString("screen", "breach");
      open(p);
      return;
    }
    if (pos.getX() == 0 && pos.getZ() == 186) {
      finish(p, "EMERGENCY ROUTE EXTRACTED");
      return;
    }
    if (pos.getX() == 0 && pos.getZ() == 268) {
      s.putString("screen", "archive");
      open(p);
      return;
    }
    for (int i = 0; i < 3; i++)
      if (Math.abs(p.getX() - echoX(i)) < 6 && Math.abs(p.getZ() - echoZ(i)) < 6) {
        collectEcho(p, i);
        return;
      }
  }

  public static int echoX(int i) {
    return i == 0 ? -32 : i == 1 ? 32 : 0;
  }

  public static int echoZ(int i) {
    return i == 2 ? 212 : 240;
  }

  public static void collectEcho(ServerPlayer p, int i) {
    var s = p.getData(NetContent.SESSION.get()).data;
    if ((s.getInt("echoes") & (1 << i)) != 0) {
      message(p, "ECHO ALREADY RETRIEVED");
      return;
    }
    s.putInt("echoes", s.getInt("echoes") | (1 << i));
    message(p, "PALINODE ECHO " + Integer.bitCount(s.getInt("echoes")) + " / 3");
    NetNetwork.send(p);
  }

  private static void open(ServerPlayer p) {
    var t = snapshot(p);
    t.putBoolean("open", true);
    PacketDistributor.sendToPlayer(p, new NetNetwork.View(t));
  }

  public static void command(ServerPlayer p, int action) {
    if (action == 1) {
      var s = p.getData(NetContent.SESSION.get()).data;
      if (!p.level().dimension().location().toString().equals(s.getString("terminalDim"))
          || !enter(p, BlockPos.of(s.getLong("terminal"))))
        message(p, "Requires installed optics, a cyberdeck, and a nearby neural terminal.");
      return;
    }
    if (!active(p) || !inNet(p)) return;
    var s = p.getData(NetContent.SESSION.get()).data;
    if (action == 2) {
      finish(p, "EMERGENCY DISCONNECT");
      return;
    }
    if (action == 0) {
      s.putString("screen", p.getZ() > 128 ? "uplink" : "hub");
      open(p);
      return;
    }
    if (action == 20) {
      startCrossing(p);
      return;
    }
    if (action == 3) {
      if (p.distanceToSqr(0.5, 97, 116.5) > 36
          || deckTier(p) < 4
          || cred(p) < 30
          || !NetRules.authenticated(s.getInt("relays"))
          || s.getLong("breachEnd") > p.level().getGameTime()) {
        message(
            p,
            "Requires T4 cyberdeck, Street Cred 30 and three authentication echoes at the Blackwall"
                + " terminal.");
        return;
      }
      long n = p.level().getGameTime();
      s.putLong("breachStart", n);
      s.putLong("breachEnd", n + 120);
      s.putLong("window", n + 120 + 600);
      s.putInt("trace", s.getInt("trace") + 1);
      attention(p);
      p.serverLevel()
          .playSound(
              null, p.blockPosition(), NetContent.BREACH.get(), SoundSource.BLOCKS, .9f, .55f);
      NetNetwork.send(p);
      return;
    }
    if ((action == 4 || action == 5) && p.distanceToSqr(.5, 97, 268.5) <= 36) {
      if (s.getBoolean("recovered")) {
        message(p, "ARCHIVE ALREADY RECOVERED");
        return;
      }
      if (action == 4 && !NetRules.authenticated(s.getInt("echoes"))) {
        message(p, "PALINODE requests three echoes before releasing the archive.");
        return;
      }
      if (action == 5 && !s.getBoolean("defeated")) {
        var ai = rogue(p);
        if (ai != null) ai.hostile(true);
        message(p, "PALINODE: That was not an invitation.");
        NetNetwork.send(p);
        return;
      }
      reward(p);
      return;
    }
    if (action >= 10 && action <= 12) {
      int i = action - 10;
      if (p.distanceToSqr(echoX(i) + .5, 97, echoZ(i) + .5) < 36) collectEcho(p, i);
    }
  }

  public static boolean startCrossing(ServerPlayer p) {
    if (!active(p) || !inNet(p)) return false;
    var s = p.getData(NetContent.SESSION.get()).data;
    long n = p.level().getGameTime();
    if (s.getLong("crossEnd") > n) return true;
    if (s.getLong("breachEnd") > n
        || !NetRules.allowedCrossing(true, s.getLong("window"), n, p.getX())
        || Math.abs(p.getZ() - 128) > 3
        || Math.abs(p.getY() - 97) > 2) return false;
    s.putLong("crossStart", n);
    s.putLong("crossEnd", n + 80);
    s.putBoolean("crossBack", p.getZ() > 128);
    s.putDouble("crossX", Math.clamp(p.getX(), -3.5, 3.5));
    p.serverLevel()
        .playSound(
            null, p.blockPosition(), NetContent.BREACH.get(), SoundSource.AMBIENT, .65f, .72f);
    NetNetwork.send(p);
    return true;
  }

  public static void reward(ServerPlayer p) {
    var s = p.getData(NetContent.SESSION.get()).data;
    if (s.getBoolean("recovered")) return;
    s.putBoolean("recovered", true);
    if (!s.getBoolean("rewarded")) {
      var stack = new net.minecraft.world.item.ItemStack(NetContent.AI_FRAGMENT.get());
      if (!p.getInventory().add(stack)) p.drop(stack, false);
      p.getData(CityContent.ACCOUNT.get()).credit(6000);
      p.getData(CityContent.ACCOUNT.get()).reputation(2);
      s.putBoolean("rewarded", true);
    }
    message(
        p, "ARCHIVE EXTRACTED  //  Emergency exit at Z 186 or use Neural Uplink to disconnect.");
    NetNetwork.send(p);
  }

  public static void defeated(ServerPlayer p, RogueAI ai) {
    if (!active(p) || rogue(p) != ai) return;
    var s = p.getData(NetContent.SESSION.get()).data;
    s.putBoolean("defeated", true);
    message(p, "PALINODE DISPERSED  //  Archive unlocked.");
    NetNetwork.send(p);
  }

  @SubscribeEvent
  public static void tick(PlayerTickEvent.Post e) {
    if (!(e.getEntity() instanceof ServerPlayer p)) return;
    var s = p.getData(NetContent.SESSION.get()).data;
    if (!s.getBoolean("active")) {
      if (inNet(p)) {
        p.teleportTo(
            p.server.overworld(),
            p.server.overworld().getSharedSpawnPos().getX(),
            p.server.overworld().getSharedSpawnPos().getY() + 1,
            p.server.overworld().getSharedSpawnPos().getZ(),
            Set.of(),
            0,
            0);
      }
      return;
    }
    if (!inNet(p)) {
      finish(p, "NEURAL LINK RECOVERED");
      return;
    }
    long n = p.level().getGameTime();
    if (n % 100 == 0) {
      var originId = ResourceLocation.tryParse(s.getString("origin"));
      if (originId == null) {
        finish(p, "INTERRUPTED LINK RECOVERED");
        return;
      }
      var l =
          p.server.getLevel(
              ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, originId));
      if (l != null)
        l.getChunkSource()
            .addRegionTicket(
                ANCHOR,
                new ChunkPos(
                    BlockPos.containing(s.getDouble("x"), s.getDouble("y"), s.getDouble("z"))),
                2,
                p.getUUID());
    }
    if (p.getY() < 80 || Math.abs(p.getX()) > 150 || p.getZ() < -65 || p.getZ() > 315) {
      p.teleportTo(p.serverLevel(), .5, 97, p.getZ() > 128 ? 186.5 : -5.5, Set.of(), 0, 0);
      p.fallDistance = 0;
      s.putFloat("corruption", NetRules.clampCorruption(s.getFloat("corruption") + 8));
    }
    if (s.getLong("crossEnd") > n) {
      float phase = (n - s.getLong("crossStart")) / 80f;
      float travel = Math.clamp((phase - .48f) / .52f, 0, 1);
      travel = travel * travel * (3 - 2 * travel);
      boolean back = s.getBoolean("crossBack");
      double z = back ? 130.1 - travel * 5.2 : 125.9 + travel * 5.2;
      p.teleportTo(
          p.serverLevel(), s.getDouble("crossX"), 97, z, Set.of(), p.getYRot(), p.getXRot());
      p.fallDistance = 0;
      // This controlled sequence is the sole authorized route through the membrane.
      s.putBoolean("beyond", z > 128);
    } else if (s.getLong("crossEnd") != 0) {
      s.putLong("crossEnd", 0);
      s.putLong("crossStart", 0);
      NetNetwork.send(p);
    } else if (Math.abs(p.getZ() - 128) < 1.7 || ((p.getZ() > 128) != s.getBoolean("beyond"))) {
      boolean back = s.getBoolean("beyond");
      p.teleportTo(
          p.serverLevel(),
          Math.clamp(p.getX(), -140, 140),
          97,
          back ? 130.1 : 125.9,
          Set.of(),
          p.getYRot(),
          p.getXRot());
      message(
          p,
          NetRules.allowedCrossing(true, s.getLong("window"), n, p.getX())
                  && s.getLong("breachEnd") <= n
              ? "BLACKWALL // FACE THE MEMBRANE AND PRESS USE"
              : "BLACKWALL // AUTHENTICATED HANDSHAKE REQUIRED");
    }
    boolean beyond = p.getZ() > 128;
    s.putBoolean("beyond", beyond);
    if (beyond && rogue(p) == null && !s.getBoolean("defeated")) {
      var ai = NetContent.ROGUE.get().create(p.serverLevel());
      ai.owner(p.getUUID());
      ai.moveTo(0, 100, 244, 180, 0);
      p.serverLevel().addFreshEntity(ai);
      s.putUUID("rogue", ai.getUUID());
      for (int i = 0; i < 3; i++)
        p.serverLevel()
            .setBlock(
                new BlockPos(echoX(i), 97, echoZ(i)),
                NetContent.RELAY.get().defaultBlockState(),
                3);
      message(p, "UNKNOWN INTELLIGENCE DETECTED  //  PALINODE");
    }
    var ai = rogue(p);
    float rate = NetRules.corruptionRate(beyond, ai != null && ai.hostile());
    if (rate > 0 && s.getBoolean("integrated")) rate *= .8f;
    float cor = NetRules.clampCorruption(s.getFloat("corruption") + rate);
    s.putFloat("corruption", cor);
    if (cor >= 100) {
      p.setHealth(Math.max(1, p.getHealth() * .35f));
      finish(p, "NEURAL OVERLOAD  //  EMERGENCY EXTRACTION");
      return;
    }
    if (n % 100 == 0 && cor > 85) p.hurt(p.damageSources().magic(), 2);
    if (n % 10 == 0) NetNetwork.send(p);
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void fatal(LivingDeathEvent e) {
    if (e.getEntity() instanceof ServerPlayer p && active(p) && inNet(p)) {
      e.setCanceled(true);
      p.setHealth(Math.max(1, p.getMaxHealth() * .25f));
      finish(p, "AVATAR LOST  //  NEURAL FEEDBACK");
    }
  }

  @SubscribeEvent
  public static void login(PlayerEvent.PlayerLoggedInEvent e) {
    if (e.getEntity() instanceof ServerPlayer p && active(p))
      finish(p, "INTERRUPTED LINK RECOVERED");
  }

  @SubscribeEvent
  public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
    if (e.getEntity() instanceof ServerPlayer p && active(p)) {
      var s = p.getData(NetContent.SESSION.get()).data;
      for (var l : p.server.getAllLevels()) {
        if (s.hasUUID("body")) {
          var b = l.getEntity(s.getUUID("body"));
          if (b != null) b.discard();
        }
        if (s.hasUUID("rogue")) {
          var ai = l.getEntity(s.getUUID("rogue"));
          if (ai != null) ai.discard();
        }
        if (s.hasUUID("sentinel")) {
          var ai = l.getEntity(s.getUUID("sentinel"));
          if (ai != null) ai.discard();
        }
      }
    }
  }

  @SubscribeEvent
  public static void explosion(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate e) {
    if (e.getLevel().dimension() == NetContent.NET) e.getAffectedBlocks().clear();
  }

  @SubscribeEvent
  public static void interaction(PlayerInteractEvent.RightClickBlock e) {
    if (inNet(e.getEntity())
        && !(e.getLevel().getBlockState(e.getPos()).getBlock() instanceof NetNodeBlock))
      e.setCanceled(true);
  }

  @SubscribeEvent
  public static void strike(AttackEntityEvent e) {
    if (breaching(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void use(PlayerInteractEvent.RightClickItem e) {
    if (breaching(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void breaking(BlockEvent.BreakEvent e) {
    if (inNet(e.getPlayer())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void place(BlockEvent.EntityPlaceEvent e) {
    if (e.getEntity() != null && inNet(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void drops(ItemTossEvent e) {
    if (inNet(e.getPlayer())) e.setCanceled(true);
  }
}
