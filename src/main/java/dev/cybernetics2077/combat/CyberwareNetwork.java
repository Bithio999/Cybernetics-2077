package dev.cybernetics2077.combat;

import dev.cybernetics2077.Cybernetics2077;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class CyberwareNetwork {
  public static Consumer<QuietHealth> quietHealth = p -> {};
  public static Consumer<CompoundTag> receiver = t -> {};
  public static java.util.function.Consumer<Ballistics> trajectory = p -> {};
  public static Consumer<Flight> flight = p -> {};
  public static Consumer<Rebound> rebound = p -> {};
  public static java.util.function.IntConsumer impact = i -> {};

  public record QuietHealth(int entity, float health) implements CustomPacketPayload {
    public static final Type<QuietHealth> TYPE = new Type<>(Cybernetics2077.id("quiet_health"));
    public static final StreamCodec<RegistryFriendlyByteBuf, QuietHealth> CODEC =
        StreamCodec.of(
            (b, p) -> {
              b.writeVarInt(p.entity);
              b.writeFloat(p.health);
            },
            b -> new QuietHealth(b.readVarInt(), b.readFloat()));

    public Type<QuietHealth> type() {
      return TYPE;
    }
  }

  public record Action(int kind) implements CustomPacketPayload {
    public static final Type<Action> TYPE = new Type<>(Cybernetics2077.id("cyberware_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC =
        StreamCodec.of((b, p) -> b.writeVarInt(p.kind), b -> new Action(b.readVarInt()));

    @Override
    public Type<Action> type() {
      return TYPE;
    }
  }

  public record Hack(int target, int kind) implements CustomPacketPayload {
    public Hack(int target) {
      this(target, dev.cybernetics2077.deck.QuickhackKind.SHORT_CIRCUIT.ordinal());
    }

    public static final Type<Hack> TYPE = new Type<>(Cybernetics2077.id("quickhack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Hack> CODEC =
        StreamCodec.of(
            (b, p) -> {
              b.writeVarInt(p.target);
              b.writeVarInt(p.kind);
            },
            b -> new Hack(b.readVarInt(), b.readVarInt()));

    @Override
    public Type<Hack> type() {
      return TYPE;
    }
  }

  public record State(CompoundTag data) implements CustomPacketPayload {
    public static final Type<State> TYPE = new Type<>(Cybernetics2077.id("cyberware_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC =
        StreamCodec.of((b, p) -> b.writeNbt(p.data), b -> new State(b.readNbt()));

    @Override
    public Type<State> type() {
      return TYPE;
    }
  }

  public record Impact(int target) implements CustomPacketPayload {
    public static final Type<Impact> TYPE = new Type<>(Cybernetics2077.id("short_circuit_impact"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Impact> CODEC =
        StreamCodec.of((b, p) -> b.writeVarInt(p.target), b -> new Impact(b.readVarInt()));

    @Override
    public Type<Impact> type() {
      return TYPE;
    }
  }

  public record Ballistics(
      int entity,
      java.util.UUID uuid,
      double x,
      double y,
      double z,
      double vx,
      double vy,
      double vz,
      long tick)
      implements CustomPacketPayload {
    public Ballistics(
        int entity,
        java.util.UUID uuid,
        double x,
        double y,
        double z,
        double vx,
        double vy,
        double vz) {
      this(entity, uuid, x, y, z, vx, vy, vz, -1);
    }

    public static final Type<Ballistics> TYPE = new Type<>(Cybernetics2077.id("ballistics"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Ballistics> CODEC =
        StreamCodec.of(
            (b, p) -> {
              b.writeVarInt(p.entity);
              b.writeUUID(p.uuid);
              b.writeDouble(p.x);
              b.writeDouble(p.y);
              b.writeDouble(p.z);
              b.writeDouble(p.vx);
              b.writeDouble(p.vy);
              b.writeDouble(p.vz);
              b.writeLong(p.tick);
            },
            b ->
                new Ballistics(
                    b.readVarInt(),
                    b.readUUID(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readLong()));

    public Type<Ballistics> type() {
      return TYPE;
    }
  }

  public record Rebound(
      java.util.UUID uuid, double x, double y, double z, double tx, double ty, double tz)
      implements CustomPacketPayload {
    public static final Type<Rebound> TYPE = new Type<>(Cybernetics2077.id("rebound"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Rebound> CODEC =
        StreamCodec.of(
            (b, p) -> {
              b.writeUUID(p.uuid);
              b.writeDouble(p.x);
              b.writeDouble(p.y);
              b.writeDouble(p.z);
              b.writeDouble(p.tx);
              b.writeDouble(p.ty);
              b.writeDouble(p.tz);
            },
            b ->
                new Rebound(
                    b.readUUID(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble()));

    public Type<Rebound> type() {
      return TYPE;
    }
  }

  public record Flight(
      int entity,
      java.util.UUID uuid,
      long tick,
      double px,
      double py,
      double pz,
      double x,
      double y,
      double z,
      double vx,
      double vy,
      double vz,
      float pace,
      float age,
      boolean ended,
      boolean bounced)
      implements CustomPacketPayload {
    public static final Type<Flight> TYPE = new Type<>(Cybernetics2077.id("bullet_flight"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Flight> CODEC =
        StreamCodec.of(
            (b, p) -> {
              b.writeVarInt(p.entity);
              b.writeUUID(p.uuid);
              b.writeLong(p.tick);
              b.writeDouble(p.px);
              b.writeDouble(p.py);
              b.writeDouble(p.pz);
              b.writeDouble(p.x);
              b.writeDouble(p.y);
              b.writeDouble(p.z);
              b.writeDouble(p.vx);
              b.writeDouble(p.vy);
              b.writeDouble(p.vz);
              b.writeFloat(p.pace);
              b.writeFloat(p.age);
              b.writeBoolean(p.ended);
              b.writeBoolean(p.bounced);
            },
            b ->
                new Flight(
                    b.readVarInt(),
                    b.readUUID(),
                    b.readLong(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readDouble(),
                    b.readFloat(),
                    b.readFloat(),
                    b.readBoolean(),
                    b.readBoolean()));

    public Type<Flight> type() {
      return TYPE;
    }
  }

  public static void register(RegisterPayloadHandlersEvent e) {
    var r = e.registrar("16");
    r.playToClient(
        QuietHealth.TYPE, QuietHealth.CODEC, (p, c) -> c.enqueueWork(() -> quietHealth.accept(p)));
    r.playToClient(Flight.TYPE, Flight.CODEC, (p, c) -> c.enqueueWork(() -> flight.accept(p)));
    r.playToClient(Rebound.TYPE, Rebound.CODEC, (p, c) -> c.enqueueWork(() -> rebound.accept(p)));
    r.playToClient(
        Ballistics.TYPE, Ballistics.CODEC, (p, c) -> c.enqueueWork(() -> trajectory.accept(p)));
    r.playToServer(
        Action.TYPE,
        Action.CODEC,
        (p, c) ->
            c.enqueueWork(
                () -> {
                  if (c.player() instanceof ServerPlayer s) CyberwareRuntime.action(s, p.kind);
                }));
    r.playToServer(
        Hack.TYPE,
        Hack.CODEC,
        (p, c) ->
            c.enqueueWork(
                () -> {
                  if (c.player() instanceof ServerPlayer s)
                    CyberwareRuntime.queue(s, p.target, p.kind);
                }));
    r.playToClient(
        State.TYPE,
        State.CODEC,
        (p, c) ->
            c.enqueueWork(
                () -> {
                  if (p.data != null) receiver.accept(p.data);
                }));
    r.playToClient(
        Impact.TYPE, Impact.CODEC, (p, c) -> c.enqueueWork(() -> impact.accept(p.target)));
  }
}
