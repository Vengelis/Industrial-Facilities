package fr.vengelis.industrialfacilities.production;

import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;

/** The controller is the middle of the front bottom row. Both corners are hatches.
 *  The furnace accepts energy across the rear wall, the mixer along its central column. */
final class Shell {
    static boolean inspect(MachineEntity machine) {
        Level level = machine.getLevel();
        Direction front = machine.getBlockState().getValue(MachineBlock.FACING);
        BlockPos origin = machine.getBlockPos();
        var ports = new ArrayList<MachineEntity>();
        int inputs = 0, outputs = 0, power = 0;
        int height = machine.station.height;
        for (int y = 0; y < height; y++) for (int z = 0; z < 3; z++) for (int x = -1; x <= 1; x++) {
            if (x == 0 && y == 0 && z == 0) continue;
            BlockPos pos = origin.relative(front.getClockWise(), x).relative(front.getOpposite(), z).above(y);
            if (!level.hasChunkAt(pos)) return false;
            BlockState s = level.getBlockState(pos);
            if (x == 0 && z == 1 && y > 0 && y < height - 1) {
                if (!s.isAir()) return false;
            } else if (y == 0 && z == 0) {
                if (!s.is(ProductionContent.blocks.get(ProductionContent.HATCH))) return false;
                if (s.getValue(MachineBlock.OUTPUT)) outputs++; else inputs++;
                if (!(level.getBlockEntity(pos) instanceof MachineEntity port)) return false;
                ports.add(port);
            } else if (z == 2 && (x == 0 || machine.station == Station.ARC) && s.is(ProductionContent.blocks.get(ProductionContent.ENERGY))) {
                if (!(level.getBlockEntity(pos) instanceof MachineEntity port)) return false;
                ports.add(port);
                power++;
            } else if (!s.is(ProductionContent.blocks.get(ProductionContent.CASING))) return false;
        }
        if (inputs != 1 || outputs != 1 || power == 0) return false;
        for (var port : ports) if (!port.availableTo(origin)) return false;
        for (var port : ports) port.connect(origin);
        return true;
    }
    static boolean owns(MachineEntity controller, BlockPos pos, boolean power) {
        Direction front = controller.getBlockState().getValue(MachineBlock.FACING);
        BlockPos base = controller.getBlockPos();
        if (power) {
            BlockPos rear = base.relative(front.getOpposite(), 2);
            int width = controller.station == Station.ARC ? 1 : 0;
            int dx = Math.abs(pos.getX() - rear.getX());
            int dz = Math.abs(pos.getZ() - rear.getZ());
            return dx <= width * Math.abs(front.getStepZ()) && dz <= width * Math.abs(front.getStepX())
                    && pos.getY() >= rear.getY() && pos.getY() < rear.getY() + controller.station.height;
        }
        return base.relative(front.getClockWise()).equals(pos) || base.relative(front.getCounterClockWise()).equals(pos);
    }
    private Shell() {}
}
