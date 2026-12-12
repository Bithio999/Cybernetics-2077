package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.Cybernetics2077;
import java.nio.file.*;
import java.util.List;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Review-only: all five actual registered item models at inventory size and 2x detail. */
public final class SalvageIconsClientReview {
  public static void tick(int t, Path out) throws Exception {
    var mc = Minecraft.getInstance();
    if (t == 0) {
      Files.createDirectories(out);
      org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1280, 720);
      mc.options.guiScale().set(2);
      mc.resizeDisplay();
      mc.setScreen(new Gallery());
    }
    if (t == 20)
      Screenshot.grab(
          out.toFile(), "damaged-parts-all-tiers.png", mc.getMainRenderTarget(), message -> {});
    if (t == 30) {
      Files.writeString(
          out.resolve("salvage-icons-passed.txt"),
          "PASS: all five registered Damaged Cybernetic Part models render at 16 GUI pixels and 32"
              + " GUI pixels. Texture bounds and binary alpha audited separately; screenshot"
              + " requires visual readback.\n");
      mc.setScreen(null);
      mc.stop();
    }
  }

  private static final class Gallery extends Screen {
    private final List<ItemStack> items =
        Cybernetics2077.DAMAGED_PARTS.stream().map(s -> new ItemStack(s.get())).toList();

    Gallery() {
      super(Component.literal("Damaged Cybernetic Parts"));
      if (items.size() != 5) throw new IllegalStateException("Missing salvage tier");
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
      g.fill(0, 0, width, height, 0xff0a131b);
      g.drawCenteredString(font, "DAMAGED CYBERNETIC PARTS", width / 2, 26, 0xff88e3e7);
      g.drawCenteredString(
          font,
          "All five tiers // original artwork, consistent size and alignment",
          width / 2,
          44,
          0xffa6bdc2);
      int left = (width - 440) / 2;
      g.drawString(font, "INVENTORY / 16px", left, 93, 0xffafc9cf, false);
      g.drawString(font, "DETAIL / 32px", left, 183, 0xffafc9cf, false);
      for (int i = 0; i < 5; i++) {
        int x = left + i * 88;
        g.drawCenteredString(font, "Tier " + (i + 1), x + 40, 72, 0xffe2edef);
        g.fill(x + 15, 112, x + 65, 162, 0xff17232e);
        g.renderItem(items.get(i), x + 32, 129);
        g.fill(x + 15, 202, x + 65, 252, 0xff17232e);
        g.pose().pushPose();
        g.pose().translate(x + 24, 211, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(items.get(i), 0, 0);
        g.pose().popPose();
      }
      g.drawCenteredString(
          font,
          "32 x 32 textures / matching 24 x 21 visible bounds / nearest-neighbour packing",
          width / 2,
          280,
          0xff789ca6);
    }
  }

  private SalvageIconsClientReview() {}
}
