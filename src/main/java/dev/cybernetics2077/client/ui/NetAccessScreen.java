package dev.cybernetics2077.client.ui;

import dev.cybernetics2077.client.net.NetClient;
import dev.cybernetics2077.forbidden.ForbiddenKind;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** External hardware and known signals; physical equipment never gates an avatar's tools. */
public final class NetAccessScreen extends net.minecraft.client.gui.screens.Screen {
  private final String view;
  private int left, top, wide, tall;
  private CyberActionButton connect, signal;

  public NetAccessScreen(String view) {
    super(Component.literal("Neural Uplink"));
    this.view = view;
  }

  @Override
  protected void init() {
    wide = Math.min(440, width - 24);
    tall = Math.min(248, height - 22);
    left = (width - wide) / 2;
    top = (height - tall) / 2;
    connect =
        addRenderableWidget(
            new CyberActionButton(
                left + 18,
                top + tall - 38,
                wide / 2 - 25,
                22,
                Component.literal(
                    view.equals("terminal")
                        ? "CONNECT"
                        : view.equals("breach") ? "AUTHENTICATE" : "DISCONNECT"),
                () -> {
                  NetClient.send(view.equals("terminal") ? 1 : view.equals("breach") ? 3 : 2);
                  onClose();
                }));
    addRenderableWidget(
        new CyberActionButton(
            left + wide / 2 + 7,
            top + tall - 38,
            wide / 2 - 25,
            22,
            Component.literal("CLOSE"),
            this::onClose));
    if (view.equals("terminal"))
      signal =
          addRenderableWidget(
              new CyberActionButton(
                  left + 18,
                  top + tall - 70,
                  wide - 36,
                  20,
                  Component.literal("SIGNAL"),
                  () -> {
                    int current = NetClient.state.getInt("selectedSignal"),
                        known = NetClient.state.getInt("discoveredSignals");
                    for (int i = 1; i <= 4; i++) {
                      int next = (current + i) % 4;
                      if (next == 0 || (known & (1 << (next - 1))) != 0) {
                        NetClient.send(30 + next);
                        break;
                      }
                    }
                  }));
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void render(GuiGraphics g, int mx, int my, float partial) {
    renderBackground(g, mx, my, partial);
    CyberBatch.begin();
    g.pose().pushPose();
    g.pose().translate(left, top, 0);
    var c = new CyberCanvas(g, 1);
    var s = NetClient.state;
    boolean terminal = view.equals("terminal"), breach = view.equals("breach");
    int color = breach ? 0xffed78a3 : ServiceStyle.CYAN;
    try {
      ServiceStyle.frame(c, wide, tall, color);
      c.text(
          terminal ? "NETRUNNING CHAIR" : breach ? "BLACKWALL // INGRESS" : "NEURAL UPLINK",
          18,
          10,
          12,
          color);
      String[] labels =
          terminal
              ? new String[] {"EXTERNAL INTERFACE", "PHYSICAL BODY", "AVATAR"}
              : breach
                  ? new String[] {"HARDWARE", "AUTHORIZATION", "CROSSING WINDOW"}
                  : new String[] {"CONNECTION", "AVATAR INTEGRITY", "RECOVERED ARCHITECTURE"};
      String[] values =
          terminal
              ? new String[] {
                s.getBoolean("chair")
                    ? "Built-in netrunning hardware online"
                    : "Craft this terminal into a Netrunning Chair",
                s.getBoolean("heldItems")
                    ? "Free inventory space to collect secured items"
                    : "Inventory secured; protect your body",
                "Virtual scanner/deck. Physical implants offline."
              }
              : breach
                  ? new String[] {
                    "Chair interface / no personal cyberdeck needed",
                    "Street Cred " + s.getInt("cred") + " / 50 required",
                    "6-second handshake / 30 seconds to touch"
                  }
                  : new String[] {
                    s.getBoolean("arena")
                        ? ForbiddenKind.byIndex(s.getInt("kind")).ai
                        : "Local Net",
                    (int) s.getFloat("integrity") + "%",
                    s.getInt("pendingComponents") != 0
                        ? "Secured // delivered when you return"
                        : "No component secured"
                  };
      int step = Math.min(35, (tall - 112) / 3);
      for (int i = 0; i < 3; i++) {
        int y = 39 + i * step;
        c.text(labels[i], 18, y, 8, ServiceStyle.MUTED);
        c.body(c.fit(values[i], wide - 36, 10, false), 18, y + 13, 10, ServiceStyle.INK);
      }
      if (signal != null) {
        int selected = s.getInt("selectedSignal");
        signal.setMessage(
            Component.literal(
                "SIGNAL: "
                    + (selected == 0 ? "UNCHARTED" : ForbiddenKind.byIndex(selected - 1).ai)));
        signal.setTooltip(
            net.minecraft.client.gui.components.Tooltip.create(
                Component.literal("Cycle through uncharted and previously discovered signals.")));
      }
      connect.active =
          terminal
              ? s.getBoolean("chair") && !s.getBoolean("heldItems")
              : !breach || s.getInt("cred") >= 50 && s.getLong("breachEnd") <= s.getLong("time");
    } finally {
      CyberBatch.flush(g);
      g.pose().popPose();
    }
    for (var widget : renderables) widget.render(g, mx, my, partial);
  }
}
