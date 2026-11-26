package fr.vengelis.industrialfacilities.client.compat.jei;

import fr.vengelis.industrialfacilities.fabricator.FabricatorRecipe;
import java.util.function.Function;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

final class FabricatorRecipeCategory<T extends Recipe<?>> implements IRecipeCategory<RecipeHolder<T>> {
    private static final int COLUMNS = 4;
    private static final int OUTPUT_X = 148;
    private static final int OUTPUT_Y = 16;
    private final IDrawable icon;
    private final IDrawable arrow;

    private final RecipeType<RecipeHolder<T>> type;
    private final Block station;
    private final Function<T, FabricatorRecipe> specification;

    FabricatorRecipeCategory(IGuiHelper guiHelper, RecipeType<RecipeHolder<T>> type, Block station, Function<T, FabricatorRecipe> specification) {
        this.type = type;
        this.station = station;
        this.specification = specification;
        icon = guiHelper.createDrawableItemLike(station);
        arrow = guiHelper.getRecipeArrow();
    }

    @Override
    public RecipeType<RecipeHolder<T>> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return station.getName();
    }

    @Override public int getWidth() { return 172; }
    @Override public int getHeight() { return 60; }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public ResourceLocation getRegistryName(RecipeHolder<T> recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<T> recipe, IFocusGroup focuses) {
        FabricatorRecipe spec = specification.apply(recipe.value());
        // The item slots make the recipe searchable. Counts are drawn separately so totals above a stack fit.
        int i = 0;
        for (var item : spec.requirements().keySet()) {
            builder.addInputSlot(inputX(i), inputY(i)).setStandardSlotBackground().addItemStack(new ItemStack(item));
            i++;
        }
        builder.addOutputSlot(OUTPUT_X, OUTPUT_Y).setOutputSlotBackground()
            .addItemStack(spec.output().copyWithCount(1));
    }

    @Override
    public void draw(RecipeHolder<T> recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        FabricatorRecipe spec = specification.apply(recipe.value());
        arrow.draw(graphics, 119, OUTPUT_Y + (16 - arrow.getHeight()) / 2);
        int i = 0;
        for (int count : spec.requirements().values()) {
            drawCount(graphics, count, inputX(i), inputY(i));
            i++;
        }
        drawCount(graphics, spec.output().getCount(), OUTPUT_X, OUTPUT_Y);
    }

    private static int inputX(int index) { return 8 + index % COLUMNS * 30; }
    private static int inputY(int index) { return 1 + index / COLUMNS * 30; }

    private static void drawCount(GuiGraphics graphics, int count, int x, int y) {
        var font = Minecraft.getInstance().font;
        String text = Integer.toString(count);
        graphics.drawString(font, text, x + 8 - font.width(text) / 2, y + 20, 0xff404040, false);
    }
}
