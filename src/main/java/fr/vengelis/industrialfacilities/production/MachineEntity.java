package fr.vengelis.industrialfacilities.production;

import java.util.List;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.*;

public final class MachineEntity extends BlockEntity implements MenuProvider {
    static final int INPUTS = 3, OUTPUT = INPUTS;
    final Station station;
    int progress, energy;
    boolean formed, running;
    private BlockPos controller;
    private ResourceLocation selected, working;
    private RecipeManager manager;
    private List<RecipeHolder<ProductionRecipe>> catalogue = List.of();
    final ItemStackHandler inventory = new ItemStackHandler(INPUTS + 1) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return accepts(slot, stack); }
    };
    private final RecipeInput ingredients = new RecipeInput() {
        public int size() { return INPUTS; }
        public ItemStack getItem(int index) { return inventory.getStackInSlot(index); }
    };
    MachineEntity(BlockPos pos, BlockState state) {
        super(ProductionContent.machines, pos, state);
        station = Station.of(state);
    }
    List<RecipeHolder<ProductionRecipe>> recipes() {
        if (station != null && level != null && manager != level.getRecipeManager()) {
            manager = level.getRecipeManager();
            catalogue = ProductionRecipe.catalogue(level, station);
        }
        return catalogue;
    }
    boolean automatic() { return station == Station.ALLOY || station == Station.ARC; }
    int selectedIndex() {
        var list = recipes();
        if (automatic() && !inventory.getStackInSlot(0).isEmpty()) {
            for (int i = 0; i < list.size(); i++)
                if (list.get(i).value().specification().materials().getFirst().item() == inventory.getStackInSlot(0).getItem()) return i;
        }
        if (selected != null) for (int i = 0; i < list.size(); i++) if (list.get(i).id().equals(selected)) return i;
        return 0;
    }
    boolean select(int index) {
        if (index < 0 || index >= recipes().size()) return false;
        if (index == selectedIndex()) return true;
        if (automatic() && !inventory.getStackInSlot(0).isEmpty()) return false;
        selected = recipes().get(index).id();
        progress = 0;
        working = null;
        setChanged();
        return true;
    }
    private boolean accepts(int slot, ItemStack stack) {
        if (slot < 0 || slot >= INPUTS || recipes().isEmpty()) return false;
        var options = automatic() ? recipes() : List.of(recipes().get(selectedIndex()));
        for (var entry : options) {
            var needs = entry.value().specification().materials();
            if (slot < needs.size() && stack.is(needs.get(slot).item())) return true;
        }
        return false;
    }
    void tick() {
        boolean previouslyFormed = formed;
        boolean previouslyRunning = running;
        if (!station.multiblock()) formed = true;
        else if (formed || Math.floorMod(level.getGameTime() + worldPosition.asLong(), 10) == 0) formed = Shell.inspect(this);
        running = advanceProduction();
        if (station.multiblock() && (formed != previouslyFormed || running != previouslyRunning)) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }
    private boolean advanceProduction() {
        if (!formed || recipes().isEmpty()) return false;
        var entry = recipes().get(selectedIndex());
        var recipe = entry.value();
        boolean ready = recipe.matches(ingredients, level);
        if (!entry.id().equals(working) || !ready) {
            if (progress != 0) { progress = 0; setChanged(); }
            working = entry.id();
            if (!ready) return false;
        }
        if (energy < station.rate) return false;
        ItemStack result = recipe.specification().output();
        ItemStack stored = inventory.getStackInSlot(OUTPUT);
        if (!stored.isEmpty() && (!ItemStack.isSameItemSameComponents(stored, result)
                || stored.getCount() + result.getCount() > stored.getMaxStackSize())) return false;
        energy -= station.rate;
        if (++progress >= station.duration) {
            var needs = recipe.specification().materials();
            for (int i = 0; i < needs.size(); i++) inventory.extractItem(i, needs.get(i).count(), false);
            inventory.setStackInSlot(OUTPUT, result.copyWithCount(stored.getCount() + result.getCount()));
            progress = 0;
        }
        setChanged();
        return true;
    }
    void connect(BlockPos origin) { controller = origin; }
    boolean availableTo(BlockPos origin) {
        return controller == null || controller.equals(origin) || target(!hatch()) == null;
    }
    private MachineEntity target(boolean power) {
        if (isRemoved()) return null;
        if (station != null) return station.multiblock() ? null : this;
        if (level == null || controller == null || !level.hasChunkAt(controller)) return null;
        if (level.getBlockEntity(controller) instanceof MachineEntity owner && owner.station != null && owner.station.multiblock()
                && owner.formed && Shell.owns(owner, worldPosition, power)) return owner;
        return null;
    }
    private boolean hatch() { return getBlockState().is(ProductionContent.blocks.get(ProductionContent.HATCH)); }
    private boolean outputOnly() { return hatch() && getBlockState().getValue(MachineBlock.OUTPUT); }
    IItemHandler itemPort() { return hatch() || station != null && !station.multiblock() ? items : null; }
    IEnergyStorage energyPort() {
        return station == Station.ALLOY || getBlockState().is(ProductionContent.blocks.get(ProductionContent.ENERGY)) ? power : null;
    }
    private final IItemHandler items = new IItemHandler() {
        public int getSlots() { return hatch() ? (outputOnly() ? 1 : INPUTS) : INPUTS + 1; }
        private int slot(int index) { return outputOnly() ? OUTPUT : index; }
        public int getSlotLimit(int index) { return 64; }
        public ItemStack getStackInSlot(int index) {
            var owner = target(false);
            return owner == null || index < 0 || index >= getSlots() ? ItemStack.EMPTY : owner.inventory.getStackInSlot(slot(index));
        }
        public boolean isItemValid(int index, ItemStack stack) {
            var owner = target(false);
            return owner != null && index >= 0 && index < getSlots() && owner.accepts(slot(index), stack);
        }
        public ItemStack insertItem(int index, ItemStack stack, boolean simulate) {
            var owner = target(false);
            return owner != null && isItemValid(index, stack) ? owner.inventory.insertItem(slot(index), stack, simulate) : stack;
        }
        public ItemStack extractItem(int index, int amount, boolean simulate) {
            var owner = target(false);
            if (owner == null || index < 0 || index >= getSlots() || slot(index) != OUTPUT) return ItemStack.EMPTY;
            return owner.inventory.extractItem(OUTPUT, amount, simulate);
        }
    };
    private final IEnergyStorage power = new IEnergyStorage() {
        public int getMaxEnergyStored() { var owner = target(true); return owner == null ? 0 : owner.station.energyCapacity(); }
        public int getEnergyStored() { var owner = target(true); return owner == null ? 0 : owner.energy; }
        public boolean canReceive() { return true; }
        public boolean canExtract() { return false; }
        public int extractEnergy(int amount, boolean simulate) { return 0; }
        public int receiveEnergy(int amount, boolean simulate) {
            var owner = target(true);
            if (owner == null || amount <= 0) return 0;
            int accepted = Math.min(amount, owner.station.energyCapacity() - owner.energy);
            if (!simulate && accepted > 0) { owner.energy += accepted; owner.setChanged(); }
            return accepted;
        }
    };
    void dropContents() {
        if (level == null || level.isClientSide || station == null) return;
        for (int i = 0; i <= OUTPUT; i++) Containers.dropItemStack(level, worldPosition.getX() + .5,
                worldPosition.getY() + .5, worldPosition.getZ() + .5, inventory.extractItem(i, 64, false));
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup) {
        CompoundTag tag = new CompoundTag();
        if (station != null && station.multiblock()) {
            tag.putBoolean("shellFormed", formed);
            tag.putBoolean("shellRunning", running);
        }
        return tag;
    }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (station == null) return;
        tag.put("inventory", inventory.serializeNBT(lookup));
        tag.putInt("energy", energy);
        tag.putInt("progress", progress);
        if (selected != null) tag.putString("selected", selected.toString());
        if (working != null) tag.putString("working", working.toString());
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        if (station == null) return;
        if (tag.contains("shellFormed")) {
            formed = tag.getBoolean("shellFormed");
            running = tag.getBoolean("shellRunning");
            return;
        }
        if (tag.contains("inventory")) inventory.deserializeNBT(lookup, tag.getCompound("inventory"));
        energy = Math.clamp(tag.getInt("energy"), 0, station.energyCapacity());
        progress = Math.clamp(tag.getInt("progress"), 0, station.duration - 1);
        selected = ResourceLocation.tryParse(tag.getString("selected"));
        working = ResourceLocation.tryParse(tag.getString("working"));
    }
    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new MachineMenu(id, inv, this); }
}
