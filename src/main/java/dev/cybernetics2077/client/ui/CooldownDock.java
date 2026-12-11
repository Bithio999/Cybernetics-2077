package dev.cybernetics2077.client.ui;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.client.temporal.SandevistanClient;
import dev.cybernetics2077.temporal.SandevistanModel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** A stable action dock, with a separate, quieter row for automatic implants. */
public final class CooldownDock {
  private static final int READY = 0xff82d5d8, ACTIVE = 0xffffa56d, WAIT = 0xffa7adb9;
  private static final float CELL = 28, GAP = 3, ACTION_HEIGHT = 36, AUTO_HEIGHT = 25;

  private record Status(
      String icon,
      String key,
      String value,
      boolean active,
      boolean waiting,
      int charges,
      double battery) {}

  /** Bounds are in GUI pixels; the left edge of the vanilla hotbar remains clear. */
  public record Layout(float x, float y, float width, float height, int columns, int actionRows) {}

  public static Layout layout(int width, int height, int actions, int automatic) {
    float available = Math.max(CELL, width / 2f - 91 - 10);
    int columns = Math.clamp((int) ((available + GAP) / (CELL + GAP)), 1, 3);
    int actionRows = (actions + columns - 1) / columns;
    int autoRows = (automatic + columns - 1) / columns;
    int usedColumns = Math.min(columns, Math.max(actions, automatic));
    float w = usedColumns * (CELL + GAP) - GAP;
    float h =
        actionRows * ACTION_HEIGHT
            + autoRows * AUTO_HEIGHT
            + (actions > 0 && automatic > 0 ? 7 : 0);
    return new Layout(7, height - 9 - h, Math.max(0, w), h, columns, actionRows);
  }

  public static void render(GuiGraphics g, CompoundTag state, long time) {
    if (dev.cybernetics2077.client.net.NetClient.inside()) return;
    var actions = new ArrayList<Status>(3);
    var automatic = new ArrayList<Status>(2);
    if (state.getInt("berserkTier") > 0) {
      String icon =
          switch (state.getString("berserkIcon")) {
            case "moore_tech_berserk", "zetatech_berserk", "militech_berserk" ->
                state.getString("berserkIcon");
            default -> "biodyne_berserk";
          };
      actions.add(
          timed(
              icon,
              key(AugmentClient.BERSERK),
              state.getBoolean("berserk"),
              state.getLong("berserkEnd"),
              state.getLong("berserkReady"),
              time));
    }
    if (state.getInt("sandyTier") > 0) actions.add(battery(state, time));
    if (state.getInt("pumpTier") > 0) {
      int charges = Math.clamp(state.getInt("pumpCharges"), 0, 2);
      actions.add(
          new Status(
              "blood_pump",
              key(AugmentClient.PUMP),
              charges < 2 ? remaining(state.getLong("pumpNext"), time) : "",
              false,
              charges == 0,
              charges,
              -1));
    }
    if (state.getInt("camoTier") > 0)
      actions.add(
          timed(
              "optical_camo",
              key(AugmentClient.CAMO),
              state.getBoolean("camo"),
              state.getLong("camoEnd"),
              state.getLong("camoReady"),
              time));
    if (state.getInt("iceTier") > 0)
      automatic.add(timed("self_ice", "", false, 0, state.getLong("iceReady"), time));
    if (state.getInt("heartTier") > 0)
      automatic.add(timed("second_heart", "", false, 0, state.getLong("heartReady"), time));
    var forbidden = state.getCompound("forbidden");
    if (forbidden.getBoolean("installed") && forbidden.getInt("kind") != 1) {
      boolean pal = forbidden.getInt("kind") == 0;
      long end = forbidden.getLong(pal ? "palEnd" : "preyEnd");
      long ready = forbidden.getLong(pal ? "palReady" : "preyReady");
      boolean backlash = pal && end <= time && forbidden.getLong("palBacklash") > time;
      automatic.add(
          new Status(
              pal ? "temporal_echo_regulator" : "predatory_motor_lattice",
              "",
              backlash
                  ? "FAULT"
                  : end > time
                      ? pal ? remaining(end, time) : "+" + forbidden.getInt("preyHits") * 10 + "%"
                      : remaining(ready, time),
              end > time || backlash,
              ready > time,
              0,
              -1));
    }
    if (forbidden.getFloat("debt") > .01)
      automatic.add(
          new Status(
              "distributed_pain_matrix",
              "",
              String.format(java.util.Locale.ROOT, "%.1f", forbidden.getFloat("debt")),
              true,
              false,
              0,
              -1));
    if ((!forbidden.getBoolean("installed") || forbidden.getInt("kind") != 0)
        && forbidden.getLong("palEnd") <= time
        && forbidden.getLong("palBacklash") > time)
      automatic.add(new Status("temporal_echo_regulator", "", "FAULT", true, false, 0, -1));
    if (actions.isEmpty() && automatic.isEmpty()) return;
    var layout = layout(g.guiWidth(), g.guiHeight(), actions.size(), automatic.size());
    CyberBatch.begin();
    try {
      var c = new CyberCanvas(g, 1);
      // Automatic effects sit above the action keys, without individual plaques or keycaps.
      int autoRows = (automatic.size() + layout.columns - 1) / layout.columns;
      float actionY =
          layout.y + autoRows * AUTO_HEIGHT + (!automatic.isEmpty() && !actions.isEmpty() ? 7 : 0);
      if (!actions.isEmpty()) {
        float h = layout.actionRows * ACTION_HEIGHT;
        float width = Math.min(actions.size(), layout.columns) * (CELL + GAP) - GAP;
        c.polygon(Geometry.panel(layout.x - 3, actionY - 3, width + 6, h + 5, 4), 0x70071119);
        c.line(layout.x, actionY + h + 1, layout.x + width, actionY + h + 1, .65f, 0x38668d9c);
      }
      drawGroup(c, automatic, layout, layout.y, true);
      drawGroup(c, actions, layout, actionY, false);
    } finally {
      CyberBatch.flush(g);
    }
  }

  private static void drawGroup(
      CyberCanvas c, List<Status> list, Layout layout, float y, boolean automatic) {
    for (int i = 0; i < list.size(); i++) {
      var status = list.get(i);
      float x = layout.x + i % layout.columns * (CELL + GAP);
      float top = y + i / layout.columns * (automatic ? AUTO_HEIGHT : ACTION_HEIGHT);
      int color = status.active ? ACTIVE : status.waiting ? WAIT : READY;
      float size = automatic ? 16 : 22;
      float iconY = top + (automatic ? 0 : 1);
      if (status.active) {
        c.polygon(Geometry.panel(x + 1, top - 1, CELL - 2, 25, 3), 0x26ff925f);
        c.glowLine(x + 7, top + 24, x + CELL - 7, top + 24, 1, ACTIVE);
      }
      c.image(
          texture(status.icon),
          x + (CELL - size) / 2,
          iconY,
          size,
          size,
          status.waiting ? 0x939da7b4 : automatic ? 0xbce1edf1 : 0xffe9f4f5);
      if (!status.key.isEmpty()) {
        String key = c.fit(status.key, CELL - 5, 7, true);
        float w = c.width(key, 7, true) + 4;
        c.rect(x - 1, top - 3, w, 9, 0xef0b1720);
        c.text(key, x + 1, top - 2, 7, color);
      }
      if (status.charges >= 0)
        for (int p = 0; p < 2; p++)
          c.rect(x + CELL - 2, top + 11 + p * 6, 2, 4, p < status.charges ? READY : 0x55556470);
      if (status.battery >= 0) {
        c.rect(x + 4, top + 23, CELL - 8, 1, 0x50566470);
        c.rect(x + 4, top + 23, (float) ((CELL - 8) * status.battery), 1, color);
      }
      if (!status.value.isEmpty()) {
        float font = automatic ? 7 : 8;
        String value = c.fit(status.value, CELL, font, false);
        c.body(
            value,
            x + (CELL - c.width(value, font, false)) / 2,
            top + (automatic ? 17 : 27),
            font,
            color);
      } else if (!status.active && status.charges < 0) {
        // One quiet ready mark replaces a repeated word in every tile.
        c.rect(x + CELL / 2 - 1, top + (automatic ? 20 : 30), 2, 2, 0x9882d5d8);
      }
    }
  }

  private static Status timed(String icon, String key, boolean on, long end, long ready, long now) {
    boolean active = on && end > now;
    return new Status(
        icon, key, remaining(active ? end : ready, now), active, !active && ready > now, -1, -1);
  }

  private static Status battery(CompoundTag s, long time) {
    int tier = Math.clamp(s.getInt("sandyProfile"), 2, 5);
    var model =
        SandevistanModel.values()[
            Math.clamp(s.getInt("sandyModel"), 0, SandevistanModel.values().length - 1)];
    boolean active = s.getLong("sandyEnd") > time;
    double period =
        s.contains("sandyRechargeTicks")
            ? s.getDouble("sandyRechargeTicks")
            : 20 * model.recharge(tier);
    double charge =
        Math.clamp(
            active
                ? (s.getLong("sandyEnd") - time) / (20. * model.duration(tier))
                : s.getDouble("sandyCharge")
                    + Math.max(0, time - s.getLong("sandyClock")) / Math.max(1, period),
            0,
            1);
    String icon =
        switch (model) {
          case APOGEE -> "militech_apogee_sandevistan";
          case DAVID, CREATIVE -> "davids_sandevistan";
          case ZETATECH -> "zetatech_sandevistan";
          case QIANT -> "qiant_warp_dancer";
          case FALCON -> "militech_falcon_sandevistan";
          default -> "dynalar_sandevistan";
        };
    return new Status(
        icon,
        key(SandevistanClient.KEY),
        active ? remaining(s.getLong("sandyEnd"), time) : Math.round(charge * 100) + "%",
        active,
        !active
            && (charge < model.minimumCharge(Math.max(2, s.getInt("sandyTier")))
                || s.getLong("sandyRearm") > time),
        -1,
        charge);
  }

  private static String key(KeyMapping mapping) {
    return mapping.isUnbound() ? "" : mapping.getTranslatedKeyMessage().getString();
  }

  private static String remaining(long end, long now) {
    long seconds = Math.max(0, (end - now + 19) / 20);
    return seconds == 0
        ? ""
        : seconds >= 60
            ? seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60
            : seconds + "s";
  }

  private static ResourceLocation texture(String icon) {
    return Cybernetics2077.id("textures/item/" + icon + ".png");
  }

  private CooldownDock() {}
}
