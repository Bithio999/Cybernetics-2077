package dev.cybernetics2077.psychosis;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class ImmunoblockerItem extends Item {
  public static final int PRICE = 750;

  public ImmunoblockerItem() {
    super(new Properties().stacksTo(16));
  }

  @Override
  public UseAnim getUseAnimation(ItemStack stack) {
    return UseAnim.DRINK;
  }

  @Override
  public int getUseDuration(ItemStack stack, LivingEntity entity) {
    return 24;
  }

  @Override
  public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    player.startUsingItem(hand);
    return InteractionResultHolder.consume(player.getItemInHand(hand));
  }

  @Override
  public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
    if (entity instanceof net.minecraft.server.level.ServerPlayer p
        && CyberpsychosisRuntime.medicate(p)) {
      stack.shrink(1);
      level.playSound(
          null,
          p.blockPosition(),
          net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW,
          net.minecraft.sounds.SoundSource.PLAYERS,
          .6f,
          1.5f);
    }
    return stack;
  }

  @Override
  public void appendHoverText(
      ItemStack stack, TooltipContext context, List<Component> text, TooltipFlag flag) {
    text.add(
        Component.translatable(
                "cybernetics2077.immunoblocker.description",
                dev.cybernetics2077.Cybernetics2077.PSYCHOSIS_DOSE_SECONDS.get())
            .withColor(0x65e5f5));
    text.add(
        Component.translatable(
                "cybernetics2077.immunoblocker.limits",
                dev.cybernetics2077.Cybernetics2077.PSYCHOSIS_MAX_DOSES.get())
            .withColor(0x91a6ae));
  }
}
