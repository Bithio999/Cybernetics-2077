package dev.cybernetics2077.client.gorilla;

import com.mojang.blaze3d.vertex.*;
import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.*;
import dev.cybernetics2077.client.ui.ScannerClient;
import dev.cybernetics2077.combat.*;
import net.minecraft.client.*;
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
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class GorillaClient {
  private static boolean attackHeld, guardHeld;

  public static boolean installed(AbstractClientPlayer p) {
    return CyberwareClient.state(p.getId()).getBoolean("gorilla");
  }

  public static boolean visible(AbstractClientPlayer p) {
    return installed(p)
        && (CyberwareClient.state(p.getId()).getBoolean("deployed")
            || CyberwareClient.transitioning(p.getId()));
  }

  private static void send(int action) {
    PacketDistributor.sendToServer(new CyberwareNetwork.Action(action));
  }

  public static void attack() {
    if (attackHeld || ScannerClient.active()) return;
    if (guardHeld) {
      guardHeld = false;
      send(4);
    }
    attackHeld = true;
    send(1);
  }

  public static void guard() {
    if (!guardHeld && !attackHeld && !ScannerClient.active()) {
      guardHeld = true;
      send(2);
    }
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post e) {
    var mc = Minecraft.getInstance();
    if (mc.player == null || !installed(mc.player)) {
      attackHeld = guardHeld = false;
      return;
    }
    if (mc.screen != null || ScannerClient.active() || !CyberwareClient.active()) {
      if (attackHeld || guardHeld) send(4);
      attackHeld = guardHeld = false;
      return;
    }
    if (attackHeld && !mc.options.keyAttack.isDown()) {
      attackHeld = false;
      send(3);
    }
    if (guardHeld && !mc.options.keyUse.isDown()) {
      guardHeld = false;
      send(4);
    }
  }

  private static MantisMotion.Pose motion(
      AbstractClientPlayer p, boolean left, float partial, boolean first) {
    var s = CyberwareClient.state(p.getId());
    float rate = Math.max(.1f, s.getFloat("meleeRate"));
    float age = (p.level().getGameTime() - s.getLong("attack") + partial) * rate;
    float windup =
        s.getLong("charge") >= 0
            ? GorillaRules.smooth(
                ((p.level().getGameTime() - s.getLong("charge") + partial) * rate - 2)
                    / (GorillaRules.CHARGE - 2))
            : s.getFloat("gorillaWindup")
                * (1
                    - GorillaRules.smooth(
                        age / (s.getInt("combo") == 3 ? GorillaRules.impact(3) : 4)));
    return GorillaMotion.arm(
        left,
        left == (p.getMainArm() == HumanoidArm.LEFT),
        first,
        CyberwareClient.deployment(p, partial),
        age,
        s.getInt("combo"),
        windup,
        s.getLong("gorillaBlock") >= 0,
        p.tickCount + partial);
  }

  @SubscribeEvent
  public static void hand(RenderHandEvent e) {
    var mc = Minecraft.getInstance();
    if (mc.player == null || !installed(mc.player)) return;
    boolean active = visible(mc.player);
    if (!active
        && (!e.getItemStack().isEmpty()
            || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND)) return;
    if (active && e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
      e.setCanceled(true);
      return;
    }
    e.setCanceled(true);
    var saved = new Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix());
    var sorting = com.mojang.blaze3d.systems.RenderSystem.getVertexSorting();
    if (active)
      com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(
          MantisView.projection(saved, CyberwareClient.deployment(mc.player, e.getPartialTick())),
          sorting);
    try {
      for (boolean left : new boolean[] {false, true}) {
        if (!active && left != (mc.player.getMainArm() == HumanoidArm.LEFT)) continue;
        var pose = motion(mc.player, left, e.getPartialTick(), true);
        boolean slim =
            mc.player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
        var matrix =
            active
                ? GorillaView.frame(
                    left,
                    left == (mc.player.getMainArm() == HumanoidArm.LEFT),
                    slim,
                    e.getEquipProgress(),
                    e.getSwingProgress(),
                    pose)
                : MantisView.vanilla(left, slim, e.getEquipProgress(), e.getSwingProgress());
        var p = e.getPoseStack();
        p.pushPose();
        p.mulPose(matrix);
        float grip =
            active
                ? GorillaMotion.grip(CyberwareClient.deployment(mc.player, e.getPartialTick()))
                : .15f;
        dev.cybernetics2077.client.temporal.SandevistanTrails.hand(
            p,
            e.getMultiBufferSource(),
            mc.player,
            left,
            pose,
            e.getPackedLight(),
            recorder ->
                GorillaMesh.arm(
                    p, recorder, e.getPackedLight(), mc.player, left, pose, grip, true));
        GorillaMesh.arm(
            p, e.getMultiBufferSource(), e.getPackedLight(), mc.player, left, pose, grip, false);
        p.popPose();
      }
    } finally {
      com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(saved, sorting);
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
        PlayerRenderer r = e.getSkin(skin);
        r.addLayer(new Layer(r));
      }
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent e) {
      e.registerReloadListener(
          (net.minecraft.server.packs.resources.ResourceManagerReloadListener)
              manager -> GorillaMesh.reload());
    }
  }

  private static final class Layer
      extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> r) {
      super(r);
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
      if (!installed(player) || player.isInvisible()) return;
      boolean slim =
          player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
      for (boolean left : new boolean[] {false, true}) {
        var part = left ? getParentModel().leftArm : getParentModel().rightArm;
        var pose = motion(player, left, partial, false);
        var matrix =
            visible(player)
                ? new Matrix4f()
                    .translate(part.x / 16, part.y / 16, part.z / 16)
                    .rotateX((float) Math.toRadians(player.getXRot()))
                    .mul(GorillaArmRig.world(left, slim, pose))
                : new Matrix4f()
                    .translate(part.x / 16, part.y / 16, part.z / 16)
                    .rotateZYX(part.zRot, part.yRot, part.xRot)
                    .mul(
                        MantisRig.shoulder(
                            left,
                            slim,
                            new MantisMotion.Pose(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)));
        p.pushPose();
        p.mulPose(matrix);
        GorillaMesh.arm(
            p,
            buffers,
            light,
            player,
            left,
            pose,
            visible(player)
                ? GorillaMotion.grip(CyberwareClient.deployment(player, partial))
                : .15f,
            dev.cybernetics2077.client.temporal.SandevistanTrails.capturing
                || Minecraft.getInstance()
                        .gameRenderer
                        .getMainCamera()
                        .getPosition()
                        .distanceToSqr(player.position())
                    > 256);
        p.popPose();
      }
    }
  }

  private GorillaClient() {}
}
