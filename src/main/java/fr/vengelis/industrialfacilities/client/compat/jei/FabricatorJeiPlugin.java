package fr.vengelis.industrialfacilities.client.compat.jei;

import fr.vengelis.industrialfacilities.IndustrialFacilitiesMod;
import fr.vengelis.industrialfacilities.fabricator.FabricatorRecipe;
import fr.vengelis.industrialfacilities.fabricator.FabricatorRecipes;
import fr.vengelis.industrialfacilities.production.ProductionRecipe;
import fr.vengelis.industrialfacilities.production.Station;
import java.util.EnumMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import fr.vengelis.industrialfacilities.init.IndustrialFacilitiesModBlocks;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class FabricatorJeiPlugin implements IModPlugin {
    static final RecipeType<RecipeHolder<FabricatorRecipe>> TYPE = RecipeType.createRecipeHolderType(FabricatorRecipes.ID);
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(IndustrialFacilitiesMod.MODID, "jei_plugin");
    private final EnumMap<Station, RecipeType<RecipeHolder<ProductionRecipe>>> stations = new EnumMap<>(Station.class);

    public FabricatorJeiPlugin() {
        for (Station station : Station.values()) stations.put(station, RecipeType.createRecipeHolderType(id(station)));
    }
    private static ResourceLocation id(Station station) {
        return ResourceLocation.fromNamespaceAndPath(IndustrialFacilitiesMod.MODID, station.registryName());
    }
    private static Block block(Station station) { return BuiltInRegistries.BLOCK.get(id(station)); }

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new FabricatorRecipeCategory<>(gui, TYPE, IndustrialFacilitiesModBlocks.FABRICATOR.get(), recipe -> recipe));
        stations.forEach((station, type) -> registration.addRecipeCategories(new FabricatorRecipeCategory<>(
                gui, type, block(station), ProductionRecipe::specification)));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            registration.addRecipes(TYPE, FabricatorRecipes.all(level));
            stations.forEach((station, type) -> registration.addRecipes(type, ProductionRecipe.catalogue(level, station)));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(TYPE, IndustrialFacilitiesModBlocks.FABRICATOR.get());
        stations.forEach((station, type) -> registration.addRecipeCatalysts(type, block(station)));
    }
}
