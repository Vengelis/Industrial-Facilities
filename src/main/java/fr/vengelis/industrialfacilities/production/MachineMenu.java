package fr.vengelis.industrialfacilities.production;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class MachineMenu extends AbstractContainerMenu {
    final MachineEntity machine;
    final Station station;
    final List<RecipeHolder<ProductionRecipe>> choices;
    final ContainerData status;
    MachineMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, buf.readEnum(Station.class));
    }
    MachineMenu(int id, Inventory inv, MachineEntity entity) {
        this(id, inv, entity, entity.station);
    }
    private MachineMenu(int id, Inventory inv, MachineEntity entity, Station type) {
        super(ProductionContent.menu, id);
        machine = entity;
        station = type;
        choices = entity == null ? ProductionRecipe.catalogue(inv.player.level(), type) : entity.recipes();
        status = entity == null ? new SimpleContainerData(5) : new ContainerData() {
            public int getCount() { return 5; }
            public void set(int index, int value) {}
            public int get(int index) {
                return switch (index) {
                    case 0 -> entity.selectedIndex();
                    case 1 -> entity.progress;
                    case 2 -> entity.formed ? 1 : 0;
                    case 3 -> entity.energy & 0xffff;
                    case 4 -> entity.energy >>> 16;
                    default -> 0;
                };
            }
        };
        addDataSlots(status);
        ItemStackHandler slots = entity == null ? new ItemStackHandler(4) : entity.inventory;
        for (int i = 0; i < MachineEntity.INPUTS; i++) addSlot(new SlotItemHandler(slots, i, 34 + 19*i, 67));
        addSlot(new SlotItemHandler(slots, MachineEntity.OUTPUT, 176, 67) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col + row*9 + 9, 31 + 18*col, 110 + row*18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 31 + 18*col, 168));
    }
    int energy() { return (status.get(4) << 16) | (status.get(3) & 0xffff); }
    @Override public boolean stillValid(Player player) {
        return machine == null || (!machine.isRemoved() && player.level().getBlockEntity(machine.getBlockPos()) == machine
                && player.canInteractWithBlock(machine.getBlockPos(), 4));
    }
    @Override public boolean clickMenuButton(Player player, int index) {
        return machine != null && stillValid(player) && choices == machine.recipes() && machine.select(index);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack source = slot.getItem(), original = source.copy();
        boolean moved = index <= MachineEntity.OUTPUT
                ? moveItemStackTo(source, 4, slots.size(), true)
                : moveItemStackTo(source, 0, MachineEntity.INPUTS, false);
        if (!moved) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, source);
        return original;
    }
}
