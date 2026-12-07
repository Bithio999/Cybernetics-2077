package dev.cybernetics2077.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class UltimateGameTests {
  private static final Set<ServerPlayer> PLAYERS = new HashSet<>();

  static void cleanPlayers() {
    for (var p : PLAYERS) p.discard();
    PLAYERS.clear();
  }

  @AfterBatch(batch = "ultimate")
  public static void clean(net.minecraft.server.level.ServerLevel l) {
    cleanPlayers();
  }

  @AfterBatch(batch = "ultimatePsychosis")
  public static void cleanPsychosis(net.minecraft.server.level.ServerLevel l) {
    cleanPlayers();
  }

  @AfterBatch(batch = "ultimatePermissions")
  public static void cleanPermissions(net.minecraft.server.level.ServerLevel l) {
    cleanPlayers();
  }

  @AfterBatch(batch = "ultimateGrenade")
  public static void cleanGrenade(net.minecraft.server.level.ServerLevel l) {
    cleanPlayers();
  }

  static ServerPlayer player(GameTestHelper h, QuickhackKind... programs) {
    var p = AugmentGameTests.player(h);
    p.setPos(
        p.getX(),
        160
            + Math.floorMod(
                h.absolutePos(BlockPos.ZERO).getX() + 31 * h.absolutePos(BlockPos.ZERO).getZ(),
                100),
        p.getZ());
    p.setYRot(0);
    p.setXRot(0);
    var deck = new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.TETRATRONIC, 5));
    var chips = NonNullList.withSize(8, ItemStack.EMPTY);
    for (int i = 0; i < programs.length; i++)
      chips.set(i, new ItemStack(Cybernetics2077.quickhack(programs[i], 5)));
    deck.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(chips));
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    inv.setStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot(), deck);
    inv.setStackInSlot(
        CyberwareCategory.FACE.firstSlot(),
        new ItemStack(Cybernetics2077.OPTICS_TIERS.get(4).get()));
    AugmentGameTests.equip(p, Augment.EX_DISK, 5, 0);
    CyberwareRuntime.state(p).ram = AugmentRuntime.maxRam(p);
    h.getLevel().addNewPlayer(p);
    PLAYERS.add(p);
    return p;
  }

  static LivingEntity target(GameTestHelper h, ServerPlayer p, double z) {
    return MonowireGameTests.target(h, p.position().add(0, 0, z));
  }

  static QuickhackItem chip(QuickhackKind kind) {
    return Cybernetics2077.quickhack(kind, 5);
  }

  static void end(LivingEntity t) {
    t.getPersistentData().getCompound(UltimateHacks.DATA).putLong("end", t.level().getGameTime());
    UltimateHacks.tick(t);
  }

  static void offhand(LivingEntity target, ItemStack item) {
    target.setItemSlot(EquipmentSlot.OFFHAND, item);
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void lateGameProgramsAppendWithoutShiftingSavedStockAndAppearInCreative(
      GameTestHelper h) {
    var offers = dev.cybernetics2077.city.CyberwareCatalogue.offers();
    h.assertTrue(
        offers.size() == 455
            && offers.get(431).item()
                == Cybernetics2077.GORILLA_ARMS.get(MantisVariant.PHYSICAL).getFirst().get(),
        "Saved offer prefix changed");
    int i = 447;
    for (var k : QuickhackKind.values())
      if (k.ultimate())
        for (int tier = 4; tier <= 5; tier++) {
          var q = Cybernetics2077.quickhack(k, tier);
          var o = offers.get(i++);
          h.assertTrue(
              o.item() == q
                  && o.requiredStreetCred() == (tier == 4 ? 40 : 50)
                  && o.price() == 1500 * tier * tier,
              "Wrong ultimate progression");
          h.assertTrue(CreativeContent.items().contains(q), "Missing creative program");
        }
    h.assertTrue(
        CreativeContent.items().contains(Cybernetics2077.FRAG_GRENADE.get()),
        "No grenade in creative");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void tierFourOneAndTierFiveTwoUltimateLimitsAlsoRejectImportedOvercaps(
      GameTestHelper h) {
    var p = player(h);
    var deck4 = new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.RAVEN, 4));
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot(), deck4);
    var m =
        new CyberdeckMenu(
            1, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL, deck4);
    m.getSlot(0).set(new ItemStack(Cybernetics2077.quickhack(QuickhackKind.SUICIDE, 4)));
    h.assertTrue(
        !m.getSlot(1)
            .mayPlace(new ItemStack(Cybernetics2077.quickhack(QuickhackKind.CYBERPSYCHOSIS, 4))),
        "T4 accepted two ultimates");
    var deck5 = new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.RAVEN, 5));
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot(), deck5);
    var list = NonNullList.withSize(8, ItemStack.EMPTY);
    list.set(0, new ItemStack(chip(QuickhackKind.SUICIDE)));
    list.set(1, new ItemStack(chip(QuickhackKind.SYSTEM_COLLAPSE)));
    list.set(2, new ItemStack(chip(QuickhackKind.CYBERPSYCHOSIS)));
    list.set(3, new ItemStack(chip(QuickhackKind.SHORT_CIRCUIT)));
    deck5.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
    h.assertTrue(CyberdeckItem.programs(deck5).size() == 3, "Imported overcap remained castable");
    var menu =
        new CyberdeckMenu(
            2, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL, deck5);
    h.assertTrue(
        menu.getSlot(2).hasItem()
            && !menu.getSlot(4).mayPlace(new ItemStack(chip(QuickhackKind.DETONATE_GRENADE))),
        "Invalid import lost or cap bypassed");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void queueReservesRealRamAndCooldownAndSightLossRefundsWithoutEffects(
      GameTestHelper h) {
    var p = player(h, QuickhackKind.SYSTEM_COLLAPSE);
    var t = target(h, p, 3);
    float before = CyberwareRuntime.state(p).ram;
    h.assertTrue(
        CyberwareRuntime.queue(p, t.getId(), QuickhackKind.SYSTEM_COLLAPSE.ordinal()),
        "Ultimate could not queue");
    h.assertTrue(
        CyberwareRuntime.state(p).ram == before - chip(QuickhackKind.SYSTEM_COLLAPSE).cost()
            && !CyberwareRuntime.queue(p, t.getId(), QuickhackKind.SYSTEM_COLLAPSE.ordinal()),
        "RAM or duplicate reservation failed");
    for (int x = -1; x <= 1; x++)
      for (int y = 0; y < 4; y++)
        h.getLevel()
            .setBlock(p.blockPosition().offset(x, y, 1), Blocks.STONE.defaultBlockState(), 3);
    CyberwareRuntime.tick(p);
    h.assertTrue(
        CyberwareRuntime.state(p).uploads.isEmpty()
            && CyberwareRuntime.state(p).ram >= before
            && UltimateHacks.kind(t) == null,
        "Occluded upload did not cancel/refund");
    h.assertTrue(
        UltimateHacks.readyAt(p, QuickhackKind.SYSTEM_COLLAPSE) > p.level().getGameTime(),
        "Interruption reset cooldown");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void discountsAreTargetAwareAndFinisherCreditIsConsumedOnce(GameTestHelper h) {
    var p = player(h, QuickhackKind.CYBERPSYCHOSIS, QuickhackKind.SUICIDE);
    var t = target(h, p, 3);
    QuickhackEffects.land(p, t, chip(QuickhackKind.CYBERWARE_MALFUNCTION), 0, ItemStack.EMPTY);
    var deck = CyberwareRuntime.deck(p);
    int expected = chip(QuickhackKind.CYBERPSYCHOSIS).cost() - 4;
    h.assertTrue(
        UltimateHacks.cost(p, t, chip(QuickhackKind.CYBERPSYCHOSIS), deck) == expected,
        "Malfunction discount missing");
    var costs =
        dev.cybernetics2077.scanner.ScannerNetwork.inspect(p, t.getId())
            .getList("ultimatePrograms", 10);
    h.assertTrue(
        costs.size() == 2 && costs.getCompound(0).getInt("cost") == expected,
        "Scanner used wrong target cost");
    float before = CyberwareRuntime.state(p).ram;
    h.assertTrue(
        CyberwareRuntime.queue(p, t.getId(), QuickhackKind.CYBERPSYCHOSIS.ordinal()),
        "Discounted upload rejected");
    h.assertTrue(CyberwareRuntime.state(p).ram == before - expected, "Wrong charged RAM");
    UltimateHacks.finisherCredit(p);
    h.assertTrue(
        UltimateHacks.discount(p, t, chip(QuickhackKind.SUICIDE)) == 6, "No finisher credit");
    UltimateHacks.committed(p, chip(QuickhackKind.SUICIDE));
    h.assertTrue(UltimateHacks.discount(p, t, chip(QuickhackKind.SUICIDE)) == 0, "Credit repeated");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void selfAttackKillsOrdinaryTargetsButBossesUseNormalDamageAndSecondHeart(
      GameTestHelper h) {
    boolean pvp = h.getLevel().getServer().isPvpAllowed();
    h.getLevel().getServer().setPvpAllowed(true);
    try {
      var p = player(h);
      var ordinary = target(h, p, 3);
      h.assertTrue(
          UltimateHacks.apply(p, ordinary, chip(QuickhackKind.SUICIDE), 80, 1), "No self attack");
      h.assertTrue(ordinary.isAlive(), "Self-attack skipped windup");
      end(ordinary);
      h.assertTrue(!ordinary.isAlive(), "Ordinary target survived lethal self attack");
      var boss = target(h, p, 6);
      boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300);
      boss.setHealth(300);
      UltimateHacks.apply(p, boss, chip(QuickhackKind.SUICIDE), 80, 1);
      end(boss);
      h.assertTrue(
          boss.isAlive() && Math.abs(boss.getHealth() - 220) < .1,
          "Boss was executed or wrong damage");
      var other = player(h);
      other.setPos(p.position().add(0, 0, 9));
      AugmentGameTests.equip(other, Augment.SECOND_HEART, 5, 0);
      other.setHealth(1);
      UltimateHacks.apply(p, other, chip(QuickhackKind.SUICIDE), 80, 1);
      end(other);
      h.assertTrue(
          other.isAlive() && AugmentRuntime.state(other).heartReady > other.level().getGameTime(),
          "Self attack bypassed Second Heart");
    } finally {
      h.getLevel().getServer().setPvpAllowed(pvp);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void collapseIsNonlethalStopsTravelAndWakesOnRealDamage(GameTestHelper h) {
    var p = player(h);
    var t = target(h, p, 3);
    float hp = t.getHealth();
    UltimateHacks.apply(p, t, chip(QuickhackKind.SYSTEM_COLLAPSE), 0, 1);
    h.assertTrue(
        t.getHealth() == hp && UltimateHacks.incapacitated(t), "Shutdown dealt damage or absent");
    t.setDeltaMovement(1, 0, 1);
    t.travel(new Vec3(1, 0, 1));
    h.assertTrue(t.getDeltaMovement().horizontalDistanceSqr() < .0001, "Shutdown still moved");
    t.invulnerableTime = 0;
    t.hurt(p.damageSources().playerAttack(p), 1);
    h.assertTrue(
        !UltimateHacks.incapacitated(t) && t.getHealth() == hp - 1, "Damage did not wake target");
    h.assertTrue(
        !UltimateHacks.apply(p, t, chip(QuickhackKind.SYSTEM_COLLAPSE), 0, 1),
        "Shutdown could immediately chain");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void protectedShutdownHasShortDurationAndDoesNotErasePriorMalfunction(
      GameTestHelper h) {
    boolean pvp = h.getLevel().getServer().isPvpAllowed();
    h.getLevel().getServer().setPvpAllowed(true);
    try {
      var p = player(h);
      var other = player(h);
      other.setPos(p.position().add(0, 0, 3));
      long n = other.level().getGameTime();
      ExpansionRuntime.extra(other).putLong("disabledUntil", n + 500);
      UltimateHacks.apply(p, other, chip(QuickhackKind.SYSTEM_COLLAPSE), 0, 4);
      h.assertTrue(
          other.getPersistentData().getCompound(UltimateHacks.DATA).getLong("end") == n + 80,
          "Player shutdown extended by deck multipliers");
      end(other);
      h.assertTrue(
          !UltimateHacks.incapacitated(other) && ExpansionRuntime.disabled(other),
          "Wake erased another effect");
      var boss = target(h, p, 6);
      boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300);
      boss.setHealth(300);
      UltimateHacks.apply(p, boss, chip(QuickhackKind.SYSTEM_COLLAPSE), 0, 4);
      h.assertTrue(
          boss.getPersistentData().getCompound(UltimateHacks.DATA).getLong("end") == n + 100,
          "Boss duration wrong");
    } finally {
      h.getLevel().getServer().setPvpAllowed(pvp);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void selfIceBlocksEachUltimateBeforeConsumingExplosivesAndGivesDefensiveCredit(
      GameTestHelper h) {
    boolean pvp = h.getLevel().getServer().isPvpAllowed();
    h.getLevel().getServer().setPvpAllowed(true);
    try {
      var p = player(h);
      int i = 0;
      for (var kind : QuickhackKind.values())
        if (kind.ultimate()) {
          var defender = player(h);
          defender.setPos(p.position().add(0, 0, 3 + i++ * 2));
          AugmentGameTests.equip(defender, Augment.SELF_ICE, 5, 1);
          var grenade = new ItemStack(Cybernetics2077.FRAG_GRENADE.get(), 2);
          offhand(defender, grenade);
          QuickhackEffects.land(p, defender, chip(kind), 80, CyberwareRuntime.deck(p));
          h.assertTrue(
              UltimateHacks.kind(defender) == null
                  && defender.getHealth() == 100
                  && grenade.getCount() == 2,
              "Self-ICE failed for " + kind);
          h.assertTrue(
              UltimateHacks.discount(defender, p, chip(QuickhackKind.SYSTEM_COLLAPSE)) == 4,
              "Defense did not provide combo credit");
        }
    } finally {
      h.getLevel().getServer().setPvpAllowed(pvp);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void detonationConsumesOnePayloadAndCannotModifyAnyNearbyBlocks(GameTestHelper h) {
    var p = player(h);
    var t = target(h, p, 3);
    var bystander = target(h, p, 4);
    var friend = MonowireGameTests.target(h, p.position().add(1, 0, 3));
    var board = h.getLevel().getScoreboard();
    var team = board.addPlayerTeam("ultimateBlastAllies");
    board.addPlayerToTeam(p.getScoreboardName(), team);
    board.addPlayerToTeam(friend.getScoreboardName(), team);
    var blocks = new HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
    for (int x = -3; x <= 3; x++)
      for (int z = 0; z <= 6; z++) {
        var at = t.blockPosition().offset(x, -1, z - 3);
        var state =
            (x == 0 && z == 0 ? Blocks.TNT : x == 1 && z == 0 ? Blocks.GLASS : Blocks.STONE)
                .defaultBlockState();
        h.getLevel().setBlock(at, state, 3);
        blocks.put(at, state);
      }
    var chest = t.blockPosition().offset(2, 0, 0);
    h.getLevel().setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
    blocks.put(chest, h.getLevel().getBlockState(chest));
    ((net.minecraft.world.level.block.entity.ChestBlockEntity) h.getLevel().getBlockEntity(chest))
        .setItem(0, new ItemStack(Items.DIAMOND, 3));
    var payload = new ItemStack(Cybernetics2077.FRAG_GRENADE.get(), 2);
    offhand(t, payload);
    h.assertTrue(
        UltimateHacks.apply(p, t, chip(QuickhackKind.DETONATE_GRENADE), 0, 1),
        "Grenade did not detonate");
    h.assertTrue(
        payload.getCount() == 1
            && t.getHealth() < 100
            && bystander.getHealth() < 100
            && friend.getHealth() == 100,
        "Wrong payload/damage/ally handling");
    for (var e : blocks.entrySet())
      h.assertTrue(
          h.getLevel().getBlockState(e.getKey()).equals(e.getValue()),
          "Blast changed block " + e.getKey());
    h.assertTrue(
        ((net.minecraft.world.level.block.entity.ChestBlockEntity)
                    h.getLevel().getBlockEntity(chest))
                .getItem(0)
                .getCount()
            == 3,
        "Blast changed container contents");
    h.assertTrue(
        h.getLevel()
            .getEntitiesOfClass(
                net.minecraft.world.entity.item.PrimedTnt.class, t.getBoundingBox().inflate(8))
            .isEmpty(),
        "Blast primed TNT");
    board.removePlayerTeam(team);
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void invalidExplosiveTargetDoesNotSpendRamOrCooldown(GameTestHelper h) {
    var p = player(h, QuickhackKind.DETONATE_GRENADE);
    var t = target(h, p, 3);
    float before = CyberwareRuntime.state(p).ram;
    h.assertTrue(
        !CyberwareRuntime.queue(p, t.getId(), QuickhackKind.DETONATE_GRENADE.ordinal())
            && CyberwareRuntime.state(p).ram == before
            && UltimateHacks.readyAt(p, QuickhackKind.DETONATE_GRENADE) == 0,
        "Invalid target charged");
    offhand(t, new ItemStack(Items.DIAMOND_SWORD));
    h.assertTrue(ExplosivePayloads.find(t) == null, "Ordinary item treated as explosive");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void savedPocketIsFiniteAndIsNotRefilledByReinitialization(GameTestHelper h) {
    var p = player(h);
    var mob = (Mob) target(h, p, 3);
    var pocket = new CompoundTag();
    pocket.putBoolean("initialized", true);
    pocket.putInt("count", 1);
    mob.getPersistentData().put(UltimateHacks.POCKET, pocket);
    var payload = ExplosivePayloads.find(mob);
    h.assertTrue(payload != null, "Pocket not recognized");
    payload.consume().run();
    UltimateHacks.initialize(mob);
    h.assertTrue(ExplosivePayloads.find(mob) == null, "Consumed pocket regenerated");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void ultimateDoesNotRelayAndCooldownSurvivesEquipmentAndStateRoundTrip(
      GameTestHelper h) {
    var p = player(h);
    var t = target(h, p, 3);
    var other = target(h, p, 4);
    var raven = new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.RAVEN, 5));
    QuickhackEffects.land(p, t, chip(QuickhackKind.CYBERPSYCHOSIS), 0, raven);
    h.assertTrue(
        UltimateHacks.kind(t) == QuickhackKind.CYBERPSYCHOSIS && UltimateHacks.kind(other) == null,
        "Ultimate relayed");
    UltimateHacks.committed(p, chip(QuickhackKind.SUICIDE));
    long before = UltimateHacks.readyAt(p, QuickhackKind.SUICIDE);
    var saved = AugmentRuntime.state(p).serializeNBT(p.registryAccess());
    var restored = new AugmentState();
    restored.deserializeNBT(p.registryAccess(), saved);
    p.setData(Cybernetics2077.AUGMENT_STATE, restored);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot(), ItemStack.EMPTY);
    h.assertTrue(
        UltimateHacks.readyAt(p, QuickhackKind.SUICIDE) == before,
        "Cooldown lost on save or unequip");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimatePsychosis")
  public static void hostileOverrideUsesActualAiWithoutPermanentProgression(GameTestHelper h) {
    var p = player(h);
    var mob = EntityType.ZOMBIE.create(h.getLevel());
    mob.setPos(p.position().add(0, 0, 8));
    mob.setNoGravity(true);
    h.getLevel().addFreshEntity(mob);
    var friend = MonowireGameTests.target(h, mob.position().add(0, 0, 1));
    var board = h.getLevel().getScoreboard();
    var team = board.addPlayerTeam("neuralFriends");
    board.addPlayerToTeam(mob.getScoreboardName(), team);
    board.addPlayerToTeam(friend.getScoreboardName(), team);
    h.assertTrue(
        UltimateHacks.apply(p, mob, chip(QuickhackKind.CYBERPSYCHOSIS), 0, 1),
        "No hostile override");
    var goal =
        ((dev.cybernetics2077.mixin.MobGoalAccess) mob)
            .cybernetics$goals().getAvailableGoals().stream()
                .map(net.minecraft.world.entity.ai.goal.WrappedGoal::getGoal)
                .filter(g -> g.getClass().getName().contains("UltimateHacks"))
                .findFirst()
                .orElseThrow();
    goal.tick();
    h.assertTrue(
        mob.getTarget() == friend && friend.getHealth() < 100,
        "Override did not attack its former ally");
    h.assertTrue(
        p.getData(Cybernetics2077.PSYCHOSIS).stage() == 0, "Permanent progression was altered");
    end(mob);
    h.assertTrue(UltimateHacks.kind(mob) == null, "Hostility did not expire");
    var passive = (Mob) target(h, p, 12);
    var passiveVictim = target(h, p, 13);
    h.assertTrue(
        passive.getAttribute(Attributes.ATTACK_DAMAGE) == null,
        "Passive fixture unexpectedly has attack damage");
    UltimateHacks.apply(p, passive, chip(QuickhackKind.CYBERPSYCHOSIS), 0, 1);
    var passiveGoal =
        ((dev.cybernetics2077.mixin.MobGoalAccess) passive)
            .cybernetics$goals().getAvailableGoals().stream()
                .map(net.minecraft.world.entity.ai.goal.WrappedGoal::getGoal)
                .filter(g -> g.getClass().getName().contains("UltimateHacks"))
                .findFirst()
                .orElseThrow();
    passiveGoal.tick();
    h.assertTrue(
        passiveVictim.getHealth() < 100,
        "Passive mob override crashed or dealt no fallback damage");
    passive.discard();
    passiveVictim.discard();
    board.removePlayerTeam(team);
    mob.discard();
    friend.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimatePermissions")
  public static void forcedAttacksAndBlastsHonorOwnerPvpRules(GameTestHelper h) {
    var p = player(h);
    var other = player(h);
    other.setPos(p.position().add(0, 0, 2));
    var mob = (Mob) target(h, p, 3);
    UltimateHacks.apply(p, mob, chip(QuickhackKind.CYBERPSYCHOSIS), 0, 1);
    var server = h.getLevel().getServer();
    boolean before = server.isPvpAllowed();
    server.setPvpAllowed(false);
    try {
      h.assertTrue(
          !UltimateHacks.forcedAllowed(mob, other) && !NeuralActors.canAttack(mob, other),
          "Forced PvP bypass");
      ExplosivePayloads.blast(p, other.getBoundingBox().getCenter(), 5, 100);
      h.assertTrue(other.getHealth() == 100, "Blast bypassed PvP protection");
    } finally {
      server.setPvpAllowed(before);
    }
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimate")
  public static void ownerRemovalReleasesShutdownWithoutLeavingImmobilization(GameTestHelper h) {
    var p = player(h);
    var t = target(h, p, 3);
    UltimateHacks.apply(p, t, chip(QuickhackKind.SYSTEM_COLLAPSE), 0, 1);
    p.discard();
    UltimateHacks.tick(t);
    h.assertTrue(!UltimateHacks.incapacitated(t), "Orphaned shutdown remained");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "ultimateGrenade")
  public static void physicalGrenadeFusePersistsAndDetonatesWithoutTerrainDamage(GameTestHelper h) {
    var p = player(h);
    var t = target(h, p, 3);
    var at = t.blockPosition().below();
    h.getLevel().setBlock(at, Blocks.GLASS.defaultBlockState(), 3);
    var grenade = new FragGrenade(Cybernetics2077.FRAG_ENTITY.get(), h.getLevel());
    grenade.setOwner(p);
    grenade.setPos(t.getBoundingBox().getCenter());
    grenade.setNoGravity(true);
    h.getLevel().addFreshEntity(grenade);
    for (int i = 0; i < 17; i++) grenade.tick();
    var nbt = new CompoundTag();
    grenade.saveWithoutId(nbt);
    h.assertTrue(nbt.getInt("Fuse") == 23, "Fuse not saved");
    var restored = new FragGrenade(Cybernetics2077.FRAG_ENTITY.get(), h.getLevel());
    restored.load(nbt);
    restored.setOwner(p);
    grenade.discard();
    h.getLevel().addFreshEntity(restored);
    for (int i = 0; i < 23; i++) restored.tick();
    h.assertTrue(
        restored.isRemoved()
            && t.getHealth() < 100
            && h.getLevel().getBlockState(at).is(Blocks.GLASS),
        "Physical grenade did not honor fuse or modified blocks");
    h.succeed();
  }

  @AfterBatch(batch = "ultimatePayloads")
  public static void cleanPayloads(net.minecraft.server.level.ServerLevel l) {
    cleanPlayers();
  }

  @GameTest(template = "empty", batch = "ultimatePayloads")
  public static void carriedTntAndCrystalConsumeOneAndCoverStopsEntityDamageWithoutBlockChanges(
      GameTestHelper h) {
    var p = player(h);
    var target = target(h, p, 3);
    var covered = target(h, p, 3);
    covered.setPos(target.position().add(3, 0, 0));
    var blocks = new HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
    for (int y = -1; y <= 4; y++)
      for (int z = -2; z <= 2; z++) {
        var pos = target.blockPosition().offset(1, y, z);
        var state = Blocks.GLASS.defaultBlockState();
        h.getLevel().setBlock(pos, state, 3);
        blocks.put(pos, state);
      }
    for (var item : List.of(Items.TNT, Items.END_CRYSTAL)) {
      target.setHealth(100);
      target.invulnerableTime = 0;
      covered.setHealth(100);
      covered.invulnerableTime = 0;
      var payload = new ItemStack(item, 2);
      offhand(target, payload);
      h.assertTrue(
          UltimateHacks.apply(p, target, chip(QuickhackKind.DETONATE_GRENADE), 0, 1),
          "Carried explosive rejected: " + item);
      h.assertTrue(
          payload.getCount() == 1 && target.getHealth() < 100 && covered.getHealth() == 100,
          "Consumption, blast, or cover incorrect: " + item);
      for (var b : blocks.entrySet())
        h.assertTrue(
            h.getLevel().getBlockState(b.getKey()).equals(b.getValue()),
            "Explosive broke glass: " + item);
    }
    h.succeed();
  }
}
