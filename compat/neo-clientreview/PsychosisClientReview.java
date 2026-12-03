package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.city.*;
import dev.cybernetics2077.client.ui.ScannerClient;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.psychosis.*;
import java.nio.file.*;
import net.minecraft.client.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Real integrated-player transitions, clinic transactions, motor contact and death/respawn. */
public final class PsychosisClientReview {
  private static volatile Throwable failure;
  private static int doctor, initialAmmo;
  private static LivingEntity target;
  private static Path output;

  private static void server(
      java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> f) {
    var m = Minecraft.getInstance();
    m.getSingleplayerServer()
        .execute(
            () -> {
              try {
                f.accept(m.getSingleplayerServer().getPlayerList().getPlayer(m.player.getUUID()));
              } catch (Throwable e) {
                failure = e;
              }
            });
  }

  private static void shot(String name) throws Exception {
    Files.createDirectories(output);
    Screenshot.grab(
        output.toFile(), name + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> {});
  }

  private static void accelerate(net.minecraft.server.level.ServerPlayer p) {
    var s = CyberpsychosisRuntime.state(p);
    var t = s.serializeNBT(p.registryAccess());
    t.putDouble("work", .1);
    t.putInt("delay", 0);
    s.deserializeNBT(p.registryAccess(), t);
  }

  public static void tick(int tick, Path out) throws Exception {
    output = out;
    var m = Minecraft.getInstance();
    if (failure != null) throw new IllegalStateException("Psychosis native review", failure);
    if (tick == 0) {
      m.setScreen(null);
      m.options.hideGui = false;
      m.options.setCameraType(CameraType.FIRST_PERSON);
      m.options.fov().set(70);
      server(
          p -> {
            dev.cybernetics2077.temporal.Sandevistan.stop(p, AugmentRuntime.now(p));
            CyberpsychosisRuntime.state(p).deserializeNBT(p.registryAccess(), new CompoundTag());
            var inv = p.getData(Cybernetics2077.CYBERWARE);
            for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
            p.getInventory().clearContent();
            p.teleportTo(0, 120, 0);
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            p.setNoGravity(false);
            p.setYRot(0);
            p.setXRot(0);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                .setBaseValue(20);
            for (var mod :
                new java.util.ArrayList<>(
                    p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                        .getModifiers()))
              p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                  .removeModifier(mod);
            p.setHealth(20);
            p.getFoodData().setFoodLevel(20);
            for (var e :
                p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(18)))
              e.discard();
            for (int x = -12; x <= 12; x++)
              for (int z = -8; z <= 16; z++) {
                p.serverLevel()
                    .setBlock(
                        new net.minecraft.core.BlockPos(x, 119, z),
                        net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(),
                        3);
                for (int y = 120; y < 126; y++)
                  p.serverLevel()
                      .setBlock(
                          new net.minecraft.core.BlockPos(x, y, z),
                          net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                          3);
              }
            inv.setStackInSlot(0, new ItemStack(Cybernetics2077.augment(Augment.AXOLOTL, 4)));
            inv.setStackInSlot(1, new ItemStack(Cybernetics2077.augment(Augment.COX_2, 5)));
            inv.setStackInSlot(
                CyberwareCategory.FACE.firstSlot(), new ItemStack(Cybernetics2077.OPTICS.get()));
            inv.setStackInSlot(
                CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
                new ItemStack(Cybernetics2077.CYBERDECK.get()));
            var doc = CityContent.RIPPERDOC.get().create(p.serverLevel());
            doc.setPos(2, 120, 2);
            doc.setNoAi(true);
            p.serverLevel().addFreshEntity(doc);
            doctor = doc.getId();
            var wallet = p.getData(CityContent.ACCOUNT);
            wallet.deserializeNBT(p.registryAccess(), new CompoundTag());
            wallet.credit(1000);
            CyberpsychosisRuntime.refresh(p);
            if (CyberpsychosisRuntime.state(p).stage() != 1)
              throw new IllegalStateException(
                  "Review loadout did not exceed capacity: "
                      + inv.capacityUsed()
                      + "/"
                      + CyberwareCapacity.limit(p));
            CyberwareRuntime.state(p).deployed = false;
            CyberwareRuntime.state(p).pendingHit = false;
            dev.cybernetics2077.scanner.ScannerNetwork.sync(p);
            CyberwareRuntime.broadcast(p);
          });
    }
    if (tick == 20) {
      m.player.setYRot(0);
      m.player.setXRot(0);
    }
    if (tick == 30) shot("stage-one-status");
    if (tick == 35)
      PacketDistributor.sendToServer(dev.cybernetics2077.network.OpenCyberware.INSTANCE);
    if (tick == 60) shot("overload-viewer");
    if (tick == 65) {
      m.player.closeContainer();
      m.setScreen(null);
    }
    if (tick == 75) ScannerClient.KEY.setDown(true);
    if (tick == 100) shot("stage-one-scanner");
    if (tick == 110)
      server(
          p -> {
            int before = CyberpsychosisRuntime.remainingSeconds(p);
            var dose = new ItemStack(Cybernetics2077.IMMUNOBLOCKER.get());
            dose.getItem().finishUsingItem(dose, p.level(), p);
            if (!dose.isEmpty() || CyberpsychosisRuntime.remainingSeconds(p) != before + 60)
              throw new IllegalStateException("Actual medication failed");
          });
    if (tick == 115) ScannerClient.KEY.setDown(false);
    if (tick == 125)
      server(
          p -> {
            var doc = p.level().getEntity(doctor);
            p.openMenu(
                new net.minecraft.world.SimpleMenuProvider(
                    (id, inv, o) -> new RipperdocMenu(id, inv, doc.getId()),
                    net.minecraft.network.chat.Component.literal("Ripperdoc")),
                b -> b.writeVarInt(doc.getId()));
          });
    if (tick == 133)
      m.gameMode.handleInventoryButtonClick(m.player.containerMenu.containerId, 3000);
    if (tick == 145) shot("immunoblocker-shop");
    if (tick == 150) m.gameMode.handleInventoryButtonClick(m.player.containerMenu.containerId, 11);
    if (tick == 155) server(PsychosisClientReview::accelerate);
    if (tick == 170)
      server(
          p -> {
            if (CyberpsychosisRuntime.state(p).stage() != 2
                || p.getData(CityContent.ACCOUNT).eddies() != 250)
              throw new IllegalStateException("Transition or actual clinic purchase failed");
            var face = p.containerMenu.getSlot(CyberwareCategory.FACE.firstSlot());
            var before = face.getItem();
            p.containerMenu.clicked(
                face.index, 0, net.minecraft.world.inventory.ClickType.THROW, p);
            if (face.getItem() != before)
              throw new IllegalStateException("Native menu removed locked implant");
          });
    if (tick == 180) shot("stage-two-install-lock");
    if (tick == 190) {
      m.player.closeContainer();
      m.setScreen(null);
    }
    if (tick == 195)
      server(
          p -> {
            p.teleportTo(0, 120, 0);
            p.setYRot(0);
            p.setXRot(0);
            target = EntityType.HUSK.create(p.serverLevel());
            target.setPos(0, 120, 2);
            ((Mob) target).setNoAi(true);
            target
                .getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                .setBaseValue(100);
            target.setHealth(100);
            p.serverLevel().addFreshEntity(target);
          });
    if (tick == 205) {
      m.player.setYRot(0);
      m.player.setXRot(0);
      server(p -> CyberpsychosisRuntime.state(p).nextEpisode = p.server.overworld().getGameTime());
    }
    if (tick == 225)
      server(
          p -> {
            if (target.getHealth() >= 100)
              throw new IllegalStateException("Motor episode did not perform a real contact");
            if (Math.abs(p.getX()) < .01)
              throw new IllegalStateException("Motor episode did not cause movement");
          });
    if (tick == 230) ScannerClient.KEY.setDown(true);
    if (tick == 250) shot("stage-two-scanner");
    if (tick == 260) server(PsychosisClientReview::accelerate);
    if (tick == 275) shot("stage-three-scanner");
    if (tick == 280)
      server(p -> CyberpsychosisRuntime.state(p).nextEpisode = p.server.overworld().getGameTime());
    if (tick == 287) shot("stage-three-motor-fault");
    if (tick == 290) ScannerClient.KEY.setDown(false);
    if (tick == 310) shot("stage-three-status");
    if (tick == 320) server(p -> p.kill());
    if (tick == 340) {
      m.getConnection()
          .send(
              new net.minecraft.network.protocol.game.ServerboundClientCommandPacket(
                  net.minecraft.network.protocol.game.ServerboundClientCommandPacket.Action
                      .PERFORM_RESPAWN));
      m.setScreen(null);
    }
    if (tick == 365)
      server(
          p -> {
            if (!p.isAlive() || CyberpsychosisRuntime.state(p).stage() != 3)
              throw new IllegalStateException("Actual death/respawn reset permanent stage");
            CyberpsychosisRuntime.state(p).nextEpisode = Long.MAX_VALUE;
            if (net.neoforged.fml.ModList.get().isLoaded("tacz")) {
              try {
                var equip =
                    RicochetFireReview.class.getDeclaredMethod(
                        "equipGun", net.minecraft.server.level.ServerPlayer.class, String.class);
                equip.setAccessible(true);
                equip.invoke(null, p, "ak47");
                initialAmmo = ammo(p.getMainHandItem());
              } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException(ex);
              }
            }
          });
    if (tick == 400 && net.neoforged.fml.ModList.get().isLoaded("tacz"))
      server(p -> CyberpsychosisRuntime.state(p).nextEpisode = p.server.overworld().getGameTime());
    if (tick == 412 && net.neoforged.fml.ModList.get().isLoaded("tacz"))
      server(
          p -> {
            if (ammo(p.getMainHandItem()) >= initialAmmo
                || ammo(p.getMainHandItem()) < initialAmmo - 2)
              throw new IllegalStateException(
                  "Reflex burst bypassed native ammo bounds: "
                      + initialAmmo
                      + " -> "
                      + ammo(p.getMainHandItem()));
          });
    if (tick == 420)
      server(
          p -> {
            // Restore the disposable review save after proving the irreversible gameplay path.
            CyberpsychosisRuntime.state(p).deserializeNBT(p.registryAccess(), new CompoundTag());
            var inv = p.getData(Cybernetics2077.CYBERWARE);
            for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
          });
    if (tick == 440) {
      Files.createDirectories(out);
      Files.writeString(
          out.resolve("passed.txt"),
          "PASS: actual online stage transitions, medication, clinic purchase, locked installation,"
              + " scanner deterioration, reflex contact/movement and persistent stage after real"
              + " death/respawn."
              + (net.neoforged.fml.ModList.get().isLoaded("tacz")
                  ? " Native AKM reflex burst consumed native ammunition."
                  : "")
              + "\n");
      m.stop();
    }
  }

  private static int ammo(ItemStack stack) {
    try {
      var method = GunRecoveryReview.class.getDeclaredMethod("totalAmmo", ItemStack.class);
      method.setAccessible(true);
      return (Integer) method.invoke(null, stack);
    } catch (ReflectiveOperationException ex) {
      throw new IllegalStateException(ex);
    }
  }

  private PsychosisClientReview() {}
}
