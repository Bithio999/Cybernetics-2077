package dev.cybernetics2077.client.ui;

import static dev.cybernetics2077.client.ui.Geometry.*;

import dev.cybernetics2077.Cybernetics2077;
import dev.cybernetics2077.scanner.ScannerNetwork;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Optical data and server-authorized cyberdeck uploads share the held scanner overlay. */
@EventBusSubscriber(modid = Cybernetics2077.ID, value = Dist.CLIENT)
public final class ScannerClient {
  public static final KeyMapping KEY =
      dev.cybernetics2077.client.ui.CyberKeys.create("scan", GLFW.GLFW_KEY_V);
  private static final int RED = 0xffff3742, CYAN = 0xff65e5f5, MUTED = 0xff7badae;
  private static boolean installed, down, prepared;
  private static int scanRange = 32;
  private static Object level;
  private static ScannerMotion motion = new ScannerMotion();
  private static ScannerMotion.Frame frame = new ScannerMotion.Frame(0, 0, false);
  private static CompoundTag target = new CompoundTag();
  private static CompoundTag contract = new CompoundTag();
  private static long received;
  private static int focus = -1, focusTicks;
  private static long lastHack;
  private static int selectedProgram;
  private static final org.joml.Matrix4f worldView = new org.joml.Matrix4f(),
      worldProjection = new org.joml.Matrix4f();
  private static net.minecraft.world.phys.Vec3 worldCamera = net.minecraft.world.phys.Vec3.ZERO;
  private static boolean matrices;

  @SubscribeEvent
  public static void capture(RenderLevelStageEvent e) {
    if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
      worldView.set(e.getModelViewMatrix());
      worldProjection.set(e.getProjectionMatrix());
      worldCamera = e.getCamera().getPosition();
      matrices = true;
    }
  }

  private static boolean net() {
    return dev.cybernetics2077.client.net.NetClient.inside();
  }

  private static CompoundTag equipment() {
    return net()
        ? dev.cybernetics2077.client.net.NetClient.state.getCompound("deck")
        : dev.cybernetics2077.client.mantis.CyberwareClient.own();
  }

  private static net.minecraft.resources.ResourceLocation texture(CompoundTag q) {
    return Cybernetics2077.id(
        q.contains("texture")
            ? q.getString("texture")
            : "textures/item/" + q.getString("icon") + ".png");
  }

  private static net.minecraft.nbt.ListTag displayedPrograms() {
    var programs = equipment().getList("programs", 10).copy();
    var mc = Minecraft.getInstance();
    long now = mc.level == null ? 0 : mc.level.getGameTime();
    for (var n : programs) {
      var q = (CompoundTag) n;
      if (q.getLong("readyAt") > now)
        q.putString(
            "blocked", "COOLDOWN " + (int) Math.ceil((q.getLong("readyAt") - now) / 20.) + "s");
      if (target.getInt("id") == focus)
        for (var status : target.getList("ultimatePrograms", 10)) {
          var v = (CompoundTag) status;
          if (v.getInt("kind") == q.getInt("kind")) {
            q.putInt("cost", v.getInt("cost"));
            if (!v.getString("blocked").isEmpty() && !v.getString("blocked").equals("COOLDOWN"))
              q.putString("blocked", v.getString("blocked"));
          }
        }
    }
    return programs;
  }

  public static void quickhack() {
    var own = equipment();
    var programs = displayedPrograms();
    if (programs.isEmpty()) return;
    selectedProgram = Math.clamp(selectedProgram, 0, programs.size() - 1);
    var program = programs.getCompound(selectedProgram);
    long now = System.nanoTime();
    if (active()
        && frame.data() > .95
        && (net() ? focus <= -100 : focus >= 0)
        && own.getFloat("ram") >= program.getInt("cost")
        && program.getString("blocked").isEmpty()
        && now - lastHack > 180_000_000L) {
      lastHack = now;
      if (net()) dev.cybernetics2077.client.net.NetClient.send(40 + program.getInt("kind"));
      else
        PacketDistributor.sendToServer(
            new dev.cybernetics2077.combat.CyberwareNetwork.Hack(focus, program.getInt("kind")));
    }
  }

  @EventBusSubscriber(
      modid = Cybernetics2077.ID,
      value = Dist.CLIENT,
      bus = EventBusSubscriber.Bus.MOD)
  public static final class Setup {
    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
      e.register(KEY);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
      e.enqueueWork(() -> ScannerNetwork.receiver = ScannerClient::receive);
    }
  }

  public static void receive(CompoundTag data) {
    installed = data.getBoolean("installed");
    contract = data.getCompound("contract").copy();
    scanRange = Math.clamp(data.getInt("range"), 0, 64);
    if (data.contains("id")) {
      target = data;
      received = System.nanoTime();
    } else target = new CompoundTag();
  }

  public static boolean available() {
    if (net()) {
      var p = Minecraft.getInstance().player;
      return p != null && !dev.cybernetics2077.client.net.NetClient.locked(p);
    }
    return installed || contract.getInt("stage") == 1;
  }

  public static boolean active() {
    var m = Minecraft.getInstance();
    return down && available() && m.player != null && m.screen == null && !m.options.hideGui;
  }

  public static ScannerMotion.Frame hudMotion() {
    var m = Minecraft.getInstance();
    return m.player != null && m.level != null && m.screen == null && !m.options.hideGui
        ? frame
        : new ScannerMotion.Frame(0, 0, false);
  }

  public static int focusedEntity() {
    return focus;
  }

  public static boolean outlined(Entity e) {
    return active() && frame.data() >= .98 && e.getId() == focus
        || dev.cybernetics2077.client.ui.AugmentClient.highlighted(e);
  }

  private static void held() {
    var m = Minecraft.getInstance();
    boolean value =
        available()
            && KEY.isDown()
            && m.player != null
            && m.player.isAlive()
            && m.screen == null
            && !m.options.hideGui;
    if (down != value) {
      down = value;
      if (m.player != null && !net())
        dev.cybernetics2077.client.ui.AugmentClient.action(down ? 10 : 11);
      motion.setHeld(value, System.nanoTime());
      if (!down) {
        while (m.options.keyAttack.consumeClick()) {}
        while (m.options.keyUse.consumeClick()) {}
      }
    }
  }

  @SubscribeEvent
  public static void tick(ClientTickEvent.Post e) {
    var m = Minecraft.getInstance();
    if (level != m.level) {
      // A login payload can arrive just before the first level tick; do not discard that payload.
      if (m.level == null) {
        installed = false;
        contract = new CompoundTag();
      }
      target = new CompoundTag();
      level = m.level;
      focus = -1;
      down = false;
      motion = new ScannerMotion();
      prepared = false;
      matrices = false;
    }
    held();
    if (!active() || m.level == null) return;
    if (net()) {
      netTarget();
      if (focus <= -100 && m.player.tickCount % 8 == 0)
        dev.cybernetics2077.client.net.NetClient.send(44);
      return;
    }
    if (m.player.tickCount % 8 == 0) dev.cybernetics2077.client.ui.AugmentClient.action(10);
    if (!installed) {
      focus = -1;
      target = new CompoundTag();
      return;
    }
    var eye = m.player.getEyePosition();
    var end = eye.add(m.player.getLookAngle().scale(scanRange));
    LivingEntity hit = null;
    double nearest = Double.MAX_VALUE;
    for (var entity :
        m.level.getEntitiesOfClass(
            LivingEntity.class,
            m.player.getBoundingBox().inflate(scanRange),
            t -> t != m.player && t.isAlive() && !t.isSpectator() && !t.isInvisibleTo(m.player))) {
      var clip = entity.getBoundingBox().inflate(.24).clip(eye, end);
      if (clip.isPresent()
          && m.player.hasLineOfSight(entity)
          && eye.distanceToSqr(clip.get()) < nearest) {
        nearest = eye.distanceToSqr(clip.get());
        hit = entity;
      }
    }
    if (hit != null) {
      focus = hit.getId();
      focusTicks = 4;
    } else if (--focusTicks <= 0) {
      focus = -1;
      target = new CompoundTag();
    }
    if (m.player.tickCount % 4 == 0 && focus >= 0)
      PacketDistributor.sendToServer(new ScannerNetwork.Request(focus));
  }

  @SubscribeEvent
  public static void scroll(net.neoforged.neoforge.client.event.InputEvent.MouseScrollingEvent e) {
    if (active()) {
      var programs = equipment().getList("programs", 10);
      if (!programs.isEmpty())
        selectedProgram =
            Math.floorMod(selectedProgram + (e.getScrollDeltaY() < 0 ? 1 : -1), programs.size());
      e.setCanceled(true);
    }
  }

  @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
  public static void beforeHud(RenderGuiEvent.Pre e) {
    held();
    long now = System.nanoTime();
    motion.renderFrame(now);
    frame = motion.sample(now);
  }

  @SubscribeEvent
  public static void render(RenderGuiEvent.Post e) {
    var m = Minecraft.getInstance();
    if (m.player == null || m.level == null || m.screen != null || m.options.hideGui) return;
    var g = e.getGuiGraphics();
    CyberBatch.begin();
    try {
      if (available() && !prepared) {
        prepared = true;
        m.levelRenderer.requestOutlineEffect();
        g.pose().pushPose();
        g.pose().translate(-8192, -8192, 0);
        scanner(new CyberCanvas(g, 1), new ScannerMotion.Frame(1000, 1, true));
        g.pose().popPose();
      }
      if (frame.lens() <= 0) return;
      float w = g.guiWidth(), h = g.guiHeight();
      var full = new CyberCanvas(g, (float) frame.lens());
      full.rect(0, 0, w, h, 0x24134732);
      full.gradient(0, 0, w * .28f, h, 0xa636100e, 0x0036100e, 0x0036100e, 0xa636100e);
      full.gradient(w * .72f, 0, w * .28f, h, 0x0036100e, 0xa636100e, 0xa636100e, 0x0036100e);
      full.gradient(0, 0, w, h * .22f, 0x93200e0c, 0x93200e0c, 0x00200e0c, 0x00200e0c);
      full.gradient(0, h * .78f, w, h * .22f, 0x00200e0c, 0x00200e0c, 0x93200e0c, 0x93200e0c);
      for (float y = 0; y < h; y += 2.5f) full.rect(0, y, w, .35f, 0x072e0808);
      var layout = CyberLayout.fit((int) w, (int) h);
      g.pose().pushPose();
      g.pose().translate(layout.left(), layout.top(), 0);
      g.pose().scale((float) layout.scale(), (float) layout.scale(), 1);
      g.pose()
          .translate(
              CyberpsychosisClient.scannerShift(false), CyberpsychosisClient.scannerShift(true), 0);
      scanner(new CyberCanvas(g, 1), frame);
      g.pose().popPose();
      overhead(g, w, h);
      CyberpsychosisClient.scannerNoise(g, (float) frame.lens());
    } finally {
      CyberBatch.flush(g);
    }
  }

  private static void scanner(CyberCanvas root, ScannerMotion.Frame f) {
    var lens = root.fade(f.lens());
    var chrome = root.fade(f.chrome());
    float r =
        (float) (100 + 365 * net.minecraft.util.Mth.smoothstep(Math.clamp(f.age() / 450, 0, 1)));
    lens.glowArc(960, 540, r, 0, (float) (Math.PI * 2), .8f, 0x85a8272e);
    lens.glowArc(960, 540, 57, 0, (float) (Math.PI * 2), .85f, 0xbfff3742);
    lens.arc(960, 540, 45, 0, (float) (Math.PI * 2), .85f, 0x80ff3742);
    lens.line(944, 540, 976, 540, .85f, RED);
    lens.stroke(List.of(new Point(953, 538), new Point(967, 538), new Point(960, 550)), .85f, RED);
    for (int row = 0; row < 3; row++)
      for (int col = 0; col < 5; col++) {
        float x = 775 + 92.5f * col, y = 432 + 108 * row;
        var p =
            List.of(
                new Point(x - 7, y - 7),
                new Point(x + 7, y - 7),
                new Point(x + 7, y + 7),
                new Point(x - 7, y + 7));
        chrome.halo(p, RED);
        chrome.stroke(p, .85f, 0xcfff3742);
      }
    for (int k = 0; k < 13; k++) {
      float y = 455 + k * 18;
      chrome.glowLine(716, y - 3, 725, y, .85f, 0xcfff3742);
      chrome.line(725, y, 716, y + 3, .85f, 0xcfff3742);
      chrome.glowLine(1213, y - 3, 1204, y, .85f, 0xcfff3742);
      chrome.line(1204, y, 1213, y + 3, .85f, 0xcfff3742);
    }
    chrome.text("1x", 675, 540, 17, RED);
    var mc = Minecraft.getInstance();
    var entity = mc.level.getEntity(focus);
    chrome.text(
        entity == null ? "—" : String.format(Locale.ROOT, "%.1f m", mc.player.distanceTo(entity)),
        1237,
        540,
        17,
        RED);
    edge(chrome, f);
    var equipment = equipment();
    boolean deck = equipment.getBoolean("deck"),
        chip = !equipment.getList("programs", 10).isEmpty();
    // Contract shards provide navigation, never optical/deck functions.
    deck &= installed || net();
    chip &= installed || net();
    resource(root.fade(f.resource()), f, equipment, deck);
    hacks(root, f, equipment, deck, chip);
    if (net()) netData(root.fade(f.data()), f);
    else if (installed) data(root.fade(f.data()), f, entity);
    else navigationOnly(root.fade(f.data()));
    if (!net()) navigation(root.fade(f.data()));
    var controls = root.fade(f.layer(550, 180));
    controls.right(
        "RELEASE "
            + KEY.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT)
            + "  /  CLOSE SCANNER",
        1810,
        1005,
        21,
        RED);
  }

  private static void resource(
      CyberCanvas c, ScannerMotion.Frame f, CompoundTag equipment, boolean deck) {
    c.dots(693, 97, 3, 5, 0x99ff323e);
    if (!deck) {
      c.glowText(
          equipment.getCompound("forbidden").getInt("kind") == 2
                  && equipment.getCompound("forbidden").getBoolean("installed")
              ? "VORAX // OPTICAL LINK"
              : installed ? "OPTICAL LINK" : "CONTRACT LINK",
          719,
          108,
          23,
          RED);
      return;
    }
    float ram = equipment.getFloat("ram");
    int max = Math.max(1, equipment.getInt("ramMax"));
    c.glowText(
        String.format(
            Locale.ROOT,
            net() ? "NET INTERFACE RAM: %.1f / %d" : "CYBERDECK RAM: %.1f / %d",
            ram,
            max),
        719,
        108,
        23,
        RED);
    c.glowLine(693, 151, 1257, 151, 1, 0xcfe72c38);
    c.tracked("NEURAL RESERVE", 696, 146, 7, 0x99a52a30, 1);
    for (int k = 0; k < max; k++) {
      var cell = c.fade(f.layer(230 + k * 4, 140) / Math.max(.0001, f.resource()));
      float x = 720 + k * 17.55f, y = 163, w = 13.55f;
      var path = Geometry.pip(x, y, w, 44);
      float amount = Math.clamp(ram - k, 0, 1);
      cell.shape(path, 0xd9190a0d, amount > 0 ? 0xff56dceb : 0xd9ff323e);
      if (amount > 0) {
        cell.polygon(path, amount >= 1 ? 0xf256dceb : 0x8056dceb);
        cell.rect(x + 3, y + 4, 3, 4, 0xd0043e53);
        cell.line(x + 1, y + 1, x + w - 1, y + 1, .65f, 0xb3b3f7ff);
      }
    }
  }

  private static void hacks(
      CyberCanvas root, ScannerMotion.Frame f, CompoundTag equipment, boolean deck, boolean chip) {
    var title = root.fade(f.hacks());
    title.dots(181, 297, 3, 5, 0xb3cd3538);
    title.tracked("NEURAL INTERFACE v.01", 195, 293, 12, 0xb3ac3335, .7f);
    title.glowText(
        chip ? "AVAILABLE PROGRAMS:" : installed ? "OPTICAL SCANNER" : "CONTRACT SHARD",
        200,
        315,
        26,
        CYAN);
    title.glowLine(200, 361, 598, 361, 1, 0xffd62f39);
    if (!chip) {
      title.body(
          deck ? "NO QUICKHACKS INSTALLED" : installed ? "OPTICAL DATA ONLY" : "NAVIGATION ONLY",
          230,
          389,
          17,
          MUTED);
      return;
    }
    var programs = displayedPrograms();
    selectedProgram = Math.clamp(selectedProgram, 0, Math.max(0, programs.size() - 1));
    for (int i = 0; i < programs.size(); i++) {
      var q = programs.getCompound(i);
      boolean selected = i == selectedProgram;
      var c = root.fade(f.row(i));
      float x = 210, y = 379 + i * 65, w = 410;
      boolean poor =
          equipment.getFloat("ram") < q.getInt("cost") || !q.getString("blocked").isEmpty();
      int tint = poor ? 0xffff565c : selected ? CYAN : 0xff91bfc6;
      var path = Geometry.chip(x, y, w, 57);
      if (selected) c.halo(path, poor ? RED : CYAN);
      c.shape(path, selected ? 0xf2123c4f : 0xe30b1723, tint);
      if (selected) c.rect(x + 5, y + 8, 3, 39, tint);
      String name =
          q.getString("name").toUpperCase(Locale.ROOT)
              + (q.getBoolean("net") || q.getBoolean("forbidden") ? "" : " / T" + q.getInt("tier"));
      c.text(c.fit(name, 255, 20, true), x + 23, y + 8, 20, tint);
      String status =
          !q.getString("blocked").isEmpty()
              ? q.getString("blocked")
              : poor ? "LOW RAM" : selected ? "SELECTED" : "READY";
      c.text(status + " / " + q.getString("category"), x + 23, y + 37, 12, tint);
      float iconX = x + w - 49;
      c.stroke(Geometry.panel(iconX, y + 5, 44, 47, 4), .75f, tint);
      c.image(texture(q), iconX + 5, y + 11, 34, 34, 0xffffffff);
      c.right("" + q.getInt("cost"), iconX - 18, y + 10, 28, tint);
      c.text(q.getBoolean("forbidden") ? "FREE" : "RAM", iconX - 39, y + 38, 9, tint);
    }
    var q = programs.getCompound(selectedProgram);
    float helpY = 379 + programs.size() * 65 + 14;
    var help = root.fade(f.layer(570, 180));
    help.tracked("SCROLL TO SELECT / CLICK TO UPLOAD", 230, helpY, 13, 0xffd35a60, .5f);
    String effect =
        !q.getString("summary").isEmpty()
            ? q.getString("summary").toUpperCase(Locale.ROOT)
            : q.getFloat("damage") > 0
                ? String.format(
                    Locale.ROOT,
                    "%.1f %s DAMAGE",
                    q.getFloat("damage"),
                    q.getString("type").toUpperCase(Locale.ROOT))
                : (q.getInt("duration") / 20) + " s CONTROL";
    if (q.getString("summary").isEmpty() && q.getInt("duration") > 0 && q.getFloat("damage") > 0)
      effect += " OVER " + (q.getInt("duration") / 20) + " s";
    help.body(
        help.fit(
            effect + String.format(Locale.ROOT, " / %.1f s UPLOAD", q.getInt("uploadTicks") / 20f),
            405,
            14,
            false),
        230,
        helpY + 31,
        14,
        MUTED);
  }

  private static void overhead(net.minecraft.client.gui.GuiGraphics g, float w, float h) {
    var m = Minecraft.getInstance();
    if (!matrices || m.level == null) return;
    if (net()) {
      netOverhead(g, w, h);
      return;
    }
    Map<Integer, List<CompoundTag>> groups = new LinkedHashMap<>();
    for (var n : dev.cybernetics2077.client.mantis.CyberwareClient.own().getList("uploads", 10)) {
      var q = (CompoundTag) n;
      groups.computeIfAbsent(q.getInt("target"), id -> new ArrayList<>()).add(q);
    }
    if (active() && focus >= 0) groups.computeIfAbsent(focus, id -> new ArrayList<>());
    for (var group : groups.entrySet()) {
      var entity = m.level.getEntity(group.getKey());
      if (entity == null) continue;
      var at =
          entity
              .getPosition(m.getTimer().getGameTimeDeltaPartialTick(false))
              .add(0, entity.getBbHeight() + .5, 0)
              .subtract(worldCamera);
      var clip =
          new org.joml.Vector4f((float) at.x, (float) at.y, (float) at.z, 1)
              .mul(worldView)
              .mul(worldProjection);
      if (clip.w <= 0) continue;
      clip.div(clip.w);
      if (Math.abs(clip.x) > 1.1 || Math.abs(clip.y) > 1.1) continue;
      g.pose().pushPose();
      g.pose().translate((clip.x + 1) * w / 2, (1 - clip.y) * h / 2, 0);
      float scale = Math.min(w / 1920, h / 1080);
      g.pose().scale(scale, scale, 1);
      var c = new CyberCanvas(g, (float) frame.chrome());
      String name = c.fit(entity.getName().getString().toUpperCase(Locale.ROOT), 440, 25, true);
      c.glowText(name, -c.width(name, 25, true) / 2, -37, 25, 0xff71e9fa);
      c.line(-5, -8, 0, -2, 1, CYAN);
      c.line(0, -2, 5, -8, 1, CYAN);
      var queue = group.getValue();
      double now = m.level.getGameTime() + m.getTimer().getGameTimeDeltaPartialTick(false);
      for (int k = 0; k < queue.size(); k++) {
        var q = queue.get(k);
        float x = -queue.size() * 25 + 4 + k * 50, y = -98;
        float progress =
            (float)
                Math.clamp(
                    (now - q.getLong("start"))
                        / Math.max(1, q.getLong("finish") - q.getLong("start")),
                    0,
                    1);
        var tile = Geometry.data(x, y, 42, 42);
        c.halo(tile, RED);
        c.shape(tile, 0xde3d131a, 0xfffa3b46);
        if (now >= q.getLong("start"))
          c.rect(x + 1, y + 41 - 40 * progress, 40, 40 * progress, 0x807c323d);
        c.image(texture(q), x + 6, y + 5, 30, 30, RED);
        if (now >= q.getLong("start")) c.text((int) (progress * 100) + "%", x - 1, y - 20, 16, RED);
      }
      g.pose().popPose();
    }
  }

  private static void netTarget() {
    var mc = Minecraft.getInstance();
    var s = dev.cybernetics2077.client.net.NetClient.state;
    focus = -1;
    target = new CompoundTag();
    if (!s.getBoolean("arena")) return;
    var eye = mc.player.getEyePosition();
    var end = eye.add(mc.player.getLookAngle().scale(28));
    double closest = 29;
    for (int i = 0; i < dev.cybernetics2077.net.NetArena.count(s.getInt("kind")); i++) {
      var position =
          dev.cybernetics2077.net.NetEncounter.position(
              s, i, mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false));
      double x = position.x, z = position.z, y = position.y;
      var hit =
          new net.minecraft.world.phys.AABB(x - 1.15, y - 1, z - 1.15, x + 1.15, y + 2.5, z + 1.15)
              .clip(eye, end);
      if (hit.isPresent()
          && eye.distanceTo(hit.get()) < closest
          && dev.cybernetics2077.net.NetEncounter.visibleProcess(
              mc.level, eye, position, mc.player, s.getInt("kind"), i, s.getInt("arenaX"))) {
        closest = eye.distanceTo(hit.get());
        focus = -100 - i;
      }
    }
    if (focus <= -100) {
      int node = -100 - focus;
      target.putString("name", dev.cybernetics2077.net.NetEncounter.name(s.getInt("kind"), node));
      target.putString(
          "role",
          new String[] {
                "MEMORY RECONSTRUCTION",
                "MATCHING-SYMBOL DELIVERY",
                "SERPENT / VERTICAL INFILTRATION"
              }
              [s.getInt("kind")]);
      if (s.getInt("kind") == 1 && node >= 1 && node <= 3)
        target.putString("role", "DELIVERY TERMINAL // MATCH THE PACKET SYMBOL");
      target.putString("verified", s.getInt("inspected") == node ? s.getString("verified") : "");
      if (s.getInt("kind") == 2 && node >= dev.cybernetics2077.net.VoraxArena.FIRST_NODE) {
        target.putString("role", "PUBLIC TRAVERSAL NODE");
        target.putString(
            "verified",
            "PHASE SHIFT // Deck "
                + ((node - 5) / 3 + 1)
                + " · 2 RAM · 28m range · 5s recharge. Arrival pad marked in cyan. Trace is"
                + " retained.");
      }
      return;
    }
    for (var e :
        mc.level.getEntitiesOfClass(
            dev.cybernetics2077.net.RogueAI.class, mc.player.getBoundingBox().inflate(28))) {
      var hit = e.getBoundingBox().clip(eye, end);
      if (hit.isPresent() && eye.distanceTo(hit.get()) < closest) {
        focus = e.getId();
        target.putString("name", dev.cybernetics2077.forbidden.ForbiddenKind.byIndex(e.kind()).ai);
        target.putString(
            "role",
            new String[] {"ARCHIVE INTELLIGENCE", "TRANSACTION BROKER", "PREDATORY INTELLIGENCE"}
                [e.kind()]);
        target.putString("verified", "Select a process node to upload a Net tool.");
        closest = eye.distanceTo(hit.get());
      }
    }
  }

  private static void netData(CyberCanvas c, ScannerMotion.Frame f) {
    var s = dev.cybernetics2077.client.net.NetClient.state;
    c.shape(Geometry.data(1390, 347, 418, 475), 0xe8090b1a, 0xff499bb2);
    c.text("DATA // NET PROCESS", 1405, 308, 23, CYAN);
    c.text(
        target.getString("name").isEmpty() ? "NO PROCESS TARGET" : target.getString("name"),
        1410,
        370,
        27,
        0xffd5f4f5);
    c.tracked(target.getString("role"), 1410, 414, 15, CYAN, .6f);
    c.line(1410, 452, 1788, 452, 1, 0x805999a4);
    c.text("TRANSMISSION / UNVERIFIED", 1410, 474, 15, RED);
    wrapped(
        c,
        s.getString("speech").isEmpty()
            ? "External interface online. No transmission."
            : s.getString("speech"),
        1410,
        505,
        375,
        16,
        0xffc3dfe7,
        3);
    c.text("VERIFIED PROCESS", 1410, 591, 16, CYAN);
    String verified = target.getString("verified");
    if (verified.isEmpty())
      verified =
          focus <= -100
              ? "Reading process data… Keep the scanner aimed at it."
              : "Aim at a floating process. Scroll to choose a tool; click to upload.";
    wrapped(c, verified, 1410, 621, 375, 16, 0xffc3dfe7, 3);
    c.line(1410, 706, 1788, 706, 1, 0x805999a4);
    String info = s.getString("info");
    wrapped(
        c,
        info.startsWith("SCAN //") ? "Signed record retrieved." : info,
        1410,
        722,
        375,
        13,
        MUTED,
        3);
    c.body(
        s.getBoolean("done")
            ? "ARCHITECTURE SECURED"
            : s.getBoolean("arena")
                ? "INTEGRITY "
                    + (int) s.getFloat("integrity")
                    + "%  ·  "
                    + s.getInt("progress")
                    + " / 3"
                    + (s.getInt("kind") == 2 ? " · TRACE " + s.getInt("alarm") + "%" : "")
                : "BLACKWALL INGRESS",
        1410,
        796,
        13,
        CYAN);
  }

  private static void wrapped(
      CyberCanvas c,
      String value,
      float x,
      float y,
      float width,
      float size,
      int color,
      int lines) {
    String line = "";
    int row = 0;
    for (String word : value.split(" ")) {
      String next = line.isEmpty() ? word : line + " " + word;
      if (c.width(next, size, false) > width && !line.isEmpty()) {
        c.body(line, x, y + row++ * (size + 8), size, color);
        line = word;
        if (row == lines) return;
      } else line = next;
    }
    if (!line.isEmpty()) c.body(line, x, y + row * (size + 8), size, color);
  }

  private static void netOverhead(net.minecraft.client.gui.GuiGraphics g, float w, float h) {
    var mc = Minecraft.getInstance();
    var s = dev.cybernetics2077.client.net.NetClient.state;
    var groups = new LinkedHashMap<Integer, List<CompoundTag>>();
    for (var n : equipment().getList("uploads", 10)) {
      var q = (CompoundTag) n;
      groups.computeIfAbsent(q.getInt("target"), i -> new ArrayList<>()).add(q);
    }
    if (active() && focus <= -100) groups.computeIfAbsent(-100 - focus, i -> new ArrayList<>());
    for (var entry : groups.entrySet()) {
      int i = entry.getKey();
      if (i < 0 || i >= dev.cybernetics2077.net.NetArena.count(s.getInt("kind"))) continue;
      var at =
          dev.cybernetics2077.net.NetEncounter.position(
                  s, i, mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false))
              .add(0, 3, 0)
              .subtract(worldCamera);
      var clip =
          new org.joml.Vector4f((float) at.x, (float) at.y, (float) at.z, 1)
              .mul(worldView)
              .mul(worldProjection);
      if (clip.w <= 0) continue;
      clip.div(clip.w);
      if (Math.abs(clip.x) > 1 || Math.abs(clip.y) > 1) continue;
      g.pose().pushPose();
      float scale = Math.min(w / 1920, h / 1080);
      float labelY = Math.max(300 * scale + 16, (1 - clip.y) * h / 2);
      g.pose().translate((clip.x + 1) * w / 2, labelY, 0);
      g.pose().scale(scale, scale, 1);
      var c = new CyberCanvas(g, 1);
      String name = dev.cybernetics2077.net.NetEncounter.name(s.getInt("kind"), i);
      c.glowText(name, -c.width(name, 22, true) / 2, -35, 22, CYAN);
      var queue = entry.getValue();
      double now = mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
      for (int k = 0; k < queue.size(); k++) {
        var q = queue.get(k);
        float x = -queue.size() * 25 + 4 + k * 50, y = -96;
        float progress =
            (float)
                Math.clamp(
                    (now - q.getLong("start"))
                        / Math.max(1, q.getLong("finish") - q.getLong("start")),
                    0,
                    1);
        c.shape(Geometry.chip(x, y, 42, 42), 0xdf30111a, RED);
        c.image(texture(q), x + 6, y + 5, 30, 30, CYAN);
        c.rect(x, y + 44, 42 * progress, 2, CYAN);
        if (now >= q.getLong("start")) c.text((int) (100 * progress) + "%", x, y - 20, 15, RED);
      }
      g.pose().popPose();
    }
  }

  private static void edge(CyberCanvas c, ScannerMotion.Frame f) {
    String timer =
        String.format(
            Locale.ROOT, "%02d:%02d", (int) (f.age() / 60000), (int) (f.age() / 1000) % 60);
    var micro = c.fade(.55);
    for (int x : new int[] {55, 1840}) {
      micro.dots(x, 38, 3, 2, RED);
      micro.dots(x, 1017, 3, 2, RED);
    }
    micro.tracked(timer, 55, 51, 10, RED, 1);
    micro.tracked("LINK", 55, 62, 10, RED, 1);
    micro.tracked(timer, 1832, 38, 10, RED, 1);
    micro.tracked("LINK", 55, 1031, 10, RED, 1);
    micro.tracked(timer, 1832, 1031, 10, RED, 1);
    c.g.pose().pushPose();
    c.g.pose().translate(190, 104, 0);
    c.g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(3));
    c.tracked("SCANNER", 0, 0, 13, 0xb3f3413e, .8f);
    c.tracked("OPTICS", 99, 6, 8, 0x80f3413e, .7f);
    c.line(0, 22, 187, 22, 1, 0x99ab272a);
    c.g.pose().popPose();
    c.glowLine(1549, 131, 1730, 121, .85f, 0x99b1272a);
    c.glowLine(190, 950, 371, 940, .85f, 0x99b1272a);
  }

  private static void data(CyberCanvas c, ScannerMotion.Frame f, Entity entity) {
    if (c.opacity <= 0) return;
    boolean has =
        target.contains("id")
            && target.getInt("id") == focus
            && entity != null
            && System.nanoTime() - received < 1_200_000_000L;
    c.g.pose().pushPose();
    c.g.pose().translate((1 - ease((f.age() - 500) / 230)) * 12, 0, 0);
    var tab =
        List.of(
            new Point(1390, 299),
            new Point(1584, 299),
            new Point(1593, 308),
            new Point(1593, 347),
            new Point(1390, 347));
    c.polygon(tab, 0xf20b0e1e);
    for (int i = 0; i < tab.size(); i++)
      if (i != 3) {
        var a = tab.get(i);
        var b = tab.get((i + 1) % tab.size());
        c.line(a.x(), a.y(), b.x(), b.y(), .85f, 0xff61d9ed);
      }
    c.text("DATA", 1403, 308, 25, 0xff70e9fa);
    c.shape(Geometry.data(1390, 347, 418, 475), 0xf2090b1a, 0xff499bb2);
    c.text(
        has ? c.fit(target.getString("name").toUpperCase(Locale.ROOT), 378, 28, true) : "NO TARGET",
        1410,
        369,
        28,
        0xffc8eff5);
    String kind =
        entity instanceof net.minecraft.world.entity.player.Player
            ? "PLAYER"
            : entity instanceof net.minecraft.world.entity.monster.Enemy
                ? "HOSTILE"
                : "LIVING ENTITY";
    if (has && target.getInt("implants") > 0)
      kind =
          String.format(
              Locale.ROOT,
              "CHROMED // %d IMPLANTS // AVG T%.1f",
              target.getInt("implants"),
              target.getDouble("averageTier"));
    if (has && target.getInt("baseCapacity") > 0)
      kind = "CYBERPSYCHO // " + target.getInt("capacity") + "/150 CAPACITY";
    c.tracked(has ? kind : "AIM AT A LIVING TARGET", 1410, 414, 14, 0xffb4e1eb, .8f);
    c.body(
        has ? c.fit(target.getString("type"), 378, 16, false) : "Line of sight required",
        1410,
        447,
        16,
        MUTED);
    c.line(1410, 480, 1788, 480, 1, 0x88426576);
    float hp = has ? target.getFloat("hp") : 0, max = has ? target.getFloat("maxHp") : 0;
    c.body("HEALTH", 1410, 503, 19, CYAN);
    c.right(has ? number(hp) + " / " + number(max) : "—", 1788, 503, 19, 0xffd3e2e4);
    c.rect(1410, 535, 378, 3, 0x5237657b);
    c.rect(1410, 535, (float) (378 * Math.clamp(hp / Math.max(1, max), 0, 1)), 3, RED);
    String[] labels = {"ARMOR", "ATTACK DAMAGE", "ABSORPTION"};
    String[] keys = {"armor", "attack", "absorption"};
    for (int i = 0; i < 3; i++) {
      c.body(labels[i], 1410, 560 + i * 35, 17, 0xff84d9e6);
      c.right(has ? number(target.getDouble(keys[i])) : "—", 1788, 560 + i * 35, 19, 0xffd3e2e4);
    }
    c.line(1410, 671, 1788, 671, 1, 0x80436a79);
    c.tracked("ACTIVE EFFECTS", 1410, 690, 15, CYAN, .5f);
    var effects = target.getList("effects", 8);
    if (has && effects.isEmpty()) c.body("No visible status effects", 1410, 721, 17, MUTED);
    for (int i = 0; i < Math.min(2, effects.size()); i++)
      c.body(
          c.fit(
              net.minecraft.client.resources.language.I18n.get(effects.getString(i)),
              378,
              17,
              false),
          1410,
          721 + i * 27,
          17,
          0xffc9dce3);
    if (effects.size() > 2) c.body("+" + (effects.size() - 2) + " more", 1410, 780, 13, MUTED);
    var hunt = equipment().getCompound("forbidden");
    if (has
        && hunt.getInt("preyId") == focus
        && hunt.getLong("preyEnd") > Minecraft.getInstance().level.getGameTime())
      c.body(
          "PURSUIT +" + hunt.getInt("preyHits") * 10 + "% / OTHERS DEAL +35%",
          1410,
          803,
          13,
          0xfff16b89);
    c.tracked("CYBERNETICS 2077 // OPTICAL DATA", 1412, 838, 12, 0xff3c7d93, 1.2f);
    c.g.pose().popPose();
  }

  private static void navigationOnly(CyberCanvas c) {
    c.text("CONTRACT SHARD // NAVIGATION", 1410, 369, 20, CYAN);
    c.body("Install optics to unlock target scanning.", 1410, 414, 17, MUTED);
  }

  private static void navigation(CyberCanvas c) {
    if (contract.getInt("stage") != 1) return;
    var mc = Minecraft.getInstance();
    double dx = contract.getInt("x") + .5 - mc.player.getX();
    double dz = contract.getInt("z") + .5 - mc.player.getZ();
    double dy = contract.getInt("y") - mc.player.getY();
    boolean same =
        contract.getString("dimension").equals(mc.level.dimension().location().toString());
    double angle = Math.toDegrees(Math.atan2(dx, -dz));
    String[] bearings = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    String bearing = bearings[Math.floorMod((int) Math.round(angle / 45), 8)];
    double relative = net.minecraft.util.Mth.wrapDegrees(angle - (mc.player.getYRot() + 180));
    String turn = Math.abs(relative) < 20 ? "AHEAD" : relative > 0 ? "RIGHT" : "LEFT";
    c.panel(1390, 868, 418, 116, 8, 0xee0b171e, 0xff467f88);
    c.tracked(
        c.fit(
            "GIG // "
                + (contract.contains("title") ? contract.getString("title") : "FIRST IMPRESSIONS"),
            378,
            14,
            false),
        1410,
        881,
        14,
        CYAN,
        .5f);
    c.text(
        same
            ? String.format(Locale.ROOT, "%s  /  %.0f m  /  %s", bearing, Math.hypot(dx, dz), turn)
            : "TRAVEL TO DESTINATION DIMENSION",
        1410,
        909,
        18,
        0xffe9cc84);
    c.body(
        "X "
            + contract.getInt("x")
            + "   Y "
            + contract.getInt("y")
            + "   Z "
            + contract.getInt("z"),
        1410,
        937,
        16,
        0xffc8eff5);
    c.body(
        same
            ? c.fit(
                (contract.contains("objective") ? contract.getString("objective") : "RIPPERDOC")
                    + " / "
                    + (dy > 2 ? "ABOVE" : dy < -2 ? "BELOW" : "SAME LEVEL"),
                378,
                13,
                false)
            : c.fit(contract.getString("dimension"), 378, 13, false),
        1410,
        963,
        13,
        MUTED);
  }

  private static String number(double n) {
    return String.format(Locale.ROOT, n == (long) n ? "%,.0f" : "%,.1f", n);
  }
}
