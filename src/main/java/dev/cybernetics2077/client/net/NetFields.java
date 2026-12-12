package dev.cybernetics2077.client.net;

import static dev.cybernetics2077.client.net.RogueMesh.pt;

import com.mojang.blaze3d.vertex.*;
import dev.cybernetics2077.net.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** One surface batch per active trial. All positions are local to the runner's arena. */
final class NetFields {
  private static final RogueMesh FRAME = frame();
  private static final RogueMesh.Batch frames = new RogueMesh.Batch();
  private static final int[] previous = new int[9];
  private static int lastOrigin;
  private static long lastCue;

  static void reset() {
    lastOrigin = -1;
    lastCue = -100;
  }

  private static boolean closed(CompoundTag s, int i) {
    int x = s.getInt("arenaX") + NetArena.x(1, i + 4);
    return Minecraft.getInstance()
        .level
        .getBlockState(new BlockPos(x, 98, NetPressure.gateZ(i)))
        .is(Blocks.RED_STAINED_GLASS);
  }

  private static int timer(CompoundTag s, long n, int i) {
    return NetPressure.gateTicks(
        n,
        s.getLong("encounterStart"),
        s.getInt("progress"),
        i,
        s.getInt("anchorNode"),
        s.getLong("anchorUntil"));
  }

  /** Never mix nine simultaneous lanes, and never play a gate change on initial sync. */
  static void gateAudio(CompoundTag s, long n) {
    if (!s.getBoolean("arena") || s.getInt("kind") != 1 || s.getBoolean("done")) {
      lastOrigin = -1;
      return;
    }
    var mc = Minecraft.getInstance();
    int origin = s.getInt("arenaX");
    if (lastOrigin != origin) java.util.Arrays.fill(previous, 0);
    lastOrigin = origin;
    for (int i = 0; i < NetEncounter.count(s) - 4; i++) {
      int time = timer(s, n, i);
      int current = closed(s, i) ? 1 : time > 20 ? 2 : 3;
      int old = previous[i];
      previous[i] = current;
      if (old == 0 || old == current || current == 1 || n - lastCue < 8 || current == 3 && old != 2)
        continue;
      double x = origin + NetArena.x(1, i + 4) + .5, z = NetPressure.gateZ(i) + .5;
      if (mc.player.distanceToSqr(x, 98, z) > 100) continue;
      if (current == 2
          && (old != 1 || s.getInt("anchorNode") == i + 4 && s.getLong("anchorUntil") > n))
        continue;
      var cue = current == 2 ? NetSound.MERCATOR_GATE : NetSound.MERCATOR_WARNING;
      mc.level.playLocalSound(x, 98, z, cue.event(), SoundSource.BLOCKS, .55f, 1, false);
      lastCue = n;
    }
  }

  // A folded, solid brass housing around the five-block passage. Clear of the collision plane.
  private static RogueMesh frame() {
    var mesh = new RogueMesh();
    Vector3f[] front = {
      pt(2.5, 0, -.49),
      pt(2.5, 3.84, -.49),
      pt(2.32, 4.06, -.49),
      pt(0, 4.06, -.49),
      pt(0, 4.4, -.49),
      pt(2.56, 4.4, -.49),
      pt(2.9, 4.02, -.49),
      pt(2.9, 0, -.49)
    };
    Vector3f[] rear = new Vector3f[front.length];
    for (int i = 0; i < front.length; i++) rear[i] = pt(front[i].x, front[i].y, .49);
    mesh.join(0xff584237, front, rear);
    for (var side : new Vector3f[][] {front, rear}) {
      mesh.face(0xff342731, side[0], side[1], side[6], side[7]);
      mesh.face(0xffb67a40, side[1], side[2], side[5], side[6]);
      mesh.face(0xff392b30, side[2], side[3], side[4], side[5]);
      double z = side[0].z * 1.02;
      mesh.line(
          0xe9f99d46, .018, pt(2.86, .04, z), pt(2.86, 4, z), pt(2.54, 4.34, z), pt(0, 4.34, z));
      for (int j = 0; j < 6; j++)
        mesh.line(0xffce9044, .025, pt(2.65, .13 + j * .12, z), pt(2.82, .21 + j * .12, z));
    }
    return mesh;
  }

  static void render(CompoundTag s, double now, Matrix4f view, Matrix4f projection, Vec3 eye) {
    boolean wave = s.getInt("kind") == 0;
    int round = s.getInt("progress");
    double clock = wave ? NetTrials.waveClock(s, now) : now - s.getLong("encounterStart");
    if (wave
        && (s.getBoolean("done")
            || now < s.getLong("demoUntil")
            || NetPressure.wavePhase(clock, round) >= 160)) return;
    if (!wave) {
      var p = new PoseStack();
      p.translate(-eye.x, -eye.y, -eye.z);
      for (int i = 0; i < NetEncounter.count(s) - 4; i++) {
        p.pushPose();
        p.translate(NetArena.x(1, i + 4) + .5, 97, NetPressure.gateZ(i) + .5);
        frames.add(p, FRAME);
        p.scale(-1, 1, 1);
        frames.add(p, FRAME);
        p.popPose();
      }
      var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
      frames.draw(buffers);
      buffers.endBatch(NetPolyMaterial.GLOW);
    }
    var shader = NetMaterial.fieldShader;
    var b =
        Tesselator.getInstance()
            .begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    shader.safeGetUniform("FieldTime").set((float) (clock / 20));
    shader.safeGetUniform("Wave").set(wave ? 1f : 0f);
    if (wave) wave(b, clock, round);
    else gates(b, s, now, eye);
    var mesh = b.build();
    if (mesh == null) return;
    NetMaterial.FIELD.setupRenderState();
    shader.setDefaultUniforms(
        VertexFormat.Mode.QUADS, view, projection, Minecraft.getInstance().getWindow());
    shader.apply();
    BufferUploader.draw(mesh);
    shader.clear();
    NetMaterial.FIELD.clearRenderState();
  }

  private static void gates(BufferBuilder b, CompoundTag s, double now, Vec3 eye) {
    for (int i = 0; i < NetEncounter.count(s) - 4; i++) {
      float x = NetArena.x(1, i + 4) + .5f, z = NetPressure.gateZ(i) + .5f;
      boolean held = s.getInt("anchorNode") == i + 4 && now < s.getLong("anchorUntil");
      int ticks = timer(s, (long) now, i);
      boolean shut = closed(s, i);
      boolean done = s.getBoolean("done");
      int state = done ? 1 : shut ? 0 : ticks <= 20 ? 2 : held ? 3 : 1;
      int width = 110 - 20 * Math.min(2, s.getInt("progress"));
      float fraction =
          done
              ? 1
              : Math.clamp(
                  (float) (Math.abs(ticks) - (now % 1)) / (shut ? 240 - width : held ? 160 : width),
                  0,
                  1);
      int code = 0xff000000 | (state * 70) << 16 | Math.round(fraction * 255) << 8;
      float face = z + (eye.z < z ? -.525f : .525f);
      quad(b, x, 97, face, -3.16f, -.02f, 3.16f, 4.76f, code);
      // An inset runway along the timed threshold.
      for (int k = -1; k <= 1; k += 2) {
        b.addVertex(x - 2.5f, 97.045f, z).setUv(-2.5f, -1).setColor(code | 255);
        b.addVertex(x + 2.5f, 97.045f, z).setUv(2.5f, -1).setColor(code | 255);
        b.addVertex(x + 2.5f, 97.045f, z + k * 2).setUv(2.5f, -3).setColor(code | 255);
        b.addVertex(x - 2.5f, 97.045f, z + k * 2).setUv(-2.5f, -3).setColor(code | 255);
      }
    }
  }

  private static void quad(
      BufferBuilder b,
      float x,
      float y,
      float z,
      float l,
      float bottom,
      float r,
      float top,
      int code) {
    b.addVertex(x + l, y + bottom, z).setUv(l, bottom).setColor(code);
    b.addVertex(x + r, y + bottom, z).setUv(r, bottom).setColor(code);
    b.addVertex(x + r, y + top, z).setUv(r, top).setColor(code);
    b.addVertex(x + l, y + top, z).setUv(l, top).setColor(code);
  }

  private static void wave(BufferBuilder b, double clock, int round) {
    double front = NetPressure.waveZ(clock, round);
    boolean warning = !Double.isFinite(front);
    float z = warning ? 216 : (float) front;
    int floor = NetArena.floor(0, 0, (int) z) + 1;
    // Use the generator's exact panel footprint even if the client is still streaming chunks
    // when Anchor freezes the front. The server tests a six-block ray back from the player.
    // Panels are at least eight blocks apart, so the wake can only intersect one at a time.
    float centre = 100, top = 0, age = 0;
    for (int i = 0; i < 6; i++) {
      int panel = NetArena.z(0, i) - 2;
      if (z >= panel && z < panel + 7) {
        centre = NetArena.x(0, i) - 1.5f;
        top = NetArena.floor(0, 0, panel) + 5 - floor;
        age = z - panel;
        break;
      }
    }
    NetMaterial.fieldShader.safeGetUniform("Wake").set(centre, top, age);
    if (age > 1) {
      // Twin trails run along the two sides of the shelter from the rock to the front.
      for (int sign : new int[] {-1, 1})
        for (int j = 0; j < 12; j++) {
          for (int corner = 0; corner < 4; corner++) {
            int k = corner == 1 || corner == 2 ? 1 : 0;
            float f = (j + k) / 12f;
            float spread = (float) (.20 * Math.sin(f * Math.PI));
            float x = centre + sign * (1.51f + spread);
            float depth = z - (1 - f) * (age - 1);
            float y = corner < 2 ? 0 : top;
            b.addVertex(x, floor + y, depth).setUv(f, y).setColor(0xff0000ff);
          }
        }
    }
    int color = warning ? 0xffff0000 : 0xff000000;
    for (int x = 0; x < 56; x++)
      for (int y = 0; y < 6; y++)
        if (y >= top || Math.abs(x - 27.5f - centre) >= 1.5f)
          for (int step = 0; step < 2; step++) {
            float left = x - 28 + step * .5f;
            quad(b, 0, floor, z, left, y, left + .5f, y + 1, color);
          }
  }

  private NetFields() {}
}
