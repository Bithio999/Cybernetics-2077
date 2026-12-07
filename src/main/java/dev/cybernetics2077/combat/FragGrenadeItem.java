package dev.cybernetics2077.combat;

import dev.cybernetics2077.Cybernetics2077;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class FragGrenadeItem extends Item {
  public FragGrenadeItem() {
    super(new Properties().stacksTo(16));
  }

  @Override
  public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    var stack = player.getItemInHand(hand);
    if (UltimateHacks.incapacitated(player)) return InteractionResultHolder.fail(stack);
    if (!level.isClientSide) {
      var grenade = new FragGrenade(Cybernetics2077.FRAG_ENTITY.get(), level);
      grenade.setOwner(player);
      grenade.setPos(player.getX(), player.getEyeY() - .1, player.getZ());
      grenade.setItem(stack.copyWithCount(1));
      grenade.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.1f, .4f);
      level.addFreshEntity(grenade);
      player.getCooldowns().addCooldown(this, 15);
    }
    if (!player.getAbilities().instabuild) stack.shrink(1);
    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
  }
}
