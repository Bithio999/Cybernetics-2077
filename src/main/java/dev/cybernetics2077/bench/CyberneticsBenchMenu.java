package dev.cybernetics2077.bench;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.scanner.ScannerNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Native server-owned slots provide pickup, swap, shift-click and cursor recovery. */
public class CyberneticsBenchMenu extends AbstractContainerMenu {
  private final ContainerLevelAccess access;
  private final CyberwareInventory implants;
  private final Player owner;
  private final ContainerData capacity;

  public CyberneticsBenchMenu(int id, Inventory inv) {
    this(id, inv, ContainerLevelAccess.NULL);
  }

  public CyberneticsBenchMenu(int id, Inventory inv, ContainerLevelAccess access) {
    this(Cybernetics2077.BENCH_MENU.get(), id, inv, access, 0);
  }

  protected CyberneticsBenchMenu(
      MenuType<?> type, int id, Inventory inv, ContainerLevelAccess access, int offset) {
    this(type, id, inv, access, offset, false);
  }

  protected CyberneticsBenchMenu(
      MenuType<?> type,
      int id,
      Inventory inv,
      ContainerLevelAccess access,
      int offset,
      boolean compact) {
    super(type, id);
    this.access = access;
    owner = inv.player;
    implants =
        owner.level().isClientSide
            ? new CyberwareInventory()
            : owner.getData(Cybernetics2077.CYBERWARE);
    capacity =
        owner.level().isClientSide
            ? new SimpleContainerData(5)
            : new ContainerData() {
              public int get(int i) {
                if (i < 2) return StatWords.word(CyberwareCapacity.limit(owner), i);
                if (i == 2)
                  return dev.cybernetics2077.psychosis.CyberpsychosisRuntime.state(owner).stage();
                return StatWords.word(
                    dev.cybernetics2077.psychosis.CyberpsychosisRuntime.remainingSeconds(owner),
                    i - 3);
              }

              public void set(int i, int value) {}

              public int getCount() {
                return 5;
              }
            };
    addDataSlots(capacity);
    for (var category : CyberwareCategory.values())
      for (int n = 0; n < category.sockets; n++) {
        int index = category.firstSlot() + n;
        addSlot(
            new SlotItemHandler(
                implants,
                index,
                x(category) + 76 + n * 18,
                (compact ? 25 + (category.ordinal() / 2) * 18 : y(category)) + offset) {
              @Override
              public boolean isActive() {
                return installationActive();
              }

              @Override
              public boolean mayPickup(Player player) {
                return installationActive() && psychosisStage() < 2;
              }

              @Override
              public boolean mayPlace(ItemStack stack) {
                return installationActive() && fits(index, stack);
              }

              @Override
              public int getMaxStackSize() {
                return 1;
              }
            });
      }
    for (int row = 0; row < 3; row++)
      for (int col = 0; col < 9; col++)
        addSlot(
            inventorySlot(
                inv, col + row * 9 + 9, 84 + col * 18, (compact ? 137 : 119 + offset) + row * 18));
    for (int col = 0; col < 9; col++)
      addSlot(inventorySlot(inv, col, 84 + col * 18, (compact ? 195 : 177 + offset)));
  }

  protected boolean installationActive() {
    return true;
  }

  private Slot inventorySlot(Inventory inv, int index, int x, int y) {
    return new Slot(inv, index, x, y) {
      @Override
      public boolean isActive() {
        return installationActive();
      }

      @Override
      public boolean mayPickup(Player p) {
        return installationActive();
      }

      @Override
      public boolean mayPlace(ItemStack stack) {
        return installationActive();
      }
    };
  }

  public static int x(CyberwareCategory c) {
    return 10 + (c.ordinal() % 2) * 164;
  }

  public static int y(CyberwareCategory c) {
    return 25 + (c.ordinal() / 2) * 18;
  }

  public int capacityUsed() {
    return implants.capacityUsed();
  }

  public int capacityLimit() {
    return StatWords.combine(capacity.get(0), capacity.get(1));
  }

  public int psychosisStage() {
    return capacity.get(2);
  }

  public int transitionSeconds() {
    return StatWords.combine(capacity.get(3), capacity.get(4));
  }

  public boolean fits(int index, ItemStack stack) {
    if (!implants.isItemValid(index, stack) || stack.isEmpty()) return false;
    return psychosisStage() < 2
        || implants.getStackInSlot(index).isEmpty()
        || dev.cybernetics2077.psychosis.ImplantLock.upgrade(implants.getStackInSlot(index), stack);
  }

  private ItemStack upgrade(int index, ItemStack incoming) {
    var installed = implants.getStackInSlot(index);
    var next = incoming.copyWithCount(1);
    dev.cybernetics2077.psychosis.ImplantLock.transferPrograms(installed, next);
    implants.setStackInSlot(index, next);
    if (owner instanceof ServerPlayer p) {
      dev.cybernetics2077.psychosis.CyberpsychosisRuntime.refresh(p);
      ScannerNetwork.sync(p);
    }
    return installed;
  }

  @Override
  public void clicked(int index, int button, ClickType type, Player player) {
    if (!installationActive() || !stillValid(player)) return;
    if (player instanceof ServerPlayer p)
      dev.cybernetics2077.psychosis.CyberpsychosisRuntime.refresh(p);
    if (psychosisStage() >= 2
        && index >= 0
        && index < CyberwareCategory.totalSlots()
        && !implants.getStackInSlot(index).isEmpty()) {
      if (type == ClickType.PICKUP && (button == 0 || button == 1) && fits(index, getCarried()))
        setCarried(upgrade(index, getCarried()));
      else if (type == ClickType.SWAP
          && (button >= 0 && button <= 8 || button == 40)
          && fits(index, player.getInventory().getItem(button)))
        player
            .getInventory()
            .setItem(button, upgrade(index, player.getInventory().getItem(button)));
      else if (!player.level().isClientSide)
        player.displayClientMessage(
            net.minecraft.network.chat.Component.translatable("cybernetics2077.psychosis.locked")
                .withColor(0xff7580),
            true);
      broadcastChanges();
      return;
    }
    super.clicked(index, button, type, player);
    if (player instanceof ServerPlayer p)
      dev.cybernetics2077.psychosis.CyberpsychosisRuntime.refresh(p);
  }

  public boolean hasDeck() {
    return implants.getStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot()).getItem()
        instanceof dev.cybernetics2077.deck.CyberdeckItem;
  }

  @Override
  public boolean clickMenuButton(Player p, int button) {
    if (button != 0
        || !hasDeck()
        || !stillValid(p)
        || !getCarried().isEmpty()
        || !(p instanceof ServerPlayer server)) return false;
    var deck = implants.getStackInSlot(CyberwareCategory.OPERATING_SYSTEM.firstSlot());
    server.openMenu(
        new net.minecraft.world.SimpleMenuProvider(
            (id, inv, owner) -> new dev.cybernetics2077.deck.CyberdeckMenu(id, inv, access, deck),
            net.minecraft.network.chat.Component.translatable("cybernetics2077.deck.title")),
        data -> ItemStack.STREAM_CODEC.encode(data, deck));
    return true;
  }

  @Override
  public boolean stillValid(Player player) {
    return player.isAlive() && stillValid(access, player, Cybernetics2077.BENCH.get());
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    if (!installationActive() || !stillValid(player)) return ItemStack.EMPTY;
    if (player instanceof ServerPlayer p)
      dev.cybernetics2077.psychosis.CyberpsychosisRuntime.refresh(p);
    if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
    var slot = slots.get(index);
    if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
    var stack = slot.getItem();
    var original = stack.copy();
    if (psychosisStage() >= 2
        && index >= CyberwareCategory.totalSlots()
        && stack.getItem() instanceof CyberwareItem item
        && stack.getCount() == 1) {
      int start = item.category().firstSlot();
      for (int i = start; i < start + item.category().sockets; i++)
        if (dev.cybernetics2077.psychosis.ImplantLock.upgrade(implants.getStackInSlot(i), stack)
            && fits(i, stack)) {
          slot.setByPlayer(upgrade(i, stack));
          return original;
        }
    }
    if (index < 21) {
      if (!moveItemStackTo(stack, 21, 57, true)) return ItemStack.EMPTY;
    } else {
      if (!(stack.getItem() instanceof CyberwareItem item)) return ItemStack.EMPTY;
      int start = item.category().firstSlot();
      if (!moveItemStackTo(stack, start, start + item.category().sockets, false))
        return ItemStack.EMPTY;
    }
    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
    else slot.setChanged();
    slot.onTake(player, stack);
    if (player instanceof ServerPlayer p)
      dev.cybernetics2077.psychosis.CyberpsychosisRuntime.refresh(p);
    return original;
  }

  @Override
  public void broadcastChanges() {
    super.broadcastChanges();
    if (owner instanceof ServerPlayer p) ScannerNetwork.syncIfChanged(p);
  }

  @Override
  public void removed(Player player) {
    super.removed(player);
    if (player instanceof ServerPlayer p) ScannerNetwork.sync(p);
  }
}
