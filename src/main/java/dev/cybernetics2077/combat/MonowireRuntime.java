package dev.cybernetics2077.combat;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import java.util.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;

/** Authoritative fan contacts, protected targets, chip ownership and per-swing RAM recovery. */
public final class MonowireRuntime {
  public static ItemStack stack(LivingEntity p) {
    return p.getData(Cybernetics2077.CYBERWARE).getStackInSlot(CyberwareCategory.ARMS.firstSlot());
  }

  public static MonowireItem item(LivingEntity p) {
    return !ExpansionRuntime.disabled(p) && stack(p).getItem() instanceof MonowireItem wire
        ? wire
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
      long elapsed = Math.clamp(n - s.changed, 0, MonowireRules.DEPLOY);
      s.deployed = !s.deployed;
      s.changed = n - (MonowireRules.DEPLOY - elapsed);
      s.charge = -1;
      s.pendingHit = false;
      s.lunge = null;
      s.wireSource = stack(p);
      if (s.deployed) HandsRuntime.primeWrap(p);
      p.level()
          .playSound(
              null,
              p.blockPosition(),
              s.deployed ? SoundEvents.TRIPWIRE_ATTACH : SoundEvents.TRIPWIRE_DETACH,
              SoundSource.PLAYERS,
              .65f,
              1.2f);
      CyberwareRuntime.broadcast(p);
      return;
    }
    if (!s.deployed || n - s.changed < MonowireRules.DEPLOY) return;
    if (action == 2) {
      if (s.charge < 0) {
        s.charge = n;
        CyberwareRuntime.broadcast(p);
      }
      return;
    }
    if (action != 1 && action != 3 || action == 3 && s.charge < 0) return;
    boolean heavy = action == 3 && n - s.charge >= AugmentRuntime.interval(p, MonowireRules.CHARGE);
    s.charge = -1;
    if (n - s.lastAttack
        < AugmentRuntime.interval(p, s.combo == 3 ? MonowireRules.HEAVY : MonowireRules.LIGHT)) {
      CyberwareRuntime.broadcast(p);
      return;
    }
    s.combo = heavy ? 3 : n - s.lastAttack > 35 ? 0 : s.nextCombo;
    s.nextCombo = (s.combo + 1) % 3;
    s.attack = s.lastAttack = n;
    ExpansionRuntime.attacked(p);
    s.pendingHit = true;
    s.wireSource = stack(p);
    p.level()
        .playSound(
            null,
            p.blockPosition(),
            SoundEvents.PLAYER_ATTACK_SWEEP,
            SoundSource.PLAYERS,
            .8f,
            heavy ? .7f : 1.35f);
    CyberwareRuntime.broadcast(p);
  }

  public static void tick(ServerPlayer p) {
    var s = CyberwareRuntime.state(p);
    if (s.deployed && item(p) != null && s.wireSource != stack(p)) {
      s.deployed = false;
      s.pendingHit = false;
      s.charge = -1;
      s.changed = p.level().getGameTime();
      CyberwareRuntime.broadcast(p);
      return;
    }
    if (s.deployed
        && s.pendingHit
        && p.level().getGameTime() - s.attack
            >= AugmentRuntime.interval(p, MonowireRules.impact(s.combo))) {
      s.pendingHit = false;
      if (CyberwareRuntime.usable(p) && item(p) != null) sweep(p, s.combo);
    }
  }

  public static int sweep(LivingEntity p, int combo) {
    var wire = item(p);
    if (wire == null || !(p.level() instanceof ServerLevel level)) return 0;
    double range = MonowireRules.reach(combo);
    var direction = p.getLookAngle().normalize();
    var right = direction.cross(new net.minecraft.world.phys.Vec3(0, 1, 0)).normalize();
    if (right.lengthSqr() < .01)
      right = net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot() + 90);
    final var side = right;
    final var up = side.cross(direction).normalize();
    var candidates =
        level.getEntitiesOfClass(
            LivingEntity.class,
            p.getBoundingBox().inflate(range),
            t -> NeuralActors.canAttack(p, t) && p.hasLineOfSight(t));
    candidates.sort(
        Comparator.<LivingEntity>comparingDouble(p::distanceToSqr).thenComparingInt(Entity::getId));
    var hit = new ArrayList<LivingEntity>();
    for (var t : candidates) {
      var d = t.getBoundingBox().getCenter().subtract(p.getEyePosition());
      double forward = d.dot(direction), lateral = d.dot(side);
      if (!MonowireRules.inSweep(forward, lateral, d.dot(up), combo)) continue;
      float amount = MonowireRules.damage(wire.tier().level, combo);
      if (p instanceof ServerPlayer sp) amount = AugmentRuntime.bladeDamage(sp, t, amount);
      if (t.hurt(wire.variant().source(p), amount)) {
        hit.add(t);
        if (combo == 3 && !t.isAlive()) UltimateHacks.finisherCredit(p);
        MantisEffects.hit(p, t, wire.variant(), wire.tier().level, false);
        t.knockback(combo == 3 ? .35 : .12, p.getX() - t.getX(), p.getZ() - t.getZ());
        if (hit.size() >= MonowireRules.MAX_TARGETS) break;
      }
    }
    if (!hit.isEmpty()
        && p instanceof ServerPlayer sp
        && CyberwareRuntime.deck(sp).getItem() instanceof CyberdeckItem) {
      var s = CyberwareRuntime.state(sp);
      s.ram = Math.min(AugmentRuntime.maxRam(sp), s.ram + .5f);
      var chip = MonowireItem.payload(stack(p));
      long now = level.getGameTime();
      if (combo == 3
          && chip != null
          && now >= s.wirePayloadReady
          && chip.tier().level <= CyberwareRuntime.deckTier(sp).level) {
        s.wirePayloadReady = now + MonowireRules.PAYLOAD_COOLDOWN;
        // One directly struck enemy receives the installed control payload, retaining Self-ICE.
        QuickhackEffects.land(
            sp,
            hit.getFirst(),
            chip,
            CyberwareRuntime.quickhackDamage(sp, chip),
            CyberwareRuntime.deck(sp));
      }
      CyberwareRuntime.broadcast(sp);
    }
    if (!hit.isEmpty()
        && p instanceof net.minecraft.world.entity.Mob m
        && ExpansionRuntime.deck(m).getItem() instanceof CyberdeckItem deck) {
      ExpansionRuntime.ram(m, Math.min(ExpansionRuntime.maxRam(m), ExpansionRuntime.ram(m) + .5f));
      var chip = MonowireItem.payload(stack(m));
      var extra = ExpansionRuntime.extra(m);
      long now = level.getGameTime();
      if (combo == 3
          && chip != null
          && chip.tier().level <= deck.tier().level
          && now >= extra.getLong("wirePayloadReady")) {
        extra.putLong("wirePayloadReady", now + MonowireRules.PAYLOAD_COOLDOWN);
        QuickhackEffects.land(
            m,
            hit.getFirst(),
            chip,
            chip.damage() * deck.damageMultiplier(chip),
            ExpansionRuntime.deck(m));
      }
    }
    return hit.size();
  }

  private static final Set<net.minecraft.world.entity.PathfinderMob> NPCS =
      Collections.newSetFromMap(new WeakHashMap<>());

  public static void initialize(net.minecraft.world.entity.Mob mob) {
    if (!(mob instanceof net.minecraft.world.entity.PathfinderMob m)
        || item(m) == null
        || !NPCS.add(m)) return;
    m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    var deck = ExpansionRuntime.deck(m);
    if (deck.getItem() instanceof CyberdeckItem d && MonowireItem.payload(stack(m)) == null) {
      var slots = net.minecraft.core.NonNullList.withSize(1, ItemStack.EMPTY);
      slots.set(
          0,
          new ItemStack(
              Cybernetics2077.quickhack(
                  d.tier().level < 2 ? QuickhackKind.REBOOT_OPTICS : QuickhackKind.CRIPPLE_MOVEMENT,
                  Math.min(item(m).tier().level, d.tier().level))));
      stack(m)
          .set(
              net.minecraft.core.component.DataComponents.CONTAINER,
              net.minecraft.world.item.component.ItemContainerContents.fromItems(slots));
    }
    ((dev.cybernetics2077.mixin.MobGoalAccess) m)
        .cybernetics$goals()
        .addGoal(
            0,
            new net.minecraft.world.entity.ai.goal.Goal() {
              long last = -1000, start;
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
              public void stop() {
                pending = false;
                m.getNavigation().stop();
              }

              @Override
              public boolean requiresUpdateEveryTick() {
                return true;
              }

              @Override
              public void tick() {
                var target = m.getTarget();
                if (target == null) return;
                m.getLookControl().setLookAt(target, 30, 30);
                if (m.distanceToSqr(target) > 30) m.getNavigation().moveTo(target, 1.1);
                else m.getNavigation().stop();
                if (!pending
                    && m.tickCount - last >= 24
                    && m.distanceToSqr(target) <= 42
                    && m.hasLineOfSight(target)) {
                  combo = (combo + 1) % 4;
                  last = start = m.tickCount;
                  pending = true;
                  m.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                  ExpansionRuntime.extra(m).putInt("wireCombo", combo);
                  net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntity(
                      m,
                      new CyberwareNetwork.State(dev.cybernetics2077.mob.MobImplants.snapshot(m)));
                }
                if (pending && m.tickCount - start >= MonowireRules.impact(combo)) {
                  pending = false;
                  sweep(m, combo);
                }
              }
            });
  }

  private MonowireRuntime() {}
}
