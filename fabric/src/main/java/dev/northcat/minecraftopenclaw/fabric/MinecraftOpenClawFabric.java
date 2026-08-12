package dev.northcat.minecraftopenclaw.fabric;

import dev.northcat.minecraftopenclaw.MinecraftOpenClaw;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public final class MinecraftOpenClawFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
            MinecraftOpenClaw.registerCommands(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> MinecraftOpenClaw.serverStarted());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> MinecraftOpenClaw.serverStopped());
    }
}
