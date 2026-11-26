package fr.vengelis.industrialfacilities.production;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

final class CreativeEnergyGeneratorEntity extends BlockEntity implements IEnergyStorage {
    private final List<BlockCapabilityCache<IEnergyStorage, Direction>> neighbours = new ArrayList<>(6);

    CreativeEnergyGeneratorEntity(BlockPos pos, BlockState state) {
        super(ProductionContent.creativeGenerator, pos, state);
    }

    void supplyNeighbours(ServerLevel level) {
        if (neighbours.isEmpty()) {
            for (Direction side : Direction.values()) {
                neighbours.add(BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, level,
                        worldPosition.relative(side), side.getOpposite()));
            }
        }
        for (var neighbour : neighbours) {
            IEnergyStorage receiver = neighbour.getCapability();
            if (receiver != null && receiver.canReceive()) receiver.receiveEnergy(Integer.MAX_VALUE, false);
        }
    }

    @Override public boolean canExtract() { return !isRemoved(); }
    @Override public int extractEnergy(int requested, boolean simulate) {
        return canExtract() ? Math.max(0, requested) : 0;
    }
    @Override public int getEnergyStored() { return canExtract() ? Integer.MAX_VALUE : 0; }
    @Override public int getMaxEnergyStored() { return Integer.MAX_VALUE; }
    @Override public boolean canReceive() { return false; }
    @Override public int receiveEnergy(int amount, boolean simulate) { return 0; }
}
