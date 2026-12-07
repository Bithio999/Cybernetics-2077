package dev.cybernetics2077.net;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class NetNodeBlock extends HorizontalDirectionalBlock {
  public static final MapCodec<NetNodeBlock> CODEC =
      RecordCodecBuilder.mapCodec(
          i ->
              i.group(
                      propertiesCodec(),
                      com.mojang.serialization.Codec.STRING.fieldOf("kind").forGetter(b -> b.kind))
                  .apply(i, NetNodeBlock::new));
  private final String kind;

  public NetNodeBlock(Properties p, String kind) {
    super(p);
    this.kind = kind;
    registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
  }

  @Override
  protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
    return CODEC;
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
    b.add(FACING);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext c) {
    return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
  }

  @Override
  protected BlockState rotate(BlockState s, Rotation r) {
    return s.setValue(FACING, r.rotate(s.getValue(FACING)));
  }

  @Override
  protected BlockState mirror(BlockState s, Mirror m) {
    return s.rotate(m.getRotation(s.getValue(FACING)));
  }

  @Override
  protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
    return Block.box(1, 0, 1, 15, 16, 15);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player p, BlockHitResult hit) {
    if (p instanceof ServerPlayer player) {
      if (level.dimension() == NetContent.NET) NetRuntime.node(player, pos);
      else if (kind.equals("terminal")) NetNetwork.open(player, pos);
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }
}
