package dev.cybernetics2077.net;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

/** Deterministic bounded platforms. Chunk-local writes; no live bulk block placement on entry. */
public final class NetChunkGenerator extends FlatLevelSource {
  public static final MapCodec<NetChunkGenerator> CODEC =
      RecordCodecBuilder.mapCodec(
          i ->
              i.group(
                      FlatLevelGeneratorSettings.CODEC
                          .fieldOf("settings")
                          .forGetter(NetChunkGenerator::settings))
                  .apply(i, NetChunkGenerator::new));

  public NetChunkGenerator(FlatLevelGeneratorSettings s) {
    super(s);
  }

  @Override
  protected MapCodec<? extends ChunkGenerator> codec() {
    return CODEC;
  }

  public static final int[] SPIRE_X = {-64, 64, -92, 92, -64, 64, -92, 92, -40, 40, -28, 28},
      SPIRE_Z = {-24, -24, 64, 64, 152, 152, 240, 240, 286, 286, 304, 304},
      SPIRE_TOP = {112, 112, 123, 123, 134, 134, 116, 116, 118, 118, 138, 138};

  public static BlockState at(int x, int y, int z) {
    int origin = NetRules.arenaOrigin(x);
    if (origin != 0) {
      int local = x - origin;
      if (y >= 94 && y <= 96 && NetRules.platform(x, z))
        return y == 96
            ? Blocks.BLACK_CONCRETE.defaultBlockState()
            : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
      if (y <= 96) return Blocks.AIR.defaultBlockState();
      if (y == 97 && local == 0 && z == 268) return NetContent.TERMINAL.get().defaultBlockState();
      x = local;
      if (z < 196) return Blocks.AIR.defaultBlockState();
    }
    if (y < 94 || y > 144) return Blocks.AIR.defaultBlockState();
    if (y <= NetRules.FLOOR && NetRules.platform(x, z)) {
      if (y < 96) return Blocks.POLISHED_DEEPSLATE.defaultBlockState();

      return Blocks.BLACK_CONCRETE.defaultBlockState();
    }
    if (y == 97) {
      if (x == 0 && (z == -12 || z == 116 || z == 186))
        return NetContent.TERMINAL.get().defaultBlockState();
      for (int i = 0; i < 3; i++)
        if (x == NetRules.RELAY_X[i] && z == NetRules.RELAY_Z[i])
          return NetContent.RELAY.get().defaultBlockState();
      if (x == 0 && z == 268) return NetContent.CORE.get().defaultBlockState();
    }
    // Repeated server spires have a solid base and a recessed luminous cap.
    for (int i = 0; i < SPIRE_X.length; i++) {
      int dx = Math.abs(x - SPIRE_X[i]), dz = Math.abs(z - SPIRE_Z[i]), top = SPIRE_TOP[i];
      if (dx <= 5 && dz <= 5 && y <= top) {
        if (y == top && dx <= 3 && dz <= 3) return Blocks.SEA_LANTERN.defaultBlockState();
        return dx == 5 || dz == 5
            ? Blocks.DEEPSLATE_TILES.defaultBlockState()
            : Blocks.BLACK_CONCRETE.defaultBlockState();
      }
    }
    return Blocks.AIR.defaultBlockState();
  }

  @Override
  public CompletableFuture<ChunkAccess> fillFromNoise(
      Blender b, RandomState r, StructureManager structures, ChunkAccess chunk) {
    var pos = new BlockPos.MutableBlockPos();
    var a = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
    var c = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
    int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
    if ((Math.abs(bx) > 128 && NetRules.arenaOrigin(bx) == 0) || bz < -64 || bz > 304)
      return CompletableFuture.completedFuture(chunk);
    for (int x = 0; x < 16; x++)
      for (int z = 0; z < 16; z++)
        for (int y = 94; y <= 144; y++) {
          var state = at(bx + x, y, bz + z);
          if (state.isAir()) continue;
          chunk.setBlockState(pos.set(bx + x, y, bz + z), state, false);
          a.update(x, y, z, state);
          c.update(x, y, z, state);
        }
    return CompletableFuture.completedFuture(chunk);
  }

  @Override
  public int getBaseHeight(
      int x, int z, Heightmap.Types type, LevelHeightAccessor l, RandomState r) {
    for (int y = 144; y >= 94; y--) if (!at(x, y, z).isAir()) return y + 1;
    return 0;
  }

  @Override
  public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor l, RandomState r) {
    var a = new BlockState[256];
    for (int y = 0; y < a.length; y++) a[y] = at(x, y, z);
    return new NoiseColumn(0, a);
  }

  @Override
  public int getSpawnHeight(LevelHeightAccessor l) {
    return 97;
  }

  @Override
  public int getGenDepth() {
    return 256;
  }
}
