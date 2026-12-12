package dev.cybernetics2077.client.net;

import com.mojang.blaze3d.pipeline.TextureTarget;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Fixed-time study of the external GPU layers. Does not include chunk terrain or the player. */
public final class WallFilm {
  public static void capture(Path out) throws Exception {
    var mc = Minecraft.getInstance();
    var target = new TextureTarget(1280, 720, true, Minecraft.ON_OSX);
    target.setClearColor(0, 0, 0, 1);
    Matrix4f projection =
        new Matrix4f().perspective((float) Math.toRadians(70), 16f / 9, .05f, 256);
    Path frames = Files.createDirectories(out.resolve("motion"));
    try {
      var eye = new Vec3(6, 98.62, 113);
      var view =
          new Matrix4f()
              .lookAt((float) eye.x, (float) eye.y, (float) eye.z, -31, 117, 128, 0, 1, 0);
      for (int i = 0; i < 300; i++) {
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        NetScene.exterior(view, projection, i / 30f, 0, eye);
        try (var image = Screenshot.takeScreenshot(target)) {
          image.writeToFile(frames.resolve(String.format("%04d.png", i)));
        }
      }
    } finally {
      target.destroyBuffers();
      mc.getMainRenderTarget().bindWrite(true);
    }
  }

  private WallFilm() {}
}
