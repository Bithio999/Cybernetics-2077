package dev.cybernetics2077.net;

import dev.cybernetics2077.Cybernetics2077;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Private session cues. A single completion sound replaces the generic chime for each upload. */
public enum NetSound {
  BLACKWALL_AMBIENCE,
  BLACKWALL_BREACH,
  BLACKWALL_TOUCH,
  BLACKWALL_TRANSFER,
  NET_UPLOAD,
  NET_REJECT,
  NET_ANCHOR,
  NET_PHASE,
  NET_SECURED,
  PALINODE_MEMORY,
  PALINODE_WARNING,
  PALINODE_SURGE,
  PALINODE_HIT,
  MERCATOR_PACKET,
  MERCATOR_DELIVERY,
  MERCATOR_GATE,
  MERCATOR_WARNING,
  VORAX_LOCK,
  VORAX_SEAL;

  private final Supplier<SoundEvent> event;

  private static final class Registry {
    static final DeferredRegister<SoundEvent> SOUNDS =
        DeferredRegister.create(Registries.SOUND_EVENT, Cybernetics2077.ID);
  }

  NetSound() {
    String id = name().toLowerCase(Locale.ROOT);
    event =
        Registry.SOUNDS.register(
            id, () -> SoundEvent.createVariableRangeEvent(Cybernetics2077.id(id)));
  }

  static void register(IEventBus bus) {
    Registry.SOUNDS.register(bus);
  }

  public SoundEvent event() {
    return event.get();
  }

  public void play(ServerPlayer p, float volume, float pitch) {
    p.playNotifySound(
        event(),
        this == BLACKWALL_TOUCH || this == BLACKWALL_TRANSFER
            ? SoundSource.AMBIENT
            : SoundSource.PLAYERS,
        volume,
        pitch);
  }

  static float memoryPitch(int node) {
    return switch (node) {
      case 0 -> .75f;
      case 1 -> .891f;
      case 2 -> 1f;
      case 3 -> 1.125f;
      case 4 -> 1.335f;
      default -> 1.5f;
    };
  }

  static void completed(ServerPlayer p, int tool, int node) {
    var s = NetRuntime.data(p);
    if (s.getBoolean("done")) NET_SECURED.play(p, .64f, 1);
    else if (tool == 2) NET_ANCHOR.play(p, .5f, 1);
    else if (tool == 3) NET_PHASE.play(p, .52f, 1);
    else
      switch (s.getInt("kind")) {
        case 0 -> PALINODE_MEMORY.play(p, .48f, node == 6 ? .62f : memoryPitch(node));
        case 1 -> {
          if (node == 0) MERCATOR_PACKET.play(p, .47f, s.getBoolean("carrying") ? 1 : .76f);
          else MERCATOR_DELIVERY.play(p, .55f, 1);
        }
        case 2 -> VORAX_SEAL.play(p, .56f, 1);
      }
  }
}
