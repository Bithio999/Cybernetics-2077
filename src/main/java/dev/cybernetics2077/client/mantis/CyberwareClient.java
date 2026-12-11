package dev.cybernetics2077.client.mantis;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.ui.ScannerClient;
import dev.cybernetics2077.combat.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class CyberwareClient {
  public static final KeyMapping DRAW =
      dev.cybernetics2077.client.ui.CyberKeys.create("mantis", GLFW.GLFW_KEY_G);
  private static final Map<Integer, CompoundTag> STATES = new HashMap<>();
  private static final Map<Integer, MantisDeployment> DEPLOYMENT = new HashMap<>();
  public static final Map<Integer, Long> IMPACTS = new HashMap<>();
  private static Object level;
  private static boolean chargeHeld;

  public static void receive(CompoundTag t) {
    int id = t.getInt("entity");
    var old = STATES.get(id);
    boolean active = t.getBoolean("deployed");
    if (old == null) DEPLOYMENT.put(id, new MantisDeployment(active ? 1 : 0, active ? 1 : 0));
    else if (old.getBoolean("deployed") != active) {
      var previous = DEPLOYMENT.get(id);
      float from = previous == null ? (old.getBoolean("deployed") ? 1 : 0) : previous.last();
      DEPLOYMENT.put(
          id,
          new MantisDeployment(
              from,
              active ? 1 : 0,
              t.getBoolean("gorilla")
                  ? GorillaRules.DEPLOY
                  : t.getBoolean("monowire") ? MonowireRules.DEPLOY : CombatRules.DEPLOY));
    }
    STATES.put(id, t);
    var mc = Minecraft.getInstance();
    if (t.getBoolean("mob")
        && mc.level != null
        && mc.level.getEntity(id) instanceof net.minecraft.world.entity.Mob mob
        && t.hasUUID("uuid")
        && mob.getUUID().equals(t.getUUID("uuid")))
      dev.cybernetics2077.temporal.Sandevistan.trackMob(mob);
  }

  public static CompoundTag own() {
    var m = Minecraft.getInstance();
    return m.player == null
        ? new CompoundTag()
        : STATES.getOrDefault(m.player.getId(), new CompoundTag());
  }

  public static CompoundTag state(int id) {
    return STATES.getOrDefault(id, new CompoundTag());
  }

  public static boolean active() {
    return own().getBoolean("deployed");
  }

  public static boolean visible(AbstractClientPlayer p) {
    var t = state(p.getId());
    return t.getBoolean("claws")
        && (t.getBoolean("deployed")
            || DEPLOYMENT.containsKey(p.getId()) && DEPLOYMENT.get(p.getId()).visible());
  }

  public static float deployment(AbstractClientPlayer p, float partial) {
    var track = DEPLOYMENT.get(p.getId());
    return track == null
        ? (state(p.getId()).getBoolean("deployed") ? 1 : 0)
        : track.sample(p.level().getGameTime() + partial);
  }

  public static boolean transitioning(int id) {
    var track = DEPLOYMENT.get(id);
    return track != null && track.visible();
  }

  public static MantisMotion.Pose pose(AbstractClientPlayer p, boolean left, float partial) {
    var t = state(p.getId());
    long now = p.level().getGameTime();
    var track = DEPLOYMENT.get(p.getId());
    float progress =
        track == null ? (t.getBoolean("deployed") ? 1 : 0) : track.sample(now + partial);
    var lunge = t.getCompound("lunge");
    float flight =
        lunge.contains("started")
            ? Math.clamp(
                (now - lunge.getLong("started") + partial) / Math.max(1f, lunge.getInt("ticks")),
                0,
                1)
            : -1;
    float clock = now % 24000 + partial + (p.getId() % 256) * 17;
    return MantisMotion.sample(
        true,
        progress * CombatRules.DEPLOY,
        (now - t.getLong("attack") + partial) * Math.max(.1f, t.getFloat("meleeRate")),
        t.getInt("combo"),
        t.getLong("charge") >= 0,
        now - t.getLong("charge") + partial,
        left,
        clock,
        flight,
        p.getMainArm() == HumanoidArm.LEFT);
  }

  private static long lungeId = Long.MIN_VALUE;
  private static int lungeAge;
  private static boolean lungeBlocked, lungeComplete;

  /**
   * Used by the local player's travel hook, so ground friction and gravity cannot swallow a leap.
   */
  public static boolean moveLunge(net.minecraft.world.entity.player.Player player) {
    var t = own().getCompound("lunge");
    if (!active() || !t.contains("started") || !player.isAlive() || player.isPassenger())
      return false;
    long id = t.getLong("started");
    if (id != lungeId) {
      lungeId = id;
      lungeAge = 0;
      lungeBlocked = false;
      lungeComplete = false;
    }
    if (lungeBlocked) return false;
    var path =
        new LungePath(
            t.getDouble("sx"),
            t.getDouble("sy"),
            t.getDouble("sz"),
            t.getDouble("ex"),
            t.getDouble("ey"),
            t.getDouble("ez"),
            t.getDouble("arc"),
            t.getInt("ticks"));
    if (lungeAge >= path.ticks()) {
      lungeBlocked = true;
      lungeComplete = true;
      return false;
    }
    var step = path.step(player.getX(), player.getY(), player.getZ(), lungeAge++);
    var before = player.position();
    player.setDeltaMovement(step.x(), step.y(), step.z());
    player.move(net.minecraft.world.entity.MoverType.SELF, player.getDeltaMovement());
    player.resetFallDistance();
    if (player.position().distanceToSqr(before) < .0004 || player.horizontalCollision) {
      lungeBlocked = true;
      lungeComplete = true;
    }
    return true;
  }

  public static void attack() {
    if (own().getBoolean("gorilla")) {
      dev.cybernetics2077.client.gorilla.GorillaClient.attack();
      return;
    }
    if (!ScannerClient.active()) PacketDistributor.sendToServer(new CyberwareNetwork.Action(1));
  }

  public static void charge() {
    if (own().getBoolean("gorilla")) {
      dev.cybernetics2077.client.gorilla.GorillaClient.guard();
      return;
    }
    if (!ScannerClient.active() && !chargeHeld) {
      chargeHeld = true;
      PacketDistributor.sendToServer(new CyberwareNetwork.Action(2));
    }
  }

  @EventBusSubscriber(
      modid = Cybernetics2077.ID,
      value = Dist.CLIENT,
      bus = EventBusSubscriber.Bus.MOD)
  public static final class Setup {
    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
      e.register(DRAW);
    }

    @SubscribeEvent
    public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
      e.enqueueWork(
          () -> {
            CyberwareNetwork.quietHealth =
                packet -> {
                  var mc = Minecraft.getInstance();
                  if (mc.player != null
                      && mc.player.getId() == packet.entity()
                      && Float.isFinite(packet.health())
                      && packet.health() >= 0) mc.player.setHealth(packet.health());
                };
            CyberwareNetwork.receiver = CyberwareClient::receive;
            MantisHands.clientOccupied =
                p ->
                    p instanceof AbstractClientPlayer player
                        && (visible(player)
                            || dev.cybernetics2077.client.monowire.MonowireClient.visible(player)
                            || dev.cybernetics2077.client.gorilla.GorillaClient.visible(player));
            CyberwareNetwork.impact =
                id -> {
                  var m = Minecraft.getInstance();
                  if (m.level != null) IMPACTS.put(id, m.level.getGameTime());
                };
          });
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
      for (var skin : e.getSkins()) {
        net.minecraft.client.renderer.entity.player.PlayerRenderer r = e.getSkin(skin);
        r.addLayer(new MantisLayer(r));
      }
    }
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post e) {
    var m = Minecraft.getInstance();
    if (level != m.level) {
      if (m.level == null) {
        STATES.clear();
        DEPLOYMENT.clear();
        IMPACTS.clear();
      } else if (level != null) {
        // A dimension-sync payload may precede the first tick in its new level. Retain the
        // local player's equipment snapshot; only discard remote entities from the old level.
        int ownId = m.player == null ? -1 : m.player.getId();
        STATES.keySet().removeIf(id -> id != ownId);
        DEPLOYMENT.clear();
        if (STATES.containsKey(ownId)) {
          float d = STATES.get(ownId).getBoolean("deployed") ? 1 : 0;
          DEPLOYMENT.put(ownId, new MantisDeployment(d, d));
        }
        IMPACTS.clear();
      }
      level = m.level;
      chargeHeld = false;
      lungeId = Long.MIN_VALUE;
      lungeComplete = false;
    }
    if (lungeComplete && m.player != null) {
      lungeComplete = false;
      PacketDistributor.sendToServer(new CyberwareNetwork.Action(4));
    }
    while (DRAW.consumeClick())
      if (m.player != null && m.screen == null && !ScannerClient.active())
        PacketDistributor.sendToServer(new CyberwareNetwork.Action(0));
    if (chargeHeld && (!m.options.keyUse.isDown() || m.screen != null || !active())) {
      chargeHeld = false;
      if (m.player != null) PacketDistributor.sendToServer(new CyberwareNetwork.Action(3));
    }
    if (m.level != null)
      IMPACTS.entrySet().removeIf(x -> m.level.getGameTime() - x.getValue() > 14);
  }

  @SubscribeEvent
  public static void hand(RenderHandEvent e) {
    var m = Minecraft.getInstance();
    if (m.player == null || !visible(m.player)) return;
    e.setCanceled(true);
    if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
    var projection =
        new org.joml.Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix());
    var sorting = com.mojang.blaze3d.systems.RenderSystem.getVertexSorting();
    com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(
        MantisView.projection(projection, pose(m.player, false, e.getPartialTick()).ready()),
        sorting);
    try {
      for (boolean left : new boolean[] {false, true}) {
        var pose = pose(m.player, left, e.getPartialTick());
        var p = e.getPoseStack();
        p.pushPose();
        p.mulPose(
            MantisView.frame(
                left,
                left == (m.player.getMainArm() == HumanoidArm.LEFT),
                m.player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM,
                e.getEquipProgress(),
                e.getSwingProgress(),
                pose));
        // Render ghosts first; opaque current hands always cover their old poses.
        dev.cybernetics2077.client.temporal.SandevistanTrails.hand(
            p, e.getMultiBufferSource(), m.player, left, pose, e.getPackedLight());
        MantisMesh.render(
            p, e.getMultiBufferSource(), e.getPackedLight(), m.player, left, pose, true);
        p.popPose();
      }
    } finally {
      com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(projection, sorting);
    }
  }

  private CyberwareClient() {}
}
