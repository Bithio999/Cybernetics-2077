package dev.cybernetics2077.forbidden;

import dev.cybernetics2077.Cybernetics2077;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class ForbiddenContent {
  private static final DeferredRegister<Item> ITEMS =
      DeferredRegister.create(Registries.ITEM, Cybernetics2077.ID);
  private static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> DATA =
      DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Cybernetics2077.ID);
  public static final Supplier<net.neoforged.neoforge.attachment.AttachmentType<ForbiddenState>>
      STATE =
          DATA.register(
              "forbidden_state",
              () ->
                  net.neoforged.neoforge.attachment.AttachmentType.serializable(ForbiddenState::new)
                      .copyOnDeath()
                      .build());
  public static final Map<ForbiddenKind, Supplier<ForbiddenImplant>> IMPLANTS =
      new EnumMap<>(ForbiddenKind.class);
  public static final Map<ForbiddenKind, Supplier<Item>> COMPONENTS =
      new EnumMap<>(ForbiddenKind.class);

  static {
    for (var k : ForbiddenKind.values()) {
      IMPLANTS.put(k, ITEMS.register(k.id, () -> new ForbiddenImplant(k)));
      COMPONENTS.put(
          k,
          ITEMS.register(
              k.componentId(),
              () ->
                  new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)) {
                    @Override
                    public void appendHoverText(
                        ItemStack s, TooltipContext c, List<Component> lines, TooltipFlag f) {
                      lines.add(
                          Component.literal("Recovered " + k.ai + " architecture.")
                              .withColor(k.color & 0xffffff));
                      lines.add(
                          Component.literal(
                                  "Fabricate "
                                      + IMPLANTS.get(k).get().getDescription().getString()
                                      + " at a ripperdoc.")
                              .withStyle(net.minecraft.ChatFormatting.GRAY));
                    }
                  }));
    }
  }

  public static void register(IEventBus b) {
    ITEMS.register(b);
    DATA.register(b);
  }

  private ForbiddenContent() {}
}
