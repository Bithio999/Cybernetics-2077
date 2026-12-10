package dev.cybernetics2077.forbidden;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

public final class ForbiddenState implements INBTSerializable<CompoundTag> {
  public CompoundTag data = new CompoundTag();

  public CompoundTag serializeNBT(HolderLookup.Provider p) {
    return data.copy();
  }

  public void deserializeNBT(HolderLookup.Provider p, CompoundTag t) {
    data = t.copy();
  }
}
