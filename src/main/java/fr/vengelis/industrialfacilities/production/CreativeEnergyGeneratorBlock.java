package fr.vengelis.industrialfacilities.production;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

final class CreativeEnergyGeneratorBlock extends Block implements EntityBlock {
    CreativeEnergyGeneratorBlock() {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noLootTable());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CreativeEnergyGeneratorEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel server) || type != ProductionContent.creativeGenerator) return null;
        return (world, pos, current, entity) -> ((CreativeEnergyGeneratorEntity) entity).supplyNeighbours(server);
    }
}
