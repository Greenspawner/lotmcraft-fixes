package com.green.lotmcraftfixes;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(LotmcraftFixes.MODID)
public class LotmcraftFixes {
    public static final String MODID = "lotmcraft_fixes";

    public LotmcraftFixes(IEventBus modEventBus) {
        modEventBus.addListener(RequiredOnClient::register);
    }
}