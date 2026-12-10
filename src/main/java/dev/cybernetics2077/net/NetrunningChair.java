package dev.cybernetics2077.net;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Two-cell reclining chair. Its console is built in, with no ticking block entity. */
public final class NetrunningChair extends HorizontalDirectionalBlock {
  public static final MapCodec<NetrunningChair> CODEC = simpleCodec(NetrunningChair::new);
  public static final BooleanProperty FOOT = BooleanProperty.create("foot");

  public NetrunningChair(Properties p) {
    super(p);
    registerDefaultState(
        stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FOOT, false));
  }

  @Override
  protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
    return CODEC;
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
    b.add(FACING, FOOT);
  }

  public static BlockPos root(Level l, BlockPos pos) {
    var s = l.getBlockState(pos);
    return s.getBlock() instanceof NetrunningChair && s.getValue(FOOT)
        ? pos.relative(s.getValue(FACING).getOpposite())
        : pos;
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext c) {
    var facing = c.getHorizontalDirection().getOpposite();
    var next = c.getClickedPos().relative(facing);
    return c.getLevel().getWorldBorder().isWithinBounds(next)
            && c.getLevel()
                .getBlockState(c.getClickedPos().below())
                .isFaceSturdy(c.getLevel(), c.getClickedPos().below(), Direction.UP)
            && c.getLevel()
                .getBlockState(next.below())
                .isFaceSturdy(c.getLevel(), next.below(), Direction.UP)
            && c.getLevel().getBlockState(next).canBeReplaced(c)
            && c.getLevel().getBlockState(c.getClickedPos().above()).canBeReplaced(c)
            && c.getLevel().getBlockState(next.above()).canBeReplaced(c)
        ? defaultBlockState().setValue(FACING, facing)
        : null;
  }

  @Override
  public void setPlacedBy(Level l, BlockPos pos, BlockState s, LivingEntity e, ItemStack stack) {
    if (!l.isClientSide) l.setBlock(pos.relative(s.getValue(FACING)), s.setValue(FOOT, true), 3);
  }

  @Override
  public BlockState playerWillDestroy(Level l, BlockPos pos, BlockState s, Player p) {
    if (!l.isClientSide && s.getValue(FOOT)) {
      var head = root(l, pos);
      var other = l.getBlockState(head);
      if (other.is(this) && !other.getValue(FOOT)) l.destroyBlock(head, !p.isCreative(), p);
    }
    return super.playerWillDestroy(l, pos, s, p);
  }

  @Override
  protected BlockState updateShape(
      BlockState s,
      Direction d,
      BlockState other,
      LevelAccessor l,
      BlockPos pos,
      BlockPos otherPos) {
    Direction partner = s.getValue(FOOT) ? s.getValue(FACING).getOpposite() : s.getValue(FACING);
    if (d == partner
        && (!other.is(this)
            || other.getValue(FOOT) == s.getValue(FOOT)
            || other.getValue(FACING) != s.getValue(FACING))) return Blocks.AIR.defaultBlockState();
    return super.updateShape(s, d, other, l, pos, otherPos);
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
    return s.getValue(FOOT) ? Block.box(2, 0, 2, 14, 7, 14) : Block.box(1, 0, 1, 15, 16, 15);
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
    if (p instanceof ServerPlayer server) NetNetwork.open(server, root(l, pos));
    return InteractionResult.sidedSuccess(l.isClientSide);
  }
}
