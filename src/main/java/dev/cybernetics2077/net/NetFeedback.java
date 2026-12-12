package dev.cybernetics2077.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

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
    if (status.equals("QUEUED")) NetSound.NET_UPLOAD.play(p, .35f, 1);
    else if (!status.equals("COMPLETE") && now >= s.getLong("netErrorReady")) {
      NetSound.NET_REJECT.play(p, .43f, 1);
      s.putLong("netErrorReady", now + 8);
    }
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
