package dev.cybernetics2077.client.ui;

import dev.cybernetics2077.client.net.NetClient;
import dev.cybernetics2077.forbidden.ForbiddenKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;

/** Quiet exploration HUD. The held scanner owns process data, RAM and quickhack controls. */
public final class NetHud {
  private static String lastSpeech = "";
  private static long spokenAt, informedAt;
  private static String lastInfo = "";
  private static long barSession, barClock;
  private static int barKind = -1, barOrigin;
  private static double completed;

  public static void render(GuiGraphics g, CompoundTag s) {
    var mc = Minecraft.getInstance();
    float opacity = (float) ScannerClient.hudMotion().nativeStatus();
    if (opacity < .001) return;
    float scale = Math.min(g.guiWidth() / 854f, g.guiHeight() / 480f),
        w = g.guiWidth() / scale,
        h = g.guiHeight() / scale;
    CyberBatch.begin();
    g.pose().pushPose();
    g.pose().scale(scale, scale, 1);
    var c = new CyberCanvas(g, opacity);
    long now = mc.level.getGameTime();
    boolean arena = s.getBoolean("arena");
    try {
      int red = 0xfffa515b, cyan = 0xff6cdeeb, yellow = 0xffe5c16d;
      c.line(21, 24, 27, 24, 2, red);
      c.tracked("NEURAL LINK", 34, 17, 10, red, .7f);
      float integrity = Math.clamp(s.getFloat("integrity"), 0, 100);
      c.rect(22, 36, 112, 2, 0x503f6373);
      c.rect(22, 36, 112 * integrity / 100, 2, red);
      c.text((int) integrity + "", 141, 31, 10, red);
      if (arena) encounterBar(c, s, w);
      else {
        String title = "THE BLACKWALL", hint = "Authenticate at the ingress · Street Cred 50";
        c.text(title, (w - c.width(title, 12, true)) / 2, 17, 12, red);
        c.body(hint, (w - c.width(hint, 10, false)) / 2, 39, 10, 0xffa6bfc1);
      }
      if (arena && !s.getBoolean("done")) {
        int kind = s.getInt("kind");
        String guide;
        if (kind == 0) {
          int phase =
              dev.cybernetics2077.net.NetPressure.wavePhase(
                  dev.cybernetics2077.net.NetTrials.waveClock(s, now), s.getInt("progress"));
          guide =
              now < s.getLong("demoUntil")
                  ? "WATCH THE LIGHTS · " + s.getInt("sequenceLength") + " MEMORIES"
                  : (now < s.getLong("anchorUntil")
                          ? "WAVE HELD"
                          : phase < 60
                              ? "WAVE IN " + (3 - phase / 20) + "s"
                              : phase < 160 ? "CORRUPTION WAVE · USE COVER" : "REPEAT THE LIGHTS")
                      + " · LINK "
                      + s.getInt("route")
                      + " / "
                      + s.getInt("sequenceLength")
                      + " · REPLAY TERMINAL TO WATCH AGAIN";
        } else if (kind == 1)
          guide =
              s.getBoolean("carrying")
                  ? "DELIVER "
                      + dev.cybernetics2077.net.NetTrials.symbol(s.getInt("packetSymbol"))
                      + " · INTEGRITY DRAIN "
                      + dev.cybernetics2077.net.NetPressure.drainRate(s.getInt("progress"))
                      + "/s · ANCHOR OPENS A GATE"
                  : "LINK INTAKE TO COLLECT "
                      + dev.cybernetics2077.net.NetTrials.symbol(s.getInt("packetSymbol"))
                      + " · MATCH ITS SYMBOL AT THE DESTINATION";
        else
          guide =
              s.getInt("disabled") == 7
                  ? "REACH THE UPPER CACHE → LINK UNSEEN TO EXTRACT"
                  : "PHASE SHIFT BETWEEN DECKS → LINK SEALS UNSEEN";
        if (kind == 2 && s.getInt("alarm") > 0)
          guide = "TRACE " + s.getInt("alarm") + "% · " + guide;
        guide = c.fit(guide, w * .8f, 11, false);
        float tw = c.width(guide, 11, false);
        c.body(guide, (w - tw) / 2, h - 105, 11, yellow);
        String info = s.getString("info");
        if (!info.equals(lastInfo)) {
          lastInfo = info;
          informedAt = now;
        }
        if (now - informedAt < 140) {
          String line = c.fit(info, w * .78f, 10, false);
          c.body(line, (w - c.width(line, 10, false)) / 2, h - 88, 10, 0xffb6d5d5);
        }
      }
      String speech = s.getString("speech");
      if (!speech.equals(lastSpeech)) {
        lastSpeech = speech;
        spokenAt = now;
      }
      if (arena && !speech.isEmpty() && now - spokenAt < 200) {
        String name = ForbiddenKind.byIndex(s.getInt("kind")).ai;
        c.text(name, w * .2f, h - 70, 10, cyan);
        String line = c.fit(speech, w * .6f, 13, false);
        float tw = c.width(line, 13, false);
        c.rect(w * .2f - 5, h - 55, tw + 10, 20, 0x88071119);
        c.body(line, w * .2f, h - 52, 13, 0xffdcf1ed);
      }
      c.text(
          ScannerClient.KEY.getTranslatedKeyMessage().getString() + "  SCANNER",
          22,
          h - 26,
          10,
          cyan);
      c.text(
          NetClient.KEY.getTranslatedKeyMessage().getString() + "  UPLINK",
          22,
          h - 12,
          9,
          0xff799ba4);
    } finally {
      CyberBatch.flush(g);
      g.pose().popPose();
    }
  }

  /** Three notches represent remaining objectives, rather than physical AI health. */
  private static void encounterBar(CyberCanvas c, CompoundTag s, float w) {
    int kind = Math.clamp(s.getInt("kind"), 0, 2);
    int target = s.getBoolean("done") ? 3 : Math.clamp(s.getInt("progress"), 0, 3);
    long session = s.getLong("connected") ^ s.getLong("encounterStart"), clock = System.nanoTime();
    if (barSession != session
        || barKind != kind
        || barOrigin != s.getInt("arenaX")
        || barClock == 0) {
      barSession = session;
      barKind = kind;
      barOrigin = s.getInt("arenaX");
      completed = target;
    } else {
      double dt = Math.clamp((clock - barClock) / 1_000_000_000.0, 0, .1);
      completed += (target - completed) * (1 - Math.exp(-dt * 11));
      if (Math.abs(completed - target) < .002) completed = target;
    }
    barClock = clock;
    float width = 246, x = (w - width) / 2, y = 34, remaining = (float) (3 - completed) / 3;
    int color = ForbiddenKind.byIndex(kind).color;
    String name = ForbiddenKind.byIndex(kind).ai;
    c.tracked(
        name, (w - c.width(name, 13, false) - .7f * (name.length() - 1)) / 2, 14, 13, color, .7f);
    c.rect(x - 2, y - 2, width + 4, 13, 0xb0090b14);
    c.rect(x, y, width, 9, 0xff30202c);
    c.rect(x, y, width * remaining, 9, color);
    c.rect(x, y, width * remaining, 2, 0x70efffff);
    c.line(x - 2, y - 2, x + width + 2, y - 2, .7f, color);
    c.line(x - 2, y + 11, x + width + 2, y + 11, .7f, color);
    for (int i = 1; i < 3; i++) {
      float notch = x + width * i / 3;
      c.rect(notch - 1.5f, y - 1, 3, 11, 0xff090b14);
      c.line(notch + 1.5f, y, notch + 1.5f, y + 9, .5f, 0x9069818a);
    }
    String label =
        s.getBoolean("done")
            ? "ARCHITECTURE SECURED"
            : kind == 2 && target == 3
                ? "SEALS RELEASED · EXTRACT THE UPPER CACHE"
                : new String[] {
                      "RESTORE THE ARCHIVE", "DELIVER THE THREE PACKETS", "RELEASE THE THREE SEALS"
                    }
                    [kind];
    c.body(
        label,
        (w - c.width(label, 9, false)) / 2,
        51,
        9,
        s.getBoolean("done") || target == 3 ? 0xff80e6dc : 0xffa6bfc1);
  }

  public static void prompt(GuiGraphics g, String text, float progress) {
    float scale = Math.min(g.guiWidth() / 854f, g.guiHeight() / 480f),
        w = g.guiWidth() / scale,
        h = g.guiHeight() / scale;
    CyberBatch.begin();
    g.pose().pushPose();
    g.pose().scale(scale, scale, 1);
    var c = new CyberCanvas(g, 1);
    try {
      float tw = c.width(text, 12, false);
      c.glowText(text, w / 2 - tw / 2, h * .63f, 12, 0xfff86a82);
      if (progress >= 0) {
        c.rect(w / 2 - 104, h * .63f + 21, 208, 2, 0x603f2937);
        c.rect(w / 2 - 104, h * .63f + 21, 208 * Math.clamp(progress, 0, 1), 2, 0xfff86a82);
      }
    } finally {
      CyberBatch.flush(g);
      g.pose().popPose();
    }
  }

  private NetHud() {}
}
