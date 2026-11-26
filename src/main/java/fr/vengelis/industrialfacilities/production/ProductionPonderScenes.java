package fr.vengelis.industrialfacilities.production;

import fr.vengelis.industrialfacilities.IndustrialFacilitiesMod;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

final class ProductionPonderScenes implements PonderPlugin {
    private static final int CAPTION = 80;
    private static final BlockPos CONTROLLER = new BlockPos(2, 1, 1);
    private static final BlockPos INPUT = CONTROLLER.west();
    private static final BlockPos OUTPUT = CONTROLLER.east();
    private static final BlockPos ENERGY = CONTROLLER.south(2);

    static void register() {
        PonderIndex.addPlugin(new ProductionPonderScenes());
    }

    @Override public String getModId() { return IndustrialFacilitiesMod.MODID; }

    @Override public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        registerShell(helper, Station.ARC, "arc_furnace");
        registerShell(helper, Station.MIXER, "road_mixer");
    }

    private static void registerShell(PonderSceneRegistrationHelper<ResourceLocation> helper, Station station, String name) {
        helper.forComponents(ProductionContent.id(station.id), ProductionContent.id(ProductionContent.CASING),
                ProductionContent.id(ProductionContent.HATCH), ProductionContent.id(ProductionContent.ENERGY))
                .addStoryBoard(name, (scene, util) -> assemble(scene, util, station, name));
    }

    private static void assemble(SceneBuilder scene, SceneBuildingUtil util, Station station, String name) {
        boolean furnace = station == Station.ARC;
        int height = station.height;
        var select = util.select();
        var world = scene.world();
        scene.title(name, furnace ? "Building the electric arc furnace" : "Building the road mixer");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(furnace ? 0.72f : 0.95f);
        if (furnace) scene.setSceneOffsetY(-1.4f);
        scene.showBasePlate();
        scene.idle(10);

        world.showSection(select.position(CONTROLLER), Direction.DOWN);
        caption(scene, util, CONTROLLER, "Place the controller in the middle of the front edge, facing out.");
        world.showSection(select.position(INPUT), Direction.DOWN);
        world.showSection(select.position(OUTPUT), Direction.DOWN);
        // The saved schematic has its final, valid hatch modes. Show the placement default first.
        world.modifyBlock(OUTPUT, state -> state.setValue(MachineBlock.OUTPUT, false), false);
        scene.overlay().showOutline(PonderPalette.INPUT, "input", select.position(INPUT), CAPTION);
        caption(scene, util, INPUT, "Place one hatch at each front corner. Leave one set to input.");
        scene.overlay().showControls(util.vector().topOf(OUTPUT), Pointing.DOWN, 36).rightClick();
        scene.overlay().showOutline(PonderPalette.OUTPUT, "output", select.position(OUTPUT), CAPTION);
        scene.addKeyframe();
        scene.overlay().showText(CAPTION).text("Right-click the other hatch to switch it to output.")
                .pointAt(util.vector().centerOf(OUTPUT));
        scene.idle(18);
        world.modifyBlock(OUTPUT, state -> state.setValue(MachineBlock.OUTPUT, true), false);
        scene.idle(CAPTION - 10);

        scene.rotateCameraY(180);
        world.showSection(select.fromTo(1, 1, 2, 3, 1, 3).substract(select.position(ENERGY)), Direction.DOWN);
        scene.idle(25);
        world.showSection(select.position(ENERGY), Direction.DOWN);
        caption(scene, util, ENERGY, "Fill the 3 × 3 base. Put an FE input in the centre of the back edge.");
        world.showSection(select.layer(2), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.GREEN, "air", select.position(2, 2, 2), CAPTION);
        caption(scene, util, new BlockPos(2, 2, 2), furnace
                ? "Build five rings of steel casing. Leave the middle of every ring empty."
                : "Build one ring of eight steel casings. Leave the middle empty.");
        for (int y = 3; y < height; y++) {
            world.showSection(select.layer(y), Direction.DOWN);
            scene.idle(8);
        }
        scene.overlay().showOutline(PonderPalette.BLUE, "energy_column", select.fromTo(furnace ? 1 : 2, 1, 3, furnace ? 3 : 2, height - 1, 3), CAPTION);
        caption(scene, util, ENERGY, furnace ? "Place one or more FE inputs anywhere on the rear wall. They feed the same furnace."
                : "At least one FE input is required. Any casing on the rear centre column can hold one.");
        world.showSection(select.layer(height), Direction.DOWN);
        scene.rotateCameraY(-180);
        scene.idle(25);
        caption(scene, util, new BlockPos(2, height, 2), furnace
                ? "Close the roof. This 3 × 3 × 7 furnace uses 54 casings with one FE input."
                : "Close the roof. This 3 × 3 × 3 mixer uses 22 casings with one FE input.");
        caption(scene, util, CONTROLLER, furnace
                ? "Feed wolframite into the input hatch. At 5 MFE/t, the output supplies one tungsten ingot in 10 seconds."
                : "Select a road block at the controller. One grey concrete powder, one gravel and one black dye give four blocks in 3 seconds at 5 kFE/t.");
        scene.markAsFinished();
    }

    private static void caption(SceneBuilder scene, SceneBuildingUtil util, BlockPos target, String fallback) {
        scene.overlay().showText(CAPTION).text(fallback).pointAt(util.vector().centerOf(target)).attachKeyFrame();
        scene.idle(CAPTION + 8);
    }
}
