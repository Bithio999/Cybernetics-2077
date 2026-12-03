package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class MonowireClientReview {
  private static volatile Throwable failure;
  private static int currentTick;
  private static Path output;
  private static long lastFrame;
  private static final List<Double> timings = new ArrayList<>();
  private static final List<net.minecraft.world.entity.LivingEntity> targets = new ArrayList<>();

  private static void server(
      java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action) {
    var mc = Minecraft.getInstance();
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                action.accept(
                    mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));
              } catch (Throwable t) {
                failure = t;
              }
            });
  }

  private static void install(net.minecraft.server.level.ServerPlayer p, MantisVariant v) {
    var wire = new ItemStack(Cybernetics2077.MONOWIRES.get(v).get(3).get());
    p.getData(Cybernetics2077.CYBERWARE).setStackInSlot(CyberwareCategory.ARMS.firstSlot(), wire);
    var edit =
        new CyberdeckMenu(
            3, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL, wire);
    edit.getSlot(0)
        .set(new ItemStack(Cybernetics2077.quickhack(QuickhackKind.CRIPPLE_MOVEMENT, 5)));
    var s = CyberwareRuntime.state(p);
    s.deployed = false;
    s.changed = p.level().getGameTime() - 100;
    s.pendingHit = false;
    s.charge = -1;
    CyberwareRuntime.broadcast(p);
  }

  private static void action(int n) {
    PacketDistributor.sendToServer(new CyberwareNetwork.Action(n));
  }

  private static void shot(String label) throws Exception {
    Files.createDirectories(output);
    Screenshot.grab(
        output.toFile(),
        label + ".png",
        Minecraft.getInstance().getMainRenderTarget(),
        message -> {});
  }

  @SubscribeEvent
  public static void frame(RenderFrameEvent.Post e) {
    if (currentTick < 110 || currentTick > 220) return;
    long now = System.nanoTime();
    if (lastFrame != 0) timings.add((now - lastFrame) / 1e6);
    lastFrame = now;
  }

  public static void tick(int t, Path out) throws Exception {
    currentTick = t;
    output = out;
    var mc = Minecraft.getInstance();
    if (failure != null) throw new IllegalStateException("Monowire server review", failure);
    if (t == 0) {
      mc.setScreen(null);
      mc.options.hideGui = false;
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      mc.options.fov().set(70);
      server(
          p -> {
            dev.cybernetics2077.temporal.Sandevistan.stop(p, AugmentRuntime.now(p));
            var inv = p.getData(Cybernetics2077.CYBERWARE);
            for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
            p.getInventory().clearContent();
            p.teleportTo(0, 120, 0);
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            p.setNoGravity(true);
            p.setYRot(0);
            p.setXRot(0);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getFoodData().setFoodLevel(20);
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                .setBaseValue(20);
            for (var modifier :
                new java.util.ArrayList<>(
                    p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                        .getModifiers()))
              p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                  .removeModifier(modifier);
            p.setHealth(20);
            inv.setStackInSlot(
                CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
                new ItemStack(Cybernetics2077.CYBERDECK_TIERS.get(4).get()));
            inv.setStackInSlot(
                CyberwareCategory.FACE.firstSlot(),
                new ItemStack(Cybernetics2077.OPTICS_TIERS.get(4).get()));
            for (int x = -12; x <= 12; x++)
              for (int z = -6; z <= 16; z++) {
                p.serverLevel()
                    .setBlock(
                        new BlockPos(x, 119, z),
                        net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(),
                        3);
                for (int y = 120; y < 128; y++)
                  p.serverLevel()
                      .setBlock(
                          new BlockPos(x, y, z),
                          net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                          3);
              }
            p.serverLevel().setDayTime(6000);
            for (var old :
                p.serverLevel()
                    .getEntitiesOfClass(
                        net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(18)))
              old.discard();
            for (var drop :
                p.serverLevel()
                    .getEntitiesOfClass(
                        net.minecraft.world.entity.item.ItemEntity.class,
                        p.getBoundingBox().inflate(18))) drop.discard();
            for (double x : new double[] {-1.1, 1.1}) {
              var cow = EntityType.HUSK.create(p.serverLevel());
              cow.setPos(x, 120, 4.5);
              cow.setNoAi(true);
              cow.setNoGravity(true);
              cow.setPersistenceRequired();
              cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                  .setBaseValue(2000);
              cow.setHealth(2000);
              p.serverLevel().addFreshEntity(cow);
              targets.add(cow);
            }
            install(p, MantisVariant.PHYSICAL);
          });
    }
    if (t == 14) PacketDistributor.sendToServer(dev.cybernetics2077.network.OpenCyberware.INSTANCE);
    if (t == 24) {
      if (!(mc.screen instanceof dev.cybernetics2077.client.ui.CyberwareScreen))
        throw new IllegalStateException("Viewer did not open");
      var f = mc.screen.getClass().getDeclaredField("selected");
      f.setAccessible(true);
      f.setInt(mc.screen, CyberwareCategory.ARMS.firstSlot());
    }
    if (t == 40) shot("monowire-menu");
    if (t == 44) mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, 1);
    if (t == 55) {
      if (!(mc.player.containerMenu instanceof CyberdeckMenu m)
          || !m.monowire()
          || m.programSlots() != 1
          || m.tier().level != 5) throw new IllegalStateException("Payload menu invalid");
      shot("monowire-payload");
    }
    if (t == 60) {
      mc.player.closeContainer();
      mc.setScreen(null);
    }
    if (t == 65) {
      Files.createDirectories(out);
      Files.writeString(
          out.resolve("capture-start.flag"), Long.toString(System.currentTimeMillis()));
      mc.player.setYRot(0);
      mc.player.setXRot(0);
    }
    if (t == 70) action(0);
    if (t == 82) shot("deployment-palm");
    if (t == 92) shot("deployment-draw");
    if (t == 102) shot("deployment-tension");
    if (t == 119) shot("monowire-ready");
    if (t == 120 || t == 138 || t == 153) action(1);
    if (t == 125) shot("monowire-sweep");
    if (t == 170) action(2);
    if (t == 176) shot("monowire-charge-rise");
    if (t == 185) shot("monowire-charge");
    if (t == 190) action(3);
    if (t == 194) shot("monowire-release");
    if (t == 198) shot("monowire-charged-lash");
    if (t == 204) shot("monowire-follow-through");
    if (t == 218)
      server(
          p -> {
            if (targets.stream().anyMatch(e -> e.getHealth() >= 1990))
              throw new IllegalStateException("Sweeps did not damage both targets");
            if (targets.stream()
                .noneMatch(e -> QuickhackEffects.affected(e, QuickhackKind.CRIPPLE_MOVEMENT)))
              throw new IllegalStateException("Charged payload not applied");
          });
    if (t == 225) {
      Files.writeString(out.resolve("capture-end.flag"), Long.toString(System.currentTimeMillis()));
      mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
    }
    if (t == 226) action(2);
    if (t == 239) shot("monowire-third-person-charge");
    if (t == 240) shot("monowire-third-person");
    if (t == 241) action(3);
    if (t == 245) mc.options.setCameraType(CameraType.FIRST_PERSON);
    if (t == 260 || t == 340 || t == 420)
      server(
          p ->
              install(
                  p,
                  t == 260
                      ? MantisVariant.THERMAL
                      : t == 340 ? MantisVariant.ELECTRICAL : MantisVariant.TOXIC));
    if (t == 265 || t == 345 || t == 425) action(0);
    if (t == 320 || t == 400 || t == 480) action(1);
    if (t == 325 || t == 405 || t == 485)
      shot(t == 325 ? "thermal-monowire" : t == 405 ? "electrical-monowire" : "toxic-monowire");
    if (t == 500)
      server(
          p -> {
            p.getData(Cybernetics2077.CYBERWARE)
                .setStackInSlot(
                    CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
                    new ItemStack(Cybernetics2077.augment(Augment.CREATIVE_SANDEVISTAN, 5)));
            var sandy = AugmentRuntime.state(p);
            sandy.sandyCharge = 1;
            sandy.sandyRearm = 0;
            if (!dev.cybernetics2077.temporal.Sandevistan.toggle(p)
                || !dev.cybernetics2077.temporal.Sandevistan.active(p))
              throw new IllegalStateException("Wire/Sandevistan activation failed");
          });
    if (t == 515) action(1);
    if (t == 520) shot("monowire-sandevistan");
    if (t == 525) mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
    if (t == 528) action(1);
    if (t == 533) shot("monowire-third-person-sweep");
    if (t == 540)
      server(
          p -> {
            if (!CyberwareRuntime.state(p).deployed)
              throw new IllegalStateException("Sandevistan retracted wire");
            dev.cybernetics2077.temporal.Sandevistan.stop(p, AugmentRuntime.now(p));
          });
    if (t == 555) {
      Files.createDirectories(out);
      var sorted = timings.stream().sorted().toList();
      Files.writeString(
          out.resolve("frame-times.txt"),
          "Native frames="
              + sorted.size()
              + "; median="
              + sorted.get(sorted.size() / 2)
              + "ms; p95="
              + sorted.get((int) (sorted.size() * .95))
              + "ms\n");
      Files.writeString(
          out.resolve("passed.txt"),
          "PASS: native cyberware viewer/payload editor; four wire variants; light combo and"
              + " charged AoE; actual control payload; first/third-person meshes; Sandevistan hand"
              + " echoes.\n");
      mc.stop();
    }
  }
}
