package dev.cybernetics2077.combat;

import dev.cybernetics2077.Cybernetics2077;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

public final class FragGrenade extends ThrowableItemProjectile {
  private int fuse = 40;

  public FragGrenade(EntityType<? extends FragGrenade> type, Level level) {
    super(type, level);
  }

  @Override
  protected Item getDefaultItem() {
    return Cybernetics2077.FRAG_GRENADE.get();
  }

  @Override
  public void tick() {
    super.tick();
    if (!level().isClientSide && --fuse <= 0) {
      if (getOwner() instanceof LivingEntity owner)
        ExplosivePayloads.blast(owner, position(), 5, 36);
      discard();
    }
  }

  @Override
  protected void onHitBlock(BlockHitResult hit) {
    var n = net.minecraft.world.phys.Vec3.atLowerCornerOf(hit.getDirection().getNormal());
    var v = getDeltaMovement();
    setPos(hit.getLocation().add(n.scale(.025)));
    setDeltaMovement(v.subtract(n.scale(2 * v.dot(n))).scale(.28));
  }

  @Override
  protected void onHitEntity(EntityHitResult hit) {
    setDeltaMovement(getDeltaMovement().scale(-.15));
  }

  @Override
  public void addAdditionalSaveData(CompoundTag t) {
    super.addAdditionalSaveData(t);
    t.putInt("Fuse", fuse);
  }

  @Override
  public void readAdditionalSaveData(CompoundTag t) {
    super.readAdditionalSaveData(t);
    fuse = t.contains("Fuse") ? Math.clamp(t.getInt("Fuse"), 1, 40) : 40;
  }
}
