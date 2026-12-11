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
    String[] effects =
        switch (kind) {
          case PALINODE ->
              new String[] {
                "Combat entry: 75% time slow for 6s.",
                "Direct hits echo for 50% damage after 0.4s.",
                "Recharge: 60s.",
                "DOWNSIDE // +25% damage taken for 6s afterwards."
              };
          case MERCATOR ->
              new String[] {
                "+5 armor / +2 toughness / 20% damage reduction.",
                "Half the remaining damage is paid over 5s.",
                "DOWNSIDE // Healing reduced 30% while debt remains.",
                "Removing this implant does not erase debt."
              };
          case VORAX ->
              new String[] {
                "Scanner: reveal enemies within 32 blocks.",
                "Relentless Pursuit: mark prey for 20s. Recharge: 30s.",
                "Hits build +10% damage each, up to +100%.",
                "+20% movement speed toward prey.",
                "DOWNSIDE // Other attackers deal +35% damage."
              };
        };
    for (String effect : effects)
      lines.add(
          Component.literal(effect).withColor(effect.startsWith("DOWNSIDE") ? 0xf16b89 : 0xb8c7d7));
    lines.add(
        Component.literal("One Forbidden implant at a time.")
            .withStyle(net.minecraft.ChatFormatting.GRAY));
  }
}
