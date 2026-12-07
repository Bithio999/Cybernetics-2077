package dev.cybernetics2077.combat;

import dev.cybernetics2077.Cybernetics2077;
import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

/** Entity-only blasts. Never calls Level.explode, ignites terrain or touches block states. */
public final class ExplosivePayloads {
  public record Payload(float radius, float damage, String name, Runnable consume) {}

  public static Payload find(LivingEntity target) {
    if (target instanceof Player p) {
      for (var stack : p.getInventory().items) {
        var found = item(stack);
        if (found != null) return found;
      }
      var off = item(p.getInventory().offhand.getFirst());
      if (off != null) return off;
    } else {
      for (var slot : EquipmentSlot.values()) {
        var found = item(target.getItemBySlot(slot));
        if (found != null) return found;
      }
      var pocket = target.getPersistentData().getCompound("cybernetics2077:grenade");
      if (pocket.getInt("count") > 0)
        return new Payload(
            5, 36, "F-GX Frag Grenade", () -> pocket.putInt("count", pocket.getInt("count") - 1));
    }
    return null;
  }

  public static Payload item(ItemStack stack) {
    if (stack.isEmpty()) return null;
    if (stack.is(Cybernetics2077.FRAG_GRENADE.get()))
      return new Payload(5, 36, "F-GX Frag Grenade", () -> stack.shrink(1));
    if (stack.is(Items.TNT)) return new Payload(8, 57, "TNT", () -> stack.shrink(1));
    if (stack.is(Items.END_CRYSTAL))
      return new Payload(12, 85, "End Crystal", () -> stack.shrink(1));
    return dev.cybernetics2077.compat.TacZCompat.explosivePayload(stack);
  }

  public static int blast(LivingEntity owner, Vec3 center, float radius, float damage) {
    if (!(owner.level() instanceof ServerLevel level)) return 0;
    radius = Math.clamp(radius, 1, 16);
    damage = Math.clamp(damage, 0, 512);
    level.sendParticles(
        ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
    level.sendParticles(
        ParticleTypes.SMOKE, center.x, center.y, center.z, 20, radius * .2, .4, radius * .2, .06);
    level.playSound(
        null,
        net.minecraft.core.BlockPos.containing(center),
        SoundEvents.GENERIC_EXPLODE.value(),
        SoundSource.HOSTILE,
        1,
        .85f);
    var type =
        level
            .registryAccess()
            .registryOrThrow(Registries.DAMAGE_TYPE)
            .getHolderOrThrow(
                ResourceKey.create(Registries.DAMAGE_TYPE, Cybernetics2077.id("detonate_grenade")));
    int hits = 0;
    for (var t :
        level.getEntitiesOfClass(
            LivingEntity.class,
            new net.minecraft.world.phys.AABB(center, center).inflate(radius),
            e -> NeuralActors.canAttack(owner, e))) {
      double distance = t.getBoundingBox().getCenter().distanceTo(center);
      if (distance > radius) continue;
      float exposure = net.minecraft.world.level.Explosion.getSeenPercent(center, t);
      if (exposure <= 0) continue;
      float amount = damage * exposure * (float) (1 - .8 * distance / radius);
      if (t.hurt(new DamageSource(type, owner, owner), amount)) {
        var away = t.position().subtract(center);
        if (away.lengthSqr() > .001) t.knockback(.7 * (1 - distance / radius), -away.x, -away.z);
        hits++;
      }
    }
    return hits;
  }

  private ExplosivePayloads() {}
}
