package dev.cybernetics2077.psychosis;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** Separate from temporary combat state; death and logout never reset an irreversible stage. */
public final class CyberpsychosisState extends CyberpsychosisProgress
    implements INBTSerializable<CompoundTag> {
  public long nextEpisode, episodeStart = -10000, episodeEnd;
  public int episodeSalt;

  @Override
  public CompoundTag serializeNBT(HolderLookup.Provider registries) {
    var t = new CompoundTag();
    t.putInt("stage", stage);
    t.putDouble("work", work);
    t.putInt("delay", delayTicks);
    t.putInt("doses", doses);
    t.putInt("doseCooldown", doseCooldown);
    t.putLong("nextEpisode", nextEpisode);
    // Motor episodes are transient. A saved session retains its progression and next episode.
    return t;
  }

  @Override
  public void deserializeNBT(HolderLookup.Provider registries, CompoundTag t) {
    stage = Math.clamp(t.getInt("stage"), 0, 3);
    double value = t.getDouble("work");
    work = Double.isFinite(value) ? Math.clamp(value, 0, 20.0 * 604800) : 0;
    delayTicks = Math.clamp(t.getInt("delay"), 0, 20 * 3600 * 20);
    doses = Math.clamp(t.getInt("doses"), 0, 20);
    doseCooldown = Math.clamp(t.getInt("doseCooldown"), 0, 72000);
    nextEpisode = Math.max(0, t.getLong("nextEpisode"));
    episodeStart = -10000;
    episodeEnd = 0;
  }
}
