package fr.vengelis.industrialfacilities.production;

import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;

public final class MachineBlock extends Block implements EntityBlock {
    static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    static final BooleanProperty OUTPUT = BooleanProperty.create("output");
    MachineBlock() {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(OUTPUT, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, OUTPUT); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState state, Rotation rot) { return state.setValue(FACING, rot.rotate(state.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return rotate(state, mirror.getRotation(state.getValue(FACING))); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MachineEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != ProductionContent.machines || Station.of(state) == null) return null;
        return (world, pos, current, entity) -> ((MachineEntity) entity).tick();
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof MachineEntity machine) {
            if (machine.station != null) server.openMenu(machine, buf -> buf.writeEnum(machine.station));
            else if (state.is(ProductionContent.blocks.get(ProductionContent.HATCH))) {
                BlockState toggled = state.cycle(OUTPUT);
                level.setBlockAndUpdate(pos, toggled);
                level.invalidateCapabilities(pos);
                player.displayClientMessage(Component.translatable("production.industrial_facilities.hatch_" +
                        (toggled.getValue(OUTPUT) ? "output" : "input")), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState old, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!old.is(next.getBlock()) && level.getBlockEntity(pos) instanceof MachineEntity entity) entity.dropContents();
        super.onRemove(old, level, pos, next, moved);
    }
}
