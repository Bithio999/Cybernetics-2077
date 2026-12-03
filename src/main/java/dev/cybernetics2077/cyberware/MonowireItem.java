package dev.cybernetics2077.cyberware;

import dev.cybernetics2077.combat.MonowireRules;
import dev.cybernetics2077.deck.QuickhackItem;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;

/** A wrist filament with one physically installed control-program chip. */
public final class MonowireItem extends CyberwareItem {
  private final MantisVariant variant;

  public MonowireItem(CyberwareTier tier, MantisVariant variant) {
    super(new Properties(), CyberwareCategory.ARMS, 8 + tier.level * 2, tier);
    if (tier.level < 2) throw new IllegalArgumentException("Monowire starts at tier 2");
    this.variant = variant;
  }

  public static int filamentColor(MantisVariant v) {
    return v == MantisVariant.PHYSICAL ? 0xff6248 : v.color;
  }

  public MantisVariant variant() {
    return variant;
  }

  public static String family(MantisVariant v) {
    return v == MantisVariant.PHYSICAL ? "monowire" : v.id + "_monowire";
  }

  public static QuickhackItem payload(ItemStack stack) {
    if (!(stack.getItem() instanceof MonowireItem wire)) return null;
    var chips =
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems();
    for (var chip : chips)
      if (chip.getItem() instanceof QuickhackItem q
          && q.kind().control()
          && q.tier().level <= wire.tier().level) return q;
    return null;
  }

  @Override
  public void appendHoverText(
      ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
    super.appendHoverText(stack, context, lines, flag);
    lines.add(
        Component.literal("G: deploy. Left click: sweeping combo. Hold right click: charged lash.")
            .withColor(0x78dce6));
    lines.add(
        Component.literal(
            ""
                + MonowireRules.damage(tier().level, 0)
                + " damage / 6.5 blocks. Charged: "
                + MonowireRules.damage(tier().level, 3)
                + " / 8 blocks."));
    lines.add(
        Component.literal(
                "Hits restore 0.5 RAM, once per attack. Charged lashes deliver a control chip.")
            .withColor(0x78dce6));
    var chip = payload(stack);
    lines.add(
        Component.literal(
            chip == null
                ? "Payload: empty. Configure in the cyberware menu."
                : "Payload: " + chip.getDescription().getString()));
    lines.add(
        Component.literal("Cyberdeck required for RAM recovery and uploads. Payload cooldown: 4s.")
            .withColor(0x91a6ae));
  }
}
