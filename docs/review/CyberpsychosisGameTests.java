package dev.cybernetics2077.review;

import dev.cybernetics2077.*;
import dev.cybernetics2077.bench.CyberneticsBenchMenu;
import dev.cybernetics2077.city.*;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.*;
import dev.cybernetics2077.psychosis.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(Cybernetics2077.ID)
@PrefixGameTestTemplate(false)
public final class CyberpsychosisGameTests {
  static void stage(ServerPlayer p, int n) {
    var tag = new CompoundTag();
    tag.putInt("stage", n);
    tag.putDouble("work", 1000000);
    tag.putLong("nextEpisode", Long.MAX_VALUE);
    CyberpsychosisRuntime.state(p).deserializeNBT(p.registryAccess(), tag);
  }

  static int face() {
    return CyberwareCategory.FACE.firstSlot();
  }

  @GameTest(template = "empty", batch = "psychosis", timeoutTicks = 60)
  public static void overloadIsInstallableAndStageOneCanBeCuredThroughTheBench(GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    var menu = new CyberneticsBenchMenu(1, p.getInventory());
    p.getInventory().setItem(0, ReviewItems.cortex());
    h.assertTrue(
        !menu.quickMoveStack(p, 48).isEmpty() && menu.capacityUsed() > menu.capacityLimit(),
        "Overload could not be installed");
    h.assertTrue(
        CyberpsychosisRuntime.state(p).stage() == 1,
        "Installation did not immediately start stage one");
    h.assertTrue(
        !menu.quickMoveStack(p, 0).isEmpty() && CyberpsychosisRuntime.state(p).stage() == 0,
        "Removing overload did not cure stage one");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "psychosis", timeoutTicks = 60)
  public static void stageTwoRejectsEveryRemovalRouteAndWrongFamilyOrDowngrade(GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    var old = new ItemStack(Cybernetics2077.OPTICS_TIERS.get(2).get());
    inv.setStackInSlot(face(), old);
    stage(p, 2);
    var menu = new CyberneticsBenchMenu(1, p.getInventory());
    for (var type :
        new ClickType[] {
          ClickType.PICKUP,
          ClickType.QUICK_MOVE,
          ClickType.SWAP,
          ClickType.THROW,
          ClickType.PICKUP_ALL
        }) {
      menu.clicked(face(), 0, type, p);
      h.assertTrue(
          inv.getStackInSlot(face()) == old && menu.getCarried().isEmpty(),
          "Locked implant removed by " + type);
    }
    h.assertTrue(menu.quickMoveStack(p, face()).isEmpty(), "Direct shift-removal bypassed lock");
    menu.setCarried(new ItemStack(Cybernetics2077.OPTICS.get()));
    menu.clicked(face(), 0, ClickType.PICKUP, p);
    h.assertTrue(inv.getStackInSlot(face()) == old, "Downgrade bypassed lock");
    menu.setCarried(new ItemStack(Cybernetics2077.augment(Augment.COCKATRICE, 5)));
    menu.clicked(face(), 0, ClickType.PICKUP, p);
    h.assertTrue(inv.getStackInSlot(face()) == old, "Wrong family/category bypassed lock");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "psychosis", timeoutTicks = 60)
  public static void atomicUpgradesRetainProgramsWithoutCopyingThemAndEmptySlotsStillAcceptImplants(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    var inv = p.getData(Cybernetics2077.CYBERWARE);
    int os = CyberwareCategory.OPERATING_SYSTEM.firstSlot();
    var deck = new ItemStack(Cybernetics2077.CYBERDECK.get());
    inv.setStackInSlot(os, deck);
    var edit =
        new CyberdeckMenu(
            3, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL, deck);
    edit.getSlot(0).set(new ItemStack(Cybernetics2077.SHORT_CIRCUIT.get()));
    stage(p, 2);
    var menu = new CyberneticsBenchMenu(1, p.getInventory());
    menu.setCarried(new ItemStack(Cybernetics2077.CYBERDECK_TIERS.get(1).get()));
    menu.clicked(os, 0, ClickType.PICKUP, p);
    h.assertTrue(
        ((CyberwareItem) inv.getStackInSlot(os).getItem()).tier().level == 2
            && CyberdeckItem.programs(inv.getStackInSlot(os)).size() == 1
            && CyberdeckItem.programs(menu.getCarried()).isEmpty(),
        "Upgrade lost or duplicated chip");
    p.getInventory().setItem(0, new ItemStack(Cybernetics2077.CYBERDECK_TIERS.get(2).get()));
    h.assertTrue(
        !menu.quickMoveStack(p, 48).isEmpty()
            && ((CyberwareItem) inv.getStackInSlot(os).getItem()).tier().level == 3
            && p.getInventory().getItem(0).is(Cybernetics2077.CYBERDECK_TIERS.get(1).get()),
        "Shift upgrade not atomic");
    menu.setCarried(ItemStack.EMPTY);
    p.getInventory().setItem(0, new ItemStack(Cybernetics2077.OPTICS.get()));
    menu.quickMoveStack(p, 48);
    h.assertTrue(
        inv.getStackInSlot(face()).is(Cybernetics2077.OPTICS.get()),
        "Locked player could not add an implant to an empty socket");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "psychosis", timeoutTicks = 60)
  public static void irreversibleProgressAndMedicationBudgetSurvivePlayerSaveAndDeathClone(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    stage(p, 2);
    h.assertTrue(CyberpsychosisRuntime.medicate(p), "Valid medicine rejected");
    var saved = p.saveWithoutId(new CompoundTag());
    var copy = AugmentGameTests.player(h);
    copy.load(saved);
    h.assertTrue(
        CyberpsychosisRuntime.state(copy).stage() == 2
            && CyberpsychosisRuntime.state(copy).doses() == 1
            && CyberpsychosisRuntime.state(copy).doseCooldown() > 0,
        "Save/load lost stage or medication budget");
    var respawn = AugmentGameTests.player(h);
    respawn.restoreFrom(p, false);
    h.assertTrue(
        CyberpsychosisRuntime.state(respawn).stage() == 2
            && CyberpsychosisRuntime.state(respawn).doses() == 1,
        "Death clone reset permanent state");
    CyberpsychosisRuntime.refresh(respawn);
    h.assertTrue(
        CyberpsychosisRuntime.state(respawn).locked(),
        "Capacity growth/empty loadout cured stage two");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "psychosis", timeoutTicks = 60)
  public static void medicineHasFinitePersistedBudgetAndFailedDosesAreNotConsumed(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    stage(p, 2);
    var item = Cybernetics2077.IMMUNOBLOCKER.get();
    var stack = new ItemStack(item, 10);
    int before = CyberpsychosisRuntime.remainingSeconds(p);
    item.finishUsingItem(stack, p.level(), p);
    h.assertTrue(stack.getCount() == 9, "First dose not consumed");
    item.finishUsingItem(stack, p.level(), p);
    h.assertTrue(stack.getCount() == 9, "Cooldown failure consumed an injection");
    for (int i = 1; i < 5; i++) {
      var save = CyberpsychosisRuntime.state(p).serializeNBT(p.registryAccess());
      save.putInt("doseCooldown", 0);
      CyberpsychosisRuntime.state(p).deserializeNBT(p.registryAccess(), save);
      item.finishUsingItem(stack, p.level(), p);
    }
    var save = CyberpsychosisRuntime.state(p).serializeNBT(p.registryAccess());
    save.putInt("doseCooldown", 0);
    CyberpsychosisRuntime.state(p).deserializeNBT(p.registryAccess(), save);
    for (int i = 0; i < 50; i++) item.finishUsingItem(stack, p.level(), p);
    h.assertTrue(
        stack.getCount() == 5 && CyberpsychosisRuntime.remainingSeconds(p) == before + 300,
        "Medicine allowed indefinite extension");
    stage(p, 3);
    item.finishUsingItem(stack, p.level(), p);
    h.assertTrue(stack.getCount() == 5, "Final-stage medicine was consumed");
    h.succeed();
  }

  @GameTest(template = "empty", batch = "psychosis", timeoutTicks = 60)
  public static void ripperdocSellsMedicineAndUsesTheSamePermanentInstallationLock(
      GameTestHelper h) {
    var p = AugmentGameTests.player(h);
    var npc = CityContent.RIPPERDOC.get().create(h.getLevel());
    var pos = h.absolutePos(new net.minecraft.core.BlockPos(0, 30, 0));
    npc.setPos(net.minecraft.world.phys.Vec3.atCenterOf(pos));
    h.getLevel().addFreshEntity(npc);
    p.setPos(npc.position().add(1, 0, 0));
    var menu = new RipperdocMenu(1, p.getInventory(), npc.getId());
    h.assertTrue(!menu.clickMenuButton(p, 3000), "Unfunded dose given");
    p.getData(CityContent.ACCOUNT).credit(1000);
    h.assertTrue(
        menu.clickMenuButton(p, 3000)
            && menu.eddies() == 250
            && p.getInventory().getItem(0).is(Cybernetics2077.IMMUNOBLOCKER.get()),
        "Ripperdoc medicine payment failed");
    p.getData(Cybernetics2077.CYBERWARE)
        .setStackInSlot(face(), new ItemStack(Cybernetics2077.OPTICS.get()));
    stage(p, 3);
    menu.clickMenuButton(p, 11);
    menu.clicked(face(), 0, ClickType.THROW, p);
    h.assertTrue(menu.getSlot(face()).hasItem(), "Doctor bypassed permanent lock");
    menu.setCarried(new ItemStack(Cybernetics2077.OPTICS_TIERS.get(1).get()));
    menu.clicked(face(), 0, ClickType.PICKUP, p);
    h.assertTrue(
        menu.getSlot(face()).getItem().is(Cybernetics2077.OPTICS_TIERS.get(1).get()),
        "Doctor refused allowed higher-tier upgrade");
    npc.discard();
    h.succeed();
  }
}
