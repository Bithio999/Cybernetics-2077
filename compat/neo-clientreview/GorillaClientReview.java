package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.mantis.CyberwareClient;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import java.nio.file.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.PacketDistributor;

public final class GorillaClientReview {
  private static volatile Throwable failure;
  private static LivingEntity target, bystander, npcVictim;
  private static int npc;

  private static void server(java.util.function.Consumer<ServerPlayer> work) {
    var mc = Minecraft.getInstance();
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                work.accept(
                    mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));
              } catch (Throwable t) {
                failure = t;
              }
            });
  }

  private static void action(int id) {
    var mc = Minecraft.getInstance();
    if (id == 1) {
      mc.options.keyAttack.setDown(true);
      dev.cybernetics2077.client.gorilla.GorillaClient.attack();
    } else if (id == 3) mc.options.keyAttack.setDown(false);
    else if (id == 2) {
      mc.options.keyUse.setDown(true);
      dev.cybernetics2077.client.gorilla.GorillaClient.guard();
    } else if (id == 4) mc.options.keyUse.setDown(false);
    else PacketDistributor.sendToServer(new CyberwareNetwork.Action(id));
  }

  private static void install(ServerPlayer p, MantisVariant variant) {
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            CyberwareCategory.ARMS.firstSlot(),
            new ItemStack(Cybernetics2077.GORILLA_ARMS.get(variant).get(3).get()));
    var s = CyberwareRuntime.state(p);
    s.deployed = false;
    s.gorillaSource = ItemStack.EMPTY;
    s.changed = p.level().getGameTime() - 100;
    s.charge = -1;
    s.gorillaBlock = -1;
    s.pendingHit = false;
    s.lastAttack = -1000;
    s.gorillaWindup = 0;
    CyberwareRuntime.broadcast(p);
  }

  private static void resetTargets(ServerPlayer p) {
    target.setPos(p.position().add(0, 0, 2.5));
    target.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    target.invulnerableTime = 0;
    bystander.setPos(p.position().add(1.5, 0, 2.5));
    bystander.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
  }

  private static void shot(Path out, String name) {
    var mc = Minecraft.getInstance();
    try {
      Files.writeString(
          out.resolve(name + "-camera.txt"),
          mc.options.getCameraType()
              + " / "
              + mc.gameRenderer.getMainCamera().getPosition()
              + " player="
              + mc.player.position());
    } catch (java.io.IOException failure) {
      throw new IllegalStateException(failure);
    }
    Screenshot.grab(
        out.toFile(), name + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> {});
  }

  public static void tick(int t, Path out) throws Exception {
    if (failure != null) throw new IllegalStateException("Gorilla server fixture", failure);
    var mc = Minecraft.getInstance();
    if (t == 0) {
      Files.createDirectories(out);
      mc.player.closeContainer();
      mc.setScreen(null);
      mc.options.hideGui = false;
      mc.options.setCameraType(CameraType.FIRST_PERSON);
      mc.options.fov().set(70);
      mc.player.setYRot(0);
      mc.player.setXRot(0);
      server(
          p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(0, 120, 0);
            p.setNoGravity(true);
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
            p.setHealth(20);
            p.removeAllEffects();
            p.getInventory().clearContent();
            p.setData(Cybernetics2077.AUGMENT_STATE, new AugmentState());
            p.setData(
                Cybernetics2077.PSYCHOSIS, new dev.cybernetics2077.psychosis.CyberpsychosisState());
            var inv = p.getData(Cybernetics2077.CYBERWARE);
            for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
            for (var e :
                p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(80)))
              e.discard();
            for (int x = -12; x <= 12; x++)
              for (int z = -6; z <= 18; z++) {
                p.serverLevel()
                    .setBlock(new BlockPos(x, 119, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                for (int y = 120; y < 129; y++)
                  p.serverLevel()
                      .setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
              }
            p.serverLevel().setDayTime(6000);
            var a = EntityType.HUSK.create(p.serverLevel());
            var b = EntityType.HUSK.create(p.serverLevel());
            for (var m : new Mob[] {a, b}) {
              m.setNoAi(true);
              m.setNoGravity(true);
              m.setPersistenceRequired();
              m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
              m.setHealth(1000);
              p.serverLevel().addFreshEntity(m);
            }
            target = a;
            bystander = b;
            resetTargets(p);
            install(p, MantisVariant.PHYSICAL);
          });
    }
    if (t == 5) {
      mc.gui.getChat().clearMessages(true);
      Files.writeString(out.resolve("capture-start.flag"), "start");
    }
    if (t == 10) action(0);
    if (t == 18) shot(out, "gorilla-deploy-open");
    if (t == 29) shot(out, "gorilla-deploy-flex");
    if (t == 50) {
      if (!CyberwareClient.own().getBoolean("gorilla") || !CyberwareClient.active())
        throw new IllegalStateException("Gorilla deployment not synchronized");
      shot(out, "gorilla-ready");
    }
    if (t == 60 || t == 80 || t == 100) {
      server(GorillaClientReview::resetTargets);
      action(1);
    }
    if (t == 61 || t == 81 || t == 101) action(3);
    if (t >= 62 && t <= 74 && t % 2 == 0) shot(out, "gorilla-jab-frame-" + (t - 62));
    if (t >= 82 && t <= 94 && t % 2 == 0) shot(out, "gorilla-cross-frame-" + (t - 82));
    if (t >= 102 && t <= 114 && t % 2 == 0) shot(out, "gorilla-hook-frame-" + (t - 102));
    if (t == 65) shot(out, "gorilla-jab");
    if (t == 85) shot(out, "gorilla-cross");
    if (t == 105) shot(out, "gorilla-hook");
    if (t == 120)
      server(
          p -> {
            if (target.getHealth() >= 970 || bystander.getHealth() != 1000)
              throw new IllegalStateException(
                  "Punch contacts or single-target isolation failed: "
                      + target.getHealth()
                      + " / "
                      + bystander.getHealth());
          });
    if (t == 125) {
      server(GorillaClientReview::resetTargets);
      action(1);
    }
    if (t == 133) shot(out, "gorilla-heavy-windup");
    if (t == 142) shot(out, "gorilla-heavy-held");
    if (t == 146) action(3);
    if (t == 153) shot(out, "gorilla-heavy-contact");
    if (t == 160) shot(out, "gorilla-heavy-recovery");
    if (t == 170) action(2);
    if (t == 180) {
      if (CyberwareClient.own().getLong("gorillaBlock") < 0)
        throw new IllegalStateException("Block did not synchronize");
      shot(out, "gorilla-block");
      server(
          p -> {
            target.setPos(p.position().add(0, 0, 1));
            p.setHealth(20);
            p.invulnerableTime = 0;
            p.hurt(target.damageSources().mobAttack(target), 10);
            if (Math.abs(p.getHealth() - 16) > .05)
              throw new IllegalStateException(
                  "Frontal block did not reduce damage: " + p.getHealth());
            p.setHealth(20);
            p.invulnerableTime = 0;
            target.setPos(p.position().add(0, 0, -1));
            p.hurt(target.damageSources().mobAttack(target), 10);
            if (Math.abs(p.getHealth() - 10) > .05)
              throw new IllegalStateException("Rear damage incorrectly blocked");
            p.setHealth(20);
            resetTargets(p);
          });
    }
    if (t == 185) action(4);
    if (t == 186)
      server(
          p -> {
            p.teleportTo(0, 120, 0);
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            target.setPos(6, 120, 8);
            bystander.setPos(8, 120, 8);
          });
    if (t == 190) mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
    if (t == 200) shot(out, "gorilla-third-person");
    if (t == 205) mc.options.setCameraType(CameraType.FIRST_PERSON);
    if (t == 215 || t == 300 || t == 390)
      server(
          p -> {
            install(
                p,
                t == 215
                    ? MantisVariant.THERMAL
                    : t == 300 ? MantisVariant.ELECTRICAL : MantisVariant.TOXIC);
            resetTargets(p);
          });
    if (t == 220 || t == 305 || t == 395) action(0);
    if (t == 260 || t == 345 || t == 435) {
      if (!CyberwareClient.active()) throw new IllegalStateException("Variant not readied at " + t);
      shot(out, t == 260 ? "gorilla-thermal" : t == 345 ? "gorilla-electrical" : "gorilla-toxic");
    }
    if (t == 270 || t == 355 || t == 445) action(1);
    if (t == 271 || t == 356 || t == 446) action(3);
    if (t == 465)
      server(
          p -> {
            p.setGameMode(GameType.CREATIVE);
            var m = dev.cybernetics2077.city.CityContent.CYBERPSYCHO.get().create(p.serverLevel());
            m.configure(1, 13);
            m.getData(Cybernetics2077.CYBERWARE)
                .setStackInSlot(
                    CyberwareCategory.ARMS.firstSlot(),
                    new ItemStack(
                        Cybernetics2077.GORILLA_ARMS.get(MantisVariant.PHYSICAL).get(3).get()));
            m.moveTo(3, 120, 4, 180, 0);
            p.serverLevel().addFreshEntity(m);
            GorillaRuntime.initialize(m);
            var cow = EntityType.COW.create(p.serverLevel());
            cow.setPos(3, 120, 6.3);
            cow.setNoAi(true);
            cow.setNoGravity(true);
            cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            cow.setHealth(1000);
            p.serverLevel().addFreshEntity(cow);
            npc = m.getId();
            npcVictim = cow;
            m.setTarget(cow);
            PacketDistributor.sendToPlayersTrackingEntity(
                m, new CyberwareNetwork.State(dev.cybernetics2077.mob.MobImplants.snapshot(m)));
          });
    if (t == 515) {
      server(
          p -> {
            if (npcVictim.getHealth() >= 1000)
              throw new IllegalStateException("NPC did not use Gorilla Arms");
          });
      shot(out, "gorilla-npc");
    }
    if (t == 525)
      server(
          p -> {
            p.setGameMode(GameType.SURVIVAL);
            var m = (Mob) p.serverLevel().getEntity(npc);
            if (m != null) {
              m.setTarget(null);
              m.setNoAi(true);
            }
            p.getData(Cybernetics2077.CYBERWARE)
                .setStackInSlot(
                    CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
                    new ItemStack(Cybernetics2077.augment(Augment.MILITECH_APOGEE, 5)));
            var s = AugmentRuntime.state(p);
            s.sandyCharge = 1;
            s.sandyRearm = 0;
            if (!dev.cybernetics2077.temporal.Sandevistan.toggle(p))
              throw new IllegalStateException("Sandevistan failed");
            resetTargets(p);
          });
    if (t == 535) action(1);
    if (t == 536) action(3);
    if (t == 541) shot(out, "gorilla-sandevistan");
    if (t == 555)
      PacketDistributor.sendToServer(dev.cybernetics2077.network.OpenCyberware.INSTANCE);
    if (t == 575) {
      if (!(mc.screen instanceof dev.cybernetics2077.client.ui.CyberwareScreen))
        throw new IllegalStateException("Cyberware viewer did not open");
      var f = mc.screen.getClass().getDeclaredField("selected");
      f.setAccessible(true);
      f.setInt(mc.screen, CyberwareCategory.ARMS.firstSlot());
    }
    if (t == 585) shot(out, "gorilla-cyberware-menu");
    if (t == 600) {
      if (!CyberwareClient.active())
        throw new IllegalStateException("Sandevistan retracted Gorilla Arms");
      Files.writeString(
          out.resolve("passed.txt"),
          "PASS: real Gorilla deployment; articulated guard, three light strokes and heavy"
              + " windup/contact/recovery; actual single-target damage; frontal-only blocking;"
              + " third person; all variants; NPC real attacks; Sandevistan.\n");
      mc.stop();
    }
  }
}
