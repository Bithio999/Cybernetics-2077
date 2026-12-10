package dev.cybernetics2077.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.*;

/** Defaults are identical with or without optional gun mods; players may remap conflicts. */
public final class CyberKeys {
  public static KeyMapping create(String id, int key) {
    return new KeyMapping(
        "key.cybernetics2077." + id,
        KeyConflictContext.IN_GAME,
        KeyModifier.NONE,
        InputConstants.Type.KEYSYM,
        key,
        "key.categories.cybernetics2077");
  }

  private CyberKeys() {}
}
