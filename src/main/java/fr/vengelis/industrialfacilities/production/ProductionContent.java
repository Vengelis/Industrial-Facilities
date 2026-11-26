package fr.vengelis.industrialfacilities.production;

import java.util.*;
import fr.vengelis.industrialfacilities.IndustrialFacilitiesMod;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = IndustrialFacilitiesMod.MODID)
public final class ProductionContent {
    static final List<String> ORES = List.of("bauxite_ore", "deepslate_bauxite_ore", "cassiterite_ore",
            "deepslate_cassiterite_ore", "deepslate_wolframite_ore");
    static final List<String> ITEMS = List.of("bauxite_chunk", "cassiterite_chunk", "wolframite_chunk",
            "aluminium_ingot", "tin_ingot", "tungsten_ingot", "steel_ingot", "aluminium_dust", "tin_dust",
            "tungsten_dust", "carbon_mix", "transistor");
    static final String CASING = "steel_machine_casing", HATCH = "machine_hatch", ENERGY = "machine_energy_input";
    static final Map<String, Block> blocks = new LinkedHashMap<>();
    static BlockEntityType<MachineEntity> machines;
    static final String CREATIVE_GENERATOR = "creative_energy_generator";
    static BlockEntityType<CreativeEnergyGeneratorEntity> creativeGenerator;
    static MenuType<MachineMenu> menu;
    static final RecipeType<ProductionRecipe> recipes = new RecipeType<>() {
        @Override public String toString() { return id("production").toString(); }
    };
    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(IndustrialFacilitiesMod.MODID, path); }

    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, reg -> {
            for (String ore : ORES) {
                Block base = ore.startsWith("deepslate") ? Blocks.DEEPSLATE_IRON_ORE : Blocks.IRON_ORE;
                blocks.put(ore, new Block(BlockBehaviour.Properties.ofFullCopy(base)));
            }
            blocks.put(CASING, new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)));
            blocks.put(HATCH, new MachineBlock());
            blocks.put(ENERGY, new MachineBlock());
            blocks.put(CREATIVE_GENERATOR, new CreativeEnergyGeneratorBlock());
            for (Station station : Station.values()) blocks.put(station.id, new MachineBlock());
            blocks.forEach((key, block) -> reg.register(id(key), block));
        });
        event.register(Registries.ITEM, reg -> {
            blocks.forEach((key, block) -> reg.register(id(key), new BlockItem(block, new Item.Properties())));
            for (String key : ITEMS) reg.register(id(key), new Item(new Item.Properties()));
        });
        event.register(Registries.BLOCK_ENTITY_TYPE, reg -> {
            Block[] parts = blocks.values().stream().filter(MachineBlock.class::isInstance).toArray(Block[]::new);
            machines = BlockEntityType.Builder.of(MachineEntity::new, parts).build(null);
            reg.register(id("production"), machines);
            creativeGenerator = BlockEntityType.Builder.of(CreativeEnergyGeneratorEntity::new, blocks.get(CREATIVE_GENERATOR)).build(null);
            reg.register(id(CREATIVE_GENERATOR), creativeGenerator);
        });
        event.register(Registries.MENU, reg -> {
            menu = IMenuTypeExtension.create(MachineMenu::new);
            reg.register(id("production"), menu);
        });
        event.register(Registries.RECIPE_TYPE, reg -> reg.register(id("production"), recipes));
        event.register(Registries.RECIPE_SERIALIZER, reg -> reg.register(id("production"), ProductionRecipe.SERIALIZER));
    }
    @SubscribeEvent public static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, machines, (entity, side) -> entity.itemPort());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, machines, (entity, side) -> entity.energyPort());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, creativeGenerator, (entity, side) -> entity);
    }
    @SubscribeEvent public static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().equals(id("industrial_facilities"))) {
            blocks.values().forEach(event::accept);
            ITEMS.forEach(key -> event.accept(BuiltInRegistries.ITEM.get(id(key))));
        }
    }
}
