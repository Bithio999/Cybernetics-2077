package dev.cybernetics2077.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class GorillaGameTests {
  static net.minecraft.server.level.ServerPlayer player(GameTestHelper h) {
    var p = MonowireGameTests.wielder(h, 2);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            CyberwareCategory.ARMS.firstSlot(),
            new ItemStack(
                Cybernetics2077.GORILLA_ARMS.get(MantisVariant.PHYSICAL).getFirst().get()));
    p.setXRot(7);
    return p;
  }

  static CyberwareRuntime.State ready(net.minecraft.server.level.ServerPlayer p) {
    var s = CyberwareRuntime.state(p);
    s.changed = p.level().getGameTime() - 100;
    CyberwareRuntime.action(p, 0);
    s.changed -= GorillaRules.DEPLOY;
    return s;
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void variantsHaveResearchedTiersCapacityAndAppendOnlyOffers(GameTestHelper h) {
    var offers = dev.cybernetics2077.city.CyberwareCatalogue.offers();
    int count = 0;
    for (var v : MantisVariant.values())
      for (int tier = 2; tier <= 5; tier++) {
        var a = Cybernetics2077.GORILLA_ARMS.get(v).get(tier - 2).get();
        h.assertTrue(
            a.tier().level == tier
                && a.capacityCost() == 8
                && a.category() == CyberwareCategory.ARMS,
            "Gorilla Arms starting tier/capacity incorrect");
        h.assertTrue(
            CreativeContent.items().contains(a) && offers.get(431 + count).item() == a,
            "Missing creative item or changed saved offer prefix");
        count++;
      }
    h.assertTrue(offers.size() == 455, "Offer count");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void tapHoldAndContactAreServerOwnedAndCannotBeRepeated(GameTestHelper h) {
    var p = player(h);
    var t = MonowireGameTests.target(h, p.position().add(0, 0, 2.5));
    var s = ready(p);
    CyberwareRuntime.action(p, 1);
    h.assertTrue(s.charge >= 0 && !s.pendingHit && t.getHealth() == 100, "Press must only wind up");
    CyberwareRuntime.action(p, 3);
    CyberwareRuntime.action(p, 3);
    h.assertTrue(
        s.combo == 0 && s.pendingHit && t.getHealth() == 100, "Tap should queue one light contact");
    s.attack -= GorillaRules.impact(0);
    GorillaRuntime.tick(p);
    h.assertTrue(t.getHealth() == 91 && !s.pendingHit, "Light contact damage " + t.getHealth());
    GorillaRuntime.tick(p);
    h.assertTrue(t.getHealth() == 91, "Repeated contact");
    s.lastAttack -= 50;
    CyberwareRuntime.action(p, 1);
    s.charge -= GorillaRules.CHARGE;
    CyberwareRuntime.action(p, 3);
    h.assertTrue(s.combo == 3, "Hold should select a heavy punch");
    t.invulnerableTime = 0;
    s.attack -= GorillaRules.impact(3);
    GorillaRuntime.tick(p);
    h.assertTrue(Math.abs(t.getHealth() - 70.75) < .01, "Heavy contact " + t.getHealth());
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void aimedPunchOnlyHitsNearestEnemyAndCannotCrossTerrain(GameTestHelper h) {
    var p = player(h);
    var near = MonowireGameTests.target(h, p.position().add(0, 0, 1.7));
    var far = MonowireGameTests.target(h, p.position().add(0, 0, 2.8));
    var side = MonowireGameTests.target(h, p.position().add(1.5, 0, 2));
    h.assertTrue(
        GorillaRuntime.punch(p, 0)
            && near.getHealth() == 91
            && far.getHealth() == 100
            && side.getHealth() == 100,
        "Punch is not single target");
    near.discard();
    for (int y = 0; y < 4; y++)
      for (int x = -1; x <= 1; x++)
        h.getLevel()
            .setBlock(p.blockPosition().offset(x, y, 1), Blocks.STONE.defaultBlockState(), 3);
    h.assertTrue(
        !GorillaRuntime.punch(p, 3) && far.getHealth() == 100, "Punch crossed solid terrain");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void implantSwapAndMalfunctionCancelQueuedContacts(GameTestHelper h) {
    var p = player(h);
    var s = ready(p);
    CyberwareRuntime.action(p, 1);
    CyberwareRuntime.action(p, 3);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            CyberwareCategory.ARMS.firstSlot(),
            new ItemStack(
                Cybernetics2077.GORILLA_ARMS.get(MantisVariant.THERMAL).getFirst().get()));
    GorillaRuntime.tick(p);
    h.assertTrue(
        !s.deployed && !s.pendingHit && s.charge < 0 && s.gorillaBlock < 0,
        "Physical implant replacement retained contact");
    s.changed -= 100;
    CyberwareRuntime.action(p, 0);
    s.changed -= 100;
    CyberwareRuntime.action(p, 2);
    h.assertTrue(s.gorillaBlock >= 0, "Guard did not start");
    CyberwareRuntime.action(p, 4);
    h.assertTrue(s.gorillaBlock < 0, "Guard release ignored");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void frontalMeleeBlockDoesNotProtectRearOrMagic(GameTestHelper h) {
    var p = player(h);
    p.setXRot(0);
    var s = ready(p);
    CyberwareRuntime.action(p, 2);
    var attacker = MonowireGameTests.target(h, p.position().add(0, 0, 2));
    p.hurt(p.damageSources().mobAttack(attacker), 10);
    h.assertTrue(Math.abs(p.getHealth() - 96) < .01, "Frontal guard " + p.getHealth());
    attacker.setPos(p.position().add(0, 0, -2));
    p.invulnerableTime = 0;
    p.hurt(p.damageSources().mobAttack(attacker), 10);
    h.assertTrue(Math.abs(p.getHealth() - 86) < .01, "Guard protected rear");
    p.invulnerableTime = 0;
    p.hurt(p.damageSources().magic(), 10);
    h.assertTrue(Math.abs(p.getHealth() - 76) < .01, "Guard protected magic");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void acceleratedContactsDoNotGetShuntedByVanillaHurtWindow(GameTestHelper h) {
    var p = player(h);
    var t = MonowireGameTests.target(h, p.position().add(0, 0, 2.5));
    h.assertTrue(GorillaRuntime.punch(p, 0), "First hit missing");
    h.assertTrue(t.invulnerableTime <= 22, "Gorilla hurt window too long");
    // Native time since the last contact: a normal light interval must allow a full next punch.
    t.invulnerableTime = Math.max(0, t.invulnerableTime - GorillaRules.LIGHT);
    h.assertTrue(
        GorillaRuntime.punch(p, 0) && t.getHealth() == 82,
        "Equal second contact shunted " + t.getHealth());
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void emptyHandsRequiredButStowedHeldItemIsNotDestroyed(GameTestHelper h) {
    var p = player(h);
    var s = CyberwareRuntime.state(p);
    s.changed = p.level().getGameTime() - 100;
    p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
    CyberwareRuntime.action(p, 0);
    h.assertTrue(!s.deployed, "Armed draw allowed");
    p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    CyberwareRuntime.action(p, 0);
    s.changed -= 100;
    var held = new ItemStack(Items.DIAMOND_SWORD);
    p.setItemSlot(EquipmentSlot.MAINHAND, held);
    var t = MonowireGameTests.target(h, p.position().add(0, 0, 2.5));
    GorillaRuntime.punch(p, 0);
    h.assertTrue(
        t.getHealth() == 91 && held.getDamageValue() == 0, "Held weapon affected implant punch");
    h.assertTrue(p.getInventory().getSelected() == held, "Actual stored item destroyed");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorillaNpc")
  public static void chromedMobUsesItsInstalledFists(GameTestHelper h) {
    var p = player(h);
    var mob = EntityType.HUSK.create(h.getLevel());
    mob.setPos(p.position());
    var victim = MonowireGameTests.target(h, p.position().add(0, 0, 2.5));
    dev.cybernetics2077.mob.EnhancedMobs.install(
        mob,
        java.util.List.of(
            Cybernetics2077.GORILLA_ARMS.get(MantisVariant.PHYSICAL).getFirst().get()));
    dev.cybernetics2077.mob.MobImplants.initialize(mob);
    h.getLevel().addFreshEntity(mob);
    mob.setTarget(victim);
    var goal =
        ((dev.cybernetics2077.mixin.MobGoalAccess) mob)
            .cybernetics$goals().getAvailableGoals().stream()
                .map(net.minecraft.world.entity.ai.goal.WrappedGoal::getGoal)
                .filter(g -> g.getClass().getName().contains("GorillaRuntime"))
                .findFirst()
                .orElseThrow();
    h.assertTrue(goal.canUse(), "NPC cannot select fists");
    goal.tick();
    mob.tickCount += 5;
    goal.tick();
    h.assertTrue(victim.getHealth() < 100, "NPC fist did not contact");
    h.assertTrue(
        dev.cybernetics2077.mob.MobImplants.snapshot(mob).getBoolean("gorilla"),
        "NPC state missing fists");
    victim.discard();
    mob.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void denseMarrowBoostsTypedFistsOnceButStabberDoesNot(GameTestHelper h) {
    var p = player(h);
    // Keep this damage-pipeline assertion away from neighboring fixture walls and targets.
    p.setPos(p.getX(), 275, p.getZ());
    var t = MonowireGameTests.target(h, p.position().add(0, 0, 2.5));
    AugmentGameTests.equip(p, Augment.DENSE_MARROW, 5, 0);
    AugmentGameTests.equip(p, Augment.STABBER, 5, 0);
    for (var variant : MantisVariant.values()) {
      p.getData(Cybernetics2077.CYBERWARE)
          .setStackInSlot(
              CyberwareCategory.ARMS.firstSlot(),
              new ItemStack(Cybernetics2077.GORILLA_ARMS.get(variant).getFirst().get()));
      t.setHealth(100);
      t.invulnerableTime = 0;
      t.removeAllEffects();
      t.clearFire();
      h.assertTrue(
          GorillaRuntime.target(p) == t,
          "Typed-damage target occluded or intercepted: " + p.position() + " -> " + t.position());
      GorillaRuntime.punch(p, 0);
      h.assertTrue(
          Math.abs(t.getHealth() - 88.3) < .02,
          "Wrong typed damage multiplier " + variant + " HP=" + t.getHealth());
      h.assertTrue(
          AugmentExpansion.weaponCritChance(p, t, false) == 0, "Blade crit leaked to fist");
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void alliesAndPvpProtectionAreHonored(GameTestHelper h) {
    var p = player(h);
    var t = MonowireGameTests.target(h, p.position().add(0, 0, 2.5));
    var board = h.getLevel().getScoreboard();
    var team = board.addPlayerTeam("gorilla_allies");
    board.addPlayerToTeam(p.getScoreboardName(), team);
    board.addPlayerToTeam(t.getScoreboardName(), team);
    h.assertTrue(!GorillaRuntime.punch(p, 3) && t.getHealth() == 100, "Fist hit ally");
    board.removePlayerTeam(team);
    t.discard();
    var other = AugmentGameTests.player(h);
    other.setPos(p.position().add(0, 0, 2.5));
    h.getLevel().addNewPlayer(other);
    boolean before = h.getLevel().getServer().isPvpAllowed();
    h.getLevel().getServer().setPvpAllowed(false);
    try {
      h.assertTrue(
          !GorillaRuntime.punch(p, 3) && other.getHealth() == 100, "PvP disabled was ignored");
    } finally {
      h.getLevel().getServer().setPvpAllowed(before);
      other.discard();
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "gorilla")
  public static void malfunctionSuppressesPendingDamageAndDisablesGuard(GameTestHelper h) {
    var p = player(h);
    var t = MonowireGameTests.target(h, p.position().add(0, 0, 2.5));
    var s = ready(p);
    CyberwareRuntime.action(p, 1);
    CyberwareRuntime.action(p, 3);
    ExpansionRuntime.extra(p).putLong("disabledUntil", p.level().getGameTime() + 100);
    CyberwareRuntime.tick(p);
    h.assertTrue(
        !s.deployed && !s.pendingHit && s.charge < 0 && s.gorillaBlock < 0,
        "Malfunction retained arm action");
    h.assertTrue(!GorillaRuntime.punch(p, 3) && t.getHealth() == 100, "Disabled fist hurt target");
    h.succeed();
  }
}
