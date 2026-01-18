# PriorityQueue

PriorityQueue is a dual-mode **Hytale Dedicated Server** plugin that runs as either a **HUB** (queue manager) or a **GATE** (admission controller) using a single JAR. Drop the built JAR in `mods/` on both servers and switch mode in `mods/PriorityQueue/config.json`.

## Features

- **Single JAR, dual-mode** HUB/GATE with config toggle.
- **Real queue**: players stay connected on the HUB while waiting.
- **Signed transfer tokens** with HMAC-SHA256 and nonce replay protection.
- **Priority queue** ordering by permissions + enqueue time.
- **Native Hytale transfer API**: `PlayerSetupConnectEvent.referToServer(...)` and `PlayerRef.referToServer(...)`.

## Install

1. Build the plugin:
   ```bash
   ./scripts/ci-build.sh
   ```
2. Copy the output JAR to your server:
   ```text
   build/libs/PriorityQueue-<version>.jar
   ```
3. Place it into the server `mods/` folder.
4. Start the server once to generate `mods/PriorityQueue/config.json`.
5. Configure HUB or GATE mode as needed.

> **Note**: The build expects `libs/HytaleServer.jar` to be present for compilation.
> **Note**: The Gradle wrapper can be repaired with `scripts/repair-gradle-wrapper.sh`.

## Configuration

The plugin uses the Hytale config/codec pattern and writes `mods/PriorityQueue/config.json` on first run.

### HUB example
```json
{
  "mode": "HUB",
  "anarchyHost": "YOUR_ANARCHY_HOST",
  "anarchyPort": 5521,
  "sharedSecret": "CHANGE_ME_LONG_RANDOM",
  "tokenTtlSeconds": 30,
  "drainPerSecond": 1,
  "messages": {
    "queued": "Queued for Anarchy. Position: {pos}/{size}",
    "sending": "Sending you to Anarchy...",
    "bounced": "Anarchy is busy. You're still queued. Position: {pos}/{size}"
  },
  "priorities": [
    {"permission": "rank.owner", "weight": 100},
    {"permission": "rank.vip", "weight": 50},
    {"permission": "rank.default", "weight": 0}
  ],
  "fallbackUuids": {
    "ownerUuids": [],
    "vipUuids": []
  }
}
```

### GATE example
```json
{
  "mode": "GATE",
  "hubHost": "YOUR_HUB_HOST",
  "hubPort": 5520,
  "sharedSecret": "CHANGE_ME_LONG_RANDOM",
  "tokenTtlSeconds": 30,
  "allowDirectConnect": false,
  "softCap": 40,
  "hardCap": 50
}
```

## HUB flow

1. Players connect to the HUB and run `/anarchy` to join the queue.
2. The HUB drains the queue (`drainPerSecond`) and transfers players with signed tokens.
3. If a player is redirected back by the GATE, they stay queued and keep their position.

## GATE flow

1. During handshake, the GATE verifies any provided token (HMAC + TTL + nonce + UUID).
2. If no valid token exists, it redirects to the HUB unless direct connect is allowed.
3. Direct connects are gated by `softCap`/`hardCap`.

## Commands

**HUB mode:**
- `/anarchy` — enqueue or show position
- `/queue leave`
- `/queue status`
- `/queue reload` (admin)

## Local testing

1. Run `scripts/repair-gradle-wrapper.sh` once to ensure the wrapper is healthy.
2. Run `./gradlew test build`.

## Security notes

- Transfer payloads are signed with HMAC-SHA256 using `sharedSecret`.
- Tokens expire quickly (`tokenTtlSeconds`) and include nonces for replay protection.

## License

MIT. See [LICENSE](LICENSE).
