package dev.cybernetics2077.review;

import static dev.cybernetics2077.cyberware.Augment.*;

import dev.cybernetics2077.*;
import dev.cybernetics2077.city.*;
import dev.cybernetics2077.combat.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import dev.cybernetics2077.mob.*;
import dev.cybernetics2077.scanner.ScannerNetwork;
import dev.cybernetics2077.temporal.*;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class CyberwareAuditGameTests {
  private static void equip(ServerPlayer p, Augment a, int offset) {
    AugmentGameTests.equip(p, a, 5, offset);
  }

  private static void near(GameTestHelper h, float actual, float expected, String message) {
    h.assertTrue(
        Math.abs(actual - expected) < .015, message + ": " + actual + " expected " + expected);
  }

  private static void peaceful(LivingEntity e) {
    var x = ExpansionRuntime.extra(e);
    long past = e.level().getGameTime() - 10000;
    for (String key : new String[] {"lastAttack", "lastDamage", "lastThreat", "quantumLastThreat"})
      x.putLong(key, past);
  }

  private static Husk target(GameTestHelper h, LivingEntity actor) {
    var m = EntityType.HUSK.create(h.getLevel());
    m.setPos(actor.position().add(0, 0, 3));
    m.setNoGravity(true);
    m.setNoAi(true);
    m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000);
    m.getAttribute(Attributes.ARMOR).setBaseValue(0);
    m.setHealth(2000);
    h.getLevel().addFreshEntity(m);
    return m;
  }

  private static void clear(ServerPlayer p) {
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
    p.setData(Cybernetics2077.AUGMENT_STATE, new AugmentState());
    peaceful(p);
    CyberwareRuntime.state(p).uploads.clear();
    CyberwareRuntime.state(p).ram = 8;
    AugmentRuntime.tick(p);
    ExpansionRuntime.tick(p);
    p.setHealth(p.getMaxHealth());
  }

  private static String family(CyberwareItem item) {
    if (item instanceof AugmentItem a) return a.augment().id;
    if (item instanceof CyberdeckItem d) return CyberdeckItem.id(d.model());
    if (item instanceof GorillaArmsItem g) return GorillaArmsItem.family(g.variant());
    if (item instanceof MonowireItem w) return w.variant().id + "_monowire";
    if (item instanceof MantisBladesItem m) return m.variant().id + "_mantis_blades";
    return "kiroshi_optics";
  }

  @GameTest(template = "empty", batch = "auditEveryTier", timeoutTicks = 160)
  public static void
      everyAvailableCyberwareTierInstallsSerializesDisablesAndRemovesWithoutLeakingStats(
          GameTestHelper h) {
    h.runAfterDelay(
        (int) (10 - h.getLevel().getGameTime() % 10),
        () -> {
          try {
            var p = AugmentGameTests.player(h);
            var report = new ArrayList<Map<String, Object>>();
            var items = new LinkedHashSet<CyberwareItem>();
            for (var offer : CyberwareCatalogue.offers())
              if (offer.item() instanceof CyberwareItem item) items.add(item);
            items.add(Cybernetics2077.augment(CREATIVE_SANDEVISTAN, 5));
            var families = new HashSet<String>();
            for (var item : items) {
              clear(p);
              var inv = p.getData(Cybernetics2077.CYBERWARE);
              int slot = item.category().firstSlot();
              var stack = new ItemStack(item);
              h.assertTrue(
                  inv.insertItem(slot, stack, false).isEmpty(),
                  "Rejected canonical cyberware " + family(item));
              AugmentRuntime.tick(p);
              ExpansionRuntime.tick(p);
              h.assertTrue(
                  inv.capacityUsed() == item.capacityCost(),
                  "Capacity differs from actual installed item");
              if (item instanceof AugmentItem a)
                h.assertTrue(
                    AugmentRuntime.tier(p, a.augment()) == item.tier().level,
                    "Installed tier not active");
              if (item instanceof OpticsItem
                  || item instanceof AugmentItem a && a.augment().optics())
                h.assertTrue(ScannerNetwork.installed(p), "Optics not available");
              if (item instanceof CyberdeckItem)
                h.assertTrue(ExpansionRuntime.maxRam(p) > 0, "Deck has no RAM");
              if (item instanceof MantisBladesItem
                  || item instanceof MonowireItem
                  || item instanceof GorillaArmsItem)
                h.assertTrue(CyberwareRuntime.armed(p), "Cyberarms not armed");
              var saved = inv.serializeNBT(p.registryAccess());
              var restored = new CyberwareInventory();
              restored.deserializeNBT(p.registryAccess(), saved);
              h.assertTrue(
                  ItemStack.isSameItemSameComponents(stack, restored.getStackInSlot(slot)),
                  "Item/components lost on save");
              p.setData(Cybernetics2077.CYBERWARE, restored);
              ExpansionRuntime.extra(p).putLong("disabledUntil", p.level().getGameTime() + 100);
              AugmentRuntime.tick(p);
              ExpansionRuntime.tick(p);
              if (item instanceof AugmentItem a)
                h.assertTrue(
                    AugmentRuntime.tier(p, a.augment()) == 0, "Malfunction did not suppress tier");
              h.assertTrue(
                  !ScannerNetwork.installed(p)
                      && !CyberwareRuntime.armed(p)
                      && ExpansionRuntime.maxRam(p) == 0,
                  "Disabled equipment still active: " + family(item) + " T" + item.tier().level);
              near(h, (float) p.getAttributeValue(Attributes.ARMOR), 0, "Disabled armor leaked");
              near(
                  h,
                  (float) p.getAttributeValue(Attributes.ARMOR_TOUGHNESS),
                  0,
                  "Disabled toughness leaked");
              clear(p);
              near(
                  h,
                  (float) p.getAttributeValue(Attributes.MAX_HEALTH),
                  100,
                  "Removed health bonus leaked");
              near(h, (float) p.getAttributeValue(Attributes.ARMOR), 0, "Removed armor leaked");
              near(
                  h,
                  (float) p.getAttributeValue(Attributes.ATTACK_SPEED),
                  4,
                  "Removed attack recovery leaked");
              h.assertTrue(
                  p.getData(Cybernetics2077.CYBERWARE).capacityUsed() == 0,
                  "Removal kept capacity");
              families.add(family(item));
              report.add(
                  Map.of(
                      "family",
                      family(item),
                      "tier",
                      item.tier().level,
                      "installSaveDisableRemove",
                      "passed"));
            }
            var dir = java.nio.file.Path.of("/workspace/cyberware-audit");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Files.writeString(
                dir.resolve("every-tier.json"),
                new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(report));
            java.nio.file.Files.writeString(
                dir.resolve("counts.txt"),
                "families=" + families.size() + " tiers=" + items.size() + "\n");
            h.succeed();
          } catch (Exception ex) {
            throw new IllegalStateException(ex);
          }
        });
  }

  @GameTest(template = "empty", batch = "auditTunerStorage", timeoutTicks = 60)
  public static void tunerUsesActualPlayerMicrogeneratorAndSharedRamManagerTimersOnlyOnce(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, QUANTUM_TUNER, 0);
    equip(p, CAMILLO_RAM_MANAGER, 1);
    equip(p, MICROGENERATOR, 0);
    equip(p, SECOND_HEART, 0);
    peaceful(p);
    var s = AugmentRuntime.state(p);
    var x = s.extra;
    long n = p.level().getGameTime();
    s.microReady = n + 3500;
    s.heartReady = n + 3000;
    x.putLong("ramManagerReady", n + 2000);
    QuantumTuner.tick(p);
    h.assertTrue(
        s.microReady == n + 2500 && s.heartReady == n + 3000,
        "Tuner did not service actual longest player timer");
    QuantumTuner.tick(p);
    h.assertTrue(s.microReady == n + 2500, "Charge spent twice");
    s.microReady = s.heartReady = 0;
    x.putBoolean("quantumAvailable", true);
    QuantumTuner.tick(p);
    h.assertTrue(x.getLong("ramManagerReady") == n + 1000, "Shared RAM manager was not connected");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditRamManager", timeoutTicks = 60)
  public static void reallocatorAndTunerUseRealRefillThresholdPassiveCooldownAndChargedRefund(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, QUANTUM_TUNER, 0);
    equip(p, RAM_REALLOCATOR, 1);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
            new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.PARALINE, 5)));
    peaceful(p);
    ExpansionRuntime.ram(p, 0);
    long n = p.level().getGameTime();
    ExpansionRuntime.tick(p);
    near(h, ExpansionRuntime.ram(p), ExpansionRuntime.maxRam(p) * .45f, "Reallocator refill");
    h.assertTrue(
        ExpansionRuntime.extra(p).getLong("ramManagerReady") == n + 275,
        "Tuner passive/charge not applied to RAM manager");
    ExpansionRuntime.ram(p, 0);
    ExpansionRuntime.tick(p);
    near(h, ExpansionRuntime.ram(p), 0, "Refill ignored cooldown");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditPump", timeoutTicks = 60)
  public static void bloodPumpStacksAdapterTunerAndBiomonitorAndKeepsRechargeAcrossSave(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, QUANTUM_TUNER, 0);
    equip(p, BLOOD_PUMP, 0);
    equip(p, BIOMONITOR, 1);
    equip(p, CELLULAR_ADAPTER, 0);
    var s = AugmentRuntime.state(p);
    s.extra.putBoolean("quantumInitialized", true);
    s.extra.putBoolean("quantumAvailable", false);
    p.setHealth(30);
    h.assertTrue(AugmentRuntime.usePump(p), "Pump failed");
    near(h, p.getHealth(), 72, "Biomonitor healing multiplier");
    h.assertTrue(
        s.pumpPeriod == 385 && s.pumpNext - p.level().getGameTime() == 385,
        "Pump skipped passive reductions");
    var restored = new AugmentState();
    restored.deserializeNBT(p.registryAccess(), s.serializeNBT(p.registryAccess()));
    h.assertTrue(
        restored.pumpPeriod == 385 && restored.pumpCharges == 1,
        "Recharge changed after save/load");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditPotion", timeoutTicks = 60)
  public static void biomonitorPotionActuallyTriggersUniversalBooster(GameTestHelper h) {
    h.runAfterDelay(
        (int) (10 - h.getLevel().getGameTime() % 10),
        () -> {
          var p = AugmentGameTests.player(h);
          equip(p, BIOMONITOR, 0);
          equip(p, UNIVERSAL_BOOSTER, 0);
          p.setHealth(40);
          var potion = PotionContents.createItemStack(Items.POTION, Potions.HEALING);
          p.getInventory().setItem(0, potion);
          AugmentRuntime.tick(p);
          h.assertTrue(
              p.getHealth() > 40 && p.getInventory().getItem(0).is(Items.GLASS_BOTTLE),
              "Biomonitor did not consume healing potion");
          h.assertTrue(
              ExpansionRuntime.extra(p).getLong("boosterEnd") > p.level().getGameTime(),
              "Automatic potion skipped Universal Booster");
          near(h, (float) ExpansionRuntime.gunRate(p), 1.1f, "Booster recovery");
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "auditBattery", timeoutTicks = 60)
  public static void realKillReducesRemainingBatteryAndCooldownOnceUsingStrongerKillImplant(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, AXOLOTL, 0);
    equip(p, NEWTON_MODULE, 1);
    equip(p, QUANTUM_TUNER, 2);
    equip(p, DYNALAR_SANDEVISTAN, 0);
    equip(p, SECOND_HEART, 0);
    long n = p.level().getGameTime();
    var s = AugmentRuntime.state(p);
    s.heartReady = n + 1000;
    s.sandyProfile = 5;
    s.sandyCharge = .5;
    s.sandyClock = n;
    var victim = target(h, p);
    victim.setHealth(1);
    victim.hurt(p.damageSources().playerAttack(p), 100);
    h.assertTrue(s.heartReady == n + 925, "Kill reducers stacked or skipped Heart timer");
    double remaining = (1 - Sandevistan.charge(p)) * Sandevistan.rechargeTicks(p, s);
    h.assertTrue(
        Math.abs(remaining - 235) < .02,
        "Battery reduction used full recharge instead of remaining: " + remaining);
    victim.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditChrono", timeoutTicks = 100)
  public static void neuralFieldsOverlapWithoutLosingStrongerSlowOrDefenzikovOnExpiration(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, REFLEX_TUNER, 0);
    equip(p, SYNAPTIC_ACCELERATOR, 1);
    equip(p, KERENZIKOV, 2);
    equip(p, DEFENZIKOV, 0);
    peaceful(p);
    ExpansionRuntime.chrono(p, .6, 60, true, "reflex", 700);
    ExpansionRuntime.chrono(p, .5, 100, true, "synaptic", 1200);
    ExpansionRuntime.chrono(p, .6, 20, false, "kerenzikov", 120);
    h.assertTrue(
        Sandevistan.accelerated(p) && !Sandevistan.active(p),
        "Neural field requires shared presentation without OS-only bonuses");
    near(
        h,
        (float) ExpansionRuntime.temporalStrength(p),
        2.5f,
        "Longer weaker field replaced stronger one");
    near(
        h,
        (float) ExpansionRuntime.personalStrength(p),
        2.5f,
        "Free-moving neural field not retained");
    h.runAfterDelay(
        21,
        () -> {
          ExpansionRuntime.tick(p);
          near(
              h,
              (float) ExpansionRuntime.temporalStrength(p),
              2.5f,
              "Reflex disappeared with Kerenzikov");
          near(
              h,
              (float) ExpansionRuntime.personalStrength(p),
              2.5f,
              "Reflex did not retain the shared owner clock");
          equip(p, DYNALAR_SANDEVISTAN, 0);
          h.assertTrue(Sandevistan.toggle(p), "Sandy did not coexist with neural field");
          near(h, (float) Sandevistan.playerPace(p), 1.25f, "Sandy/neural shared owner clock");
          Sandevistan.stop(p, p.level().getGameTime());
          h.assertTrue(
              ExpansionRuntime.extra(p).getLong("defenzikovEnd") > p.level().getGameTime(),
              "Kerenzikov expiry lost Defenzikov");
          p.getData(Cybernetics2077.CYBERWARE)
              .setStackInSlot(REFLEX_TUNER.category.firstSlot(), ItemStack.EMPTY);
          ExpansionRuntime.tick(p);
          near(h, (float) ExpansionRuntime.temporalStrength(p), 2, "Uninstalled field leaked");
          ExpansionRuntime.extra(p).putLong("disabledUntil", p.level().getGameTime() + 100);
          near(
              h,
              (float) ExpansionRuntime.temporalStrength(p),
              1,
              "Malfunction did not disable field");
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "auditScanner", timeoutTicks = 60)
  public static void tygerExtendsSmartLockAndMalfunctionDisablesRealOptics(GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, SMART_LINK, 0);
    equip(p, TYGER_IMPRINT, 1);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            CyberwareCategory.FACE.firstSlot(), new ItemStack(Cybernetics2077.OPTICS.get()));
    var t = target(h, p);
    long n = p.level().getGameTime();
    HandsRuntime.lock(p, t);
    h.assertTrue(
        AugmentRuntime.state(p).smartUntil == n + 168, "Tyger did not extend Tier5 lock by 20%");
    ExpansionRuntime.extra(p).putLong("disabledUntil", n + 100);
    h.assertTrue(
        !ScannerNetwork.installed(p) && HandsRuntime.locked(p) == null,
        "Malfunction left optics/lock functional");
    t.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditCapacity", timeoutTicks = 60)
  public static void temporaryMalfunctionDoesNotChangeInstalledCompressorCapacityBudget(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, CHROME_COMPRESSOR, 0);
    int limit = CyberwareCapacity.limit(p);
    ExpansionRuntime.extra(p).putLong("disabledUntil", p.level().getGameTime() + 100);
    h.assertTrue(
        CyberwareCapacity.limit(p) == limit,
        "Temporary malfunction changed physical install budget");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditArmor", timeoutTicks = 80)
  public static void actualArmorHealthAndRecoveryStacksRecalculateAndUninstallCleanly(
      GameTestHelper h) {
    h.runAfterDelay(
        (int) (10 - h.getLevel().getGameTime() % 10),
        () -> {
          var p = AugmentGameTests.player(h);
          equip(p, BIONIC_JOINTS, 0);
          equip(p, PARA_BELLUM, 1);
          equip(p, RARA_AVIS, 2);
          equip(p, SUBDERMAL_ARMOR, 0);
          equip(p, MICROROTORS, 0);
          equip(p, ISOMETRIC_STABILIZER, 1);
          AugmentRuntime.tick(p);
          ExpansionRuntime.tick(p);
          near(h, (float) p.getAttributeValue(Attributes.ARMOR), 18.48f, "Armor stacking");
          near(h, (float) p.getAttributeValue(Attributes.ARMOR_TOUGHNESS), 4, "Toughness stacking");
          near(
              h,
              (float) p.getAttributeValue(Attributes.ATTACK_SPEED),
              5.8f,
              "Melee recovery stacking");
          clear(p);
          near(h, (float) p.getAttributeValue(Attributes.ARMOR), 0, "Armor did not uninstall");
          near(
              h,
              (float) p.getAttributeValue(Attributes.ATTACK_SPEED),
              4,
              "Recovery did not uninstall");
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "auditRam", timeoutTicks = 60)
  public static void ramCapacityRecoveryAndFeenThresholdStackFromPhysicalEquipment(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, EX_DISK, 0);
    equip(p, RAM_UPGRADE, 1);
    equip(p, MEMORY_BOOST, 2);
    equip(p, FEEN_X, 0);
    equip(p, RAM_RECOUP, 1);
    var deck = Cybernetics2077.deck(CyberdeckItem.Model.PARALINE, 5);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot(), new ItemStack(deck));
    h.assertTrue(ExpansionRuntime.maxRam(p) == 22, "RAM bonuses lost/duplicated");
    ExpansionRuntime.ram(p, 0);
    near(h, ExpansionRuntime.ramRate(p), (deck.ramPerSecond() + .3f) * 3.5f, "Feen regen stacking");
    ExpansionRuntime.ram(p, 7);
    near(
        h,
        ExpansionRuntime.ramRate(p),
        deck.ramPerSecond() + .3f,
        "Feen did not stop at threshold");
    p.hurt(p.damageSources().generic(), 20);
    near(h, ExpansionRuntime.ram(p), 7.56f, "RAM Recoup actual damage conversion");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditElemental", timeoutTicks = 80)
  public static void elementalCyberarmsReceiveMechatronicWeaponBonusWithoutSecondaryDoubleProc(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, MECHATRONIC_CORE, 0);
    var golem = EntityType.IRON_GOLEM.create(h.getLevel());
    golem.setPos(p.position().add(0, 0, 3));
    golem.setNoAi(true);
    golem.getAttribute(Attributes.ARMOR).setBaseValue(0);
    h.getLevel().addFreshEntity(golem);
    for (var variant : MantisVariant.values()) {
      golem.setHealth(golem.getMaxHealth());
      golem.invulnerableTime = 0;
      float before = golem.getHealth();
      golem.hurt(variant.source(p), 10);
      near(h, before - golem.getHealth(), 14, "Weapon bonus missed " + variant);
    }
    golem.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditPoison", timeoutTicks = 80)
  public static void blackMambaReducesAttributedVanillaPoisonButNeverUnrelatedMagic(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, BLACK_MAMBA, 0);
    h.getLevel().addNewPlayer(p);
    var t = EntityType.COW.create(h.getLevel());
    t.setPos(p.position().add(0, 0, 3));
    t.setNoAi(true);
    t.setNoGravity(true);
    t.getAttribute(Attributes.MAX_HEALTH).setBaseValue(2000);
    t.setHealth(2000);
    h.getLevel().addFreshEntity(t);
    try {
      t.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), p);
      h.assertTrue(
          ExpansionRuntime.extra(t).hasUUID("poisonOwner"), "Poison source was not captured");
      h.assertTrue(h.getLevel().getEntity(p.getUUID()) == p, "Poison owner not indexed in level");
      float hp = t.getHealth();
      MobEffects.POISON.value().applyEffectTick(t, 0);
      near(
          h,
          hp - t.getHealth(),
          .1f,
          "Black Mamba did not modify real poison tick; type="
              + t.getLastDamageSource().typeHolder().unwrapKey());
      t.invulnerableTime = 0;
      hp = t.getHealth();
      t.hurt(
          new DamageSource(
              h.getLevel()
                  .registryAccess()
                  .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                  .getHolderOrThrow(DamageTypes.MAGIC),
              p,
              p),
          10);
      near(h, hp - t.getHealth(), 12.2f, "Unrelated magic reduced because target was poisoned");
      h.succeed();
    } finally {
      t.discard();
      p.discard();
    }
  }

  @GameTest(template = "empty", batch = "auditNpcBlades", timeoutTicks = 80)
  public static void nativeNpcMantisAttackActuallyUsesElementalDamageSource(GameTestHelper h) {
    var m = EntityType.HUSK.create(h.getLevel());
    m.setPos(AugmentGameTests.player(h).position());
    m.setNoGravity(true);
    EnhancedMobs.install(m, List.of(Cybernetics2077.mantis(MantisVariant.THERMAL, 5)));
    h.getLevel().addFreshEntity(m);
    var t = target(h, m);
    h.assertTrue(m.doHurtTarget(t), "Native cyberarm attack failed");
    h.assertTrue(
        t.getLastDamageSource() != null && MantisVariant.elemental(t.getLastDamageSource()),
        "NPC thermal blades dealt physical damage");
    m.discard();
    t.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditNpcShots", timeoutTicks = 80)
  public static void npcFullyDrawnBowTriggersFeedbackAndUsesImmovableChargeBonus(GameTestHelper h) {
    var m = CyberpsychoGameTests.actor(h, FEEDBACK_CIRCUIT);
    m.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(
            CyberwareCategory.HANDS.firstSlot(),
            new ItemStack(Cybernetics2077.augment(IMMOVABLE_FORCE, 5)));
    var t = target(h, m);
    m.setTarget(t);
    m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
    m.setHealth(m.getMaxHealth() * .5f);
    var arrow =
        new net.minecraft.world.entity.projectile.Arrow(
            h.getLevel(), m, new ItemStack(Items.ARROW), null);
    HandsRuntime.launch(arrow, m);
    h.assertTrue(NeuralInterference.precision(arrow), "Native NPC bow not considered fully drawn");
    float hp = m.getHealth();
    t.hurt(h.getLevel().damageSources().arrow(arrow, m), 1);
    h.assertTrue(m.getHealth() > hp, "NPC feedback circuit never healed");
    m.discard();
    t.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditThreat", timeoutTicks = 80)
  public static void missedShotsAndNonDamagingHacksBreakDisguiseAndDelayTunerRecharge(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, QUANTUM_TUNER, 0);
    equip(p, SECOND_HEART, 0);
    equip(p, BEHAVIORAL_FACEPLATE, 0);
    peaceful(p);
    var x = ExpansionRuntime.extra(p);
    long n = p.level().getGameTime();
    x.putBoolean("quantumInitialized", true);
    x.putBoolean("quantumAvailable", false);
    x.putLong("quantumSpentAt", n - 2400);
    x.putLong("disguiseEnd", n + 600);
    AugmentRuntime.state(p).heartReady = n + 3000;
    var arrow =
        new net.minecraft.world.entity.projectile.Arrow(
            h.getLevel(), p, new ItemStack(Items.ARROW), null);
    HandsRuntime.launch(arrow, p);
    QuantumTuner.tick(p);
    h.assertTrue(
        x.getLong("disguiseEnd") == 0 && AugmentRuntime.state(p).heartReady == n + 3000,
        "Missed shot counted as peaceful/disguised");
    var enemy = target(h, p);
    QuickhackEffects.land(
        enemy, p, Cybernetics2077.quickhack(QuickhackKind.REBOOT_OPTICS, 5), 0, ItemStack.EMPTY);
    h.assertTrue(x.getLong("lastThreat") == n, "Non-damaging hack not considered combat");
    enemy.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditAllActives", timeoutTicks = 160)
  public static void everyOperatingSystemTierActivatesExpiresAndKeepsItsOwnIdentity(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    for (var a : Augment.values()) {
      if (!ExpansionImplants.sandy(a) && !ExpansionImplants.berserk(a)) continue;
      for (int t = a.firstTier; t <= 5; t++) {
        clear(p);
        AugmentGameTests.equip(p, a, t, 0);
        if (ExpansionImplants.sandy(a)) {
          h.assertTrue(Sandevistan.toggle(p), "Operating system did not activate: " + a + " T" + t);
          h.assertTrue(
              Sandevistan.active(p) && Sandevistan.model(p) == SandevistanModel.of(a),
              "Wrong active model");
          h.assertTrue(
              Math.abs(
                      Sandevistan.strength(p)
                          - TemporalRules.acceleration(
                              Sandevistan.model(p) == SandevistanModel.ZETATECH && !p.onGround()
                                  ? .6
                                  : Sandevistan.model(p).slowing(t)))
                  < .001,
              "Tier/model changed slowing amount: " + a + " T" + t);
          Sandevistan.stop(p, p.level().getGameTime());
          h.assertTrue(!Sandevistan.active(p), "Operating system did not stop");
        } else {
          h.assertTrue(
              AugmentRuntime.action(p, 5) && AugmentRuntime.berserk(p),
              "Berserk did not activate: " + a + " T" + t);
          var state = AugmentRuntime.state(p);
          state.berserkEnd = p.level().getGameTime();
          AugmentRuntime.tick(p);
          h.assertTrue(!AugmentRuntime.berserk(p), "Berserk did not expire");
        }
      }
    }
    clear(p);
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditBerserkSwap", timeoutTicks = 60)
  public static void swappingBerserkModelsCannotInheritAnExistingActivationOrCashOutItsKills(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, BIODYNE_BERSERK, 0);
    h.assertTrue(AugmentRuntime.action(p, 5), "Berserk failed");
    var state = AugmentRuntime.state(p);
    state.berserkKills = 3;
    p.setHealth(30);
    long cd = state.berserkReady;
    equip(p, MILITECH_BERSERK, 0);
    h.assertTrue(!AugmentRuntime.berserk(p), "New model inherited active damage immunity");
    AugmentRuntime.tick(p);
    near(h, p.getHealth(), 30, "Equipment swap cashed out healing");
    h.assertTrue(state.berserkReady == cd && state.berserkEnd == 0, "Swap reset cooldown");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditBuffRemoval", timeoutTicks = 80)
  public static void conditionalBuffsStopWhenTheirImplantsAreRemovedWithoutResettingTheTimers(
      GameTestHelper h) {
    h.runAfterDelay(
        (int) (10 - h.getLevel().getGameTime() % 10),
        () -> {
          var p = AugmentGameTests.player(h);
          equip(p, ADRENO_TRIGGER, 0);
          equip(p, UNIVERSAL_BOOSTER, 0);
          equip(p, DEFENZIKOV, 0);
          var x = ExpansionRuntime.extra(p);
          long n = p.level().getGameTime();
          x.putLong("boosterEnd", n + 100);
          x.putLong("adrenoEnd", n + 100);
          x.putLong("defenzikovEnd", n + 100);
          ExpansionRuntime.tick(p);
          h.assertTrue(
              p.getAttributeValue(Attributes.MOVEMENT_SPEED) > .1
                  && ExpansionRuntime.gunRate(p) > 1,
              "Test buffs did not activate");
          var inv = p.getData(Cybernetics2077.CYBERWARE);
          for (int i = 0; i < inv.getSlots(); i++) inv.setStackInSlot(i, ItemStack.EMPTY);
          ExpansionRuntime.tick(p);
          near(
              h,
              (float) p.getAttributeValue(Attributes.MOVEMENT_SPEED),
              .1f,
              "Removed movement bonus leaked");
          near(h, (float) ExpansionRuntime.gunRate(p), 1, "Removed recovery bonus leaked");
          h.assertTrue(
              x.getLong("boosterEnd") == n + 100,
              "Removal erased timer instead of removing effect");
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "auditDeath", timeoutTicks = 80)
  public static void actualDeathClearsTransientEffectsAndWoundDebtWhileKeepingSpentCooldowns(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    var s = AugmentRuntime.state(p);
    var x = s.extra;
    long n = p.level().getGameTime();
    s.heartReady = n + 5000;
    x.putLong("chronoEnd", n + 300);
    x.putLong("reflexEnd", n + 300);
    x.putLong("boosterEnd", n + 100);
    x.putLong("ramManagerReady", n + 2000);
    x.putFloat("woundDebt", 15);
    p.hurt(p.damageSources().generic(), 10000);
    var loaded = new AugmentState();
    loaded.deserializeNBT(p.registryAccess(), s.serializeNBT(p.registryAccess()));
    h.assertTrue(
        loaded.extra.getLong("chronoEnd") == 0
            && loaded.extra.getLong("boosterEnd") == 0
            && loaded.extra.getFloat("woundDebt") == 0,
        "Transient effects survived real death");
    h.assertTrue(
        loaded.heartReady == n + 5000 && loaded.extra.getLong("ramManagerReady") == n + 2000,
        "Death reset spent cooldowns");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditNpcDeckSwap", timeoutTicks = 120)
  public static void npcUploadsAreCancelledAndRefundedWhenThePhysicalDeckIsReplaced(
      GameTestHelper h) {
    var m = CyberpsychoGameTests.actor(h, SUBDERMAL_ARMOR);
    var p = AugmentGameTests.player(h);
    p.setPos(m.position().add(0, 0, 5));
    var inv = m.getData(Cybernetics2077.CYBERWARE);
    var deck = new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.PARALINE, 5));
    var chips = net.minecraft.core.NonNullList.withSize(CyberdeckItem.slots(deck), ItemStack.EMPTY);
    chips.set(0, new ItemStack(Cybernetics2077.quickhack(QuickhackKind.SHORT_CIRCUIT, 5)));
    deck.set(
        net.minecraft.core.component.DataComponents.CONTAINER,
        net.minecraft.world.item.component.ItemContainerContents.fromItems(chips));
    inv.setStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot(), deck);
    m.setTarget(p);
    ExpansionRuntime.ram(m, ExpansionRuntime.maxRam(m));
    MobImplants.tick(m);
    h.assertTrue(
        !MobImplants.state(m).getList("uploads", 10).isEmpty(), "NPC did not reserve upload");
    m.setTarget(null);
    inv.setStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot(), deck.copy());
    MobImplants.tick(m);
    h.assertTrue(
        MobImplants.state(m).getList("uploads", 10).isEmpty(),
        "Upload moved between physical decks");
    near(
        h,
        ExpansionRuntime.ram(m),
        ExpansionRuntime.maxRam(m),
        "Cancelled upload did not refund RAM");
    m.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditDefenses", timeoutTicks = 80)
  public static void painEditorCarapaceAndProxishieldStackOnlyUnderTheirRealConditions(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, PAIN_EDITOR, 0);
    equip(p, CARAPACE, 1);
    equip(p, PROXISHIELD, 2);
    var attacker = target(h, p);
    p.setYRot(0);
    p.setXRot(0);
    attacker.setPos(p.position().add(0, 0, -3));
    float hp = p.getHealth();
    p.hurt(p.damageSources().mobAttack(attacker), 10);
    near(h, hp - p.getHealth(), 4.896f, "Rear/proximity/pain reduction stack");
    p.invulnerableTime = 0;
    attacker.setPos(p.position().add(0, 0, 3));
    hp = p.getHealth();
    p.hurt(p.damageSources().mobAttack(attacker), 10);
    near(h, hp - p.getHealth(), 7.2f, "Carapace reduced a frontal hit");
    p.invulnerableTime = 0;
    attacker.setPos(p.position().add(0, 0, 8));
    hp = p.getHealth();
    p.hurt(p.damageSources().mobAttack(attacker), 10);
    near(h, hp - p.getHealth(), 9, "Proxishield reduced distant damage");
    attacker.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditMitigation", timeoutTicks = 80)
  public static void kineticNeofiberAndSpringStrengthUseDefenzikovOnlyWhileItIsInstalled(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, KINETIC_FRAME, 0);
    equip(p, SPRING_JOINTS, 1);
    equip(p, NEOFIBER, 0);
    equip(p, DEFENZIKOV, 0);
    p.getFoodData().setFoodLevel(20);
    ExpansionRuntime.extra(p).putLong("defenzikovEnd", p.level().getGameTime() + 80);
    int reduced = 0;
    for (int i = 0; i < 200; i++) {
      p.setHealth(100);
      p.invulnerableTime = 0;
      p.hurt(p.damageSources().generic(), 1);
      float loss = 100 - p.getHealth();
      if (loss < .5) {
        near(h, loss, .24f, "Mitigation strength stack");
        reduced++;
      }
    }
    h.assertTrue(reduced >= 160, "Defenzikov chance was missing: " + reduced);
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(DEFENZIKOV.category.firstSlot(), ItemStack.EMPTY);
    reduced = 0;
    for (int i = 0; i < 200; i++) {
      p.setHealth(100);
      p.invulnerableTime = 0;
      p.hurt(p.damageSources().generic(), 1);
      if (100 - p.getHealth() < .5) reduced++;
    }
    h.assertTrue(
        reduced > 0 && reduced < 100,
        "Removed mitigation buff leaked or base mitigation vanished: " + reduced);
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditNano", timeoutTicks = 80)
  public static void nanoPlatingReallyBlocksProjectilesAndCannotExceedItsWindowCap(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    equip(p, NANO_PLATING, 0);
    var attacker = target(h, p);
    var arrow =
        new net.minecraft.world.entity.projectile.Arrow(
            h.getLevel(), attacker, new ItemStack(Items.ARROW), null);
    int blocked = 0;
    for (int i = 0; i < 200; i++) {
      p.setHealth(100);
      p.invulnerableTime = 0;
      p.hurt(p.damageSources().arrow(arrow, attacker), 1);
      if (p.getHealth() == 100) blocked++;
    }
    h.assertTrue(
        blocked == 3 && ExpansionRuntime.extra(p).getInt("nanoCount") == 3,
        "Nano block window missing or unbounded: " + blocked);
    attacker.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditConditionalArmor", timeoutTicks = 80)
  public static void chitinCogitoRangeguardAndScarCoalescerRespondToHealingRamHealthAndEnemies(
      GameTestHelper h) {
    h.runAfterDelay(
        (int) (20 - h.getLevel().getGameTime() % 20),
        () -> {
          var p = AugmentGameTests.player(h);
          equip(p, CHITIN, 0);
          equip(p, COGITO_LATTICE, 1);
          equip(p, RANGEGUARD, 2);
          equip(p, SCAR_COALESCER, 0);
          p.getData(Cybernetics2077.CYBERWARE)
              .setStackInSlot(
                  CyberwareCategory.OPERATING_SYSTEM.firstSlot(),
                  new ItemStack(Cybernetics2077.deck(CyberdeckItem.Model.PARALINE, 5)));
          peaceful(p);
          ExpansionRuntime.ram(p, 0);
          p.setHealth(40);
          AugmentRuntime.tick(p);
          ExpansionRuntime.tick(p);
          near(h, p.getHealth(), 41, "Chitin idle healing");
          near(
              h,
              (float) p.getAttributeValue(Attributes.ARMOR),
              30f,
              "Native armor attribute cap not respected");
          ExpansionRuntime.ram(p, 7);
          p.setHealth(100);
          var enemy = target(h, p);
          ExpansionRuntime.extra(p).putLong("lastDamage", p.level().getGameTime());
          ExpansionRuntime.tick(p);
          near(
              h,
              (float) p.getAttributeValue(Attributes.ARMOR),
              19,
              "Conditional armor did not turn off");
          enemy.discard();
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "auditScarab", timeoutTicks = 80)
  public static void scarabCrouchPenaltyAndLeeroyMovementCombineAndReleaseCorrectly(
      GameTestHelper h) {
    h.runAfterDelay(
        (int) (10 - h.getLevel().getGameTime() % 10),
        () -> {
          var p = AugmentGameTests.player(h);
          equip(p, SCARAB, 0);
          equip(p, LEEROY_LIGAMENT, 0);
          p.setShiftKeyDown(true);
          AugmentRuntime.tick(p);
          ExpansionRuntime.tick(p);
          near(h, (float) p.getAttributeValue(Attributes.ARMOR), 11, "Scarab crouch armor");
          near(
              h,
              (float) p.getAttributeValue(Attributes.MOVEMENT_SPEED),
              .1f,
              "Crouch penalty/Leeroy stack");
          p.setShiftKeyDown(false);
          ExpansionRuntime.tick(p);
          near(
              h,
              (float) p.getAttributeValue(Attributes.MOVEMENT_SPEED),
              .12f,
              "Standing movement bonus");
          near(
              h,
              (float) p.getAttributeValue(Attributes.ARMOR),
              5,
              "Scarab bonus remained while standing");
          h.succeed();
        });
  }

  @GameTest(template = "empty", batch = "auditNpcMedicine", timeoutTicks = 80)
  public static void npcMedicalRechargeAndSelfIceShareTheSameTunerRulesAsPlayers(GameTestHelper h) {
    var m = CyberpsychoGameTests.actor(h, BLOOD_PUMP, CELLULAR_ADAPTER, SELF_ICE);
    var inv = m.getData(Cybernetics2077.CYBERWARE);
    inv.setStackInSlot(
        CyberwareCategory.FRONTAL_CORTEX.firstSlot() + 1,
        new ItemStack(Cybernetics2077.augment(QUANTUM_TUNER, 5)));
    m.setHealth(m.getMaxHealth() * .2f);
    h.assertTrue(MobImplants.usePump(m), "NPC pump failed");
    h.assertTrue(
        MobImplants.state(m).getInt("pumpPeriod") == 385,
        "NPC pump did not combine passive reductions");
    var p = AugmentGameTests.player(h);
    h.assertTrue(AugmentExpansion.blockHack(p, m), "NPC Self ICE did not block first hack");
    h.assertTrue(AugmentExpansion.blockHack(p, m), "Charged Tuner did not reset NPC ICE");
    h.assertTrue(!AugmentExpansion.blockHack(p, m), "NPC Tuner refunded more than once");
    m.discard();
    h.succeed();
  }

  @GameTest(template = "empty", batch = "auditNpcSprint", timeoutTicks = 80)
  public static void npcJenkinsTendonsStartChargedFadeAndRecoverWithoutDoubleTickingFatigue(
      GameTestHelper h) {
    var m = CyberpsychoGameTests.actor(h, JENKINS_TENDONS);
    var p = AugmentGameTests.player(h);
    p.setPos(m.position().add(0, 0, 5));
    m.setTarget(p);
    MobImplants.tick(m);
    var key = Cybernetics2077.id("expansion_npc_jenkins");
    var attribute = m.getAttribute(Attributes.MOVEMENT_SPEED);
    h.assertTrue(
        attribute.getModifier(key) != null && attribute.getModifier(key).amount() > .5,
        "NPC sprint started exhausted");
    int fatigue = MobImplants.state(m).getInt("jenkinsFatigue");
    MobImplants.tick(m);
    h.assertTrue(
        MobImplants.state(m).getInt("jenkinsFatigue") == fatigue,
        "Repeated same-tick calls consumed sprint charge");
    MobImplants.state(m).putLong("jenkinsClock", m.level().getGameTime() - 100);
    MobImplants.tick(m);
    h.assertTrue(
        Math.abs(attribute.getModifier(key).amount() - .1) < .001, "Sprint bonus did not fade");
    m.setTarget(null);
    MobImplants.state(m).putLong("jenkinsClock", m.level().getGameTime() - 100);
    MobImplants.tick(m);
    h.assertTrue(
        attribute.getModifier(key) == null && MobImplants.state(m).getInt("jenkinsFatigue") == 0,
        "Rest did not recharge sprint");
    m.discard();
    h.succeed();
  }
}
