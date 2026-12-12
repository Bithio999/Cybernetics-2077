package dev.cybernetics2077.client.net;

import dev.cybernetics2077.net.NetSound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** One low-frequency loop per client, with a smooth approach rather than stacked sound entities. */
final class NetHum extends AbstractTickableSoundInstance {
  private boolean leaving;

  @Override
  public boolean canStartSilent() {
    return true;
  }

  NetHum() {
    super(NetSound.BLACKWALL_AMBIENCE.event(), SoundSource.AMBIENT, RandomSource.create());
    looping = true;
    delay = 0;
    relative = true;
    attenuation = Attenuation.NONE;
    volume = 0;
  }

  @Override
  public void tick() {
    var mc = Minecraft.getInstance();
    if (leaving || !NetClient.inside() || mc.player == null) {
      volume *= .7f;
      if (volume < .004f) stop();
      return;
    }
    var state = NetClient.state;
    boolean arena = state.getBoolean("arena");
    double distance = Math.abs(mc.player.getZ() - (arena ? 208 : 128));
    double target =
        arena ? .10 + .22 * Math.exp(-distance / 16) : .14 + .48 * Math.exp(-distance / 36);
    // Leave room for the contact transient, transfer and memory tones.
    if (state.getLong("crossEnd") > mc.level.getGameTime()) target *= .27;
    volume += (target - volume) * (target < volume ? .19f : .052f);
    pitch = 1;
  }

  public void stopLoop() {
    leaving = true;
  }
}
