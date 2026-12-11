package dev.cybernetics2077.forbidden;

import dev.cybernetics2077.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.ExpansionRuntime;
import dev.cybernetics2077.net.NetRuntime;
import java.util.*;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Combat-entry echoes, conserved delayed wounds and target-specific pursuit. */
@EventBusSubscriber(modid = Cybernetics2077.ID)
public final class ForbiddenRuntime {
  private record Echo(
      UUID target,
      DamageSource source,
      float amount,
      long due,
      net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {}

  private static final Map<ServerPlayer, ArrayDeque<Echo>> ECHOES = new WeakHashMap<>();
  private static final Map<DamageContainer, Float> AMOUNTS = new WeakHashMap<>();
  private static final ThreadLocal<Boolean> SECONDARY = ThreadLocal.withInitial(() -> false);

  public static boolean secondary() {
    return SECONDARY.get();
  }

  public static CompoundTag state(ServerPlayer p) {
    return p.getData(ForbiddenContent.STATE.get()).data;
  }

  public static ForbiddenKind installed(ServerPlayer p) {
    if (!p.isAlive() || p.isSpectator() || NetRuntime.inNet(p) || ExpansionRuntime.disabled(p))
      return null;
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    ForbiddenKind found = null;
    for (int i = 0; i < inv.getSlots(); i++)
      if (inv.getStackInSlot(i).getItem() instanceof ForbiddenImplant item) {
        if (found != null) return null;
        if (dev.cybernetics2077.cyberware.CyberwareCategory.forSlot(i) != item.category())
          return null;
        found = item.kind;
      }
    return found;
  }

  public static float debt(ServerPlayer p) {
    float total = 0;
    for (var raw : state(p).getList("debt", Tag.TAG_COMPOUND))
      total += Math.max(0, ((CompoundTag) raw).getFloat("amount"));
    return total;
  }

  private static boolean direct(DamageSource source) {
    return source.getEntity() != null
        && source.getDirectEntity() != null
        && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
        && !source.is(DamageTypes.ON_FIRE)
        && !source.is(DamageTypes.LAVA)
        && !source.is(DamageTypes.HOT_FLOOR)
        && !source.is(net.neoforged.neoforge.common.NeoForgeMod.POISON_DAMAGE)
        && !source
            .typeHolder()
            .unwrapKey()
            .map(
                k ->
                    java.util.Set.of(
                            Cybernetics2077.id("mantis_bleed"),
                            Cybernetics2077.id("contagion"),
                            Cybernetics2077.id("overheat"))
                        .contains(k.location()))
            .orElse(false);
  }

  public static final int PURSUIT = 100;

  /** Called by the shared combat detector, including threats before the first hit. */
  public static void combat(ServerPlayer p, boolean combat) {
    var s = state(p);
    boolean entering = combat && !s.getBoolean("forbiddenCombat");
    s.putBoolean("forbiddenCombat", combat);
    long now = p.level().getGameTime();
    if (entering
        && installed(p) == ForbiddenKind.PALINODE
        && now >= s.getLong("palReady")
        && now >= s.getLong("palBacklash")) {
      s.putLong("palEnd", now + 120);
      s.putLong("palBacklash", now + 240);
      s.putLong("palReady", ExpansionRuntime.cooldown(p, now + 1200));
      ExpansionRuntime.chrono(p, .75, 120, false, "forbidden", 0);
      pulse(p, p, 0);
      CyberwareRuntime.broadcast(p);
    }
  }

  public static boolean echoActive(ServerPlayer p) {
    return installed(p) == ForbiddenKind.PALINODE
        && p.level().getGameTime() < state(p).getLong("palEnd");
  }

  public static LivingEntity prey(ServerPlayer p) {
    var s = state(p);
    if (installed(p) != ForbiddenKind.VORAX
        || !s.hasUUID("prey")
        || s.getLong("preyEnd") <= p.level().getGameTime()
        || !s.getString("preyDimension").equals(p.level().dimension().location().toString()))
      return null;
    var e = p.serverLevel().getEntity(s.getUUID("prey"));
    return e instanceof LivingEntity living && CyberwareRuntime.canAttack(p, living)
        ? living
        : null;
  }

  public static boolean designate(ServerPlayer p, int id) {
    var s = state(p);
    long now = p.level().getGameTime();
    if (installed(p) != ForbiddenKind.VORAX
        || !CyberwareRuntime.usable(p)
        || now < s.getLong("preyReady")
        || dev.cybernetics2077.cyberware.AugmentRuntime.state(p).scanUntil <= now) return false;
    var inspected = dev.cybernetics2077.scanner.ScannerNetwork.inspect(p, id);
    var entity = p.serverLevel().getEntity(id);
    if (!inspected.contains("id")
        || !(entity instanceof LivingEntity target)
        || p.distanceToSqr(target) > 32 * 32
        || !dev.cybernetics2077.cyberware.AugmentRuntime.hostile(p, target)) return false;
    s.putUUID("prey", target.getUUID());
    s.putString("preyDimension", p.level().dimension().location().toString());
    s.putLong("preyEnd", now + 400);
    s.putLong("preyReady", ExpansionRuntime.cooldown(p, now + 600));
    s.putInt("preyHits", 0);
    CyberwareRuntime.broadcast(p);
    return true;
  }

  /** Bonus uses the existing stack count; only a successful damaging hit earns a new stack. */
  @SubscribeEvent(priority = EventPriority.LOW)
  public static void pursuitDamage(LivingIncomingDamageEvent event) {
    if (secondary()
        || event.getEntity().level().isClientSide
        || event.getAmount() <= 0
        || !direct(event.getSource())) return;
    if (event.getSource().getEntity() instanceof ServerPlayer p
        && CyberwareRuntime.canAttack(p, event.getEntity())) {
      combat(p, true);
      if (prey(p) == event.getEntity())
        event.setAmount(
            event.getAmount() * (1 + Math.clamp(state(p).getInt("preyHits"), 0, 10) * .1f));
    }
    if (event.getEntity() instanceof ServerPlayer p && event.getSource().getEntity() != p)
      combat(p, true);
  }

  public static void snapshot(ServerPlayer p, CompoundTag t) {
    var s = state(p);
    var kind = installed(p);
    t.putBoolean("installed", kind != null);
    if (kind != null) t.putInt("kind", kind.ordinal());
    t.putFloat("debt", debt(p));
    for (String key : new String[] {"palEnd", "palBacklash", "palReady", "preyEnd", "preyReady"})
      t.putLong(key, s.getLong(key));
    var target = prey(p);
    if (target != null) {
      t.putInt("preyId", target.getId());
      t.putInt("preyHits", Math.clamp(s.getInt("preyHits"), 0, 10));
      t.putString("preyName", target.getName().getString());
    } else t.putInt("preyId", -1);
    var reveals = new ListTag();
    if (kind == ForbiddenKind.VORAX) {
      boolean scanning =
          dev.cybernetics2077.cyberware.AugmentRuntime.state(p).scanUntil > p.level().getGameTime();
      if (!scanning && target == null) {
        t.put("reveals", reveals);
        return;
      }
      var found =
          p.serverLevel()
              .getEntitiesOfClass(
                  LivingEntity.class,
                  p.getBoundingBox().inflate(target == null ? 32 : 64),
                  e ->
                      e != p
                          && ((scanning
                                  && p.distanceToSqr(e) <= 32 * 32
                                  && dev.cybernetics2077.cyberware.AugmentRuntime.hostile(p, e))
                              || e == target && p.distanceToSqr(e) <= 64 * 64));
      found.sort(
          Comparator.<LivingEntity>comparingInt(e -> e == target ? 0 : 1)
              .thenComparingDouble(p::distanceToSqr)
              .thenComparingInt(Entity::getId));
      for (var e : found.stream().limit(64).toList()) {
        var n = new CompoundTag();
        n.putBoolean("marked", e == target);
        n.putInt("id", e.getId());
        n.putFloat("hp", e.getHealth());
        n.putFloat("maxHp", e.getMaxHealth());
        n.putLong("until", p.level().getGameTime() + 12);
        reveals.add(n);
      }
    }
    t.put("reveals", reveals);
  }

  public static void addProgram(ServerPlayer p, ListTag programs) {
    if (installed(p) != ForbiddenKind.VORAX) return;
    var q = new CompoundTag();
    q.putInt("kind", PURSUIT);
    q.putInt("tier", 5);
    q.putInt("cost", 0);
    q.putBoolean("forbidden", true);
    q.putString("icon", "predatory_motor_lattice");
    q.putString("name", "Relentless Pursuit");
    q.putString("category", "ROGUE AI");
    q.putString(
        "summary", "Mark prey: hits build +10% damage, up to +100%. Others deal +35% to you.");
    q.putLong("readyAt", state(p).getLong("preyReady"));
    programs.add(q);
  }

  /** Move legacy VORAX to Face and return an occupied optic to the ordinary inventory. */
  public static void migrate(ServerPlayer p) {
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    int face = dev.cybernetics2077.cyberware.CyberwareCategory.FACE.firstSlot();
    for (int i = 0; i < inv.getSlots(); i++) {
      if (i == face
          || !(inv.getStackInSlot(i).getItem() instanceof ForbiddenImplant implant)
          || implant.kind != ForbiddenKind.VORAX) continue;
      var optic = inv.getStackInSlot(face);
      // Preserve both items even when inventory is full: leave old equipment dormant until space
      // exists.
      if (!optic.isEmpty() && p.getInventory().getFreeSlot() < 0) {
        if (!state(p).getBoolean("migrationNotice")) {
          p.displayClientMessage(
              net.minecraft.network.chat.Component.literal(
                  "Predatory Optics migration: free one inventory slot to return your existing Face"
                      + " implant."),
              false);
          state(p).putBoolean("migrationNotice", true);
        }
        return;
      }
      var old = inv.getStackInSlot(i);
      inv.setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
      inv.setStackInSlot(face, old);
      if (!optic.isEmpty()) p.getInventory().add(optic);
      state(p).remove("counter");
      state(p).remove("predictionReady");
      CyberwareRuntime.broadcast(p);
      return;
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void capture(LivingIncomingDamageEvent event) {
    if (!secondary()
        && event.getAmount() > 0
        && event.getSource().getEntity() instanceof ServerPlayer p
        && echoActive(p)
        && direct(event.getSource())
        && CyberwareRuntime.canAttack(p, event.getEntity()))
      AMOUNTS.put(event.getContainer(), event.getAmount());
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void damage(LivingDamageEvent.Pre event) {
    if (event.getEntity().level().isClientSide) return;
    if (event.getEntity() instanceof ServerPlayer p
        && ExpansionRuntime.extra(p).getBoolean("payingDebt")) {
      ExpansionRuntime.extra(p).putBoolean("forbiddenDebtApplied", true);
      event.setNewDamage(event.getOriginalDamage());
      AMOUNTS.remove(event.getContainer());
      return;
    }
    if (event.getNewDamage() > 0
        && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
      if (event.getEntity() instanceof ServerPlayer victim) {
        var s = state(victim);
        long now = victim.level().getGameTime();
        // Backlash is a durable liability, even after removing/disabling the implant.
        if (now >= s.getLong("palEnd") && now < s.getLong("palBacklash"))
          event.setNewDamage(event.getNewDamage() * 1.25f);
        var hunted = prey(victim);
        if (hunted != null
            && direct(event.getSource())
            && event.getSource().getEntity() != victim
            && event.getSource().getEntity() != hunted)
          event.setNewDamage(event.getNewDamage() * 1.35f);
      }
      if (!secondary()
          && direct(event.getSource())
          && event.getSource().getEntity() instanceof ServerPlayer attacker
          && prey(attacker) == event.getEntity())
        state(attacker).putInt("preyHits", Math.min(10, state(attacker).getInt("preyHits") + 1));
    }
    Float amount = AMOUNTS.remove(event.getContainer());
    if (amount != null
        && !secondary()
        && event.getNewDamage() > 0
        && event.getSource().getEntity() instanceof ServerPlayer p) {
      var queue = ECHOES.computeIfAbsent(p, k -> new ArrayDeque<>());
      if (queue.size() < 256)
        queue.addLast(
            new Echo(
                event.getEntity().getUUID(),
                event.getSource(),
                amount * .5f,
                p.level().getGameTime() + 8,
                p.level().dimension()));
    }
    if (event.getEntity() instanceof ServerPlayer p
        && installed(p) == ForbiddenKind.MERCATOR
        && event.getNewDamage() > 0
        && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
      float reduced = event.getNewDamage() * .8f;
      float delayed = reduced * .5f;
      event.setNewDamage(reduced - delayed);
      var list = state(p).getList("debt", Tag.TAG_COMPOUND);
      long end = p.level().getGameTime() + 100;
      CompoundTag part = null;
      for (var raw : list)
        if (((CompoundTag) raw).getLong("end") == end) {
          part = (CompoundTag) raw;
          break;
        }
      if (part == null) {
        part = new CompoundTag();
        part.putLong("end", end);
        list.add(part);
      }
      part.putFloat("amount", part.getFloat("amount") + delayed);
      state(p).put("debt", list);
    }
  }

  public static void tick(ServerPlayer p) {
    migrate(p);
    if (p.level().getGameTime() % 10 == 0)
      dev.cybernetics2077.scanner.ScannerNetwork.syncIfChanged(p);
    long now = p.level().getGameTime();
    var s = state(p);
    var kind = installed(p);
    var hunted = prey(p);
    if (hunted == null) {
      s.remove("prey");
      s.putInt("preyHits", 0);
      s.putLong("preyEnd", 0);
    }
    // ServerPlayer's velocity does not describe normal client-driven walking. Measure accepted
    // positions.
    double mx = p.getX() - s.getDouble("moveX"), mz = p.getZ() - s.getDouble("moveZ");
    boolean continuous =
        s.getLong("moveTick") == now - 1
            && s.getString("moveDimension").equals(p.level().dimension().location().toString());
    double chase =
        hunted != null
                && continuous
                && mx * mx + mz * mz < 16
                && mx * (hunted.getX() - p.getX()) + mz * (hunted.getZ() - p.getZ()) > .00001
            ? .2
            : 0;
    s.putDouble("moveX", p.getX());
    s.putDouble("moveZ", p.getZ());
    s.putLong("moveTick", now);
    s.putString("moveDimension", p.level().dimension().location().toString());
    ExpansionRuntime.modifier(
        p,
        net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
        "vorax_chase",
        chase,
        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    ExpansionRuntime.modifier(
        p,
        net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,
        "mercator_armor",
        kind == ForbiddenKind.MERCATOR ? 5 : 0,
        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
    ExpansionRuntime.modifier(
        p,
        net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS,
        "mercator_toughness",
        kind == ForbiddenKind.MERCATOR ? 2 : 0,
        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
    if (!p.isAlive() || NetRuntime.inNet(p)) return;
    var list = s.getList("debt", Tag.TAG_COMPOUND);
    var before = list.copy();
    float pay = 0;
    for (int i = list.size() - 1; i >= 0; i--) {
      var part = list.getCompound(i);
      float amount = part.getFloat("amount");
      if (!Float.isFinite(amount) || amount <= 0) {
        list.remove(i);
        continue;
      }
      float slice = amount / Math.max(1, part.getLong("end") - now + 1);
      pay += slice;
      float left = amount - slice;
      if (left <= .00001f) list.remove(i);
      else part.putFloat("amount", left);
    }
    if (list.isEmpty()) s.remove("debt");
    else s.put("debt", list);
    if (pay > 0) {
      var extra = ExpansionRuntime.extra(p);
      extra.putBoolean("payingDebt", true);
      extra.putBoolean("forbiddenDebtApplied", false);
      int invul = p.invulnerableTime;
      p.invulnerableTime = 0;
      try {
        SecondaryDamage.hurt(
            p,
            new DamageSource(
                p.registryAccess()
                    .registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(
                        ResourceKey.create(
                            Registries.DAMAGE_TYPE, Cybernetics2077.id("delayed_wound")))),
            pay);
      } finally {
        if (!extra.getBoolean("forbiddenDebtApplied") && p.isAlive()) s.put("debt", before);
        extra.remove("forbiddenDebtApplied");
        extra.putBoolean("payingDebt", false);
        p.invulnerableTime = Math.max(invul, p.invulnerableTime);
      }
    }
    var queue = ECHOES.get(p);
    if (queue == null) return;
    while (!queue.isEmpty() && queue.peekFirst().due <= now) {
      var echo = queue.removeFirst();
      if (installed(p) != ForbiddenKind.PALINODE || p.level().dimension() != echo.dimension)
        continue;
      var target = p.serverLevel().getEntity(echo.target);
      if (!(target instanceof LivingEntity victim)
          || !CyberwareRuntime.canAttack(p, victim)
          || p.distanceToSqr(victim) > 256 * 256
          || !p.hasLineOfSight(victim)) continue;
      SECONDARY.set(true);
      int invul = victim.invulnerableTime;
      victim.invulnerableTime = 0;
      try {
        if (SecondaryDamage.hurt(victim, echo.source, echo.amount)) pulse(p, victim, 0);
      } finally {
        victim.invulnerableTime = Math.max(invul, victim.invulnerableTime);
        SECONDARY.set(false);
      }
    }
    if (queue.isEmpty()) ECHOES.remove(p);
  }

  private static void pulse(ServerPlayer p, LivingEntity target, int kind) {
    var color = ForbiddenKind.byIndex(kind).color;
    var pos = target.getBoundingBox().getCenter();
    p.serverLevel()
        .sendParticles(
            new DustParticleOptions(
                new org.joml.Vector3f(
                    (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f),
                1.1f),
            pos.x,
            pos.y,
            pos.z,
            18,
            .45,
            .6,
            .45,
            .04);
  }

  public static float healingFactor(ServerPlayer p) {
    return debt(p) > 0 ? .7f : 1;
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void healing(LivingHealEvent e) {
    if (e.getEntity() instanceof ServerPlayer p && debt(p) > 0 && e.getAmount() > 0)
      e.setAmount(e.getAmount() * .7f);
  }

  @SubscribeEvent
  public static void tick(PlayerTickEvent.Post e) {
    if (e.getEntity() instanceof ServerPlayer p) tick(p);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void death(LivingDeathEvent e) {
    if (e.getEntity() instanceof ServerPlayer p && !e.isCanceled()) {
      state(p).remove("debt");
      state(p).remove("prey");
      state(p).putInt("preyHits", 0);
      ECHOES.remove(p);
    }
  }

  @SubscribeEvent
  public static void stop(net.neoforged.neoforge.event.server.ServerStoppedEvent e) {
    ECHOES.clear();
    AMOUNTS.clear();
  }

  @SubscribeEvent
  public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
    if (e.getEntity() instanceof ServerPlayer p) ECHOES.remove(p);
  }

  private ForbiddenRuntime() {}
}
