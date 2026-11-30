package dev.swiftly;

import net.fabricmc.api.ClientModInitializer;

public final class SwiftlyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SwiftlyConfig.load();
    }
}