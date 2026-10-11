package net.ramslayer.sreversupermod;

import net.fabricmc.api.ClientModInitializer;
import net.ramslayer.sreversupermod.item.potatohoe.PotatoHoeClient;

public class SreverSuperModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PotatoHoeClient.register();
    }
}
