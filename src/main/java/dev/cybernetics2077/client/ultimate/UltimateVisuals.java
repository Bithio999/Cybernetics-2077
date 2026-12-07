package dev.cybernetics2077.client.ultimate;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.deck.QuickhackKind;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** One synchronized intrusion state per tracked target; separate from permanent psychosis HUD. */
@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class UltimateVisuals {
  private static final Map<Integer, CompoundTag> STATES = new HashMap<>();
  private static Object level;
  private static final Matrix4f VIEW = new Matrix4f(), PROJECTION = new Matrix4f();
  private static net.minecraft.world.phys.Vec3 camera = net.minecraft.world.phys.Vec3.ZERO;

  public static CompoundTag state(LivingEntity e) {
    var t = STATES.get(e.getId());
    return t != null && t.hasUUID("uuid") && t.getUUID("uuid").equals(e.getUUID())
        ? t
        : new CompoundTag();
  }

  public static void receive(CompoundTag t) {
    var mc = Minecraft.getInstance();
    if (mc.level == null) return;
    if (level != mc.level) {
      STATES.clear();
      level = mc.level;
    }
    var previous = STATES.get(t.getInt("entity"));
    if (!t.contains("kind") && previous != null && previous.contains("kind")) {
      t.putInt("recoverKind", previous.getInt("kind"));
      t.putLong("recoverEnd", mc.level.getGameTime() + 8);
    }
    if (STATES.size() > 512) STATES.clear();
    STATES.put(t.getInt("entity"), t);
  }

  public static QuickhackKind visualKind(LivingEntity e) {
    var t = state(e);
    long n = e.level().getGameTime();
    int id =
        t.contains("kind") && t.getLong("end") > n
            ? t.getInt("kind")
            : t.getLong("recoverEnd") > n ? t.getInt("recoverKind") : -1;
    return id >= 0 && id < QuickhackKind.values().length ? QuickhackKind.values()[id] : null;
  }

  public static float amount(LivingEntity e, float partial) {
    var t = state(e);
    double n = e.level().getGameTime() + partial;
    if (!t.contains("kind")) return (float) Math.clamp((t.getLong("recoverEnd") - n) / 8, 0, 1);
    float f = (float) Math.clamp((n - t.getLong("start")) / 12, 0, 1);
    return f * f * (3 - 2 * f);
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post e) {
    var mc = Minecraft.getInstance();
    if (mc.level == null || mc.level != level) {
      STATES.clear();
      level = mc.level;
      return;
    }
    long now = mc.level.getGameTime();
    STATES
        .values()
        .removeIf(
            t -> {
              if (t.contains("kind") && now >= t.getLong("end")) {
                t.putInt("recoverKind", t.getInt("kind"));
                t.putLong("recoverEnd", t.getLong("end") + 8);
                t.remove("kind");
              }
              return !t.contains("kind") && now > t.getLong("recoverEnd");
            });
  }

  @SubscribeEvent
  public static void capture(RenderLevelStageEvent e) {
    if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
      VIEW.set(e.getModelViewMatrix());
      PROJECTION.set(e.getProjectionMatrix());
      camera = e.getCamera().getPosition();
    }
  }

  @SubscribeEvent
  public static void hand(RenderHandEvent e) {
    var p = Minecraft.getInstance().player;
    if (p != null && UltimateHacks.incapacitated(p)) e.setCanceled(true);
  }

  @SubscribeEvent
  public static void hud(RenderGuiEvent.Post e) {
    var mc = Minecraft.getInstance();
    if (mc.level == null || mc.player == null || mc.screen != null) return;
    var g = e.getGuiGraphics();
    int w = g.guiWidth(), h = g.guiHeight();
    double n = mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
    var own = state(mc.player);
    var kind = visualKind(mc.player);
    float strength = amount(mc.player, mc.getTimer().getGameTimeDeltaPartialTick(false));
    if (kind == QuickhackKind.SYSTEM_COLLAPSE) {
      g.fill(0, 0, w, h, ((int) (155 * strength) << 24) | 0x050c14);
      String text = "NEURAL OFFLINE";
      g.drawString(mc.font, text, (w - mc.font.width(text)) / 2, h / 2 - 12, 0xff7fe2f3, true);
      g.drawString(
          mc.font,
          "External stimulus restores consciousness",
          (w - mc.font.width("External stimulus restores consciousness")) / 2,
          h / 2 + 3,
          0xffa5b8c5,
          true);
    } else if (kind == QuickhackKind.CYBERPSYCHOSIS) {
      for (int i = 0; i < 8; i++) {
        int y = Math.floorMod((int) n * 13 + i * 71, h);
        g.fill(0, y, w, y + 1, 0x33e73652);
      }
      String text = "NEURAL INTRUSION // HOSTILITY OVERRIDE";
      g.drawString(mc.font, text, (w - mc.font.width(text)) / 2, 24, 0xffff6d86, true);
    } else if (kind == QuickhackKind.SUICIDE) {
      g.fill(0, 0, w, 2, 0xffff354d);
      g.fill(0, h - 2, w, h, 0xffff354d);
      String text = "MOTOR OVERRIDE // SELF-ATTACK";
      g.drawString(mc.font, text, (w - mc.font.width(text)) / 2, 24, 0xffff6078, true);
    }
    for (var entry : STATES.entrySet()) {
      var entity = mc.level.getEntity(entry.getKey());
      if (!(entity instanceof LivingEntity l)
          || l == mc.player
          || !l.isAlive()
          || l.isInvisibleTo(mc.player)
          || mc.player.distanceToSqr(l) > 4096) continue;
      var k = visualKind(l);
      if (k == null) continue;
      var t = state(l);
      var at =
          l.getPosition(mc.getTimer().getGameTimeDeltaPartialTick(false))
              .add(0, l.getBbHeight() + .45, 0)
              .subtract(camera);
      var clip =
          new Vector4f((float) at.x, (float) at.y, (float) at.z, 1).mul(VIEW).mul(PROJECTION);
      if (clip.w <= 0) continue;
      clip.div(clip.w);
      if (Math.abs(clip.x) > 1 || Math.abs(clip.y) > 1) continue;
      int x = (int) ((clip.x + 1) * w / 2), y = (int) ((1 - clip.y) * h / 2);
      String label =
          k == QuickhackKind.SYSTEM_COLLAPSE
              ? "NEURAL OFFLINE"
              : k == QuickhackKind.SUICIDE ? "MOTOR OVERRIDE" : "HOSTILITY OVERRIDE";
      int color =
          k == QuickhackKind.SYSTEM_COLLAPSE
              ? 0xff6ce4ec
              : k == QuickhackKind.SUICIDE ? 0xffff526c : 0xffd78eff;
      int width = mc.font.width(label) + 25;
      g.fill(x - width / 2 - 3, y - 4, x + width / 2 + 3, y + 17, 0xc908111d);
      g.fill(x - width / 2 - 3, y - 4, x - width / 2 - 1, y + 17, color);
      g.blit(
          Cybernetics2077.id("textures/item/" + k.icon() + ".png"),
          x - width / 2,
          y - 2,
          0,
          0,
          16,
          16,
          16,
          16);
      g.drawString(mc.font, label, x - width / 2 + 20, y + 2, color, true);
      float progress =
          (float)
              Math.clamp(
                  (n - t.getLong("start")) / Math.max(1, t.getLong("end") - t.getLong("start")),
                  0,
                  1);
      g.fill(x - width / 2, y + 15, x - width / 2 + (int) (width * progress), y + 17, color);
    }
  }

  @EventBusSubscriber(
      modid = Cybernetics2077.ID,
      value = Dist.CLIENT,
      bus = EventBusSubscriber.Bus.MOD)
  public static final class Setup {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
      e.enqueueWork(
          () -> {
            UltimateNetwork.receiver = UltimateVisuals::receive;
            UltimateHacks.client = UltimateVisuals::state;
          });
    }
  }

  private UltimateVisuals() {}
}
