package dev.cybernetics2077.forbidden;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.city.CityContent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

/** Atomic replacement of the consumed core's inventory slot; full inventories are supported. */
public final class ForbiddenFabrication {
  public static final int PRICE = 100_000;

  public static Item base(ForbiddenKind kind) {
    return Cybernetics2077.augment(kind.base, 5);
  }

  public static int slot(Player p, Item item) {
    for (int i = 0; i < 36; i++) {
      var stack = p.getInventory().getItem(i);
      if (stack.is(item) && stack.getCount() == 1) return i;
    }
    return -1;
  }

  public static int fabricate(Player p, ForbiddenKind kind) {
    int core = slot(p, ForbiddenContent.COMPONENTS.get(kind).get());
    if (core < 0) return 20;
    int base = slot(p, base(kind));
    if (base < 0) return 21;
    var account = p.getData(CityContent.ACCOUNT);
    if (account.eddies() < PRICE) return 1;
    var result = new ItemStack(ForbiddenContent.IMPLANTS.get(kind).get());
    if (!account.spend(PRICE)) return 1;
    p.getInventory().removeItem(base, 1);
    p.getInventory().setItem(core, result);
    p.getInventory().setChanged();
    return 22;
  }

  private ForbiddenFabrication() {}
}
