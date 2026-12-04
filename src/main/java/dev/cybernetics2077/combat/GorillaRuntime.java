package dev.cybernetics2077.combat;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.cyberware.*;
import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-owned single-target fist contacts, charge/block state and physical implant ownership. */
@EventBusSubscriber(modid = Cybernetics2077.ID)
public final class GorillaRuntime {
  public static ItemStack stack(LivingEntity p) {
    return p.getData(Cybernetics2077.CYBERWARE).getStackInSlot(CyberwareCategory.ARMS.firstSlot());
  }

  public static GorillaArmsItem item(LivingEntity p) {
    return !ExpansionRuntime.disabled(p) && stack(p).getItem() instanceof GorillaArmsItem a
        ? a
        : null;
  }

  public static void action(ServerPlayer p, int action) {
    var s = CyberwareRuntime.state(p);
    long n = p.level().getGameTime();
    if (action == 0) {
      if (!s.deployed && !CyberwareRuntime.emptyHands(p)) {
        p.displayClientMessage(
            net.minecraft.network.chat.Component.translatable("cybernetics2077.mantis.empty_hands"),
            true);
        return;
      }
      if (n - s.changed < 6) return;
      long elapsed = Math.clamp(n - s.changed, 0, GorillaRules.DEPLOY);
      s.deployed = !s.deployed;
      s.changed = n - (GorillaRules.DEPLOY - elapsed);
      s.charge = -1;
      s.gorillaBlock = -1;
      s.pendingHit = false;
      s.lunge = null;
      s.gorillaSource = stack(p);
      if (s.deployed) HandsRuntime.primeWrap(p);
      sound(p, SoundEvents.IRON_TRAPDOOR_CLOSE, .45f, .85f);
      CyberwareRuntime.broadcast(p);
      return;
    }
    if (!s.deployed || n - s.changed < GorillaRules.DEPLOY || s.gorillaSource != stack(p)) return;
    if (action == 4) {
      s.gorillaBlock = -1;
      s.charge = -1;
      CyberwareRuntime.broadcast(p);
      return;
    }
    if (action == 2) {
      if (s.gorillaBlock < 0 && s.charge < 0 && !s.pendingHit) {
        s.gorillaBlock = n;
        CyberwareRuntime.broadcast(p);
      }
      return;
    }
    if (action == 1) {
      if (s.charge >= 0
          || n - s.lastAttack
              < AugmentRuntime.interval(p, s.combo == 3 ? GorillaRules.HEAVY : GorillaRules.LIGHT))
        return;
      s.gorillaBlock = -1;
      s.charge = n;
      CyberwareRuntime.broadcast(p);
      return;
    }
    if (action != 3 || s.charge < 0) return;
    boolean heavy = n - s.charge >= AugmentRuntime.interval(p, GorillaRules.CHARGE);
    s.gorillaWindup =
        GorillaRules.smooth(
            ((n - s.charge) * AugmentRuntime.meleeRate(p) - 2) / (GorillaRules.CHARGE - 2));
    s.charge = -1;
    if (n - s.lastAttack
        < AugmentRuntime.interval(p, s.combo == 3 ? GorillaRules.HEAVY : GorillaRules.LIGHT)) {
      CyberwareRuntime.broadcast(p);
      return;
    }
    s.combo = heavy ? 3 : n - s.lastAttack > 35 ? 0 : s.nextCombo;
    s.nextCombo = (s.combo + 1) % 3;
    s.attack = s.lastAttack = n;
    s.pendingHit = true;
    s.gorillaBlock = -1;
    ExpansionRuntime.attacked(p);
    sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, .55f, heavy ? .65f : 1.2f);
    CyberwareRuntime.broadcast(p);
  }

  private static void sound(LivingEntity p, SoundEvent event, float volume, float pitch) {
    p.level().playSound(null, p.blockPosition(), event, SoundSource.PLAYERS, volume, pitch);
  }

  public static void tick(ServerPlayer p) {
    var s = CyberwareRuntime.state(p);
    long n = p.level().getGameTime();
    if (!s.gorillaSource.isEmpty() && (s.gorillaSource != stack(p) || item(p) == null)) {
      s.deployed = false;
      s.charge = -1;
      s.gorillaBlock = -1;
      s.pendingHit = false;
      s.changed = n;
      s.gorillaSource = ItemStack.EMPTY;
      CyberwareRuntime.broadcast(p);
      return;
    }
    if (s.gorillaBlock >= 0 && (!CyberwareRuntime.usable(p) || !s.deployed)) {
      s.gorillaBlock = -1;
      CyberwareRuntime.broadcast(p);
    }
    if (s.deployed
        && s.pendingHit
        && n - s.attack >= AugmentRuntime.interval(p, GorillaRules.impact(s.combo))) {
      s.pendingHit = false;
      if (CyberwareRuntime.usable(p)) punch(p, s.combo);
    }
  }

  public static LivingEntity target(LivingEntity actor) {
    if (!(actor.level() instanceof ServerLevel level)) return null;
    var from = actor.getEyePosition();
    var to = from.add(actor.getLookAngle().scale(GorillaRules.REACH));
    var wall =
        level.clip(
            new net.minecraft.world.level.ClipContext(
                from,
                to,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                actor));
    double limit = from.distanceToSqr(wall.getLocation());
    LivingEntity best = null;
    for (var t :
        level.getEntitiesOfClass(
            LivingEntity.class,
            actor
                .getBoundingBox()
                .expandTowards(actor.getLookAngle().scale(GorillaRules.REACH))
                .inflate(.65),
            e -> NeuralActors.canAttack(actor, e) && actor.hasLineOfSight(e))) {
      var box = t.getBoundingBox().inflate(.24);
      var hit = box.contains(from) ? Optional.of(from) : box.clip(from, to);
      if (hit.isPresent() && from.distanceToSqr(hit.get()) < limit) {
        limit = from.distanceToSqr(hit.get());
        best = t;
      }
    }
    return best;
  }

  private static final ThreadLocal<LivingEntity> CONTACT = new ThreadLocal<>();

  @SubscribeEvent(priority = EventPriority.HIGHEST)
  public static void contactProtection(LivingIncomingDamageEvent e) {
    var actor = CONTACT.get();
    if (actor == null
        || e.getSource().getEntity() != actor
        || !ExpansionRuntime.meleeSource(e.getSource())) return;
    int interval =
        actor instanceof ServerPlayer p
            ? AugmentRuntime.interval(p, GorillaRules.LIGHT)
            : Math.max(1, (int) Math.ceil(GorillaRules.LIGHT / ExpansionRuntime.meleeRate(actor)));
    e.setInvulnerabilityTicks(
        Math.min(e.getContainer().getPostAttackInvulnerabilityTicks(), interval * 2));
  }

  public static boolean punch(LivingEntity actor, int combo) {
    var item = item(actor);
    if (item == null || !(actor.level() instanceof ServerLevel level)) return false;
    var target = target(actor);
    if (target == null) return false;
    float damage = GorillaRules.damage(item.tier().level, combo);
    if (actor instanceof ServerPlayer sp
        && sp.getRandom().nextFloat() < AugmentExpansion.weaponCritChance(sp, target, false))
      damage *= AugmentExpansion.critMultiplier(sp);
    boolean connected;
    CONTACT.set(actor);
    try {
      connected = target.hurt(item.variant().source(actor), damage);
    } finally {
      CONTACT.remove();
    }
    if (!connected) return false;
    target.knockback(
        combo == 3 ? .85 : .18, actor.getX() - target.getX(), actor.getZ() - target.getZ());
    if (actor.getRandom().nextFloat() < GorillaRules.effectChance(item.tier().level))
      MantisEffects.hit(actor, target, item.variant(), item.tier().level, true);
    var point = target.getBoundingBox().getCenter();
    level.sendParticles(
        combo == 3 ? ParticleTypes.CRIT : ParticleTypes.DAMAGE_INDICATOR,
        point.x,
        point.y,
        point.z,
        combo == 3 ? 8 : 3,
        .2,
        .2,
        .2,
        .1);
    sound(
        actor,
        SoundEvents.PLAYER_ATTACK_KNOCKBACK,
        combo == 3 ? .9f : .65f,
        combo == 3 ? .65f : .9f);
    return true;
  }

  @SubscribeEvent(priority = EventPriority.HIGH)
  public static void block(LivingIncomingDamageEvent e) {
    if (!(e.getEntity() instanceof ServerPlayer p)
        || item(p) == null
        || !CyberwareRuntime.usable(p)) return;
    var s = CyberwareRuntime.state(p);
    if (!s.deployed
        || s.gorillaBlock < 0
        || s.gorillaSource != stack(p)
        || !ExpansionRuntime.meleeSource(e.getSource())
        || !(e.getSource().getEntity() instanceof LivingEntity attacker)) return;
    var toward = attacker.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize();
    if (toward.dot(p.getLookAngle()) < .35) return;
    e.setAmount(e.getAmount() * .4f);
    sound(p, SoundEvents.SHIELD_BLOCK, .7f, .8f);
  }

  public static void snapshot(LivingEntity e, CompoundTag t) {
    var arm = item(e);
    t.putBoolean("gorilla", arm != null);
    if (arm == null) return;
    t.putInt("gorillaTier", arm.tier().level);
    t.putInt("gorillaVariant", arm.variant().ordinal());
    if (e instanceof ServerPlayer p) {
      t.putLong("gorillaBlock", CyberwareRuntime.state(p).gorillaBlock);
      t.putFloat("gorillaWindup", CyberwareRuntime.state(p).gorillaWindup);
    } else {
      var x = ExpansionRuntime.extra(e);
      t.putLong("attack", x.getLong("gorillaAttack"));
      t.putInt("combo", x.getInt("gorillaCombo"));
      t.putFloat("meleeRate", (float) ExpansionRuntime.meleeRate(e));
      t.putLong("charge", -1);
      t.putLong("gorillaBlock", -1);
      t.putBoolean("deployed", true);
      t.putLong("changed", -1000);
    }
  }

  private static final Set<PathfinderMob> NPCS = Collections.newSetFromMap(new WeakHashMap<>());

  public static void initialize(Mob mob) {
    if (!(mob instanceof PathfinderMob m) || item(m) == null || !NPCS.add(m)) return;
    m.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    ((dev.cybernetics2077.mixin.MobGoalAccess) m)
        .cybernetics$goals()
        .addGoal(
            0,
            new Goal() {
              long last = -1000, started;
              int combo;
              boolean pending;

              {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
              }

              @Override
              public boolean canUse() {
                return item(m) != null
                    && m.getTarget() != null
                    && NeuralActors.canAttack(m, m.getTarget());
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
                pending = false;
                m.getNavigation().stop();
              }

              @Override
              public void tick() {
                var target = m.getTarget();
                if (target == null) return;
                m.getLookControl().setLookAt(target, 40, 40);
                if (m.distanceToSqr(target) > 5) m.getNavigation().moveTo(target, 1.15);
                else m.getNavigation().stop();
                long now = m.tickCount;
                if (!pending
                    && now - last >= Math.max(8, Math.ceil(18 / ExpansionRuntime.meleeRate(m)))
                    && m.distanceToSqr(target) < 12
                    && m.hasLineOfSight(target)) {
                  combo = (combo + 1) % 4;
                  started = last = now;
                  pending = true;
                  m.setYRot(
                      (float)
                          (Math.toDegrees(
                                  Math.atan2(target.getZ() - m.getZ(), target.getX() - m.getX()))
                              - 90));
                  m.setXRot(
                      (float)
                          -Math.toDegrees(
                              Math.atan2(target.getEyeY() - m.getEyeY(), m.distanceTo(target))));
                  var x = ExpansionRuntime.extra(m);
                  x.putLong("gorillaAttack", m.level().getGameTime());
                  x.putInt("gorillaCombo", combo);
                  m.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                  PacketDistributor.sendToPlayersTrackingEntity(
                      m,
                      new CyberwareNetwork.State(dev.cybernetics2077.mob.MobImplants.snapshot(m)));
                }
                if (pending
                    && now - started
                        >= Math.max(
                            1,
                            Math.ceil(
                                GorillaRules.impact(combo) / ExpansionRuntime.meleeRate(m)))) {
                  pending = false;
                  punch(m, combo);
                }
              }
            });
  }

  private GorillaRuntime() {}
}
