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

/** Damage-only replay, conserved delayed damage, and a single durable prediction charge. */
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

  @SubscribeEvent(priority = EventPriority.LOW)
  public static void prediction(LivingIncomingDamageEvent event) {
    if (event.getEntity().level().isClientSide || event.getAmount() <= 0) return;
    if (event.getEntity() instanceof ServerPlayer p
        && installed(p) == ForbiddenKind.VORAX
        && direct(event.getSource())
        && event.getSource().getEntity() != p) {
      var s = state(p);
      long now = p.level().getGameTime();
      if (now >= s.getLong("predictionReady")) {
        event.setCanceled(true);
        s.putLong("predictionReady", ExpansionRuntime.cooldown(p, now + 300));
        s.putBoolean("counter", true);
        pulse(p, p, 2);
        return;
      }
    }
    if (secondary()) return;
    if (event.getSource().getEntity() instanceof ServerPlayer p
        && installed(p) == ForbiddenKind.VORAX
        && ExpansionRuntime.meleeSource(event.getSource())
        && state(p).getBoolean("counter")
        && CyberwareRuntime.canAttack(p, event.getEntity())) {
      event.setAmount(event.getAmount() * 2);
      state(p).putBoolean("counter", false);
      pulse(p, event.getEntity(), 2);
    }
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void capture(LivingIncomingDamageEvent event) {
    if (!secondary()
        && event.getAmount() > 0
        && event.getSource().getEntity() instanceof ServerPlayer p
        && installed(p) == ForbiddenKind.PALINODE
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
      float delayed = event.getNewDamage() * .5f;
      event.setNewDamage(event.getNewDamage() - delayed);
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
    if (!p.isAlive() || NetRuntime.inNet(p)) return;
    long now = p.level().getGameTime();
    var s = state(p);
    if (installed(p) != ForbiddenKind.VORAX) s.putBoolean("counter", false);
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

  @SubscribeEvent
  public static void tick(PlayerTickEvent.Post e) {
    if (e.getEntity() instanceof ServerPlayer p) tick(p);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void death(LivingDeathEvent e) {
    if (e.getEntity() instanceof ServerPlayer p && !e.isCanceled()) {
      state(p).remove("debt");
      state(p).putBoolean("counter", false);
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
