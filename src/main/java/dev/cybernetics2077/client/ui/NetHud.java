package dev.cybernetics2077.client.ui;

import dev.cybernetics2077.client.net.NetClient;
import dev.cybernetics2077.forbidden.ForbiddenKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;

/** Shared tools are drawn independently of physical inventory, health and implant HUDs. */
public final class NetHud {
  public static void render(GuiGraphics g, CompoundTag s) {
    var mc = Minecraft.getInstance();
    float scale = Math.min(g.guiWidth() / 854f, g.guiHeight() / 480f),
        w = g.guiWidth() / scale,
        h = g.guiHeight() / scale;
    int color =
        s.getBoolean("arena") ? ForbiddenKind.byIndex(s.getInt("kind")).color : ServiceStyle.CYAN;
    CyberBatch.begin();
    g.pose().pushPose();
    g.pose().scale(scale, scale, 1);
    var c = new CyberCanvas(g, 1);
    try {
      if (s.getBoolean("arena"))
        for (var label : dev.cybernetics2077.client.net.NetScene.labels) {
          float x = label.x() * w, y = label.y() * h;
          float width = c.width(label.text(), 11, false);
          c.rect(x - width / 2 - 4, y - 2, width + 8, 15, 0xb0091019);
          c.text(label.text(), x - width / 2, y, 11, label.color());
        }
      c.rect(16, 16, 360, 44, 0xdf09121c);
      c.rect(16, 16, 3, 44, color);
      c.text(
          s.getBoolean("arena")
              ? ForbiddenKind.byIndex(s.getInt("kind")).ai
                  + " // "
                  + (s.getBoolean("done") ? "ARCHITECTURE SECURED" : "LIVE CONNECTION")
              : "BLACKWALL // EXTERNAL INTERFACE",
          30,
          27,
          17,
          color);
      c.text("AVATAR INTEGRITY", w - 210, 17, 12, ServiceStyle.MUTED);
      float integrity = s.getFloat("integrity");
      c.right((int) integrity + "%", w - 17, 17, 15, integrity < 30 ? 0xffff5a79 : color);
      c.rect(w - 210, 42, 193, 3, 0xff1e2832);
      c.rect(w - 210, 42, 193 * integrity / 100, 3, integrity < 30 ? 0xffff5a79 : color);
      if (s.getBoolean("arena")) {
        String[] jobs = {"ARCHIVE RECONSTRUCTION", "COUNTERSIGNED LEDGER", "PREDICTION NETWORK"};
        c.text(jobs[Math.clamp(s.getInt("kind"), 0, 2)], 30, 71, 12, ServiceStyle.MUTED);
        for (int i = 0; i < 3; i++)
          c.rect(30 + i * 21, 92, 16, 3, i < s.getInt("progress") ? color : 0xff26313c);
        String verified = s.getString("verified");
        if (!verified.isEmpty()) {
          c.rect(w - 290, 66, 273, 57, 0xd009141c);
          c.text("VERIFIED PROCESS", w - 278, 73, 10, ServiceStyle.CYAN);
          c.body(c.fit(verified, 248, 12, false), w - 278, 93, 12, ServiceStyle.INK);
        }
        c.rect(16, h - 146, w - 32, 82, 0xd7091019);
        c.rect(16, h - 146, 2, 82, color);
        c.text(ForbiddenKind.byIndex(s.getInt("kind")).ai, 29, h - 137, 11, color);
        c.body(c.fit(s.getString("speech"), w - 60, 15, false), 29, h - 119, 15, ServiceStyle.INK);
        c.body(c.fit(s.getString("info"), w - 60, 13, false), 29, h - 88, 13, ServiceStyle.CYAN);
        int selected = Math.clamp(mc.player.getInventory().selected, 0, 2);
        String[] tools = {"INSPECT", "LINK / SEVER", "ANCHOR"};
        for (int i = 0; i < 3; i++) {
          float x = w / 2 - 196 + i * 132;
          c.rect(x, h - 50, 124, 32, i == selected ? 0xe420343f : 0xb008121b);
          c.rect(x, h - 19, 124, 1, i == selected ? color : 0xff29343c);
          c.text(
              (i + 1) + "  " + tools[i],
              x + 8,
              h - 40,
              12,
              i == selected ? color : ServiceStyle.MUTED);
        }
        long now = mc.level.getGameTime();
        String anchor =
            s.getLong("anchorUntil") > now
                ? "ANCHORED " + (s.getLong("anchorUntil") - now + 19) / 20 + "s"
                : s.getLong("anchorReady") > now
                    ? "ANCHOR " + (s.getLong("anchorReady") - now + 19) / 20 + "s"
                    : "ANCHOR READY";
        c.right(anchor, w - 18, h - 164, 11, ServiceStyle.MUTED);
        c.body("1 / 2 / 3 select · Click a node to use", 16, h - 37, 10, ServiceStyle.MUTED);
      } else {
        c.body(
            "Built-in netrunning hardware // physical inventory secured",
            20,
            75,
            13,
            ServiceStyle.MUTED);
        c.body(
            "Use the ingress terminal to authenticate. Street Cred 30 required.",
            20,
            97,
            12,
            ServiceStyle.INK);
      }
      c.body(
          NetClient.KEY.getTranslatedKeyMessage().getString() + "  UPLINK / DISCONNECT",
          20,
          h - 10,
          10,
          ServiceStyle.MUTED);
    } finally {
      CyberBatch.flush(g);
      g.pose().popPose();
    }
  }

  private NetHud() {}
}
