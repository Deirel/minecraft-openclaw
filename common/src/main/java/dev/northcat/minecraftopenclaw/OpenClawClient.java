package dev.northcat.minecraftopenclaw;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

final class OpenClawClient {
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(3))
        .build();
    private static final URI ENDPOINT = URI.create("http://127.0.0.1:18789/v1/chat/completions");
    private static final String SYSTEM_PROMPT = "You are a concise Minecraft assistant. "
        + "Use the read-only minecraft_context tool, never claim to change the game, and do not request secrets.";

    private OpenClawClient() {}

    static String ask(String playerMessage, JsonObject context) {
        try {
            JsonArray messages = new JsonArray();
            messages.add(message("system", SYSTEM_PROMPT));
            messages.add(message("user", playerMessage));

            JsonObject first = post(request(messages, pinnedToolChoice()));
            JsonObject assistant = first.getAsJsonArray("choices").get(0).getAsJsonObject()
                .getAsJsonObject("message");
            JsonArray calls = assistant.getAsJsonArray("tool_calls");
            if (calls == null || calls.isEmpty()) throw new IllegalStateException("Agent did not request game context");

            JsonObject call = calls.get(0).getAsJsonObject();
            String callId = call.get("id").getAsString();
            String function = call.getAsJsonObject("function").get("name").getAsString();
            if (!"minecraft_context".equals(function)) throw new IllegalStateException("Unexpected tool: " + function);

            messages.add(assistant);
            JsonObject result = message("tool", GSON.toJson(context));
            result.addProperty("tool_call_id", callId);
            messages.add(result);
            return extractText(post(request(messages, "none")));
        } catch (Exception error) {
            throw new IllegalStateException(error.getMessage(), error);
        }
    }

    private static JsonObject request(JsonArray messages, Object toolChoice) {
        JsonObject body = new JsonObject();
        body.addProperty("model", "openclaw/default");
        body.addProperty("max_completion_tokens", 500);
        body.add("messages", messages);
        body.add("tools", tools());
        if (toolChoice instanceof String text) body.addProperty("tool_choice", text);
        else body.add("tool_choice", (JsonObject) toolChoice);
        return body;
    }

    private static JsonObject post(JsonObject body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(ENDPOINT)
            .timeout(Duration.ofMinutes(2))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)));
        String token = System.getenv("OPENCLAW_GATEWAY_TOKEN");
        if (token != null && !token.isBlank()) request.header("Authorization", "Bearer " + token);

        HttpResponse<String> response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("Gateway returned HTTP " + response.statusCode() + ": " + response.body());
        }
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private static String extractText(JsonObject response) {
        return response.getAsJsonArray("choices").get(0).getAsJsonObject()
            .getAsJsonObject("message").get("content").getAsString();
    }

    private static JsonObject message(String role, String content) {
        JsonObject message = new JsonObject();
        message.addProperty("role", role);
        message.addProperty("content", content);
        return message;
    }

    private static JsonObject pinnedToolChoice() {
        JsonObject function = new JsonObject();
        function.addProperty("name", "minecraft_context");
        JsonObject choice = new JsonObject();
        choice.addProperty("type", "function");
        choice.add("function", function);
        return choice;
    }

    private static JsonArray tools() {
        JsonObject schema = new JsonObject();
        schema.addProperty("type", "object");
        schema.add("properties", new JsonObject());
        schema.add("required", new JsonArray());

        JsonObject function = new JsonObject();
        function.addProperty("name", "minecraft_context");
        function.addProperty("description", "Read the current player's identity, position, dimension, status, inventory, and nearby world summary.");
        function.add("parameters", schema);

        JsonObject tool = new JsonObject();
        tool.addProperty("type", "function");
        tool.add("function", function);
        JsonArray tools = new JsonArray();
        tools.add(tool);
        return tools;
    }
}
