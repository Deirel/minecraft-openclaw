package dev.northcat.minecraftopenclaw.forge;

import dev.northcat.minecraftopenclaw.MinecraftOpenClaw;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;

@Mod(MinecraftOpenClaw.MOD_ID)
public final class MinecraftOpenClawForge {
    public MinecraftOpenClawForge() {
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(this::serverStarted);
        MinecraftForge.EVENT_BUS.addListener(this::serverStopped);
    }

    private void registerCommands(RegisterCommandsEvent event) {
        MinecraftOpenClaw.registerCommands(event.getDispatcher());
    }

    private void serverStarted(ServerStartedEvent event) {
        MinecraftOpenClaw.serverStarted();
    }

    private void serverStopped(ServerStoppedEvent event) {
        MinecraftOpenClaw.serverStopped();
    }
}
