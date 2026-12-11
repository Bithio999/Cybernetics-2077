package dev.cybernetics2077.net;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.phys.Vec3;

/**
 * Fixed, server-resolved destinations: a virtual traversal program, never free-coordinate travel.
 */
public final class NetPhase {
  public static final int RANGE = 28, COOLDOWN = 100;

  public static Vec3 destination(ServerPlayer p, int index) {
    return VoraxArena.landing(index - VoraxArena.FIRST_NODE).add(NetEncounter.origin(p), 0, 0);
  }

  public static boolean valid(ServerPlayer p, int index, boolean explain) {
    var s = NetRuntime.data(p);
    String failure = null;
    if (!NetDeck.available(p) || s.getInt("kind") != 2 || index < 5 || index >= NetArena.count(2))
      failure = "Aim at a cyan phase node.";
    else if (p.level().getGameTime() < s.getLong("phaseReady"))
      failure = "Phase Shift is recharging.";
    else if (p.getEyePosition().distanceTo(NetEncounter.node(p, index)) > RANGE
        || !NetEncounter.reachable(p, index)) failure = "Phase node out of range or behind cover.";
    else {
      Vec3 at = destination(p, index);
      var floor = BlockPos.containing(at).below();
      if (!p.level().getBlockState(floor).isCollisionShapeFullBlock(p.level(), floor)
          || !p.level().noCollision(p, p.getBoundingBox().move(at.subtract(p.position()))))
        failure = "Arrival pad obstructed.";
    }
    if (failure != null && explain) {
      s.putString("info", "PHASE SHIFT // " + failure);
      NetNetwork.send(p);
    }
    return failure == null;
  }

  public static boolean shift(ServerPlayer p, int index) {
    if (!valid(p, index, true)) return false;
    var s = NetRuntime.data(p);
    long now = p.level().getGameTime();
    Vec3 from = p.position(), to = destination(p, index);
    p.teleportTo(p.serverLevel(), to.x, to.y, to.z, Set.of(), p.getYRot(), p.getXRot());
    p.setDeltaMovement(Vec3.ZERO);
    p.fallDistance = 0;
    s.putLong("phaseReady", now + COOLDOWN);
    s.putLong("phaseAt", now);
    s.putInt("phaseNode", index);
    s.putString("info", "PHASE LINKED // Deck " + ((index - 5) / 3 + 1) + " · Trace retained");
    for (Vec3 v : new Vec3[] {from, to}) {
      p.serverLevel()
          .sendParticles(ParticleTypes.ELECTRIC_SPARK, v.x, v.y + 1, v.z, 22, .35, .75, .35, .06);
      p.serverLevel()
          .playSound(
              null, v.x, v.y, v.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .45f, 1.6f);
    }
    NetNetwork.send(p);
    return true;
  }

  private NetPhase() {}
}
