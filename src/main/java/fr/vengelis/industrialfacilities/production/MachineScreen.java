package fr.vengelis.industrialfacilities.production;

import java.util.*;
import fr.vengelis.industrialfacilities.access.client.TerminalGui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = "industrial_facilities", value = Dist.CLIENT)
public final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int PAGE = 9;
    private static final int RECIPE_Y = 33;
    private int page;
    private Button prev, next;
    @SubscribeEvent public static void register(RegisterMenuScreensEvent e) { e.register(ProductionContent.menu, MachineScreen::new); }
    MachineScreen(MachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 224;
        imageHeight = 192;
        titleLabelX = 14;
        titleLabelY = 9;
        inventoryLabelX = 31;
        inventoryLabelY = 99;
    }
    @Override protected void init() {
        super.init();
        page = menu.status.get(0) / PAGE;
        prev = addRenderableWidget(TerminalGui.button(leftPos+8, topPos+RECIPE_Y-1, 17, 18, Component.literal("‹"), b -> page--));
        next = addRenderableWidget(TerminalGui.button(leftPos+199, topPos+RECIPE_Y-1, 17, 18, Component.literal("›"), b -> page++));
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xffffff, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TerminalGui.MUTED, false);
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        TerminalGui.panel(g, x, y, imageWidth, imageHeight, TerminalGui.DOOR_HEADER);
        prev.active = page > 0;
        next.active = (page+1)*PAGE < menu.choices.size();
        int chosen = menu.status.get(0);
        for (int i = 0; i < PAGE && page*PAGE+i < menu.choices.size(); i++) {
            int index = page*PAGE+i, left = x+32+i*18;
            TerminalGui.slot(g, left, y+RECIPE_Y);
            if (index == chosen)
                g.renderOutline(left-1, y+RECIPE_Y-1, 18, 18, 0xff000000 | TerminalGui.ACCENT);
            g.renderItem(menu.choices.get(index).value().specification().output(), left, y+RECIPE_Y);
        }
        for (var slot : menu.slots) TerminalGui.slot(g, x+slot.x, y+slot.y);
        if (chosen >= 0 && chosen < menu.choices.size()) {
            var r = menu.choices.get(chosen).value().specification();
            g.drawString(font, font.plainSubstrByWidth(r.output().getHoverName().getString(), 201), x+10, y+54, 0xffdde3e6, false);
            for (int i = 0; i < r.materials().size(); i++) {
                var m = r.materials().get(i);
                if (menu.slots.get(i).hasItem()) continue;
                int left = x+34+i*19;
                var ghost = new ItemStack(m.item(), m.count());
                g.renderItem(ghost, left, y+67);
                g.renderItemDecorations(font, ghost, left, y+67);
                g.fill(left, y+67, left+16, y+83, 0x6611171b);
            }
        }
        int bar = menu.status.get(1)*67/menu.station.duration;
        if (menu.station.duration > 1) {
            g.fill(x+99,y+72,x+166,y+78,0xff11171b);
            g.fill(x+99,y+72,x+99+bar,y+78,0xff000000 | TerminalGui.ACCENT);
        } else {
            g.drawCenteredString(font, "→", x+131, y+70, TerminalGui.MUTED);
        }
        if (menu.station.rate > 0) {
            Component text = menu.station.multiblock() && menu.status.get(2)==0 ? tr("incomplete")
                    : Component.literal(String.format(Locale.ROOT, "%,d FE  ·  %,d FE/t", menu.energy(), menu.station.rate));
            g.drawString(font, text, x+10, y+88, TerminalGui.MUTED, false);
        }
    }
    private static Component tr(String key) { return Component.translatable("production.industrial_facilities."+key); }
    private int hoveredChoice(double mx, double my) {
        int x = (int)mx-leftPos-32, y = (int)my-topPos-RECIPE_Y;
        return x >= 0 && x < PAGE*18 && y >= 0 && y < 17 ? page*PAGE+x/18 : -1;
    }
    @Override public boolean mouseClicked(double mx, double my, int button) {
        int index = hoveredChoice(mx,my);
        if (button == 0 && index >= 0 && index < menu.choices.size()) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
            return true;
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g,mx,my,partial);
        int index = hoveredChoice(mx,my);
        if (index >= 0 && index < menu.choices.size()) {
            var r = menu.choices.get(index).value().specification();
            var lines = new ArrayList<Component>();
            lines.add(Component.literal(r.output().getCount()+" × ").append(r.output().getHoverName()));
            for (var m : r.materials()) lines.add(Component.literal(m.count()+" × ").append(m.item().getDescription()));
            g.renderComponentTooltip(font, lines, mx, my);
        } else if (menu.station.multiblock() && mx >= leftPos+8 && mx <= leftPos+215 && my >= topPos+86 && my <= topPos+98) {
            g.renderComponentTooltip(font, List.of(tr("shell_"+menu.station.height), tr("shell_hatches"), tr(menu.station == Station.ARC ? "arc_shell_power" : "shell_power")), mx, my);
        } else renderTooltip(g,mx,my);
    }
}
