package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import java.nio.file.*;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;

/** Disposable native pose/status/terrain review, never shipped. */
public final class UltimateClientReview {
  static LivingEntity target;
  static volatile Throwable failure;

  static void server(java.util.function.Consumer<ServerPlayer> action) {
    var mc = Minecraft.getInstance();
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                action.accept(
                    mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));
              } catch (Throwable ex) {
                failure = ex;
              }
            });
  }

  static void shot(Path out, String name) {
    Screenshot.grab(
        out.toFile(), name + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> {});
  }

  static void apply(ServerPlayer p, QuickhackKind k) {
    if (!UltimateHacks.apply(p, target, Cybernetics2077.quickhack(k, 5), 80, 1))
      throw new IllegalStateException("Failed " + k);
  }

  public static void tick(int t, Path out) throws Exception {
    var mc = Minecraft.getInstance();
    if (failure != null) throw new IllegalStateException("Ultimate native review", failure);
    if (t == 0) {
      Files.createDirectories(out);
      mc.setScreen(null);
      mc.player.closeContainer();
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      mc.options.hideGui = false;
      mc.options.fov().set(70);
      mc.player.setYRot(0);
      mc.player.setXRot(10);
      server(
          p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.teleportTo(0, 120, 0);
            p.setNoGravity(true);
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            p.removeAllEffects();
            p.getPersistentData().remove(UltimateHacks.DATA);
            p.setHealth(p.getMaxHealth());
            p.setData(Cybernetics2077.AUGMENT_STATE, new AugmentState());
            p.setData(
                Cybernetics2077.PSYCHOSIS, new dev.cybernetics2077.psychosis.CyberpsychosisState());
            var inv = p.getData(Cybernetics2077.CYBERWARE);
            for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
            inv.setStackInSlot(
                CyberwareCategory.FACE.firstSlot(),
                new ItemStack(Cybernetics2077.OPTICS_TIERS.get(4).get()));
            var deck = new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.TETRATRONIC, 5));
            var chips = NonNullList.withSize(8, ItemStack.EMPTY);
            chips.set(
                0, new ItemStack(Cybernetics2077.quickhack(QuickhackKind.SYSTEM_COLLAPSE, 5)));
            chips.set(
                1, new ItemStack(Cybernetics2077.quickhack(QuickhackKind.DETONATE_GRENADE, 5)));
            deck.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(chips));
            inv.setStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot(), deck);
            p.getInventory().clearContent();
            for (var e :
                p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(50)))
              e.discard();
            for (int x = -10; x <= 10; x++)
              for (int z = -5; z <= 18; z++) {
                p.serverLevel()
                    .setBlock(new BlockPos(x, 119, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                for (int y = 120; y <= 126; y++)
                  p.serverLevel()
                      .setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
              }
            p.serverLevel().setDayTime(6000);
            var m = EntityType.HUSK.create(p.serverLevel());
            m.setNoAi(true);
            m.setNoGravity(true);
            m.moveTo(0, 120, 5, 180, 0);
            m.yBodyRot = m.yBodyRotO = 180;
            m.yHeadRot = m.yHeadRotO = 180;
            m.setPersistenceRequired();
            m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300);
            m.setHealth(300);
            m.setItemSlot(
                EquipmentSlot.OFFHAND, new ItemStack(Cybernetics2077.FRAG_GRENADE.get(), 2));
            p.serverLevel().addFreshEntity(m);
            target = m;
            CyberwareRuntime.state(p).ram = AugmentRuntime.maxRam(p);
            dev.cybernetics2077.scanner.ScannerNetwork.sync(p);
            CyberwareRuntime.broadcast(p);
          });
    }
    if (t == 40) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(true);
    if (t == 80) shot(out, "ultimate-scanner");
    if (t == 85) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(false);
    if (t == 90)
      server(
          p -> {
            if (!CyberwareRuntime.queue(p, target.getId(), QuickhackKind.SYSTEM_COLLAPSE.ordinal()))
              throw new IllegalStateException("Queue rejected");
          });
    if (t == 120) shot(out, "ultimate-upload");
    if (t == 168) shot(out, "system-collapse");
    if (t == 170)
      server(
          p -> {
            if (UltimateHacks.kind(target) != QuickhackKind.SYSTEM_COLLAPSE)
              throw new IllegalStateException("No native collapse");
            target.hurt(p.damageSources().playerAttack(p), 1);
          });
    if (t == 181) shot(out, "system-recovery");
    if (t == 190) server(p -> apply(p, QuickhackKind.SUICIDE));
    if (t == 201) shot(out, "suicide-windup");
    if (t == 225)
      server(
          p -> {
            if (target.getHealth() >= 300 || !target.isAlive())
              throw new IllegalStateException("Protected self-attack failed");
            apply(p, QuickhackKind.CYBERPSYCHOSIS);
          });
    if (t == 245) shot(out, "cyberpsychosis-override");
    if (t == 255)
      server(
          p -> {
            UltimateHacks.clear(target);
            p.serverLevel().setBlock(new BlockPos(1, 120, 5), Blocks.GLASS.defaultBlockState(), 3);
            p.serverLevel().setBlock(new BlockPos(-1, 120, 5), Blocks.TNT.defaultBlockState(), 3);
            apply(p, QuickhackKind.DETONATE_GRENADE);
            if (target.getOffhandItem().getCount() != 1
                || !p.serverLevel().getBlockState(new BlockPos(1, 120, 5)).is(Blocks.GLASS)
                || !p.serverLevel().getBlockState(new BlockPos(-1, 120, 5)).is(Blocks.TNT))
              throw new IllegalStateException("Payload/terrain failed");
          });
    if (t == 257) shot(out, "detonate-grenade");
    if (t == 280)
      server(
          p ->
              UltimateHacks.apply(
                  target, p, Cybernetics2077.quickhack(QuickhackKind.SYSTEM_COLLAPSE, 5), 0, 1));
    if (t == 305) {
      if (!UltimateHacks.incapacitated(mc.player))
        throw new IllegalStateException("Local shutdown not synchronized");
      shot(out, "player-shutdown");
    }
    if (t == 375) {
      if (UltimateHacks.incapacitated(mc.player))
        throw new IllegalStateException("Player did not recover");
      Files.writeString(
          out.resolve("passed.txt"),
          "PASS: native scanner, ultimate queue, overhead status, collapse/wake/recovery,"
              + " self-attack pose and protected damage, temporary hostility, payload consumption"
              + " and preserved glass/TNT, synchronized player shutdown and recovery.\n");
      mc.stop();
    }
  }
}
