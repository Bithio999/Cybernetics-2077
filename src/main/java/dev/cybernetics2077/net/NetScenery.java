package dev.cybernetics2077.net;

import dev.cybernetics2077.Cybernetics2077;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Incremental scenery migration, only in loaded Net chunks and only known generated materials. */
@EventBusSubscriber(modid = Cybernetics2077.ID)
public final class NetScenery {
  private static final Map<ServerLevel, ArrayDeque<ChunkPos>> QUEUES = new WeakHashMap<>();
  private static final Map<ServerLevel, Set<Long>> SEEN = new WeakHashMap<>();

  private static void offer(ServerLevel l, ChunkPos p) {
    if (p.getMinBlockZ() < -64
        || p.getMinBlockZ() > 304
        || Math.abs(p.getMinBlockX()) > 128 && NetRules.arenaOrigin(p.getMinBlockX()) == 0) return;
    if (SEEN.computeIfAbsent(l, k -> new HashSet<>()).add(p.toLong()))
      QUEUES.computeIfAbsent(l, k -> new ArrayDeque<>()).add(p);
  }

  public static void prepare(ServerLevel l) {
    for (int cx = -8; cx <= 7; cx++)
      for (int cz = -4; cz <= 19; cz++)
        if (l.getChunkSource().getChunkNow(cx, cz) != null) offer(l, new ChunkPos(cx, cz));
  }

  @SubscribeEvent
  public static void load(net.neoforged.neoforge.event.level.ChunkEvent.Load e) {
    if (e.getLevel() instanceof ServerLevel l && l.dimension() == NetContent.NET)
      offer(l, e.getChunk().getPos());
  }

  @SubscribeEvent
  public static void tick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) {
    if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != NetContent.NET) return;
    var q = QUEUES.get(l);
    if (q == null) return;
    for (int i = 0; i < 2 && !q.isEmpty(); i++) migrate(l, q.removeFirst());
  }

  public static void migrate(ServerLevel l, ChunkPos at) {
    var chunk = l.getChunkSource().getChunkNow(at.x, at.z);
    if (chunk == null) {
      var seen = SEEN.get(l);
      if (seen != null) seen.remove(at.toLong());
      return;
    }
    var p = new BlockPos.MutableBlockPos();
    for (int x = 0; x < 16; x++)
      for (int z = 0; z < 16; z++)
        for (int y = 94; y <= VoraxArena.TOP; y++) {
          p.set(at.getMinBlockX() + x, y, at.getMinBlockZ() + z);
          var old = chunk.getBlockState(p);
          var next = NetChunkGenerator.at(p.getX(), y, p.getZ());
          if (old.equals(next)) continue;
          boolean material =
              old.isAir()
                  || old.is(Blocks.RED_STAINED_GLASS)
                  || old.is(Blocks.BLACK_CONCRETE)
                  || old.is(Blocks.POLISHED_DEEPSLATE)
                  || old.is(Blocks.POLISHED_DEEPSLATE_SLAB)
                  || old.is(Blocks.DEEPSLATE_TILES)
                  || old.is(Blocks.SEA_LANTERN)
                  || old.getBlock() instanceof NetNodeBlock;
          if (material) l.setBlock(p, next, 18);
        }
  }

  @SubscribeEvent
  public static void stop(net.neoforged.neoforge.event.server.ServerStoppedEvent e) {
    QUEUES.clear();
    SEEN.clear();
  }

  private NetScenery() {}
}
