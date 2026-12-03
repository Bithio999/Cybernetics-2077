package dev.cybernetics2077.psychosis;

import dev.cybernetics2077.cyberware.*;
import dev.cybernetics2077.deck.CyberdeckItem;
import net.minecraft.world.item.ItemStack;

/** Families are semantic, including legacy tier-one IDs; identical categories are not enough. */
public final class ImplantLock {
  public static boolean upgrade(ItemStack old, ItemStack next) {
    if (!(old.getItem() instanceof CyberwareItem a)
        || !(next.getItem() instanceof CyberwareItem b)
        || next.getCount() != 1
        || b.tier().level <= a.tier().level) return false;
    if (a instanceof AugmentItem x && b instanceof AugmentItem y) return x.augment() == y.augment();
    if (a instanceof OpticsItem && b instanceof OpticsItem) return true;
    if (a instanceof CyberdeckItem x && b instanceof CyberdeckItem y) return x.model() == y.model();
    if (a instanceof MantisBladesItem x && b instanceof MantisBladesItem y)
      return x.variant() == y.variant();
    if (a instanceof MonowireItem x && b instanceof MonowireItem y)
      return x.variant() == y.variant();
    return false;
  }

  public static ItemStack transferPrograms(ItemStack old, ItemStack next) {
    var key = net.minecraft.core.component.DataComponents.CONTAINER;
    var empty = net.minecraft.world.item.component.ItemContainerContents.EMPTY;
    if (next.getOrDefault(key, empty).nonEmptyItems().iterator().hasNext()) return old;
    var contents = old.getOrDefault(key, empty);
    if (contents.nonEmptyItems().iterator().hasNext()) {
      next.set(key, contents);
      old.remove(key);
    }
    return old;
  }

  private ImplantLock() {}
}
