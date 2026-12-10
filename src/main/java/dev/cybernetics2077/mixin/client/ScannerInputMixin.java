package dev.cybernetics2077.mixin.client;

import dev.cybernetics2077.client.ui.ScannerClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Minecraft.class)
public abstract class ScannerInputMixin {
  @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
  private void cybernetics$attack(CallbackInfoReturnable<Boolean> ci) {
    if (dev.cybernetics2077.client.net.NetClient.inside()) {
      if (ScannerClient.active()) ScannerClient.quickhack();
      ci.setReturnValue(false);
      return;
    }
    if (Minecraft.getInstance().player != null
        && (dev.cybernetics2077.combat.UltimateHacks.incapacitated(Minecraft.getInstance().player)
            || dev.cybernetics2077.net.NetRuntime.breaching(Minecraft.getInstance().player))) {
      ci.setReturnValue(false);
      return;
    }
    if (ScannerClient.active()) {
      ScannerClient.quickhack();
      ci.setReturnValue(false);
    } else if (dev.cybernetics2077.combat.MantisHands.occupied(Minecraft.getInstance().player)) {
      if (dev.cybernetics2077.client.mantis.CyberwareClient.active())
        dev.cybernetics2077.client.mantis.CyberwareClient.attack();
      ci.setReturnValue(false);
    }
  }

  @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
  private void cybernetics$mine(boolean held, CallbackInfo ci) {
    if (dev.cybernetics2077.client.net.NetClient.inside()) {
      ci.cancel();
      return;
    }
    if ((Minecraft.getInstance().player != null
            && dev.cybernetics2077.combat.UltimateHacks.incapacitated(
                Minecraft.getInstance().player))
        || ScannerClient.active()
        || dev.cybernetics2077.combat.MantisHands.occupied(Minecraft.getInstance().player))
      ci.cancel();
  }

  @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
  private void cybernetics$use(CallbackInfo ci) {
    if (dev.cybernetics2077.client.net.NetClient.touch()) {
      ci.cancel();
      return;
    }
    if (Minecraft.getInstance().player != null
        && (dev.cybernetics2077.combat.UltimateHacks.incapacitated(Minecraft.getInstance().player)
            || dev.cybernetics2077.net.NetRuntime.breaching(Minecraft.getInstance().player)))
      ci.cancel();
    else if (ScannerClient.active()) ci.cancel();
    else if (dev.cybernetics2077.combat.MantisHands.occupied(Minecraft.getInstance().player)) {
      if (dev.cybernetics2077.client.mantis.CyberwareClient.active())
        dev.cybernetics2077.client.mantis.CyberwareClient.charge();
      ci.cancel();
    } else if (Minecraft.getInstance().player != null
        && dev.cybernetics2077.cyberware.AugmentRuntime.berserk(Minecraft.getInstance().player))
      ci.cancel();
  }

  @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
  private void cybernetics$outline(Entity e, CallbackInfoReturnable<Boolean> ci) {
    if (ScannerClient.outlined(e)) ci.setReturnValue(true);
  }
}
