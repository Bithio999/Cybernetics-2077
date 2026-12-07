package dev.cybernetics2077.combat;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Temporary neural intrusion, deliberately separate from permanent cyberpsychosis progression. */
@EventBusSubscriber(modid = Cybernetics2077.ID)
public final class UltimateHacks {
  public static final String DATA = "cybernetics2077:ultimate", POCKET = "cybernetics2077:grenade";
  public static final TagKey<EntityType<?>> RESISTANT =
      TagKey.create(Registries.ENTITY_TYPE, Cybernetics2077.id("ultimate_resistant"));
  public static java.util.function.Function<LivingEntity, CompoundTag> client =
      e -> new CompoundTag();
  private static final Set<Mob> GOALS = Collections.newSetFromMap(new WeakHashMap<>());

  private static CompoundTag state(LivingEntity e) {
    var root = e.getPersistentData();
    if (!root.contains(DATA)) root.put(DATA, new CompoundTag());
    return root.getCompound(DATA);
  }

  public static CompoundTag view(LivingEntity e) {
    return e.level().isClientSide ? client.apply(e) : e.getPersistentData().getCompound(DATA);
  }

  public static QuickhackKind kind(LivingEntity e) {
    if (!e.level().isClientSide && !e.getPersistentData().contains(DATA)) return null;
    var t = view(e);
    if (!t.contains("kind") || t.getLong("end") <= e.level().getGameTime()) return null;
    int n = t.getInt("kind");
    return n >= 0 && n < QuickhackKind.values().length ? QuickhackKind.values()[n] : null;
  }

  public static boolean incapacitated(LivingEntity e) {
    var k = kind(e);
    return k == QuickhackKind.SYSTEM_COLLAPSE || k == QuickhackKind.SUICIDE;
  }

  public static boolean protectedTarget(LivingEntity t) {
    return t instanceof Player
        || !(t instanceof Mob)
        || t.getMaxHealth() > 100
        || t.getType().is(RESISTANT);
  }

  private static CompoundTag clock(LivingEntity e) {
    return AugmentRuntime.state(e).extra;
  }

  public static long readyAt(LivingEntity e, QuickhackKind kind) {
    return clock(e).getLong("ultimateReady_" + kind.id);
  }

  public static int discount(LivingEntity owner, LivingEntity target, QuickhackItem q) {
    long now = owner.level().getGameTime();
    return switch (q.kind()) {
      case SUICIDE -> clock(owner).getLong("suicideCredit") > now ? 6 : 0;
      case SYSTEM_COLLAPSE -> clock(owner).getLong("collapseCredit") > now ? 4 : 0;
      case CYBERPSYCHOSIS ->
          target != null && QuickhackEffects.affected(target, QuickhackKind.CYBERWARE_MALFUNCTION)
              ? 4
              : 0;
      default -> 0;
    };
  }

  public static int cost(LivingEntity owner, LivingEntity target, QuickhackItem q, ItemStack deck) {
    int base = deck.getItem() instanceof CyberdeckItem d ? d.cost(q) : q.cost();
    return q.kind().ultimate() ? Math.max(6, base - discount(owner, target, q)) : base;
  }

  public static String unavailable(LivingEntity owner, LivingEntity target, QuickhackItem q) {
    if (!q.kind().ultimate()) return "";
    if (owner.level().getGameTime() < readyAt(owner, q.kind())) return "COOLDOWN";
    if (incapacitated(owner)) return "NEURAL LOCK";
    if (target == null) return "";
    if (target.isInvulnerable() || target instanceof Player p && p.isCreative()) return "IMMUNE";
    if (q.kind() == QuickhackKind.DETONATE_GRENADE && ExplosivePayloads.find(target) == null)
      return "NO EXPLOSIVE";
    if (q.kind() == QuickhackKind.SYSTEM_COLLAPSE
        && (kind(target) != null
            || state(target).getLong("collapseImmuneUntil") > owner.level().getGameTime()))
      return "RECOVERY IMMUNITY";
    if (q.kind() == QuickhackKind.SUICIDE && incapacitated(target)) return "ALREADY OVERRIDDEN";
    return "";
  }

  /**
   * Called only after server-side validation and RAM reservation; interrupted casts keep recovery.
   */
  public static void committed(LivingEntity owner, QuickhackItem q) {
    if (!q.kind().ultimate()) return;
    clock(owner)
        .putLong(
            "ultimateReady_" + q.kind().id, owner.level().getGameTime() + q.kind().cooldownTicks());
    if (q.kind() == QuickhackKind.SUICIDE) clock(owner).remove("suicideCredit");
    if (q.kind() == QuickhackKind.SYSTEM_COLLAPSE) clock(owner).remove("collapseCredit");
  }

  public static void finisherCredit(LivingEntity e) {
    clock(e).putLong("suicideCredit", e.level().getGameTime() + 200);
  }

  public static void defensiveCredit(LivingEntity e) {
    clock(e).putLong("collapseCredit", e.level().getGameTime() + 200);
  }

  public static boolean apply(
      LivingEntity owner, LivingEntity target, QuickhackItem q, float damage, float durationScale) {
    if (!NeuralActors.canAttack(owner, target)
        || target.isInvulnerable()
        || target instanceof Player p && p.isCreative()) return false;
    if (q.kind() == QuickhackKind.DETONATE_GRENADE) {
      var payload = ExplosivePayloads.find(target);
      if (payload == null) return false;
      payload.consume().run();
      ExplosivePayloads.blast(
          owner, target.getBoundingBox().getCenter(), payload.radius(), payload.damage());
      return true;
    }
    var old = kind(target);
    if (q.kind() == QuickhackKind.SYSTEM_COLLAPSE
        && (old != null
            || state(target).getLong("collapseImmuneUntil") > target.level().getGameTime()))
      return false;
    if (q.kind() == QuickhackKind.SUICIDE && incapacitated(target)) return false;
    clear(target);
    var t = state(target);
    long now = target.level().getGameTime();
    int duration = q.duration();
    if (q.kind() == QuickhackKind.SYSTEM_COLLAPSE && protectedTarget(target))
      duration =
          target instanceof Player
              ? (q.tier().level == 4 ? 60 : 80)
              : (q.tier().level == 4 ? 80 : 100);
    else if (q.kind() == QuickhackKind.CYBERPSYCHOSIS)
      duration = Math.min(600, Math.round(duration * durationScale));
    t.putInt("kind", q.kind().ordinal());
    t.putInt("tier", q.tier().level);
    t.putUUID("owner", owner.getUUID());
    t.putLong("start", now);
    t.putLong("end", now + duration);
    t.putFloat("damage", damage);
    t.putLong("next", now + 20);
    if (target instanceof Mob m) {
      if (m.getTarget() != null) t.putUUID("oldTarget", m.getTarget().getUUID());
      initialize(m);
    }
    if (incapacitated(target)) immobilize(target);
    if (q.kind() == QuickhackKind.SUICIDE) target.swing(InteractionHand.MAIN_HAND, true);
    target
        .level()
        .playSound(
            null,
            target.blockPosition(),
            q.kind() == QuickhackKind.SYSTEM_COLLAPSE
                ? SoundEvents.BEACON_DEACTIVATE
                : SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
            SoundSource.HOSTILE,
            .65f,
            q.kind() == QuickhackKind.CYBERPSYCHOSIS ? 1.8f : .7f);
    broadcast(target);
    return true;
  }

  private static LivingEntity owner(LivingEntity target) {
    var t = state(target);
    if (!(target.level() instanceof ServerLevel level) || !t.hasUUID("owner")) return null;
    var e = level.getEntity(t.getUUID("owner"));
    return e instanceof LivingEntity l && l.isAlive() && !l.isRemoved() ? l : null;
  }

  public static boolean forcedAllowed(LivingEntity actor, LivingEntity target) {
    if (kind(actor) != QuickhackKind.CYBERPSYCHOSIS) return true;
    var owner = owner(actor);
    if (owner == null) return false;
    if (target == owner)
      return !target.isInvulnerable()
          && !(target instanceof Player p && (p.isCreative() || p.isSpectator()));
    return NeuralActors.baseCanAttack(owner, target);
  }

  public static void clear(LivingEntity target) {
    if (!target.getPersistentData().contains(DATA)) return;
    var t = state(target);
    if (!t.contains("kind")) return;
    boolean sleep = t.getInt("kind") == QuickhackKind.SYSTEM_COLLAPSE.ordinal();
    UUID before = t.hasUUID("oldTarget") ? t.getUUID("oldTarget") : null;
    for (var k :
        new String[] {"kind", "tier", "owner", "start", "end", "damage", "next", "oldTarget"})
      t.remove(k);
    if (sleep) t.putLong("collapseImmuneUntil", target.level().getGameTime() + 400);
    if (target instanceof Mob mob) {
      mob.setTarget(null);
      if (before != null
          && target.level() instanceof ServerLevel l
          && l.getEntity(before) instanceof LivingEntity old
          && NeuralActors.canAttack(mob, old)) mob.setTarget(old);
    }
    if (!target.level().isClientSide) broadcast(target);
  }

  public static CompoundTag snapshot(LivingEntity target) {
    var t = state(target).copy();
    t.putInt("entity", target.getId());
    t.putUUID("uuid", target.getUUID());
    return t;
  }

  private static void broadcast(LivingEntity target) {
    PacketDistributor.sendToPlayersTrackingEntityAndSelf(
        target, new UltimateNetwork.Status(snapshot(target)));
  }

  public static void immobilize(LivingEntity e) {
    e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
    if (e.isUsingItem()) e.stopUsingItem();
    if (e instanceof Mob m) {
      m.getNavigation().stop();
      m.setTarget(null);
      m.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
      m.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
    }
    if (e instanceof ServerPlayer p) {
      p.stopFallFlying();
      if (p.getAbilities().flying) {
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
      }
    }
  }

  public static void tick(LivingEntity target) {
    if (!target.getPersistentData().contains(DATA)) return;
    var t = state(target);
    if (!t.contains("kind")) return;
    var owner = owner(target);
    long now = target.level().getGameTime();
    if (!target.isAlive()
        || owner == null
        || owner.level() != target.level()
        || !NeuralActors.canAttack(owner, target)) {
      clear(target);
      return;
    }
    var k =
        QuickhackKind.values()[Math.clamp(t.getInt("kind"), 0, QuickhackKind.values().length - 1)];
    if (now >= t.getLong("end")) {
      float damage = t.getFloat("damage");
      boolean execute = k == QuickhackKind.SUICIDE;
      clear(target);
      if (execute) {
        target.swing(InteractionHand.MAIN_HAND, true);
        float weapon =
            target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                    == null
                ? 0
                : (float)
                    target.getAttributeValue(
                        net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        float amount =
            protectedTarget(target)
                ? damage + Math.min(30, weapon * 2)
                : Math.max(damage, 4 * (target.getMaxHealth() + target.getAbsorptionAmount()));
        var type =
            target
                .registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(
                    ResourceKey.create(Registries.DAMAGE_TYPE, Cybernetics2077.id("suicide")));
        target.hurt(new DamageSource(type, owner, owner), Math.min(2048, amount));
      }
      return;
    }
    if (incapacitated(target)) immobilize(target);
    if (k == QuickhackKind.CYBERPSYCHOSIS
        && target instanceof ServerPlayer p
        && now >= t.getLong("next")) {
      t.putLong("next", now + 40);
      if (CyberwareRuntime.state(p).deployed && GorillaRuntime.item(p) != null) {
        GorillaRuntime.action(p, 1);
        GorillaRuntime.action(p, 3);
      } else dev.cybernetics2077.psychosis.CyberpsychosisRuntime.reflex(p);
    }
  }

  public static void initialize(Mob mob) {
    if (mob.level().isClientSide) return;
    if (dev.cybernetics2077.mob.MobImplants.supported(mob)) {
      var pocket = mob.getPersistentData().getCompound(POCKET);
      if (!pocket.getBoolean("initialized")) {
        pocket.putBoolean("initialized", true);
        int roll = Math.floorMod(mob.getUUID().hashCode(), 100);
        if (roll < (mob instanceof dev.cybernetics2077.mob.Cyberpsycho ? 60 : 18))
          pocket.putInt("count", 1);
        mob.getPersistentData().put(POCKET, pocket);
      }
    }
    if (!GOALS.add(mob)) return;
    ((dev.cybernetics2077.mixin.MobGoalAccess) mob)
        .cybernetics$goals()
        .addGoal(
            -1,
            new Goal() {
              long hit, search;

              {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.TARGET));
              }

              @Override
              public boolean canUse() {
                return incapacitated(mob) || kind(mob) == QuickhackKind.CYBERPSYCHOSIS;
              }

              @Override
              public boolean canContinueToUse() {
                return canUse();
              }

              @Override
              public boolean requiresUpdateEveryTick() {
                return true;
              }

              @Override
              public void stop() {
                mob.getNavigation().stop();
              }

              @Override
              public void tick() {
                if (incapacitated(mob)) {
                  immobilize(mob);
                  return;
                }
                long n = mob.level().getGameTime();
                var target = mob.getTarget();
                if (n >= search
                    || target == null
                    || !target.isAlive()
                    || !forcedAllowed(mob, target)) {
                  search = n + 10;
                  target =
                      mob
                          .level()
                          .getEntitiesOfClass(
                              LivingEntity.class,
                              mob.getBoundingBox().inflate(24),
                              e ->
                                  e != mob
                                      && e.isAlive()
                                      && !e.isInvulnerable()
                                      && forcedAllowed(mob, e)
                                      && mob.hasLineOfSight(e))
                          .stream()
                          .min(Comparator.comparingDouble(mob::distanceToSqr))
                          .orElse(null);
                  mob.setTarget(target);
                }
                if (target == null) return;
                mob.getLookControl().setLookAt(target, 40, 40);
                mob.getNavigation().moveTo(target, 1.15);
                if (n >= hit && mob.distanceToSqr(target) < 6 && mob.hasLineOfSight(target)) {
                  hit = n + 20;
                  mob.swing(InteractionHand.MAIN_HAND, true);
                  if (mob.getAttribute(
                          net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                      != null) mob.doHurtTarget(target);
                  else target.hurt(mob.damageSources().mobAttack(mob), 2);
                }
              }
            });
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void ticking(EntityTickEvent.Pre e) {
    if (e.getEntity() instanceof LivingEntity l && !l.level().isClientSide) tick(l);
  }

  @SubscribeEvent(priority = EventPriority.LOWEST)
  public static void target(LivingChangeTargetEvent e) {
    if (incapacitated(e.getEntity())) e.setNewAboutToBeSetTarget(null);
    else if (kind(e.getEntity()) == QuickhackKind.CYBERPSYCHOSIS
        && e.getNewAboutToBeSetTarget() != null
        && !forcedAllowed(e.getEntity(), e.getNewAboutToBeSetTarget()))
      e.setNewAboutToBeSetTarget(null);
  }

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void incoming(LivingIncomingDamageEvent e) {
    if (e.getSource().getEntity() instanceof LivingEntity a
        && ((incapacitated(a) && ExpansionRuntime.meleeSource(e.getSource()))
            || !forcedAllowed(a, e.getEntity()))) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void hurt(LivingDamageEvent.Post e) {
    if (e.getNewDamage() > 0 && kind(e.getEntity()) == QuickhackKind.SYSTEM_COLLAPSE)
      clear(e.getEntity());
  }

  @SubscribeEvent
  public static void jump(LivingEvent.LivingJumpEvent e) {
    if (incapacitated(e.getEntity())) immobilize(e.getEntity());
  }

  @SubscribeEvent
  public static void tracking(PlayerEvent.StartTracking e) {
    if (e.getEntity() instanceof ServerPlayer p
        && e.getTarget() instanceof LivingEntity l
        && kind(l) != null)
      PacketDistributor.sendToPlayer(p, new UltimateNetwork.Status(snapshot(l)));
  }

  @SubscribeEvent
  public static void join(EntityJoinLevelEvent e) {
    if (!e.getLevel().isClientSide && e.getEntity() instanceof Mob m && view(m).contains("kind"))
      initialize(m);
  }

  @SubscribeEvent
  public static void drops(LivingDropsEvent e) {
    if (e.getEntity() instanceof Mob m
        && m.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
      var p = m.getPersistentData().getCompound(POCKET);
      int count = Math.clamp(p.getInt("count"), 0, 2);
      if (count > 0) {
        p.putInt("count", 0);
        e.getDrops()
            .add(
                new ItemEntity(
                    m.level(),
                    m.getX(),
                    m.getY() + .3,
                    m.getZ(),
                    new ItemStack(Cybernetics2077.FRAG_GRENADE.get(), count)));
      }
    }
  }

  @SubscribeEvent
  public static void interact(PlayerInteractEvent.RightClickItem e) {
    if (incapacitated(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void block(PlayerInteractEvent.LeftClickBlock e) {
    if (incapacitated(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void entity(PlayerInteractEvent.EntityInteract e) {
    if (incapacitated(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void attack(net.neoforged.neoforge.event.entity.player.AttackEntityEvent e) {
    if (incapacitated(e.getEntity())
        || !forcedAllowed(
            e.getEntity(), e.getTarget() instanceof LivingEntity l ? l : e.getEntity()))
      e.setCanceled(true);
  }

  @SubscribeEvent
  public static void useBlock(PlayerInteractEvent.RightClickBlock e) {
    if (incapacitated(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void useItem(LivingEntityUseItemEvent.Start e) {
    if (incapacitated(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void specific(PlayerInteractEvent.EntityInteractSpecific e) {
    if (incapacitated(e.getEntity())) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void breaking(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e) {
    if (incapacitated(e.getPlayer())) e.setCanceled(true);
  }

  private UltimateHacks() {}
}
