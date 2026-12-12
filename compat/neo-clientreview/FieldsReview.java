package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.net.*;
import java.nio.file.*;
import java.util.Set;
import net.minecraft.client.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Music routing, crossing cues and hazard rendering. Only included in local review builds. */
final class FieldsReview {
  private static int time;
  private static volatile Throwable failure;

  private static void server(java.util.function.Consumer<ServerPlayer> fn) {
    var mc = Minecraft.getInstance();
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                fn.accept(
                    mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));
              } catch (Throwable t) {
                failure = t;
              }
            });
  }

  private static void view(ServerPlayer p, Vec3 eye, Vec3 focus) {
    int x = NetRuntime.data(p).getInt("arenaX");
    p.teleportTo(p.serverLevel(), x + eye.x, eye.y - p.getEyeHeight(), eye.z, Set.of(), 0, 0);
    p.setNoGravity(true);
    p.setDeltaMovement(Vec3.ZERO);
    p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, focus.add(x, 0, 0));
    NetNetwork.send(p);
  }

  private static final Set<String> played = new java.util.concurrent.ConcurrentSkipListSet<>();

  static void shot(Path out, String name) {
    Screenshot.grab(
        out.toFile(), name + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> {});
  }

  static void tick(int ignored, Path out) throws Exception {
    if (failure != null) throw new IllegalStateException("Fields review", failure);
    var mc = Minecraft.getInstance();
    if (mc.getOverlay() != null || mc.isPaused()) return;
    time++;
    var music = net.minecraft.sounds.Musics.GAME;
    if (time == 1) {
      Files.createDirectories(out.resolve("surge"));
      org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1280, 720);
      mc.options.guiScale().set(2);
      mc.resizeDisplay();
      mc.getSoundManager()
          .addListener(
              (sound, event, range) -> {
                if (sound.getLocation().getNamespace().equals("cybernetics2077"))
                  played.add(sound.getLocation().getPath());
              });
      for (var cue : NetSound.values())
        if (mc.getSoundManager().getSoundEvent(cue.event().getLocation()) == null)
          throw new IllegalStateException("Missing " + cue);
    }
    if (time == 40) mc.getMusicManager().startPlaying(music);
    if (time == 45 && !mc.getMusicManager().isPlayingMusic(music))
      throw new IllegalStateException("No initial music");
    if (time >= 100
        && time < 685
        && (mc.getMusicManager().isPlayingMusic(music)
            || net.neoforged.neoforge.client.ClientHooks.selectMusic(music, null) != null))
      throw new IllegalStateException("Music in Net");
    if (time <= 330) {
      BlackwallClientReview.tick(time, out);
      return;
    }
    if (time == 331) {
      mc.options.hideGui = true;
      server(
          p -> {
            TrialsClientReview.stage(p, 0);
            var s = NetRuntime.data(p);
            long n = p.level().getGameTime();
            s.putLong("demoUntil", n - 1);
            s.putLong("waveEpoch", n - 86);
            s.putLong("wavePaused", 0);
            s.putLong("waveHoldStart", n);
            s.putLong("anchorUntil", n + 120);
            view(p, new Vec3(-2, 104, 239), new Vec3(-9, 99, 231.6));
          });
    }
    if (time == 362) shot(out, "parting");
    if (time == 365) server(p -> view(p, new Vec3(-8.5, 98.6, 235), new Vec3(-8.5, 99, 229)));
    if (time == 381) shot(out, "shelter");
    if (time == 384) server(p -> view(p, new Vec3(4, 100, 243), new Vec3(-4, 99, 231)));
    if (time == 401) shot(out, "wave");
    if (time == 406)
      server(
          p -> {
            TrialsClientReview.stage(p, 1);
            view(p, new Vec3(.5, 99, 228), new Vec3(.5, 99, 236.5));
          });
    if (time == 451) shot(out, "closed");
    if (time == 454)
      server(
          p -> {
            NetRuntime.data(p).putLong("encounterStart", p.level().getGameTime() - 160);
            NetNetwork.send(p);
          });
    if (time == 471) shot(out, "open");
    if (time == 475)
      server(
          p -> {
            NetRuntime.data(p).putLong("encounterStart", p.level().getGameTime() - 246);
            NetNetwork.send(p);
          });
    if (time == 488) shot(out, "warning");
    if (time == 505)
      server(
          p -> {
            p.lookAt(
                net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                NetEncounter.node(p, 5));
            if (!NetDeck.enqueue(p, 2)) throw new IllegalStateException("Gate upload rejected");
          });
    if (time == 524) shot(out, "anchor");
    if (time == 535)
      server(
          p -> {
            TrialsClientReview.stage(p, 0);
            long now = p.level().getGameTime();
            var s = NetRuntime.data(p);
            s.putLong("demoStart", now + 5);
            s.putLong("demoUntil", now + 29);
            s.putLong("waveEpoch", now + 29);
            view(p, new Vec3(-2, 100.5, 242), new Vec3(-9, 99, 231.6));
          });
    if (time >= 620 && time < 680)
      shot(out.resolve("surge"), String.format("wave-%03d", time - 620));
    if (time == 685) server(p -> NetRuntime.finish(p, "REVIEW"));
    if (time == 714) {
      mc.options.hideGui = false;
      if (net.neoforged.neoforge.client.ClientHooks.selectMusic(music, null) == null)
        throw new IllegalStateException("Music not restored");
      if (dev.cybernetics2077.client.net.NetClient.ambiencePlaying())
        throw new IllegalStateException("Ambience after exit");
      Files.writeString(out.resolve("played.txt"), played.toString());
      for (String key :
          new String[] {
            "blackwall_ambience",
            "blackwall_breach",
            "blackwall_touch",
            "blackwall_transfer",
            "mercator_gate",
            "mercator_warning",
            "net_upload",
            "net_anchor",
            "palinode_memory",
            "palinode_warning",
            "palinode_surge",
            "palinode_hit"
          }) if (!played.contains(key)) throw new IllegalStateException("Missing playback " + key);
      Files.writeString(
          out.resolve("passed.txt"), "Music suppressed in Net, restored on exit. " + played);
      mc.stop();
    }
  }
}
