package dev.cybernetics2077.net;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class PalinodeCipher extends Item {
  public PalinodeCipher() {
    super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
  }

  @Override
  public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
    var stack = p.getItemInHand(hand);
    if (p instanceof ServerPlayer s) {
      var d = s.getData(NetContent.SESSION.get()).data;
      if (d.getBoolean("integrated")) {
        NetRuntime.message(s, "PALINODE CIPHER ALREADY INTEGRATED");
        return InteractionResultHolder.fail(stack);
      }
      d.putBoolean("integrated", true);
      stack.shrink(1);
      NetRuntime.message(
          s,
          "PALINODE CIPHER INTEGRATED // Future links retain authentication; exposure builds 20%"
              + " slower.");
      NetNetwork.send(s);
    }
    return InteractionResultHolder.sidedSuccess(stack, l.isClientSide);
  }

  @Override
  public void appendHoverText(ItemStack s, TooltipContext c, List<Component> lines, TooltipFlag f) {
    lines.add(Component.literal("Use to permanently integrate PALINODE's archive."));
    lines.add(Component.literal("Retain Net authentication; exposure builds 20% slower."));
  }
}
