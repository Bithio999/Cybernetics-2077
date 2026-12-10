package dev.cybernetics2077.compat.review;

import dev.cybernetics2077.Cybernetics2077;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.*;

/**
 * Transform feedback verifies the shipped vertex shader itself, rather than a Java approximation.
 */
final class BlackwallSurfaceProbe {
  static void run(Path out) throws Exception {
    String source;
    try (var stream =
        Minecraft.getInstance()
            .getResourceManager()
            .open(Cybernetics2077.id("shaders/core/blackwall.vsh"))) {
      source = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
    }
    int oldProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
    int oldVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
    int oldArray = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
    int oldFeedback = GL11.glGetInteger(GL30.GL_TRANSFORM_FEEDBACK_BUFFER_BINDING);
    int shader = GL20.glCreateShader(GL20.GL_VERTEX_SHADER), program = GL20.glCreateProgram();
    int vao = GL30.glGenVertexArrays(), input = GL15.glGenBuffers(), output = GL15.glGenBuffers();
    try {
      GL20.glShaderSource(shader, source);
      GL20.glCompileShader(shader);
      require(
          GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) != 0, GL20.glGetShaderInfoLog(shader));
      GL20.glAttachShader(program, shader);
      GL30.glTransformFeedbackVaryings(
          program, new String[] {"worldPoint"}, GL30.GL_INTERLEAVED_ATTRIBS);
      GL20.glLinkProgram(program);
      require(
          GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != 0, GL20.glGetProgramInfoLog(program));
      GL20.glUseProgram(program);
      GL30.glBindVertexArray(vao);
      var points = new ArrayList<Float>();
      for (int x = -48; x <= 48; x += 4)
        for (int y = 96; y <= 164; y += 4) {
          points.add((float) x);
          points.add((float) y);
          points.add(128f);
        }
      float[] vertices = new float[points.size()];
      for (int i = 0; i < vertices.length; i++) vertices[i] = points.get(i);
      GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, input);
      GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STATIC_DRAW);
      int attribute = GL20.glGetAttribLocation(program, "Position");
      GL20.glEnableVertexAttribArray(attribute);
      GL20.glVertexAttribPointer(attribute, 3, GL11.GL_FLOAT, false, 12, 0L);
      GL15.glBindBuffer(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, output);
      GL15.glBufferData(
          GL30.GL_TRANSFORM_FEEDBACK_BUFFER, (long) vertices.length * 4, GL15.GL_STREAM_READ);
      GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, output);
      GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
      float[] result = new float[vertices.length];
      double maxDepth = 0, maxLateral = 0, maxVertical = 0, maxCorridor = 0;
      for (int step = 0; step < 181; step++) {
        sample(program, step * .71f, vertices.length / 3, result);
        for (int i = 0; i < vertices.length; i += 3) {
          for (int k = 0; k < 3; k++)
            require(Float.isFinite(result[i + k]), "Non-finite membrane vertex");
          double dx = Math.abs(result[i] - vertices[i]),
              dy = Math.abs(result[i + 1] - vertices[i + 1]),
              dz = Math.abs(result[i + 2] - 128);
          if (Math.abs(vertices[i]) <= 12 && vertices[i + 1] <= 115)
            maxCorridor = Math.max(maxCorridor, Math.max(dx, Math.max(dy, dz)));
          maxDepth = Math.max(maxDepth, dz);
          maxLateral = Math.max(maxLateral, dx);
          maxVertical = Math.max(maxVertical, dy);
        }
      }
      require(maxCorridor < .001, "Swell entered crossing corridor: " + maxCorridor);
      require(maxDepth > 4 && maxDepth < 20, "Missing/unbounded depth: " + maxDepth);
      require(maxLateral > .8 && maxVertical > .6, "Membrane only stretches in depth");
      float[] before = new float[result.length];
      double maxJump = 0;
      for (int lane = 0; lane < 4; lane++) {
        float boundary = 16.7f + lane * 4.13f - lane * 7.19f;
        sample(program, boundary - .001f, vertices.length / 3, before);
        sample(program, boundary + .001f, vertices.length / 3, result);
        for (int i = 0; i < result.length; i++)
          maxJump = Math.max(maxJump, Math.abs(result[i] - before[i]));
      }
      require(maxJump < .05, "Visible event reset/pop: " + maxJump);
      Files.writeString(
          out.resolve("surface-probe.txt"),
          "PASS: actual GLSL transform feedback; 128s, 450 vertices per sample.\n"
              + "crossingMaxOffset="
              + maxCorridor
              + " depth="
              + maxDepth
              + " lateral="
              + maxLateral
              + " vertical="
              + maxVertical
              + " eventBoundaryJump="
              + maxJump
              + "\n");
    } finally {
      GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
      GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, 0);
      GL15.glBindBuffer(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, oldFeedback);
      GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, oldArray);
      GL30.glBindVertexArray(oldVao);
      GL20.glUseProgram(oldProgram);
      GL15.glDeleteBuffers(input);
      GL15.glDeleteBuffers(output);
      GL30.glDeleteVertexArrays(vao);
      GL20.glDeleteProgram(program);
      GL20.glDeleteShader(shader);
    }
  }

  private static void sample(int program, float time, int count, float[] result) {
    GL20.glUniform1f(GL20.glGetUniformLocation(program, "NetTime"), time);
    GL30.glBeginTransformFeedback(GL11.GL_POINTS);
    GL11.glDrawArrays(GL11.GL_POINTS, 0, count);
    GL30.glEndTransformFeedback();
    GL15.glGetBufferSubData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0L, result);
  }

  private static void require(boolean condition, String message) {
    if (!condition) throw new IllegalStateException(message);
  }

  private BlackwallSurfaceProbe() {}
}
