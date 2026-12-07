package dev.cybernetics2077.net;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** Serialized recovery checkpoint: the real inventory never leaves the player. */
public final class NetSession implements INBTSerializable<CompoundTag> {
  public CompoundTag data = new CompoundTag();

  public boolean active() {
    return data.getBoolean("active");
  }

  public int relays() {
    return data.getInt("relays");
  }

  public float corruption() {
    return data.getFloat("corruption");
  }

  public boolean archiveRecovered() {
    return data.getBoolean("recovered");
  }

  @Override
  public CompoundTag serializeNBT(HolderLookup.Provider p) {
    return data.copy();
  }

  @Override
  public void deserializeNBT(HolderLookup.Provider p, CompoundTag t) {
    data = t.copy();
    data.putFloat("corruption", NetRules.clampCorruption(data.getFloat("corruption")));
  }
}
