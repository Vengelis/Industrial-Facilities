package fr.vengelis.industrialfacilities.production;

import com.mojang.serialization.*;
import fr.vengelis.industrialfacilities.fabricator.FabricatorRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import java.util.*;

public record ProductionRecipe(FabricatorRecipe specification) implements Recipe<RecipeInput> {
    private static boolean supported(FabricatorRecipe r) {
        return r.materials().size() <= MachineEntity.INPUTS && r.materials().stream().allMatch(m -> m.count() <= m.item().getDefaultMaxStackSize())
                && Arrays.stream(Station.values()).anyMatch(s -> s.id.equals(r.category()));
    }
    public static final RecipeSerializer<ProductionRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<ProductionRecipe> codec = FabricatorRecipe.CODEC.flatXmap(
                r -> supported(r) ? DataResult.success(new ProductionRecipe(r)) : DataResult.error(() -> "Invalid station or inputs"),
                r -> DataResult.success(r.specification));
        private final StreamCodec<RegistryFriendlyByteBuf, ProductionRecipe> stream =
                new FabricatorRecipe.Serializer().streamCodec().map(ProductionRecipe::new, ProductionRecipe::specification);
        public MapCodec<ProductionRecipe> codec() { return codec; }
        public StreamCodec<RegistryFriendlyByteBuf, ProductionRecipe> streamCodec() { return stream; }
    };
    public static List<RecipeHolder<ProductionRecipe>> catalogue(Level level, Station station) {
        return level.getRecipeManager().getAllRecipesFor(ProductionContent.recipes).stream()
                .filter(h -> h.value().specification.category().equals(station.id))
                .sorted(Comparator.comparing(RecipeHolder::id)).toList();
    }
    public boolean matches(RecipeInput slots, Level level) {
        var materials = specification.materials();
        if (slots.size() < materials.size()) return false;
        for (int i = 0; i < materials.size(); i++) {
            var need = materials.get(i);
            if (!slots.getItem(i).is(need.item()) || slots.getItem(i).getCount() < need.count()) return false;
        }
        return true;
    }
    public ItemStack assemble(RecipeInput slots, HolderLookup.Provider lookup) { return specification.output(); }
    public boolean canCraftInDimensions(int w, int h) { return true; }
    public ItemStack getResultItem(HolderLookup.Provider lookup) { return specification.output(); }
    public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    public RecipeType<?> getType() { return ProductionContent.recipes; }
    public boolean isSpecial() { return true; }
}
