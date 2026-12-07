package dev.cybernetics2077.net;

import dev.cybernetics2077.Cybernetics2077;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class NetNetwork {
  public static Consumer<CompoundTag> receiver = t -> {};

  public record View(CompoundTag data) implements CustomPacketPayload {
    public static final Type<View> TYPE = new Type<>(Cybernetics2077.id("net_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC =
        StreamCodec.of((b, p) -> b.writeNbt(p.data), b -> new View(b.readNbt()));

    public Type<View> type() {
      return TYPE;
    }
  }

  public record Command(int action) implements CustomPacketPayload {
    public static final Type<Command> TYPE = new Type<>(Cybernetics2077.id("net_command"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Command> CODEC =
        StreamCodec.of((b, p) -> b.writeVarInt(p.action), b -> new Command(b.readVarInt()));

    public Type<Command> type() {
      return TYPE;
    }
  }

  public static void register(RegisterPayloadHandlersEvent e) {
    var r = e.registrar("1");
    r.playToClient(
        View.TYPE,
        View.CODEC,
        (p, c) ->
            c.enqueueWork(
                () -> {
                  if (p.data != null) receiver.accept(p.data);
                }));
    r.playToServer(
        Command.TYPE,
        Command.CODEC,
        (p, c) ->
            c.enqueueWork(
                () -> {
                  if (c.player() instanceof ServerPlayer player)
                    NetRuntime.command(player, p.action);
                }));
  }

  public static void open(ServerPlayer p, BlockPos pos) {
    var s = p.getData(NetContent.SESSION.get()).data;
    s.putLong("terminal", pos.asLong());
    s.putString("terminalDim", p.level().dimension().location().toString());
    var t = NetRuntime.snapshot(p);
    t.putBoolean("open", true);
    t.putString("screen", "terminal");
    PacketDistributor.sendToPlayer(p, new View(t));
  }

  public static void send(ServerPlayer p) {
    PacketDistributor.sendToPlayer(p, new View(NetRuntime.snapshot(p)));
  }

  private NetNetwork() {}
}
