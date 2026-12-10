package dev.cybernetics2077.review;

import static dev.cybernetics2077.review.AugmentGameTests.*;

import dev.cybernetics2077.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class MonowireGameTests {
  static net.minecraft.server.level.ServerPlayer wielder(GameTestHelper h, int tier) {
    var p = player(h);
    p.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 4, 2))));
    p.setPos(
        p.getX(),
        120
            + Math.floorMod(
                h.absolutePos(BlockPos.ZERO).getX() + 31 * h.absolutePos(BlockPos.ZERO).getZ(),
                120),
        p.getZ());
    p.setYRot(0);
    p.setXRot(0);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            CyberwareCategory.ARMS.firstSlot(),
            new ItemStack(
                Cybernetics2077.MONOWIRES.get(MantisVariant.PHYSICAL).get(tier - 2).get()));
    return p;
  }

  static LivingEntity target(GameTestHelper h, net.minecraft.world.phys.Vec3 at) {
    // Contact queries require the target section to be accessible, including across chunk edges.
    h.getLevel().getChunk(BlockPos.containing(at));
    var cow = EntityType.COW.create(h.getLevel());
    cow.setPos(at);
    cow.setNoAi(true);
    cow.setNoGravity(true);
    cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
    cow.setHealth(100);
    h.getLevel().addFreshEntity(cow);
    return cow;
  }

  @GameTest(template = "empty", batch = "monowire", timeoutTicks = 60)
  public static void wireFamiliesAppendAfterSavedCataloguePrefixAndAppearInCreative(
      GameTestHelper h) {
    var offers = dev.cybernetics2077.city.CyberwareCatalogue.offers();
    h.assertTrue(
        offers.size() == 455
            && offers.get(197).item() == Cybernetics2077.augment(Augment.MILITECH_APOGEE, 5),
        "Saved shop prefix changed");
    for (var v : MantisVariant.values())
      for (int t = 2; t <= 5; t++) {
        var item = Cybernetics2077.MONOWIRES.get(v).get(t - 2).get();
        h.assertTrue(
            item.tier().level == t
                && item.category() == CyberwareCategory.ARMS
                && CreativeContent.items().contains(item),
            "Wire not installable/searchable");
      }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "monowire", timeoutTicks = 60)
  public static void fanHitsAdjacentEnemiesButNotBehindOrOutOfRange(GameTestHelper h) {
    var p = wielder(h, 2);
    var a = target(h, p.position().add(0, 0, 4));
    var b = target(h, p.position().add(2, 0, 4));
    var behind = target(h, p.position().add(0, 0, -3));
    var far = target(h, p.position().add(0, 0, 9));
    int hits = MonowireRuntime.sweep(p, 0);
    h.assertTrue(
        hits == 2,
        "Fan hit count="
            + hits
            + " HP="
            + a.getHealth()
            + "/"
            + b.getHealth()
            + " LOS="
            + p.hasLineOfSight(a)
            + " look="
            + p.getLookAngle());
    h.assertTrue(
        a.getHealth() == 93
            && b.getHealth() == 93
            && behind.getHealth() == 100
            && far.getHealth() == 100,
        "Wrong fan damage/geometry");
    var overhead = target(h, p.position().add(0, 6, 0));
    p.setXRot(-90);
    h.assertTrue(
        MonowireRuntime.sweep(p, 3) == 1 && overhead.getHealth() == 86,
        "Aimed overhead lash missed a target in reach");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "monowire", timeoutTicks = 60)
  public static void wallsAndAlliesBlockContacts(GameTestHelper h) {
    var p = wielder(h, 2);
    var a = target(h, p.position().add(0, 0, 4));
    var ally = target(h, p.position().add(.5, 0, 1));
    var board = h.getLevel().getScoreboard();
    var team = board.addPlayerTeam("wire_allies");
    board.addPlayerToTeam(p.getScoreboardName(), team);
    board.addPlayerToTeam(ally.getScoreboardName(), team);
    var wall = p.blockPosition().offset(0, 0, 2);
    for (int y = 0; y < 4; y++)
      for (int x = -2; x <= 2; x++)
        h.getLevel().setBlock(wall.offset(x, y, 0), Blocks.STONE.defaultBlockState(), 3);
    h.assertTrue(
        MonowireRuntime.sweep(p, 3) == 0 && a.getHealth() == 100,
        "Wire hit through a wall or an allied entity");
    board.removePlayerTeam(team);
    a.discard();
    ally.discard();
    p.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "monowire", timeoutTicks = 60)
  public static void payloadMenuOnlyAcceptsOwnedControlChipsAtWireTier(GameTestHelper h) {
    var p = wielder(h, 2);
    var stack = MonowireRuntime.stack(p);
    var menu =
        new CyberdeckMenu(
            1, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL, stack);
    h.assertTrue(
        menu.monowire() && menu.programSlots() == 1 && menu.tier().level == 2,
        "Wire menu metadata wrong");
    h.assertTrue(
        !menu.getSlot(0)
            .mayPlace(new ItemStack(Cybernetics2077.quickhack(QuickhackKind.SHORT_CIRCUIT, 2))),
        "Combat hack accepted");
    h.assertTrue(
        !menu.getSlot(0)
            .mayPlace(new ItemStack(Cybernetics2077.quickhack(QuickhackKind.REBOOT_OPTICS, 3))),
        "Over-tier chip accepted");
    var chip = new ItemStack(Cybernetics2077.quickhack(QuickhackKind.CRIPPLE_MOVEMENT, 2));
    h.assertTrue(menu.getSlot(0).mayPlace(chip), "Control chip rejected");
    menu.getSlot(0).set(chip);
    h.assertTrue(
        MonowireItem.payload(stack) == chip.getItem() && menu.stillValid(p),
        "Chip not persisted on implanted wire");
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(CyberwareCategory.ARMS.firstSlot(), ItemStack.EMPTY);
    h.assertTrue(!menu.stillValid(p), "Detached wire menu still usable");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "monowire", timeoutTicks = 60)
  public static void payloadNeedsCyberdeckAndRestoresRamOncePerSweep(GameTestHelper h) {
    var p = wielder(h, 2);
    var a = target(h, p.position().add(0, 0, 4));
    var b = target(h, p.position().add(2, 0, 4));
    var menu =
        new CyberdeckMenu(
            1,
            p.getInventory(),
            net.minecraft.world.inventory.ContainerLevelAccess.NULL,
            MonowireRuntime.stack(p));
    menu.getSlot(0)
        .set(new ItemStack(Cybernetics2077.quickhack(QuickhackKind.CRIPPLE_MOVEMENT, 2)));
    CyberwareRuntime.state(p).ram = 0;
    MonowireRuntime.sweep(p, 3);
    h.assertTrue(
        !QuickhackEffects.affected(a, QuickhackKind.CRIPPLE_MOVEMENT)
            && CyberwareRuntime.state(p).ram == 0,
        "Wire hacked without cyberdeck");
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
            new ItemStack(Cybernetics2077.CYBERDECK_TIERS.get(1).get()));
    a.invulnerableTime = b.invulnerableTime = 0;
    MonowireRuntime.sweep(p, 3);
    h.assertTrue(
        QuickhackEffects.affected(a, QuickhackKind.CRIPPLE_MOVEMENT),
        "Charged control delivery failed HP="
            + a.getHealth()
            + " chip="
            + MonowireItem.payload(MonowireRuntime.stack(p))
            + " cooldown="
            + CyberwareRuntime.state(p).wirePayloadReady);
    h.assertTrue(
        CyberwareRuntime.state(p).ram == .5f,
        "RAM recovery stacked per victim instead of per swing");
    h.assertTrue(
        CyberwareRuntime.state(p).wirePayloadReady > p.level().getGameTime(),
        "Payload has no cooldown");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "monowire", timeoutTicks = 60)
  public static void forgedAttackSpamAndEquipmentSwapCannotRepeatAContact(GameTestHelper h) {
    var p = wielder(h, 2);
    var t = target(h, p.position().add(0, 0, 4));
    var s = CyberwareRuntime.state(p);
    CyberwareRuntime.action(p, 0);
    s.changed -= 60;
    CyberwareRuntime.action(p, 1);
    long attack = s.attack;
    CyberwareRuntime.action(p, 1);
    h.assertTrue(s.attack == attack && s.pendingHit, "Repeated packet changed pending contact");
    s.attack -= 20;
    MonowireRuntime.tick(p);
    float health = t.getHealth();
    MonowireRuntime.tick(p);
    h.assertTrue(
        health == 93 && t.getHealth() == health,
        "Contact HP=" + health + " actual=" + t.getHealth());
    var replacement =
        new ItemStack(Cybernetics2077.MONOWIRES.get(MantisVariant.PHYSICAL).getFirst().get());
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(CyberwareCategory.ARMS.firstSlot(), replacement);
    MonowireRuntime.tick(p);
    h.assertTrue(!s.deployed && !s.pendingHit, "Swapping wire retained old attack");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "monowireNpc", timeoutTicks = 60)
  public static void chromedNetrunnerUsesWireAndProgramsAValidTierOnePayload(GameTestHelper h) {
    var p = player(h);
    p.setPos(0, 170, 4);
    var mob = net.minecraft.world.entity.EntityType.HUSK.create(h.getLevel());
    mob.setPos(0, 170, 0);
    mob.setYRot(0);
    mob.setXRot(0);
    dev.cybernetics2077.mob.EnhancedMobs.install(
        mob,
        java.util.List.of(
            Cybernetics2077.MONOWIRES.get(MantisVariant.PHYSICAL).getFirst().get(),
            Cybernetics2077.CYBERDECK_TIERS.getFirst().get()));
    dev.cybernetics2077.mob.MobImplants.initialize(mob);
    h.assertTrue(
        MonowireItem.payload(MonowireRuntime.stack(mob)).kind() == QuickhackKind.REBOOT_OPTICS,
        "NPC was assigned a chip above deck tier");
    h.getLevel().addNewPlayer(p);
    h.getLevel().addFreshEntity(mob);
    float before = p.getHealth();
    mob.setTarget(p);
    var goal =
        ((dev.cybernetics2077.mixin.MobGoalAccess) mob)
            .cybernetics$goals().getAvailableGoals().stream()
                .map(net.minecraft.world.entity.ai.goal.WrappedGoal::getGoal)
                .filter(g -> g.getClass().getName().contains("MonowireRuntime"))
                .findFirst()
                .orElseThrow();
    h.assertTrue(goal.canUse(), "Wire NPC cannot use its attack goal");
    goal.tick();
    mob.tickCount += 5;
    goal.tick();
    h.assertTrue(p.getHealth() < before, "NPC wire did not inflict a contact");
    p.discard();
    mob.discard();
    h.succeed();
  }
}
