package dev.cybernetics2077.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Quiet health updates replace only the redundant vanilla health packet for a wound payment. */
@Mixin(ServerPlayer.class)
public interface DeferredHealthAccess {
  @Accessor("lastSentHealth")
  void cybernetics$quietHealth(float health);
}
