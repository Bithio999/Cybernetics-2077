package dev.cybernetics2077.psychosis;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = Cybernetics2077.ID)
public final class CyberpsychosisRuntime {
  public static CyberpsychosisState state(net.minecraft.world.entity.player.Player p) {
    return p.getData(Cybernetics2077.PSYCHOSIS);
  }

  public static int firstTicks() {
    return Cybernetics2077.PSYCHOSIS_STAGE_ONE_SECONDS.get() * 20;
  }

  public static int secondTicks() {
    return Cybernetics2077.PSYCHOSIS_STAGE_TWO_SECONDS.get() * 20;
  }

  public static int remainingSeconds(net.minecraft.world.entity.player.Player p) {
    return (state(p)
                .remainingTicks(
                    p.getData(Cybernetics2077.CYBERWARE).capacityUsed(), CyberwareCapacity.limit(p))
            + 19)
        / 20;
  }

  public static void refresh(ServerPlayer p) {
    var s = state(p);
    if (s.refresh(
        p.getData(Cybernetics2077.CYBERWARE).capacityUsed(),
        CyberwareCapacity.limit(p),
        firstTicks())) changed(p);
  }

  private static void changed(ServerPlayer p) {
    var s = state(p);
    if (s.stage() == 0) {
      s.episodeEnd = 0;
      s.nextEpisode = 0;
    }
    p.sendSystemMessage(
        Component.translatable("cybernetics2077.psychosis.stage_" + s.stage())
            .withColor(s.stage() == 0 ? 0x65e5f5 : 0xff4857));
    CyberwareRuntime.broadcast(p);
  }

  public static net.minecraft.nbt.CompoundTag snapshot(ServerPlayer p) {
    var s = state(p);
    var t = new net.minecraft.nbt.CompoundTag();
    t.putInt("stage", s.stage());
    t.putInt("seconds", remainingSeconds(p));
    t.putInt("dosesLeft", Math.max(0, Cybernetics2077.PSYCHOSIS_MAX_DOSES.get() - s.doses()));
    t.putInt("doseCooldown", (s.doseCooldown() + 19) / 20);
    t.putLong("episodeStart", s.episodeStart);
    t.putLong("episodeEnd", s.episodeEnd);
    t.putInt("salt", s.episodeSalt);
    return t;
  }

  public static boolean medicate(ServerPlayer p) {
    refresh(p);
    var s = state(p);
    String fail =
        s.stage() == 0
            ? "healthy"
            : s.stage() == 3
                ? "terminal"
                : s.doses() >= Cybernetics2077.PSYCHOSIS_MAX_DOSES.get()
                    ? "exhausted"
                    : s.doseCooldown() > 0 ? "cooldown" : null;
    if (fail != null) {
      p.displayClientMessage(
          Component.translatable("cybernetics2077.immunoblocker." + fail).withColor(0xff7580),
          true);
      return false;
    }
    if (!s.medicate(
        Cybernetics2077.PSYCHOSIS_DOSE_SECONDS.get() * 20,
        Cybernetics2077.PSYCHOSIS_MAX_DOSES.get(),
        1200)) return false;
    p.displayClientMessage(
        Component.translatable(
                "cybernetics2077.immunoblocker.used",
                Cybernetics2077.PSYCHOSIS_DOSE_SECONDS.get(),
                Cybernetics2077.PSYCHOSIS_MAX_DOSES.get() - s.doses())
            .withColor(0x65e5f5),
        true);
    CyberwareRuntime.broadcast(p);
    return true;
  }

  /** Reflex contacts use normal damage and permissions; they never fire guns or break blocks. */
  public static boolean reflex(ServerPlayer p) {
    if (!CyberwareRuntime.usable(p)
        || p.isPassenger()
        || p.isSleeping()
        || dev.cybernetics2077.compat.TacZCompat.gun(p.getMainHandItem())) return false;
    var targets =
        p.level()
            .getEntitiesOfClass(
                LivingEntity.class,
                p.getBoundingBox().inflate(3),
                e ->
                    e != p
                        && NeuralActors.canAttack(p, e)
                        && !e.isInvulnerable()
                        && p.hasLineOfSight(e)
                        && p.distanceToSqr(e) <= 9
                        && e.getBoundingBox()
                                .getCenter()
                                .subtract(p.getEyePosition())
                                .normalize()
                                .dot(p.getLookAngle())
                            > .35);
    if (targets.isEmpty()) return false;
    targets.sort(java.util.Comparator.comparingDouble(p::distanceToSqr));
    if (CyberwareRuntime.state(p).deployed && CyberwareRuntime.armed(p))
      CyberwareRuntime.action(p, 1);
    else if (p.getAttackStrengthScale(0) >= .9f) {
      p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
      p.attack(targets.getFirst());
      p.resetAttackStrengthTicker();
    } else return false;
    return true;
  }

  public static void tick(ServerPlayer p) {
    if (dev.cybernetics2077.net.NetRuntime.inNet(p)) return;
    if (!p.isAlive() || p.isSpectator()) return;
    var s = state(p);
    if (s.tick(
        p.getData(Cybernetics2077.CYBERWARE).capacityUsed(),
        CyberwareCapacity.limit(p),
        firstTicks(),
        secondTicks())) changed(p);
    if (s.stage() == 0) return;
    long now = p.server.overworld().getGameTime();
    if (now < s.episodeEnd && s.stage() >= 2 && CyberwareRuntime.usable(p)) {
      if (PsychosisEffects.pulse(now - s.episodeStart)) reflex(p);
      if ((now - s.episodeStart) % 6 == 0) stumble(p, s);
    }
    if (s.nextEpisode == 0) s.nextEpisode = now + 20L * PsychosisEffects.minimumInterval(s.stage());
    if (now < s.nextEpisode || !CyberwareRuntime.usable(p) || p.isPassenger() || p.isSleeping())
      return;
    s.nextEpisode =
        now
            + 20L
                * (PsychosisEffects.minimumInterval(s.stage())
                    + p.getRandom().nextInt(PsychosisEffects.intervalVariation(s.stage())));
    s.episodeStart = now;
    s.episodeEnd = now + PsychosisEffects.duration(s.stage());
    s.episodeSalt = p.getRandom().nextInt();
    stumble(p, s);
    if (s.stage() >= 2) reflex(p);
    CyberwareRuntime.broadcast(p);
  }

  private static void stumble(ServerPlayer p, CyberpsychosisState s) {
    if (p.isPassenger() || p.isSleeping()) return;
    if (p.onGround() && !p.getAbilities().flying && !p.isFallFlying() && !p.isSwimming()) {
      double angle = p.getYRot() * Math.PI / 180 + (s.episodeSalt % 2 == 0 ? 1 : -1) * Math.PI / 2;
      double amount = s.stage() == 1 ? .08 : s.stage() == 2 ? .20 : .32;
      Vec3 v = p.getDeltaMovement();
      p.setDeltaMovement(
          Math.clamp(v.x - Math.sin(angle) * amount, -.6, .6),
          v.y,
          Math.clamp(v.z + Math.cos(angle) * amount, -.6, .6));
      p.connection.send(new ClientboundSetEntityMotionPacket(p));
    }
  }

  @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
  public static void healing(net.neoforged.neoforge.event.entity.living.LivingHealEvent e) {
    if (e.getEntity() instanceof ServerPlayer p)
      e.setAmount(e.getAmount() * PsychosisEffects.healing(state(p).stage()));
  }

  @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
  public static void injury(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre e) {
    if (e.getEntity() instanceof ServerPlayer p)
      e.setNewDamage(
          (float)
              Math.min(
                  Float.MAX_VALUE,
                  e.getNewDamage() * (double) PsychosisEffects.incoming(state(p).stage())));
  }

  @SubscribeEvent
  public static void serverTick(ServerTickEvent.Post e) {
    for (var p : e.getServer().getPlayerList().getPlayers()) tick(p);
  }

  private CyberpsychosisRuntime() {}
}
