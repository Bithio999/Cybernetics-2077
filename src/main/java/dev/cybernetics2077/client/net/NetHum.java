package dev.cybernetics2077.client.net;

import dev.cybernetics2077.net.NetContent;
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
    super(NetContent.HUM.get(), SoundSource.AMBIENT, RandomSource.create());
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
    double distance = Math.abs(mc.player.getZ() - 128);
    float target = (float) (.12 + .55 * Math.exp(-distance / 54));
    volume += (target - volume) * .035f;
    pitch = 1;
  }

  public void stopLoop() {
    leaving = true;
  }
}
