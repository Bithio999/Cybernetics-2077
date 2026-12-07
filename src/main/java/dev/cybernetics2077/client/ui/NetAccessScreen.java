package dev.cybernetics2077.client.ui;

import dev.cybernetics2077.client.net.NetClient;
import dev.cybernetics2077.net.NetRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Concise dossier-style uplink. Actions stay stable while live counters refresh. */
public final class NetAccessScreen extends net.minecraft.client.gui.screens.Screen {
  private final String view;
  private int left, top, wide, tall;
  private CyberActionButton primary, secondary;

  public NetAccessScreen(String view) {
    super(Component.literal("Neural Uplink"));
    this.view = view;
  }

  @Override
  protected void init() {
    wide = Math.min(440, width - 24);
    tall = Math.min(262, height - 22);
    left = (width - wide) / 2;
    top = (height - tall) / 2;
    primary =
        addRenderableWidget(
            new CyberActionButton(
                left + 18,
                top + tall - 40,
                wide / 2 - 25,
                22,
                Component.literal(
                    view.equals("terminal")
                        ? "ESTABLISH LINK"
                        : view.equals("breach")
                            ? "OPEN BREACH"
                            : view.equals("archive") ? "RETURN THE ECHOES" : "DISCONNECT"),
                () -> {
                  NetClient.send(
                      view.equals("terminal")
                          ? 1
                          : view.equals("breach") ? 3 : view.equals("archive") ? 4 : 2);
                  if (!view.equals("archive")) onClose();
                }));
    secondary =
        addRenderableWidget(
            new CyberActionButton(
                left + wide / 2 + 7,
                top + tall - 40,
                wide / 2 - 25,
                22,
                Component.literal(view.equals("archive") ? "TAKE THE ARCHIVE" : "CLOSE"),
                () -> {
                  if (view.equals("archive")) {
                    NetClient.send(5);
                    onClose();
                  } else onClose();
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
    var s = NetClient.state;
    boolean dark = view.equals("breach") || view.equals("archive"),
        archive = view.equals("archive");
    int accent = dark ? 0xffe86b92 : ServiceStyle.CYAN;
    g.pose().pushPose();
    g.pose().translate(left, top, 0);
    var c = new CyberCanvas(g, 1);
    ServiceStyle.frame(c, wide, tall, accent);
    c.text(
        archive
            ? "PALINODE // A17"
            : view.equals("breach") ? "BLACKWALL // INGRESS" : "NEURAL ACCESS",
        18,
        10,
        11,
        accent);
    c.right("LINK PROTOCOL 01", wide - 18, 12, 7, ServiceStyle.MUTED);
    c.body(
        view.equals("terminal")
            ? "Leave a physical anchor. Enter the Net."
            : archive
                ? "An intelligence is waiting for your answer."
                : view.equals("breach")
                    ? "The boundary is watching your handshake."
                    : "Your physical anchor remains at the access terminal.",
        18,
        37,
        10,
        ServiceStyle.INK);
    int y = 54;
    int rowStep = Math.min(42, (tall - 110) / 3);
    String[] labels =
        view.equals("terminal")
            ? new String[] {"OPTICS + CYBERDECK", "PHYSICAL ANCHOR", "EMERGENCY EXTRACTION"}
            : view.equals("breach")
                ? new String[] {"AUTHENTICATION ECHOES", "CYBERDECK / STREET CRED", "BREACH WINDOW"}
                : archive
                    ? new String[] {"RECOVERED ECHOES", "PALINODE", "ARCHIVE REWARD"}
                    : new String[] {"LOCATION", "NEURAL EXPOSURE", "ARCHIVE"};
    String[] values =
        view.equals("terminal")
            ? new String[] {
              s.getInt("deckTier") > 0
                  ? "CYBERDECK T" + s.getInt("deckTier")
                  : "CYBERDECK REQUIRED",
              "Vulnerable while you are linked",
              NetClient.KEY.getTranslatedKeyMessage().getString() + " opens the uplink anywhere"
            }
            : view.equals("breach")
                ? new String[] {
                  Integer.bitCount(s.getInt("relays")) + " / 3  //  Required: 3",
                  "T" + s.getInt("deckTier") + " / " + s.getInt("cred") + "  //  Required: T4 / 30",
                  "6-second handshake / 30-second crossing"
                }
                : archive
                    ? new String[] {
                      Integer.bitCount(s.getInt("echoes")) + " / 3",
                      s.getBoolean("combat")
                          ? "Hostile // evade the captured aim"
                          : "Return the echoes, or challenge its claim",
                      s.getBoolean("rewarded")
                          ? "First-clear reward already recovered"
                          : "PALINODE Cipher + 6,000 eddies"
                    }
                    : new String[] {
                      s.getBoolean("beyond") ? "Beyond the Blackwall" : "Local Net",
                      (int) s.getFloat("corruption") + "%  //  100% forces extraction",
                      s.getBoolean("recovered") ? "Recovered" : "Not yet recovered"
                    };
    for (int i = 0; i < 3; i++) {
      c.rect(18, y, 2, rowStep - 4, accent);
      c.text(labels[i], 27, y + 2, 8, ServiceStyle.MUTED);
      c.body(values[i], 27, y + 15, 9, ServiceStyle.INK);
      y += rowStep;
    }
    if (tall >= 250)
      c.body(
          view.equals("terminal")
              ? "Carry your gear. Protect the body you leave behind."
              : archive
                  ? "Taking the archive starts a fight. Returning echoes releases it."
                  : "Repeated breaches increase the Blackwall's attention.",
          18,
          tall - 61,
          8,
          ServiceStyle.MUTED);
    CyberBatch.flush(g);
    g.pose().popPose();
    primary.active =
        view.equals("terminal")
            ? s.getInt("deckTier") > 0
            : view.equals("breach")
                ? s.getInt("deckTier") >= 4
                    && s.getInt("cred") >= 30
                    && NetRules.authenticated(s.getInt("relays"))
                    && s.getLong("breachEnd") <= s.getLong("time")
                : !archive
                    || !s.getBoolean("recovered") && NetRules.authenticated(s.getInt("echoes"));
    if (archive) {
      secondary.active = !s.getBoolean("recovered");
      secondary.setMessage(
          Component.literal(
              s.getBoolean("combat")
                  ? "CONTESTED"
                  : s.getBoolean("defeated") ? "RECOVER ARCHIVE" : "TAKE THE ARCHIVE"));
    }
    for (var widget : renderables) widget.render(g, mx, my, partial);
  }
}
