package dev.cybernetics2077.combat;

import dev.cybernetics2077.Cybernetics2077;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class UltimateNetwork {
  public static Consumer<CompoundTag> receiver = t -> {};

  public record Status(CompoundTag data) implements CustomPacketPayload {
    public static final Type<Status> TYPE = new Type<>(Cybernetics2077.id("ultimate_status"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC =
        StreamCodec.of((b, p) -> b.writeNbt(p.data), b -> new Status(b.readNbt()));

    @Override
    public Type<Status> type() {
      return TYPE;
    }
  }

  public static void register(RegisterPayloadHandlersEvent e) {
    e.registrar("1")
        .playToClient(
            Status.TYPE,
            Status.CODEC,
            (p, c) ->
                c.enqueueWork(
                    () -> {
                      if (p.data != null) receiver.accept(p.data);
                    }));
  }

  private UltimateNetwork() {}
}
