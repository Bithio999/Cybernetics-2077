package dev.cybernetics2077.forbidden;

import dev.cybernetics2077.cyberware.*;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

public final class ForbiddenImplant extends CyberwareItem {
  public final ForbiddenKind kind;

  public ForbiddenImplant(ForbiddenKind k) {
    super(new Item.Properties().rarity(Rarity.EPIC), k.category, k.capacity, CyberwareTier.FIVE);
    kind = k;
  }

  @Override
  public Component getName(ItemStack s) {
    return super.getName(s).copy().withColor(kind.color & 0xffffff);
  }

  @Override
  public void appendHoverText(ItemStack s, TooltipContext c, List<Component> lines, TooltipFlag f) {
    super.appendHoverText(s, c, lines, f);
    lines.add(Component.literal("FORBIDDEN").withColor(kind.color & 0xffffff));
    lines.add(Component.literal(kind.description).withStyle(net.minecraft.ChatFormatting.AQUA));
    lines.add(
        Component.literal("One Forbidden implant at a time.")
            .withStyle(net.minecraft.ChatFormatting.GRAY));
  }
}
