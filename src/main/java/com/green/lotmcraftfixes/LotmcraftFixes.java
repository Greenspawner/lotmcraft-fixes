package com.green.lotmcraftfixes;

import com.green.lotmcraftfixes.passives.DisabledPassives;
import com.green.lotmcraftfixes.settings.FixSettings;
import com.green.lotmcraftfixes.ritual.ArtifactShatteringRitual;
import com.green.lotmcraftfixes.ritual.CorruptionPurificationRitual;
import de.jakob.lotm.beyonders.rituals.RitualResultRegistry;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.common.Mod;

@Mod(LotmcraftFixes.MODID)
public class LotmcraftFixes {
    public static final String MODID = "lotmcraft_fixes";

    public LotmcraftFixes(IEventBus modEventBus) {
        modEventBus.addListener(RequiredOnClient::register);
        modEventBus.addListener(LotmcraftFixes::commonSetup);
        DisabledPassives.init(modEventBus);
        FixSettings.init(modEventBus);
        com.green.lotmcraftfixes.stacking.StackPrompt.init(modEventBus);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            RitualResultRegistry.register(ArtifactShatteringRitual.TYPE, new ArtifactShatteringRitual());
            RitualResultRegistry.register(CorruptionPurificationRitual.TYPE, new CorruptionPurificationRitual());
        });
    }
}