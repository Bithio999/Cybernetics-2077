package dev.cybernetics2077.cyberware;

import dev.cybernetics2077.combat.GorillaRules;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

/** Arasaka arm replacements, starting at tier two. One physical arm socket. */
public final class GorillaArmsItem extends CyberwareItem {
  private final MantisVariant variant;

  public GorillaArmsItem(CyberwareTier tier, MantisVariant variant) {
    super(new Properties(), CyberwareCategory.ARMS, 8, tier);
    if (tier.level < 2) throw new IllegalArgumentException("Gorilla Arms start at tier 2");
    this.variant = variant;
  }

  public MantisVariant variant() {
    return variant;
  }

  public static String family(MantisVariant variant) {
    return variant == MantisVariant.PHYSICAL ? "gorilla_arms" : variant.id + "_gorilla_arms";
  }

  @Override
  public void appendHoverText(
      ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
    super.appendHoverText(stack, context, lines, flag);
    lines.add(
        Component.literal("G: ready fists. Tap / hold left click: punch / strong attack.")
            .withColor(0x78dce6));
    lines.add(Component.literal("Hold right click: block frontal melee damage (60%)."));
    lines.add(
        Component.literal(
            Augment.number(GorillaRules.damage(tier().level, 0))
                + " damage. Strong: "
                + Augment.number(GorillaRules.damage(tier().level, 3))
                + ". Reach: 3.25 blocks."));
    lines.add(
        Component.literal(
                variant.title
                    + " damage / "
                    + Math.round(GorillaRules.effectChance(tier().level) * 100)
                    + "% "
                    + switch (variant) {
                      case PHYSICAL -> "bleed";
                      case THERMAL -> "burn";
                      case ELECTRICAL -> "shock";
                      case TOXIC -> "poison";
                    }
                    + " chance.")
            .withColor(variant.color));
  }
}
