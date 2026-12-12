package dev.cybernetics2077.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;

/** Short, authoritative acknowledgements, independent of the encounter dialogue. */
public final class NetFeedback {
  public static void show(ServerPlayer p, int node, String status, String message) {
    var s = NetRuntime.data(p);
    var f = new CompoundTag();
    long now = p.level().getGameTime();
    f.putInt("node", node);
    f.putString("status", status);
    f.putString("message", message);
    f.putLong("at", now);
    f.putLong("until", now + (status.equals("QUEUED") ? 20 : 50));
    s.put("toolFeedback", f);
    if (!status.equals("QUEUED"))
      p.playNotifySound(
          status.equals("COMPLETE")
              ? SoundEvents.NOTE_BLOCK_CHIME.value()
              : SoundEvents.NOTE_BLOCK_BASS.value(),
          SoundSource.PLAYERS,
          .35f,
          status.equals("COMPLETE") ? 1.5f : .7f);
    NetNetwork.send(p);
  }

  public static CompoundTag result(CompoundTag s) {
    var result = new CompoundTag();
    for (String key :
        new String[] {
          "progress", "route", "disabled", "anchorUntil", "phaseAt", "demoStart", "carrying", "done"
        }) if (s.contains(key)) result.put(key, s.get(key).copy());
    return result;
  }

  public static int context(CompoundTag s, int node, boolean crouching) {
    int k = s.getInt("kind");
    return k == 2 && node >= 5
        ? 3
        : (k == 2 && node == 4 || k == 1 && node >= 4 || k == 0 && node < 6 && crouching) ? 2 : 1;
  }

  public static String action(CompoundTag s, int node, boolean crouching) {
    return switch (context(s, node, crouching)) {
      case 2 -> "ANCHOR";
      case 3 -> "PHASE SHIFT";
      default -> "LINK";
    };
  }

  private NetFeedback() {}
}
