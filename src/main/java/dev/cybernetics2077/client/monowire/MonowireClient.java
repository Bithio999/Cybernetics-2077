package dev.cybernetics2077.client.monowire;

import com.mojang.blaze3d.vertex.*;
import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.*;
import dev.cybernetics2077.combat.MonowireRules;
import dev.cybernetics2077.cyberware.MantisVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class MonowireClient {
  private static final java.util.Map<AbstractClientPlayer, WireDynamics>
      FIRST = new java.util.WeakHashMap<>(),
      BODY = new java.util.WeakHashMap<>();

  public static boolean visible(AbstractClientPlayer p) {
    var t = CyberwareClient.state(p.getId());
    return t.getBoolean("monowire")
        && (t.getBoolean("deployed") || CyberwareClient.transitioning(p.getId()));
  }

  private static float age(AbstractClientPlayer p, float partial) {
    var t = CyberwareClient.state(p.getId());
    return (p.level().getGameTime() - t.getLong("attack") + partial)
        * Math.max(.1f, t.getFloat("meleeRate"));
  }

  private static float charge(AbstractClientPlayer p, float partial) {
    var state = CyberwareClient.state(p.getId());
    if (state.getLong("charge") < 0) return 0;
    return MonowireRules.smooth(
        (p.level().getGameTime() - state.getLong("charge") + partial)
            * Math.max(.1f, state.getFloat("meleeRate"))
            / MonowireRules.CHARGE);
  }

  private static MantisMotion.Pose motion(AbstractClientPlayer p, boolean left, float partial) {
    var t = CyberwareClient.state(p.getId());
    return MonowireMotion.arm(
        left,
        CyberwareClient.deployment(p, partial),
        age(p, partial),
        t.getInt("combo"),
        charge(p, partial),
        p.tickCount + partial);
  }

  @SubscribeEvent
  public static void hand(RenderHandEvent e) {
    var mc = Minecraft.getInstance();
    if (mc.player == null) return;
    if (!visible(mc.player)) {
      if (CyberwareClient.own().getBoolean("monowire")
          && e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
          && e.getItemStack().isEmpty()) {
        boolean left = mc.player.getMainArm() == HumanoidArm.LEFT;
        var p = e.getPoseStack();
        p.pushPose();
        p.mulPose(
            MantisView.vanilla(
                left,
                mc.player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM,
                e.getEquipProgress(),
                e.getSwingProgress()));
        MonowireMesh.hardware(
            p,
            e.getMultiBufferSource(),
            e.getPackedLight(),
            0,
            0,
            false,
            MantisVariant.of(CyberwareClient.own().getInt("wireVariant")));
        p.popPose();
      }
      return;
    }
    e.setCanceled(true);
    if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
    var saved = new Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix());
    var sort = com.mojang.blaze3d.systems.RenderSystem.getVertexSorting();
    var right = motion(mc.player, false, e.getPartialTick());
    com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(
        MantisView.projection(saved, right.ready()), sort);
    try {
      Vector3f a = null, b = null;
      for (boolean left : new boolean[] {false, true}) {
        var pose = motion(mc.player, left, e.getPartialTick());
        var matrix =
            MantisView.filamentFrame(
                left,
                left == (mc.player.getMainArm() == HumanoidArm.LEFT),
                mc.player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM,
                e.getEquipProgress(),
                e.getSwingProgress(),
                pose);
        var p = e.getPoseStack();
        p.pushPose();
        p.mulPose(matrix);
        // Anchor in the hand camera frame; the event stack also carries world orientation.
        var upperWarp = MonowireView.upperWarp(matrix);
        dev.cybernetics2077.client.temporal.SandevistanTrails.hand(
            p,
            e.getMultiBufferSource(),
            mc.player,
            left,
            pose,
            e.getPackedLight(),
            recorder ->
                MonowireMesh.arm(
                    p, recorder, e.getPackedLight(), mc.player, left, pose, true, upperWarp));
        MonowireMesh.arm(
            p,
            e.getMultiBufferSource(),
            e.getPackedLight(),
            mc.player,
            left,
            pose,
            false,
            upperWarp);
        p.popPose();
        if (left) a = MonowireMesh.port(matrix, pose);
        else b = MonowireMesh.port(matrix, pose);
      }
      var state = CyberwareClient.own();
      float reach = (float) MonowireRules.reach(state.getInt("combo"));
      var start = mc.player.getEyePosition();
      var collision =
          mc.level.clip(
              new net.minecraft.world.level.ClipContext(
                  start,
                  start.add(mc.player.getLookAngle().scale(reach)),
                  net.minecraft.world.level.ClipContext.Block.COLLIDER,
                  net.minecraft.world.level.ClipContext.Fluid.NONE,
                  mc.player));
      if (collision.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK)
        reach = (float) Math.max(.1, start.distanceTo(collision.getLocation()) - .5);
      var dynamics = FIRST.computeIfAbsent(mc.player, ignored -> new WireDynamics());
      var camera = mc.gameRenderer.getMainCamera();
      MonowireMesh.wire(
          e.getPoseStack(),
          e.getMultiBufferSource(),
          a,
          b,
          age(mc.player, e.getPartialTick()),
          state.getInt("combo"),
          charge(mc.player, e.getPartialTick()),
          mc.player.tickCount + e.getPartialTick(),
          MonowireMotion.wireReady(CyberwareClient.deployment(mc.player, e.getPartialTick())),
          dev.cybernetics2077.cyberware.MonowireItem.filamentColor(
              MantisVariant.of(state.getInt("wireVariant"))),
          false,
          reach,
          dynamics,
          dynamics.space(
              camera.getPosition().x,
              camera.getPosition().y,
              camera.getPosition().z,
              camera.rotation(),
              e.getPoseStack().last().pose()),
          (mc.level.getGameTime() + e.getPartialTick()) / 20.0);
    } finally {
      com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(saved, sort);
    }
  }

  @EventBusSubscriber(
      modid = Cybernetics2077.ID,
      value = Dist.CLIENT,
      bus = EventBusSubscriber.Bus.MOD)
  public static class Setup {
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
      for (var skin : e.getSkins()) {
        PlayerRenderer renderer = e.getSkin(skin);
        renderer.addLayer(new WireLayer(renderer));
      }
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent e) {
      e.registerReloadListener(
          (net.minecraft.server.packs.resources.ResourceManagerReloadListener)
              manager -> MonowireMesh.reload());
    }
  }

  private static final class WireLayer
      extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    WireLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> p) {
      super(p);
    }

    @Override
    public void render(
        PoseStack p,
        MultiBufferSource buffers,
        int light,
        AbstractClientPlayer player,
        float limb,
        float amount,
        float partial,
        float age,
        float yaw,
        float pitch) {
      if (player.isInvisible() || !CyberwareClient.state(player.getId()).getBoolean("monowire"))
        return;
      if (!visible(player)) {
        for (boolean left : new boolean[] {false, true}) {
          p.pushPose();
          (left ? getParentModel().leftArm : getParentModel().rightArm).translateAndRotate(p);
          p.mulPose(
              MantisRig.shoulder(
                  left,
                  player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM,
                  MonowireMotion.arm(left, 0, 100, 0, 0, 0)));
          MonowireMesh.hardware(
              p,
              buffers,
              light,
              0,
              0,
              true,
              MantisVariant.of(CyberwareClient.state(player.getId()).getInt("wireVariant")));
          p.popPose();
        }
        return;
      }
      Vector3f a = null, b = null;
      boolean slim =
          player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
      boolean far =
          Minecraft.getInstance()
                  .gameRenderer
                  .getMainCamera()
                  .getPosition()
                  .distanceToSqr(player.position())
              > 256;
      var state = CyberwareClient.state(player.getId());
      var root = motion(player, false, partial);
      for (boolean left : new boolean[] {false, true}) {
        var part = left ? getParentModel().leftArm : getParentModel().rightArm;
        var pose = motion(player, left, partial);
        var m =
            new Matrix4f()
                .translate(part.x / 16, part.y / 16, part.z / 16)
                .rotateX((float) Math.toRadians(player.getXRot()))
                .mul(MantisRig.shoulder(left, slim, pose));
        p.pushPose();
        p.mulPose(m);
        MonowireMesh.arm(p, buffers, light, player, left, pose, far);
        p.popPose();
        if (left) a = MonowireMesh.port(m, pose);
        else b = MonowireMesh.port(m, pose);
      }
      // Afterimages retain the wrist hardware, not long translucent filament ribbons.
      if (dev.cybernetics2077.client.temporal.SandevistanTrails.capturing) return;
      // Model-local +Z is forward for the player's model; convert the camera-space filament.
      var wireFrame =
          new Matrix4f().rotateX((float) Math.toRadians(player.getXRot())).scale(1, -1, 1);
      var inverse = new Matrix4f(wireFrame).invert();
      inverse.transformPosition(a);
      inverse.transformPosition(b);
      p.pushPose();
      p.mulPose(wireFrame);
      var dynamics = BODY.computeIfAbsent(player, ignored -> new WireDynamics());
      MonowireMesh.wire(
          p,
          buffers,
          a,
          b,
          MonowireClient.age(player, partial),
          state.getInt("combo"),
          charge(player, partial),
          player.tickCount + partial,
          MonowireMotion.wireReady(CyberwareClient.deployment(player, partial)),
          dev.cybernetics2077.cyberware.MonowireItem.filamentColor(
              MantisVariant.of(state.getInt("wireVariant"))),
          far,
          (float) MonowireRules.reach(state.getInt("combo")),
          dynamics,
          dynamics.space(
              player.getX(),
              player.getY(),
              player.getZ(),
              new org.joml.Quaternionf().rotationY((float) Math.toRadians(180 - player.yBodyRot)),
              new Matrix4f().scale(-1, -1, 1).translate(0, -1.501f, 0).mul(wireFrame)),
          (player.level().getGameTime() + partial) / 20.0);
      p.popPose();
    }
  }

  private MonowireClient() {}
}
