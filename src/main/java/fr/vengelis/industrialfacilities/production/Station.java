package fr.vengelis.industrialfacilities.production;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

public enum Station {
    ALLOY("alloy_smelter", 25_000, 140, 1),
    ARC("arc_furnace_controller", 5_000_000, 200, 7),
    MIXER("road_mixer_controller", 5_000, 60, 3),
    SIGNS("sign_designer", 0, 1, 1),
    MARKINGS("road_decorator", 0, 1, 1);

    final String id;
    final int rate, duration, height;
    Station(String id, int rate, int duration, int height) {
        this.id = id;
        this.rate = rate;
        this.duration = duration;
        this.height = height;
    }
    int energyCapacity() { return this == ARC ? 1_000_000_000 : rate * 20; }
    boolean multiblock() { return height > 1; }
    public String registryName() { return id; }
    static Station of(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        for (Station machine : values()) if (machine.id.equals(path)) return machine;
        return null;
    }
}
