package dev.cybernetics2077.net;

import dev.cybernetics2077.*;
import dev.cybernetics2077.city.CityContent;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.forbidden.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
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

/** Chair-owned physical recovery and a standardized, inventory-free digital avatar. */
@EventBusSubscriber(modid = Cybernetics2077.ID)
public final class NetRuntime {
  private static final TicketType<UUID> ANCHOR =
      TicketType.create("cybernetics2077_neural_anchor", Comparator.comparing(UUID::toString), 200);
  public static java.util.function.Predicate<LivingEntity> clientFrozen = e -> false,
      clientJammed = e -> false;

  public static boolean inNet(Entity e) {
    return e.level().dimension() == NetContent.NET;
  }

  public static boolean active(ServerPlayer p) {
    return p.getData(NetContent.SESSION.get()).active();
  }

  public static boolean jammed(LivingEntity e) {
    return inNet(e);
  }

  public static boolean breaching(LivingEntity e) {
    return e.level().isClientSide
        ? clientFrozen.test(e)
        : e instanceof ServerPlayer p
            && active(p)
            && inNet(p)
            && (data(p).getLong("breachEnd") > p.level().getGameTime()
                || data(p).getLong("crossEnd") > p.level().getGameTime());
  }

  public static CompoundTag data(ServerPlayer p) {
    return p.getData(NetContent.SESSION.get()).data;
  }

  public static ServerPlayer player(ServerLevel l, UUID id) {
    var p = l.getServer().getPlayerList().getPlayer(id);
    if (p != null) return p;
    for (var level : l.getServer().getAllLevels())
      if (level.getEntity(id) instanceof ServerPlayer found && !found.isRemoved()) return found;
    return null;
  }

  public static int cred(ServerPlayer p) {
    return p.getData(CityContent.ACCOUNT).streetCred();
  }

  public static int deckTier(ServerPlayer p) {
    return 4;
  }

  public static void message(ServerPlayer p, String text) {
    p.displayClientMessage(Component.literal(text), true);
  }

  public static boolean chair(ServerPlayer p, BlockPos pos) {
    return p.level().getBlockState(pos).getBlock() instanceof NetrunningChair;
  }

  public static CompoundTag snapshot(ServerPlayer p) {
    var s = data(p);
    var t = new CompoundTag();
    for (String key : new String[] {"active", "arena", "encounterStarted", "done", "recovered"})
      t.putBoolean(key, s.getBoolean(key));
    for (String key :
        new String[] {
          "kind",
          "progress",
          "route",
          "sourceNode",
          "anchorNode",
          "predictionNode",
          "pattern",
          "arenaX",
          "discoveredSignals",
          "completedSignals",
          "selectedSignal",
          "pendingComponents",
          "inspected",
          "trace"
        }) t.putInt(key, s.getInt(key));
    for (String key :
        new String[] {
          "connected",
          "breachStart",
          "breachEnd",
          "window",
          "crossStart",
          "crossEnd",
          "encounterStart",
          "anchorUntil",
          "anchorReady",
          "demoUntil",
          "rewriteAt",
          "attackAt",
          "impactAt",
          "exposedUntil",
          "flashUntil",
          "badFlowUntil"
        }) t.putLong(key, s.getLong(key));
    for (String key : new String[] {"speech", "info", "verified", "screen"})
      t.putString(key, s.getString(key));
    t.put("deck", NetDeck.snapshot(p));
    t.putIntArray("order", s.getIntArray("order"));
    t.putDouble("aimX", s.getDouble("aimX"));
    t.putDouble("aimZ", s.getDouble("aimZ"));
    for (String key :
        new String[] {
          "layoutVersion",
          "inspectedMask",
          "requiredSeal",
          "budget",
          "disabled",
          "sequenceLength",
          "memoryRound",
          "instructionStep"
        }) t.putInt(key, s.getInt(key));
    for (String key :
        new String[] {
          "demoStart", "anchorUntil", "anchorReady", "offerExpiry", "snakePaused", "snakeHoldStart"
        }) t.putLong(key, s.getLong(key));
    for (String key :
        new String[] {
          "snakeCurve",
          "snakeNext",
          "snakeTrail",
          "snakeAlertUntil",
          "phaseReady",
          "phaseAt",
          "phaseNode",
          "toolFeedback",
          "spotted"
        }) if (s.contains(key)) t.put(key, s.get(key).copy());
    for (String key :
        new String[] {
          "symbols", "packetSymbol", "carrying", "waveEpoch", "wavePaused", "waveHoldStart"
        }) if (s.contains(key)) t.put(key, s.get(key).copy());
    t.putDouble("frozenHeading", s.getDouble("frozenHeading"));
    t.putFloat("integrity", s.contains("integrity") ? s.getFloat("integrity") : 100);
    t.putLong("time", p.level().getGameTime());
    t.putInt("cred", cred(p));
    t.putBoolean("heldItems", NetProjection.hasPending(p));
    t.putBoolean(
        "chair",
        s.getString("terminalDim").equals(p.level().dimension().location().toString())
            && chair(p, BlockPos.of(s.getLong("terminal"))));
    return t;
  }

  private static int arena(ServerPlayer p, int kind) {
    var used = new HashSet<Integer>();
    for (var l : p.server.getAllLevels())
      for (var other : l.players())
        if (other != p && active(other)) used.add(data(other).getInt("arenaX"));
    for (int i = 1; i <= 256; i++) {
      int x = 512 + i * 192;
      if (NetArena.kind(x) == kind && !used.contains(x)) return x;
    }
    return 0;
  }

  public static boolean enter(ServerPlayer p, BlockPos terminal) {
    if (active(p)
        || inNet(p)
        || !p.isAlive()
        || p.isSpectator()
        || p.isPassenger()
        || p.isSleeping()
        || UltimateHacks.incapacitated(p)
        || !chair(p, terminal)
        || p.distanceToSqr(Vec3.atCenterOf(terminal)) > 36) return false;
    if (ForbiddenRuntime.debt(p) > 0
        || dev.cybernetics2077.cyberware.ExpansionRuntime.extra(p).getFloat("woundDebt") > 0) {
      message(p, "Resolve delayed damage before connecting.");
      return false;
    }
    if (NetProjection.hasPending(p)) {
      if (NetProjection.deliverPending(p)) NetProjection.checkpoint(p);
      if (NetProjection.hasPending(p)) {
        message(p, "RECOVERY ITEMS SECURED // Free inventory space before reconnecting.");
        return false;
      }
    }
    var netLevel = p.server.getLevel(NetContent.NET);
    int selection = data(p).getInt("selectedSignal") - 1,
        known = data(p).getInt("discoveredSignals");
    if (selection < 0 || selection > 2 || (known & (1 << selection)) == 0) {
      var choices = new ArrayList<Integer>();
      for (int i = 0; i < 3; i++) if ((known & (1 << i)) == 0) choices.add(i);
      if (choices.isEmpty()) choices.addAll(List.of(0, 1, 2));
      selection = choices.get(p.getRandom().nextInt(choices.size()));
    }
    int arenaX = arena(p, selection);
    if (netLevel == null || arenaX == 0) return false;
    terminal = NetrunningChair.root(p.level(), terminal);
    var s = data(p);
    s.putString("origin", p.level().dimension().location().toString());
    s.putDouble("x", p.getX());
    s.putDouble("y", p.getY());
    s.putDouble("z", p.getZ());
    s.putFloat("yaw", p.getYRot());
    s.putFloat("pitch", p.getXRot());
    s.putInt("arenaX", arenaX);
    s.putBoolean("active", true);
    s.putBoolean("arena", false);
    s.putBoolean("beyond", false);
    s.putBoolean("encounterStarted", false);
    s.putBoolean("done", false);
    s.putBoolean("recovered", false);
    s.putFloat("integrity", 100);
    s.putInt("pendingComponents", 0);
    NetDeck.reset(p);
    s.putLong("connected", netLevel.getGameTime());
    for (String key :
        new String[] {"crossStart", "crossEnd", "breachStart", "breachEnd", "window", "toolReady"})
      s.putLong(key, 0);
    s.putInt("trace", 0);
    s.putString("speech", "");
    s.putString("verified", "");
    s.putString(
        "info", "The chair supplies the interface. Use the ingress terminal to authenticate.");
    s.putInt("kind", selection);
    var body = NetContent.BODY.get().create(p.serverLevel());
    body.owner(p.getUUID());
    body.moveTo(
        terminal.getX() + .5,
        terminal.getY() + .35,
        terminal.getZ() + .5,
        p.level().getBlockState(terminal).getValue(NetrunningChair.FACING).toYRot(),
        0);
    body.setNoGravity(true);
    body.setCustomName(Component.literal(p.getGameProfile().getName() + " // LINKED"));
    body.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
        .setBaseValue(p.getMaxHealth());
    body.setHealth(p.getHealth());
    if (!p.serverLevel().addFreshEntity(body)) {
      s.putBoolean("active", false);
      return false;
    }
    s.putUUID("body", body.getUUID());
    for (var mob : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32)))
      if (mob.getTarget() == p) mob.setTarget(body);
    p.serverLevel()
        .getChunkSource()
        .addRegionTicket(
            ANCHOR,
            new ChunkPos(BlockPos.containing(s.getDouble("x"), s.getDouble("y"), s.getDouble("z"))),
            2,
            p.getUUID());
    var combat = CyberwareRuntime.state(p);
    float reserved = 0;
    for (var u : combat.uploads) reserved += u.cost();
    combat.uploads.clear();
    combat.ram =
        Math.min(dev.cybernetics2077.cyberware.AugmentRuntime.maxRam(p), combat.ram + reserved);
    combat.deployed = false;
    combat.pendingHit = false;
    combat.charge = -1;
    combat.lunge = null;
    NetScenery.prepare(netLevel);
    NetProjection.detach(p);
    p.teleportTo(netLevel, .5, 97, 113.5, Set.of(), 0, 0);
    p.setDeltaMovement(Vec3.ZERO);
    p.fallDistance = 0;
    CyberwareRuntime.broadcast(p);
    NetNetwork.send(p);
    return true;
  }

  public static void finish(ServerPlayer p, String reason) {
    var s = data(p);
    if (!active(p)) return;
    var id = ResourceLocation.tryParse(s.getString("origin"));
    ServerLevel level =
        id == null
            ? p.server.overworld()
            : p.server.getLevel(
                ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id));
    if (level == null) level = p.server.overworld();
    var ai = rogue(p);
    if (ai != null) ai.discard();
    var guard = sentinel(p);
    if (guard != null) guard.discard();
    Vec3 at = new Vec3(s.getDouble("x"), s.getDouble("y"), s.getDouble("z"));
    if (!Double.isFinite(at.x) || !Double.isFinite(at.y) || !Double.isFinite(at.z)) {
      level = p.server.overworld();
      at = Vec3.atBottomCenterOf(level.getSharedSpawnPos().above());
    }
    level.getChunk(BlockPos.containing(at));
    if (s.hasUUID("body")) {
      var body = level.getEntity(s.getUUID("body"));
      if (body != null) body.discard();
    }
    if (!level.noCollision(p, p.getBoundingBox().move(at.subtract(p.position())))) {
      boolean found = false;
      var base = BlockPos.containing(at);
      for (int y = 0; y <= 5 && !found; y++)
        for (int x = -3; x <= 3 && !found; x++)
          for (int z = -3; z <= 3 && !found; z++) {
            var trial = base.offset(x, y, z);
            var v = Vec3.atBottomCenterOf(trial);
            if (!level
                    .getBlockState(trial.below())
                    .getCollisionShape(level, trial.below())
                    .isEmpty()
                && level.noCollision(p, p.getBoundingBox().move(v.subtract(p.position())))) {
              at = v;
              found = true;
            }
          }
      if (!found) {
        level = p.server.overworld();
        at = Vec3.atBottomCenterOf(level.getSharedSpawnPos().above());
      }
    }
    level
        .getChunkSource()
        .removeRegionTicket(
            ANCHOR,
            new ChunkPos(BlockPos.containing(s.getDouble("x"), s.getDouble("y"), s.getDouble("z"))),
            2,
            p.getUUID());
    p.teleportTo(level, at.x, at.y, at.z, Set.of(), s.getFloat("yaw"), s.getFloat("pitch"));
    if (inNet(p)) {
      message(p, "Return travel was denied. Your recovery inventory remains secured.");
      return;
    }
    s.putBoolean("active", false);
    s.putBoolean("arena", false);
    NetProjection.restore(p);
    p.setDeltaMovement(Vec3.ZERO);
    p.fallDistance = 0;
    s.remove("body");
    s.remove("rogue");
    s.remove("sentinel");
    CyberwareRuntime.broadcast(p);
    NetNetwork.send(p);
    message(
        p,
        NetProjection.hasPending(p)
            ? reason + " // REWARDS HELD: free inventory space for automatic delivery."
            : reason);
    NetProjection.checkpoint(p);
  }

  public static void fail(ServerPlayer p, String text) {
    finish(p, text);
    if (!inNet(p)) {
      p.addEffect(
          new net.minecraft.world.effect.MobEffectInstance(
              net.minecraft.world.effect.MobEffects.WEAKNESS, 200));
      p.addEffect(
          new net.minecraft.world.effect.MobEffectInstance(
              net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 200));
    }
  }

  public static void damage(ServerPlayer p, float amount) {
    if (!active(p) || !inNet(p) || !Float.isFinite(amount) || amount <= 0) return;
    var s = data(p);
    float next =
        Math.max(0, s.getFloat("integrity") - amount * (s.getBoolean("integrated") ? .8f : 1));
    s.putFloat("integrity", next);
    s.putLong("hitUntil", p.level().getGameTime() + 10);
    if (next <= 0) fail(p, "AVATAR LOST // NEURAL FEEDBACK");
    else NetNetwork.send(p);
  }

  public static void repair(ServerPlayer p, float amount) {
    var s = data(p);
    s.putFloat("integrity", Math.min(100, s.getFloat("integrity") + amount));
  }

  public static RogueAI rogue(ServerPlayer p) {
    var l = p.server.getLevel(NetContent.NET);
    return l != null
            && data(p).hasUUID("rogue")
            && l.getEntity(data(p).getUUID("rogue")) instanceof RogueAI ai
        ? ai
        : null;
  }

  public static RogueAI sentinel(ServerPlayer p) {
    var l = p.server.getLevel(NetContent.NET);
    return l != null
            && data(p).hasUUID("sentinel")
            && l.getEntity(data(p).getUUID("sentinel")) instanceof RogueAI ai
        ? ai
        : null;
  }

  public static int echoX(int i) {
    return i == 0 ? -32 : i == 1 ? 32 : 0;
  }

  public static int echoZ(int i) {
    return i == 2 ? 212 : 240;
  }

  public static void collectEcho(ServerPlayer p, int i) {
    message(p, "Use the shared Net tools to reconstruct the encounter.");
  }

  public static void reward(ServerPlayer p) {} // Old combat packets cannot grant new components.

  public static void defeated(
      ServerPlayer p, RogueAI ai) {} // Only encounter processes authorize components.

  public static void node(ServerPlayer p, BlockPos pos) {
    if (!active(p) || !inNet(p) || p.distanceToSqr(Vec3.atCenterOf(pos)) > 36) return;
    var s = data(p);
    if (NetEncounter.inside(p)) {
      if (pos.getX() == s.getInt("arenaX") && pos.getZ() == (s.getInt("kind") == 2 ? 273 : 275))
        finish(p, "NEURAL LINK CLOSED");
      return;
    }
    if (pos.getX() == 0 && pos.getZ() == 116) {
      s.putString("screen", "breach");
      open(p);
    } else if (pos.getX() == 0 && pos.getZ() == -12) finish(p, "NEURAL LINK CLOSED");
  }

  private static void open(ServerPlayer p) {
    var t = snapshot(p);
    t.putBoolean("open", true);
    PacketDistributor.sendToPlayer(p, new NetNetwork.View(t));
  }

  public static void command(ServerPlayer p, int action) {
    var s = data(p);
    if (action >= 30 && action <= 33 && !active(p)) {
      int signal = action - 30;
      boolean allowed = signal == 0 || (s.getInt("discoveredSignals") & (1 << (signal - 1))) != 0;
      if (allowed) {
        s.putInt("selectedSignal", signal);
        var t = snapshot(p);
        t.putBoolean("open", true);
        t.putString("screen", "terminal");
        PacketDistributor.sendToPlayer(p, new NetNetwork.View(t));
      }
      return;
    }
    if (action == 1) {
      if (!p.level().dimension().location().toString().equals(s.getString("terminalDim"))
          || !enter(p, BlockPos.of(s.getLong("terminal"))))
        message(
            p,
            NetProjection.hasPending(p)
                ? "RECOVERY ITEMS SECURED // Free inventory space before reconnecting."
                : "Use a nearby Netrunning Chair. No installed cyberware is required.");
      return;
    }
    if (!active(p) || !inNet(p)) return;
    if (action == 2) {
      finish(p, "EMERGENCY DISCONNECT");
      return;
    }
    if (action == 0) {
      s.putString("screen", "uplink");
      open(p);
      return;
    }
    if (action == 45) {
      NetEncounter.contextual(p);
      return;
    }
    if (action == 44) {
      NetEncounter.scan(p);
      return;
    }
    if (action >= 40 && action <= 43) {
      NetDeck.enqueue(p, action - 40);
      return;
    }
    if (action == 20) {
      startCrossing(p);
      return;
    }
    if (action == 3) {
      long n = p.level().getGameTime();
      if (NetEncounter.inside(p)
          || p.distanceToSqr(.5, 97, 116.5) > 36
          || cred(p) < 50
          || s.getLong("breachEnd") > n) {
        message(p, "Authenticate at the ingress terminal. Street Cred 50 required.");
        return;
      }
      s.putLong("breachStart", n);
      s.putLong("breachEnd", n + 120);
      s.putLong("window", n + 720);
      NetSound.BLACKWALL_BREACH.play(p, .54f, 1);
      NetNetwork.send(p);
    }
  }

  public static boolean startCrossing(ServerPlayer p) {
    if (!active(p) || !inNet(p) || NetEncounter.inside(p)) return false;
    var s = data(p);
    long n = p.level().getGameTime();
    if (s.getLong("crossEnd") > n) return true;
    if (s.getLong("breachEnd") > n
        || !NetRules.allowedCrossing(true, s.getLong("window"), n, p.getX())
        || Math.abs(p.getZ() - 128) > 3
        || Math.abs(p.getY() - 97) > 2) return false;
    s.putLong("crossStart", n);
    s.putLong("crossEnd", n + NetRules.CROSS_TICKS);
    s.putDouble("crossX", Math.clamp(p.getX(), -3.5, 3.5));
    p.stopUsingItem();
    NetSound.BLACKWALL_TOUCH.play(p, .72f, 1);
    NetNetwork.send(p);
    return true;
  }

  private static void holdContact(ServerPlayer p, double x, double z, float yaw) {
    if (p.distanceToSqr(x, 97, z) > 1.0e-8
        || Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot() - yaw)) > .01f
        || Math.abs(p.getXRot()) > .01f) {
      p.teleportTo(p.serverLevel(), x, 97, z, Set.of(), yaw, 0);
    }
    // The network tick restores its saved position after PlayerTickEvent.Post.
    // Anchor it here so a delayed teleport acknowledgement cannot undo contact.
    p.connection.resetPosition();
    p.setDeltaMovement(Vec3.ZERO);
    p.fallDistance = 0;
  }

  private static void beginArena(ServerPlayer p) {
    var s = data(p);
    s.putBoolean("arena", true);
    s.putBoolean("beyond", true);
    s.putInt("discoveredSignals", s.getInt("discoveredSignals") | (1 << s.getInt("kind")));
    int x = s.getInt("arenaX");
    p.serverLevel().getChunk(x >> 4, 13);
    p.serverLevel().getChunk(x >> 4, 15);
    holdContact(p, x + s.getDouble("crossX"), 210.1, 180);
    NetSound.BLACKWALL_TRANSFER.play(p, .72f, 1);
    s.putLong("rescueReady", p.level().getGameTime() + 40);
    var ai = NetContent.ROGUE.get().create(p.serverLevel());
    ai.owner(p.getUUID());
    ai.kind(s.getInt("kind"));
    ai.moveTo(x + .5, 100, 244, 180, 0);
    ai.setInvulnerable(true);
    p.serverLevel().addFreshEntity(ai);
    s.putUUID("rogue", ai.getUUID());
    NetNetwork.send(p);
  }

  @SubscribeEvent
  public static void tick(PlayerTickEvent.Post event) {
    if (!(event.getEntity() instanceof ServerPlayer p)) return;
    var s = data(p);
    if (!active(p)) {
      if (!inNet(p)
          && p.level().getGameTime() % 20 == 0
          && NetProjection.hasPending(p)
          && NetProjection.deliverPending(p)) {
        NetProjection.checkpoint(p);
        NetNetwork.send(p);
      }
      if (inNet(p))
        p.teleportTo(
            p.server.overworld(),
            p.server.overworld().getSharedSpawnPos().getX(),
            p.server.overworld().getSharedSpawnPos().getY() + 1,
            p.server.overworld().getSharedSpawnPos().getZ(),
            Set.of(),
            0,
            0);
      return;
    }
    if (!inNet(p)) {
      finish(p, "INTERRUPTED LINK RECOVERED");
      return;
    }
    long n = p.level().getGameTime();
    NetProjection.sanitize(p);
    if (n % 100 == 0) {
      var id = ResourceLocation.tryParse(s.getString("origin"));
      if (id == null) {
        finish(p, "RECOVERY CHECKPOINT RESTORED");
        return;
      }
      var l =
          p.server.getLevel(
              ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id));
      if (l != null)
        l.getChunkSource()
            .addRegionTicket(
                ANCHOR,
                new ChunkPos(
                    BlockPos.containing(s.getDouble("x"), s.getDouble("y"), s.getDouble("z"))),
                2,
                p.getUUID());
    }
    if (NetEncounter.inside(p)) {
      int x = s.getInt("arenaX");
      if (s.getLong("crossEnd") > n) {
        holdContact(p, x + s.getDouble("crossX"), 210.1, 180);
      }

      if (p.getY() < 80 || Math.abs(p.getX() - x) > 58 || p.getZ() < 196 || p.getZ() > 284) {
        p.teleportTo(p.serverLevel(), x + .5, 97, 212.5, Set.of(), 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        if (n >= s.getLong("crossEnd") && n >= s.getLong("rescueReady")) {
          s.putLong("rescueReady", n + 40);
          damage(p, 10);
        }
      }
      if (active(p)) {
        if (!breaching(p)) {
          NetEncounter.start(p);
          NetDeck.tick(p);
          NetEncounter.tick(p);
        }
      }
    } else {
      if (p.getY() < 80 || Math.abs(p.getX()) > 150 || p.getZ() < -65 || p.getZ() > 315) {
        p.teleportTo(p.serverLevel(), .5, 97, 113.5, Set.of(), 0, 0);
        damage(p, 10);
      }
      if (s.getLong("crossEnd") > n) {
        if (n - s.getLong("crossStart") >= NetRules.CROSS_TRANSFER) beginArena(p);
        else {
          // Hold contact. Transfer is a single relocation under the interference flash.
          holdContact(p, s.getDouble("crossX"), 125.9, 0);
        }
      } else if (Math.abs(p.getZ() - 128) < 1.7 || p.getZ() > 128) {
        p.teleportTo(
            p.serverLevel(),
            Math.clamp(p.getX(), -140, 140),
            97,
            125.9,
            Set.of(),
            p.getYRot(),
            p.getXRot());
        message(p, "Face the authenticated membrane and press Use.");
      }
    }
    if (s.getLong("crossEnd") != 0 && s.getLong("crossEnd") <= n) {
      s.putLong("crossEnd", 0);
      s.putLong("crossStart", 0);
    }
    if (n % 5 == 0 && active(p)) NetNetwork.send(p);
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void incoming(LivingIncomingDamageEvent e) {
    if (e.getEntity() instanceof ServerPlayer p && active(p) && inNet(p)) {
      e.setCanceled(true);
      damage(p, Math.min(25, Math.max(1, e.getAmount() * 5)));
    }
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void fatal(LivingDeathEvent e) {
    if (e.getEntity() instanceof ServerPlayer p && active(p) && inNet(p)) {
      e.setCanceled(true);
      p.setHealth(1);
      fail(p, "AVATAR LOST // NEURAL FEEDBACK");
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
      for (var l : p.server.getAllLevels())
        for (String key : new String[] {"body", "rogue", "sentinel"})
          if (data(p).hasUUID(key)) {
            var entity = l.getEntity(data(p).getUUID(key));
            if (entity != null) entity.discard();
          }
      NetProjection.checkpoint(p);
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
    if (inNet(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void use(PlayerInteractEvent.RightClickItem e) {
    if (inNet(e.getEntity())) e.setCanceled(true);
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
