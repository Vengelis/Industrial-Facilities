package fr.vengelis.industrialfacilities.production;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.vengelis.industrialfacilities.IndustrialFacilitiesMod;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = IndustrialFacilitiesMod.MODID, value = Dist.CLIENT)
public final class ProductionShellRenderer implements BlockEntityRenderer<MachineEntity> {
    private record Skin(RenderType wall, RenderType front, RenderType top, RenderType bottom,
                        RenderType animation, int animationRow, boolean emissive) {}
    private static final Skin FURNACE = skin("arc_furnace", "cap", "cap", "melt", 4, true);
    private static final Skin MIXER = skin("road_mixer", "top", "base", "rotor", 1, false);

    private static Skin skin(String folder, String top, String bottom, String animation, int row, boolean emissive) {
        return new Skin(material(folder, "wall"), material(folder, "front"), material(folder, top),
                material(folder, bottom), material(folder, animation), row, emissive);
    }

    private static RenderType material(String folder, String part) {
        return RenderType.entityCutoutNoCull(ProductionContent.id("textures/entity/" + folder + "/" + part + ".png"));
    }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ProductionContent.machines, context -> new ProductionShellRenderer());
    }

    @Override public AABB getRenderBoundingBox(MachineEntity machine) {
        if (machine.station == null || !machine.station.multiblock()) return new AABB(machine.getBlockPos());
        var centre = machine.getBlockPos().relative(machine.getBlockState().getValue(MachineBlock.FACING).getOpposite());
        return new AABB(centre.offset(-1, 0, -1)).expandTowards(2, machine.station.height - 1, 2).inflate(.005);
    }

    @Override public void render(MachineEntity machine, float partial, PoseStack poses, MultiBufferSource buffers,
                                 int light, int overlay) {
        var level = machine.getLevel();
        if (machine.station == null || !machine.station.multiblock() || !machine.formed || level == null) return;
        var front = machine.getBlockState().getValue(MachineBlock.FACING);
        var origin = machine.getBlockPos();
        var centre = origin.relative(front.getOpposite());
        int height = machine.station.height;
        Skin skin = machine.station == Station.MIXER ? MIXER : FURNACE;
        for (Direction face : Direction.values()) {
            boolean cap = face.getAxis().isVertical();
            Direction right = cap ? front.getCounterClockWise() : face.getCounterClockWise();
            Direction down = cap ? front : Direction.DOWN;
            int rows = cap ? 3 : height;
            BlockPos first = cap ? centre.above(face == Direction.UP ? height - 1 : 0).relative(front.getOpposite())
                    : centre.relative(face).above(height - 1);
            first = first.relative(right.getOpposite());
            RenderType surface = face == Direction.UP ? skin.top : face == Direction.DOWN ? skin.bottom
                    : face == front ? skin.front : skin.wall;
            for (int row = 0; row < rows; row++) for (int col = 0; col < 3; col++) {
                BlockPos cell = first.relative(right, col).relative(down, row);
                if (!level.getBlockState(cell).is(ProductionContent.blocks.get(ProductionContent.CASING))) continue;
                var neighbour = cell.relative(face);
                if (level.getBlockState(neighbour).isSolidRender(level, neighbour)) continue;
                BlockPos local = cell.subtract(origin);
                int faceLight = LevelRenderer.getLightColor(level, neighbour);
                tile(buffers.getBuffer(surface), poses.last(), local, face, right, down, .501f,
                        col / 3f, row / (float)rows, 1/3f, 1f/rows, faceLight, overlay);
                if (machine.running && face == front && col == 1 && row == skin.animationRow) {
                    int frame = (int)((level.getGameTime() / 3) % 8);
                    tile(buffers.getBuffer(skin.animation), poses.last(), local, face, right, down, .503f,
                            0, frame / 8f, 1, 1/8f, skin.emissive ? LightTexture.FULL_BRIGHT : faceLight, overlay);
                }
            }
        }
    }

    private static void tile(VertexConsumer vertices, PoseStack.Pose pose, BlockPos cell, Direction normal,
                             Direction right, Direction down, float offset, float u, float v, float du, float dv,
                             int light, int overlay) {
        for (int corner = 0; corner < 4; corner++) {
            int x = corner >= 2 ? 1 : 0;
            int y = corner == 1 || corner == 2 ? 1 : 0;
            float h = x - .5f, k = y - .5f;
            vertices.addVertex(pose, cell.getX()+.5f + normal.getStepX()*offset + right.getStepX()*h + down.getStepX()*k,
                    cell.getY()+.5f + normal.getStepY()*offset + down.getStepY()*k,
                    cell.getZ()+.5f + normal.getStepZ()*offset + right.getStepZ()*h + down.getStepZ()*k)
                    .setColor(-1).setUv(u + du*x, v + dv*y).setOverlay(overlay).setLight(light)
                    .setNormal(pose, normal.getStepX(), normal.getStepY(), normal.getStepZ());
        }
    }
}
