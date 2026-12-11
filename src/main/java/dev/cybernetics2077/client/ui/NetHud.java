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
      String title =
          arena
              ? (s.getBoolean("done")
                  ? "ARCHITECTURE SECURED"
                  : s.getInt("kind") == 2 && s.getInt("disabled") == 7
                      ? "EXTRACT THE UPPER CACHE"
                      : new String[] {
                            "RESTORE THE ARCHIVE", "VERIFY THE CONTRACTS", "INFILTRATE THE NETWORK"
                          }
                          [Math.clamp(s.getInt("kind"), 0, 2)])
              : "THE BLACKWALL";
      float x = w - 254;
      c.line(x - 9, 22, x - 9, 50, 1, yellow);
      c.text(title, x, 20, 12, yellow);
      c.body(
          arena
              ? (s.getBoolean("done")
                  ? "Return to your physical body"
                  : (s.getInt("kind") == 2 ? "SEALS " : "")
                      + s.getInt("progress")
                      + " / 3   ·   Hold "
                      + ScannerClient.KEY.getTranslatedKeyMessage().getString()
                      + " to scan")
              : "Authenticate at the ingress · Street Cred 50",
          x,
          40,
          10,
          0xffa6bfc1);
      if (arena && !s.getBoolean("done")) {
        int kind = s.getInt("kind");
        String guide =
            kind == 0
                ? (now < s.getLong("demoUntil")
                    ? "WATCH THE REPLAY · " + s.getInt("sequenceLength") + " MEMORIES"
                    : s.getLong("anchorUntil") > now
                        ? "LINK THE REPLAY ORDER · "
                            + s.getInt("route")
                            + " / "
                            + s.getInt("sequenceLength")
                        : "INSPECT THE FIRST MEMORY → ANCHOR ITS SOURCE")
                : kind == 1
                    ? (s.getLong("anchorUntil") > now
                        ? (s.getInt("sourceNode") == 0
                            ? "LINK A VERIFIED CONTRACT"
                            : "TERMS FROZEN → LINK INTAKE")
                        : "INSPECT LEDGER + OFFERS · COMPARE RECIPIENT, SEAL AND FEE")
                    : s.getInt("disabled") == 7
                        ? "REACH THE UPPER CACHE → LINK UNSEEN TO EXTRACT"
                        : "PHASE SHIFT BETWEEN DECKS → LINK SEALS UNSEEN";
        float tw = c.width(guide, 11, false);
        c.body(guide, (w - tw) / 2, h - 105, 11, yellow);
        if (kind == 2) {
          c.rect(w - 254, 63, 180, 3, 0x503f2937);
          c.rect(w - 254, 63, s.getInt("alarm") * 1.8f, 3, red);
          c.text(
              "TRACE "
                  + s.getInt("alarm")
                  + "% · "
                  + (s.getLong("snakeAlertUntil") > now
                      ? "VORAX SEARCHING NEAR LAST SIGHTING"
                      : "COVER BREAKS SIGHT"),
              w - 254,
              72,
              9,
              cyan);
        }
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
