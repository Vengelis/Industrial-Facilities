package fr.vengelis.industrialfacilities.production;

import fr.vengelis.industrialfacilities.IndustrialFacilitiesMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = IndustrialFacilitiesMod.MODID, value = Dist.CLIENT)
public final class PonderClientSetup {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("ponder")) event.enqueueWork(() -> ProductionPonderScenes.register());
    }
}
