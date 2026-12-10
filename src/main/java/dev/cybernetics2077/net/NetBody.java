package dev.cybernetics2077.net;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;

/**
 * Physical anchor. Damage returns to the real player through their normal armor/implant pipeline.
 */
public final class NetBody extends PathfinderMob {
  private static final EntityDataAccessor<Optional<UUID>> OWNER =
      SynchedEntityData.defineId(NetBody.class, EntityDataSerializers.OPTIONAL_UUID);

  public NetBody(EntityType<? extends NetBody> type, Level level) {
    super(type, level);
    setNoAi(true);
    setPersistenceRequired();
  }

  public static AttributeSupplier.Builder attributes() {
    return Mob.createMobAttributes()
        .add(Attributes.MAX_HEALTH, 20)
        .add(Attributes.MOVEMENT_SPEED, 0);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder b) {
    super.defineSynchedData(b);
    b.define(OWNER, Optional.empty());
  }

  public UUID owner() {
    return entityData.get(OWNER).orElse(null);
  }

  public void owner(UUID id) {
    entityData.set(OWNER, Optional.of(id));
  }

  @Override
  public boolean hurt(DamageSource source, float amount) {
    if (level().isClientSide || amount <= 0) return false;
    if (level() instanceof ServerLevel l && owner() != null) {
      var p = NetRuntime.player(l, owner());
      if (p != null && p.getData(NetContent.SESSION.get()).active()) {
        NetRuntime.finish(p, "PHYSICAL ANCHOR COMPROMISED");
        return p.hurt(source, amount);
      }
    }
    return false;
  }

  @Override
  public net.minecraft.world.scores.PlayerTeam getTeam() {
    if (level() instanceof ServerLevel l && owner() != null) {
      var p = NetRuntime.player(l, owner());
      if (p != null) return p.getTeam();
    }
    return super.getTeam();
  }

  @Override
  public boolean canBeLeashed() {
    return false;
  }

  @Override
  public boolean canPickUpLoot() {
    return false;
  }

  @Override
  public void addAdditionalSaveData(CompoundTag t) {
    super.addAdditionalSaveData(t);
    if (owner() != null) t.putUUID("LinkOwner", owner());
  }

  @Override
  public void readAdditionalSaveData(CompoundTag t) {
    super.readAdditionalSaveData(t);
    if (t.hasUUID("LinkOwner")) owner(t.getUUID("LinkOwner"));
  }

  @Override
  public void tick() {
    super.tick();
    setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    if (!level().isClientSide && tickCount % 100 == 0 && level() instanceof ServerLevel l) {
      var p = owner() == null ? null : NetRuntime.player(l, owner());
      if (p == null
          || !p.getData(NetContent.SESSION.get()).active()
          || !p.getData(NetContent.SESSION.get()).data.hasUUID("body")
          || !p.getData(NetContent.SESSION.get()).data.getUUID("body").equals(getUUID())) discard();
      else {
        var physical = p.getData(NetContent.SESSION.get()).data.getCompound("physical");
        getAttribute(Attributes.MAX_HEALTH)
            .setBaseValue(physical.isEmpty() ? p.getMaxHealth() : physical.getFloat("maxHealth"));
        setHealth(physical.isEmpty() ? p.getHealth() : physical.getFloat("health"));
        for (var mob : l.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(16)))
          if ((mob instanceof net.minecraft.world.entity.monster.Zombie
                  || mob instanceof net.minecraft.world.entity.monster.AbstractSkeleton
                  || mob instanceof net.minecraft.world.entity.monster.Spider
                  || mob instanceof net.minecraft.world.entity.monster.Creeper)
              && mob.getTarget() == null
              && mob.hasLineOfSight(this)
              && !isAlliedTo(mob)) mob.setTarget(this);
      }
    }
  }
}
