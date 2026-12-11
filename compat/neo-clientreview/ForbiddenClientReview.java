package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.forbidden.*;
import java.nio.file.*;
import java.util.Set;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Actual held scanner/network pursuit, persistent liability and native tooltip rendering. */
@net.neoforged.fml.common.EventBusSubscriber(
    modid = Cybernetics2077.ID,
    value = net.neoforged.api.distmarker.Dist.CLIENT)
public final class ForbiddenClientReview {
  private static int currentTick, repeatedHurtSounds;

  @net.neoforged.bus.api.SubscribeEvent
  public static void sound(net.neoforged.neoforge.client.event.sound.PlaySoundEvent e) {
    if (currentTick > 111
        && currentTick < 140
        && e.getSound() != null
        && e.getSound().getLocation().getPath().startsWith("entity.player.hurt"))
      repeatedHurtSounds++;
  }

  private static volatile Throwable failure;
  private static LivingEntity prey;
  private static int frames;

  private static void check(boolean v, String msg) {
    if (!v) throw new IllegalStateException(msg);
  }

  private static void server(java.util.function.Consumer<ServerPlayer> work) {
    var mc = Minecraft.getInstance();
    mc.getSingleplayerServer()
        .execute(
            () -> {
              try {
                work.accept(
                    mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));
              } catch (Throwable e) {
                failure = e;
              }
            });
  }

  private static void install(ServerPlayer p, ForbiddenKind kind) {
    for (int i = 0; i < p.getData(Cybernetics2077.CYBERWARE).getSlots(); i++)
      p.getData(Cybernetics2077.CYBERWARE).setStackInSlot(i, ItemStack.EMPTY);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            kind.category.firstSlot(), new ItemStack(ForbiddenContent.IMPLANTS.get(kind).get()));
    CyberwareRuntime.broadcast(p);
  }

  private static void shot(Path out, String name) {
    Screenshot.grab(
        out.toFile(), name + ".png", Minecraft.getInstance().getMainRenderTarget(), m -> {});
  }

  private static final class TooltipScreen extends Screen {
    private final ForbiddenKind kind;

    TooltipScreen(ForbiddenKind kind) {
      super(Component.literal("Forbidden tooltip review"));
      this.kind = kind;
    }

    @Override
    public boolean isPauseScreen() {
      return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
      g.fill(0, 0, width, height, 0xe8070b13);
      g.drawString(font, "FORBIDDEN // " + kind.ai, 22, 18, kind.color, false);
      var stack = new ItemStack(ForbiddenContent.IMPLANTS.get(kind).get());
      g.renderItem(stack, 30, 43);
      g.drawString(font, "TIER 5 / ROGUE ARCHITECTURE", 55, 48, 0xffb8c7d7, false);
      g.renderTooltip(font, stack, Math.min(width - 20, 280), 80);
    }
  }

  public static void tick(int t, Path out) throws Exception {
    if (failure != null)
      throw new IllegalStateException("Forbidden native server fixture", failure);
    var mc = Minecraft.getInstance();
    currentTick = t;
    if (t == 0) {
      Files.createDirectories(out);
      Files.createDirectories(out.resolve("tooltip-frames"));
      mc.player.closeContainer();
      mc.setScreen(null);
      org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1280, 720);
      mc.options.guiScale().set(2);
      mc.resizeDisplay();
      mc.options.hideGui = false;
      dev.cybernetics2077.client.ui.ScannerClient.KEY.setKeyModifierAndCode(
          net.neoforged.neoforge.client.settings.KeyModifier.NONE,
          dev.cybernetics2077.client.ui.ScannerClient.KEY.getKey());
      server(
          p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.setNoGravity(true);
            p.teleportTo(p.serverLevel(), 0, 91, 0, Set.of(), 0, 0);
            p.removeAllEffects();
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            p.setHealth(100);
            p.setAbsorptionAmount(0);
            p.setData(
                Cybernetics2077.PSYCHOSIS, new dev.cybernetics2077.psychosis.CyberpsychosisState());
            p.setData(Cybernetics2077.AUGMENT_STATE, new AugmentState());
            p.setData(ForbiddenContent.STATE, new ForbiddenState());
            p.getData(dev.cybernetics2077.city.CityContent.ACCOUNT).reputation(50);
            p.serverLevel().setDayTime(6000);
            p.serverLevel()
                .getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(80))
                .forEach(Entity::discard);
            for (int x = -14; x <= 14; x++)
              for (int z = -3; z <= 17; z++) {
                p.serverLevel()
                    .setBlock(
                        new BlockPos(x, 90, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
                for (int y = 91; y <= 96; y++)
                  p.serverLevel()
                      .setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
              }
            for (int i = 0; i < 3; i++) {
              var mob = EntityType.HUSK.create(p.serverLevel());
              mob.setNoAi(true);
              mob.setNoGravity(true);
              mob.setPos((i - 1) * 5, 91, 9);
              mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
              mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
              mob.setHealth(1000);
              mob.setCustomName(Component.literal(i == 1 ? "VORAX TEST PREY" : "COMBAT OPPONENT"));
              p.serverLevel().addFreshEntity(mob);
              if (i == 1) prey = mob;
            }
            install(p, ForbiddenKind.VORAX);
          });
    }
    if (t == 5) {
      mc.options.guiScale().set(2);
      mc.resizeDisplay();
    }
    if (t == 20) dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(true);
    if (t == 40) {
      check(
          dev.cybernetics2077.client.ui.ScannerClient.available(),
          "Oracle scanner unavailable without deck");
      dev.cybernetics2077.client.ui.ScannerClient.quickhack();
    }
    if (t == 55)
      server(
          p -> {
            check(ForbiddenRuntime.prey(p) == prey, "Actual scanner click did not mark prey");
            check(CyberwareRuntime.deck(p).isEmpty(), "Fixture accidentally installed a deck");
            for (int i = 0; i < 3; i++) {
              prey.invulnerableTime = 0;
              prey.hurt(p.damageSources().playerAttack(p), 10);
            }
            check(
                Math.abs(prey.getHealth() - 967) < .01
                    && ForbiddenRuntime.state(p).getInt("preyHits") == 3,
                "Successful-hit damage ramp failed: hp="
                    + prey.getHealth()
                    + " stacks="
                    + ForbiddenRuntime.state(p).getInt("preyHits"));
            CyberwareRuntime.broadcast(p);
          });
    if (t == 70) shot(out, "vorax-scanner-pursuit");
    if (t == 75) {
      dev.cybernetics2077.client.ui.ScannerClient.KEY.setDown(false);
      mc.options.keyUp.setDown(true);
    }
    if (t == 82)
      server(
          p ->
              check(
                  p.getAttributeValue(Attributes.MOVEMENT_SPEED) > .119,
                  "Moving toward prey did not grant +20% speed: "
                      + p.getAttributeValue(Attributes.MOVEMENT_SPEED)));
    if (t == 86) mc.options.keyUp.setDown(false);
    if (t == 90) shot(out, "vorax-marked-prey");
    if (t == 100)
      server(
          p -> {
            install(p, ForbiddenKind.MERCATOR);
            ForbiddenRuntime.tick(p);
            check(
                p.getArmorValue() == 5 && p.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 2,
                "Mercator base defenses missing");
            p.getFoodData().setFoodLevel(10);
            p.setHealth(50);
            p.hurt(p.damageSources().generic(), 20);
            float hp = p.getHealth();
            p.heal(10);
            check(Math.abs(p.getHealth() - hp - 7) < .01, "Mercator healing debt penalty failed");
            CyberwareRuntime.broadcast(p);
          });
    if (t == 115) mc.setScreen(new TooltipScreen(ForbiddenKind.MERCATOR));
    if (t == 125) {
      check(
          mc.player.hurtTime == 0 && repeatedHurtSounds == 0,
          "Deferred wounds repeated client flinch/hurt sound");
      float displayedHealth = mc.player.getHealth();
      server(
          p -> {
            check(
                ForbiddenRuntime.debt(p) > 0 && p.invulnerableTime == 0,
                "Deferred wounds expired early or created hit immunity");
            check(
                Math.abs(p.getHealth() - displayedHealth) < .3,
                "Quiet client health is stale: " + displayedHealth + " vs " + p.getHealth());
          });
    }
    if (t == 130) shot(out, "mercator-dark-tooltip");
    if (t == 135)
      server(
          p -> {
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().generic(), 8);
          });
    if (t == 138)
      check(
          mc.player.hurtTime > 0 && repeatedHurtSounds > 0,
          "Ordinary attacks lost their client flinch/sound while debt remained");
    if (t == 140) {
      mc.setScreen(null);
      server(
          p -> {
            ForbiddenRuntime.state(p).remove("debt");
            install(p, ForbiddenKind.PALINODE);
            ForbiddenRuntime.state(p).putBoolean("forbiddenCombat", false);
            ForbiddenRuntime.combat(p, true);
            check(
                ExpansionRuntime.temporalStrength(p) == 4
                    && ExpansionRuntime.personalStrength(p) == 4,
                "PALINODE field wrong");
          });
    }
    if (t == 155) {
      check(
          dev.cybernetics2077.temporal.Sandevistan.accelerated(mc.player)
              && dev.cybernetics2077.client.temporal.SandevistanClient.intensity > .8f,
          "PALINODE did not activate the shared Sandevistan lens/audio/echo presentation");
      shot(out, "palinode-burst");
    }
    if (t == 165) mc.setScreen(new TooltipScreen(ForbiddenKind.PALINODE));
    if (t >= 170 && t < 230) {
      Screenshot.grab(
          out.resolve("tooltip-frames").toFile(),
          String.format("%04d.png", frames++),
          mc.getMainRenderTarget(),
          m -> {});
    }
    if (t == 195) shot(out, "palinode-dark-tooltip");
    if (t == 235) mc.setScreen(new TooltipScreen(ForbiddenKind.VORAX));
    if (t == 250) shot(out, "vorax-dark-tooltip");
    if (t == 255) {
      org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 960, 720);
      mc.options.guiScale().set(3);
      mc.resizeDisplay();
    }
    if (t == 260) {
      mc.options.guiScale().set(3);
      mc.resizeDisplay();
    }
    if (t == 275) shot(out, "vorax-tooltip-small");
    if (t == 280) {
      mc.setScreen(null);
      server(
          p -> {
            var s = ForbiddenRuntime.state(p);
            s.putLong("palEnd", p.level().getGameTime());
            s.putLong("palBacklash", p.level().getGameTime() + 120);
            install(p, ForbiddenKind.VORAX);
            p.invulnerableTime = 0;
            p.setHealth(100);
            p.hurt(p.damageSources().generic(), 20);
            check(Math.abs(p.getHealth() - 75) < .01, "Swap erased delayed PALINODE backlash");
            AugmentRuntime.action(p, 10);
            CyberwareRuntime.broadcast(p);
          });
    }
    if (t == 295) {
      try (var images = Files.list(out.resolve("tooltip-frames/screenshots"))) {
        check(images.count() == 60, "Tooltip animation frame export incomplete");
      }
      Files.writeString(
          out.resolve("passed.txt"),
          "PASS: held scanner actual pursuit packet without cyberdeck/RAM; 10/11/12 damage ramp;"
              + " synchronized prey HUD; Mercator armor/toughness and healing liability; PALINODE"
              + " field and durable backlash; native dark animated tooltips at 640x360 and 320x240"
              + " GUI.\n");
      mc.stop();
    }
  }

  private ForbiddenClientReview() {}
}
