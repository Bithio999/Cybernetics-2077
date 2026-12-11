package dev.cybernetics2077.client.ui;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.forbidden.ForbiddenImplant;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

/** Native tooltip contents on an opaque dark card. Glitches never displace the readable text. */
@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class ForbiddenTooltip {
  @SubscribeEvent
  public static void wrap(RenderTooltipEvent.GatherComponents e) {
    if (e.getItemStack().getItem() instanceof ForbiddenImplant)
      e.setMaxWidth(Math.max(100, Math.min(264, e.getScreenWidth() - 24)));
  }

  @SubscribeEvent
  public static void render(RenderTooltipEvent.Pre e) {
    if (!(e.getItemStack().getItem() instanceof ForbiddenImplant implant)
        || e.getComponents().isEmpty()) return;
    e.setCanceled(true);
    var g = e.getGraphics();
    var font = e.getFont();
    var parts = e.getComponents();
    int w = 0, h = parts.size() == 1 ? -2 : 0;
    for (var p : parts) {
      w = Math.max(w, p.getWidth(font));
      h += p.getHeight();
    }
    var at =
        e.getTooltipPositioner()
            .positionTooltip(e.getScreenWidth(), e.getScreenHeight(), e.getX(), e.getY(), w, h);
    int x = at.x(), y = at.y(), color = implant.kind.color;
    long clock = System.nanoTime() / 1_000_000L;
    int phase = (int) (clock % 2800);
    g.pose().pushPose();
    g.pose().translate(0, 0, 450);
    try {
      g.fill(x - 5, y - 5, x + w + 5, y + h + 5, 0xfa07090f);
      g.fill(x - 5, y - 5, x + w + 5, y - 4, 0xff59313e);
      g.fill(x - 5, y + h + 4, x + w + 5, y + h + 5, 0xff352333);
      g.fill(x - 5, y - 4, x - 4, y + h + 4, color);
      g.fill(x + w + 4, y - 4, x + w + 5, y + h + 4, 0xff59313e);
      // Low-alpha scanlines and infrequent short edge tears remain behind text and inside the card.
      for (int row = y + 2; row < y + h; row += 5)
        g.fill(x - 3, row, x + w + 3, row + 1, 0x0b9e6e85);
      int scan = (int) ((clock / 35) % Math.max(1, h));
      g.fill(x - 3, y + scan, x + w + 3, y + scan + 1, 0x1072dce8);
      if (phase < 110 || phase > 1580 && phase < 1640) {
        int row = y + (int) ((clock / 17) % Math.max(1, h));
        g.fill(x - 4, row, x + Math.min(22, w), row + 1, color);
        g.fill(x + Math.max(0, w - 33), row + 3, x + w + 4, row + 4, 0xaaff425e);
      }
      int textY = y;
      for (int i = 0; i < parts.size(); i++) {
        var p = parts.get(i);
        p.renderText(font, x, textY, g.pose().last().pose(), g.bufferSource());
        textY += p.getHeight() + (i == 0 ? 2 : 0);
      }
      g.flush();
      textY = y;
      for (int i = 0; i < parts.size(); i++) {
        var p = parts.get(i);
        p.renderImage(font, x, textY, g);
        textY += p.getHeight() + (i == 0 ? 2 : 0);
      }
    } finally {
      g.pose().popPose();
    }
  }

  private ForbiddenTooltip() {}
}
