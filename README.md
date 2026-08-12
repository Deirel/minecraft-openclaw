# Minecraft OpenClaw PoC

A small server-side mod for Minecraft Java `1.20.1`. The same JAR loads on Fabric and Forge. When an integrated or dedicated server starts, it launches the already-configured local OpenClaw Gateway. `/claw <message>` sends a chat turn to the Gateway and supplies a read-only `minecraft_context` tool with the invoking player's current state.

The context contains player name/UUID, position, dimension, health/hunger, aggregated inventory, biome, block below, time/weather, and nearby entity counts. The mod exposes no game-action tools.

## Supported platforms

- Minecraft `1.20.1`, Java 17
- Fabric Loader `0.17.2` with Fabric API `0.92.11+1.20.1`
- Forge `47.4.10` or newer `47.x`

## Configure OpenClaw

Install and configure OpenClaw with a working default agent before starting Minecraft:

```sh
openclaw config set gateway.mode local
openclaw config set gateway.bind loopback
openclaw config set gateway.auth.mode token
openclaw config set gateway.http.endpoints.chatCompletions.enabled true
export OPENCLAW_GATEWAY_TOKEN="$(openssl rand -hex 32)"
export OPENCLAW_BIN="$(command -v openclaw)"
```

Launch Minecraft from the same terminal environment so the game inherits both variables. The token is only sent as an HTTP bearer header over `127.0.0.1`; it is not stored in a world or sent through chat.

## Build

```sh
./gradlew build
```

Use the universal artifact:

```text
build/forgix/minecraft_openclaw-0.2.0-1.20.1-fabric-forge.jar
```

Put that single JAR in the instance's `mods/` directory. Fabric installations also need the matching Fabric API JAR; Forge needs no additional mod dependency.

Development runs remain loader-specific:

```sh
./gradlew :fabric:runClient
./gradlew :forge:runClient
```

Load a world and run:

```text
/claw What should I do with what I am carrying?
```

Gateway output is written into the Minecraft process log. A Gateway process started by the mod is stopped with the world/server. If one is already listening on port `18789`, the extra process exits and the existing Gateway handles the request.

## Project layout

- `common/` contains the OpenClaw client, command, and game-context code.
- `fabric/` and `forge/` contain only loader lifecycle wiring and metadata.
- Forgix combines both loader artifacts without adding a runtime dependency.

Only `1.20.1` is released now. The loader split keeps future Minecraft versions practical: add and validate another version-specific build using the same three-module shape, then publish its own Fabric+Forge universal JAR. If several versions later need one download, Forgix also supports a multiversion merge, but that should only be enabled after every version-specific JAR passes both loader launches independently.

## Scope

This proof has no settings screen, persistent chat UI, custom OpenClaw plugin, game actions, or compatibility layer beyond Fabric and Forge for Minecraft `1.20.1`.
