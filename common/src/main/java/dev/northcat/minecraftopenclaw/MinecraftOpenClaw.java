package dev.northcat.minecraftopenclaw;

import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class MinecraftOpenClaw {
    public static final String MOD_ID = "minecraft_openclaw";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static Process gateway;

    private MinecraftOpenClaw() {}

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("claw")
            .then(Commands.argument("message", StringArgumentType.greedyString())
                .executes(context -> ask(
                    context.getSource().getPlayerOrException(),
                    StringArgumentType.getString(context, "message")
                ))));
    }

    public static void serverStarted() {
        if (gateway != null && gateway.isAlive()) return;
        String executable = System.getenv().getOrDefault("OPENCLAW_BIN", "openclaw");
        try {
            gateway = new ProcessBuilder(executable, "gateway", "run", "--bind", "loopback")
                .redirectOutput(ProcessBuilder.Redirect.INHERIT)
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start();
            LOGGER.info("Started local OpenClaw Gateway process");
        } catch (IOException error) {
            LOGGER.error("Could not start OpenClaw Gateway; set OPENCLAW_BIN to its absolute path", error);
        }
    }

    public static void serverStopped() {
        if (gateway != null && gateway.isAlive()) gateway.destroy();
        gateway = null;
    }

    private static int ask(ServerPlayer player, String message) {
        MinecraftServer server = player.getServer();
        JsonObject gameContext = gameContext(player);
        player.sendSystemMessage(Component.literal("[OpenClaw] Thinking..."));

        CompletableFuture.supplyAsync(() -> OpenClawClient.ask(message, gameContext))
            .whenComplete((reply, error) -> server.execute(() -> {
                String text = error == null ? reply : "Request failed: " + rootMessage(error);
                player.sendSystemMessage(Component.literal("[OpenClaw] " + text));
            }));
        return 1;
    }

    private static JsonObject gameContext(ServerPlayer player) {
        JsonObject root = new JsonObject();
        root.addProperty("player_name", player.getGameProfile().getName());
        root.addProperty("player_uuid", player.getUUID().toString());
        root.addProperty("dimension", player.level().dimension().location().toString());

        JsonObject position = new JsonObject();
        position.addProperty("x", player.getX());
        position.addProperty("y", player.getY());
        position.addProperty("z", player.getZ());
        root.add("position", position);

        JsonObject status = new JsonObject();
        status.addProperty("health", player.getHealth());
        status.addProperty("max_health", player.getMaxHealth());
        status.addProperty("hunger", player.getFoodData().getFoodLevel());
        status.addProperty("saturation", player.getFoodData().getSaturationLevel());
        root.add("status", status);

        Map<String, Integer> inventory = new LinkedHashMap<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                inventory.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
            }
        }
        root.add("inventory", mapToJson(inventory));

        BlockPos pos = player.blockPosition();
        JsonObject world = new JsonObject();
        world.addProperty("biome", player.serverLevel().getBiome(pos).unwrapKey()
            .map(key -> key.location().toString()).orElse("unknown"));
        world.addProperty("block_below", BuiltInRegistries.BLOCK.getKey(
            player.serverLevel().getBlockState(pos.below()).getBlock()).toString());
        world.addProperty("day_time", player.serverLevel().getDayTime());
        world.addProperty("raining", player.serverLevel().isRaining());

        Map<String, Integer> nearby = new LinkedHashMap<>();
        for (Entity entity : player.serverLevel().getEntities(
            player, player.getBoundingBox().inflate(16), ignored -> true)) {
            nearby.merge(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(), 1, Integer::sum);
        }
        world.add("nearby_entities_16_blocks", mapToJson(nearby));
        root.add("world", world);
        return root;
    }

    private static JsonObject mapToJson(Map<String, Integer> values) {
        JsonObject json = new JsonObject();
        values.forEach(json::addProperty);
        return json;
    }

    private static String rootMessage(Throwable error) {
        while (error.getCause() != null) error = error.getCause();
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }
}
