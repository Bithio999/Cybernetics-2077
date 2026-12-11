package dev.cybernetics2077.net;

import java.util.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** An original bounded encounter: observed movement becomes a telegraphed attack vector. */
public final class RogueAI extends PathfinderMob {
  private static final EntityDataAccessor<Integer>
      PHASE = SynchedEntityData.defineId(RogueAI.class, EntityDataSerializers.INT),
      AGE = SynchedEntityData.defineId(RogueAI.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Float>
      TARGET_X = SynchedEntityData.defineId(RogueAI.class, EntityDataSerializers.FLOAT),
      TARGET_Z = SynchedEntityData.defineId(RogueAI.class, EntityDataSerializers.FLOAT);
  private static final EntityDataAccessor<Boolean> GUARD =
      SynchedEntityData.defineId(RogueAI.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Integer> KIND =
      SynchedEntityData.defineId(RogueAI.class, EntityDataSerializers.INT);

  public int kind() {
    return entityData.get(KIND);
  }

  public void kind(int value) {
    entityData.set(KIND, Math.clamp(value, 0, 2));
    setCustomName(Component.literal(dev.cybernetics2077.forbidden.ForbiddenKind.byIndex(value).ai));
  }

  private UUID owner;
  private boolean hostile;

  public RogueAI(EntityType<? extends RogueAI> type, Level l) {
    super(type, l);
    setNoGravity(true);
    setPersistenceRequired();
    xpReward = 0;
    setCustomName(Component.literal("PALINODE // A17"));
  }

  public static AttributeSupplier.Builder attributes() {
    return Mob.createMobAttributes()
        .add(Attributes.MAX_HEALTH, 480)
        .add(Attributes.ARMOR, 8)
        .add(Attributes.ATTACK_DAMAGE, 8)
        .add(Attributes.MOVEMENT_SPEED, .25)
        .add(Attributes.KNOCKBACK_RESISTANCE, 1)
        .add(Attributes.FOLLOW_RANGE, 64);
  }

  @Override
  protected void defineSynchedData(SynchedEntityData.Builder b) {
    super.defineSynchedData(b);
    b.define(KIND, 0);
    b.define(GUARD, false);
    b.define(PHASE, 0);
    b.define(AGE, 0);
    b.define(TARGET_X, 0f);
    b.define(TARGET_Z, 240f);
  }

  public int phase() {
    return entityData.get(PHASE);
  }

  public int pulseAge() {
    return entityData.get(AGE);
  }

  public float targetX() {
    return entityData.get(TARGET_X);
  }

  public float targetZ() {
    return entityData.get(TARGET_Z);
  }

  public boolean guardian() {
    return entityData.get(GUARD);
  }

  public void guardian(boolean value) {
    entityData.set(GUARD, value);
    if (value) {
      setCustomName(Component.literal("BLACKWALL // SENTINEL"));
      getAttribute(Attributes.MAX_HEALTH).setBaseValue(120);
      setHealth(120);
      xpReward = 0;
      hostile(true);
    }
  }

  public UUID owner() {
    return owner;
  }

  public void owner(UUID id) {
    owner = id;
  }

  public boolean hostile() {
    return level().isClientSide ? phase() != 0 : hostile;
  }

  public void hostile(boolean value) {
    hostile = value;
    entityData.set(PHASE, value ? 1 : 0);
    entityData.set(AGE, 0);
  }

  @Override
  public boolean isPushable() {
    return false;
  }

  @Override
  protected void registerGoals() {}

  @Override
  public void tick() {
    super.tick();
    setDeltaMovement(Vec3.ZERO);
    if (level().isClientSide) return;
    if (!(level() instanceof ServerLevel l) || owner == null) return;
    var p = NetRuntime.player(l, owner);
    if (p == null
        || !p.isAlive()
        || p.level() != level()
        || !p.getData(NetContent.SESSION.get()).active()) {
      discard();
      return;
    }
    var session = p.getData(NetContent.SESSION.get()).data;
    String slot = guardian() ? "sentinel" : "rogue";
    if (!session.hasUUID(slot) || !session.getUUID(slot).equals(getUUID())) {
      discard();
      return;
    }
    if (kind() == 2 && !guardian()) {
      var pose = NetEncounter.serpent(p);
      setPos(pose.eye().x, pose.eye().y - .5, pose.eye().z);
      setYRot((float) Math.toDegrees(Math.atan2(-pose.forward().x, pose.forward().z)));
    } else lookAt(p, 40, 40);
    entityData.set(AGE, entityData.get(AGE) + 1);
    if (!guardian()) {
      long n = l.getGameTime();
      entityData.set(
          PHASE,
          kind() == 2 && !session.getBoolean("done")
              ? (session.getLong("impactAt") > n ? session.getInt("pattern") : 3)
              : 0);
      entityData.set(TARGET_X, (float) session.getDouble("aimX"));
      entityData.set(TARGET_Z, (float) session.getDouble("aimZ"));
    }
  }

  private static net.minecraft.core.BlockPos BlockPos(Vec3 v) {
    return net.minecraft.core.BlockPos.containing(v);
  }

  @Override
  public boolean hurt(DamageSource source, float amount) {
    if (!level().isClientSide
        && amount > 0
        && source.getEntity() instanceof net.minecraft.world.entity.player.Player
        && !hostile) hostile(true);
    return false;
  }

  @Override
  public void die(DamageSource source) {
    super.die(source);
    if (level() instanceof ServerLevel l && owner != null) {
      var p = NetRuntime.player(l, owner);
      if (p != null && !guardian()) NetRuntime.defeated(p, this);
    }
  }

  @Override
  public void addAdditionalSaveData(CompoundTag t) {
    super.addAdditionalSaveData(t);
    if (owner != null) t.putUUID("LinkOwner", owner);
    t.putInt("RogueKind", kind());
    t.putBoolean("Sentinel", guardian());
    t.putBoolean("Hostile", hostile);
    t.putInt("PatternAge", entityData.get(AGE));
    t.putInt("PatternPhase", phase());
    t.putFloat("AimX", targetX());
    t.putFloat("AimZ", targetZ());
  }

  @Override
  public void readAdditionalSaveData(CompoundTag t) {
    super.readAdditionalSaveData(t);
    if (t.hasUUID("LinkOwner")) owner = t.getUUID("LinkOwner");
    kind(t.getInt("RogueKind"));
    guardian(t.getBoolean("Sentinel"));
    hostile = t.getBoolean("Hostile");
    entityData.set(AGE, Math.max(0, t.getInt("PatternAge")));
    entityData.set(PHASE, Math.clamp(t.getInt("PatternPhase"), 0, 3));
    entityData.set(TARGET_X, t.getFloat("AimX"));
    entityData.set(TARGET_Z, t.getFloat("AimZ"));
  }
}
