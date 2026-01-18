# PriorityQueue

PriorityQueue is a dual-mode Hytale Dedicated Server plugin that runs as either a **HUB** (queue manager) or a **TARGET** (capacity gate) using a single JAR. Drop the built JAR in `mods/` and switch mode in the config.

## Features

- **Single JAR, dual-mode** HUB/TARGET with config toggle.
- **Real queue**: players stay connected on the HUB while waiting.
- **Race-free reservations** using short-lived tokens.
- **Signed payloads** with HMAC-SHA256, nonce replay protection, and timestamp skew checks.
- **Transfer API usage**: `PlayerSetupConnectEvent.referToServer` + `PlayerRef.referToServer`.
- **Priority + aging** queue ordering to avoid starvation.
- **Embedded HTTP server** on TARGET for status + reservations.
- **HUB rate limiting** with per-player exponential backoff and global cooldown.

## Install

1. Build the plugin:
   ```bash
   ./gradlew test build
   ```
2. Copy the output JAR to your server:
   ```text
   build/libs/PriorityQueue-<version>.jar
   ```
3. Place it into the server `mods/` folder.
4. Start the server once to generate `PriorityQueue.json`.
5. Configure HUB or TARGET mode as needed.

> **Note**: The build expects `libs/HytaleServer.jar` to be present for compilation.
> **Note**: The Gradle wrapper JAR is not checked in for binary-free repos; run `gradle wrapper` locally if needed.

## Configuration

The plugin uses the Hytale config/codec pattern (`withConfig("PriorityQueue", CODEC)`) and generates defaults on first run.

Example (HUB):
```json
{
  "Mode": "HUB",
  "Security": {
    "SharedSecret": "CHANGE_ME"
  },
  "Hub": {
    "TargetHost": "127.0.0.1",
    "TargetPort": 25566,
    "HubHost": "127.0.0.1",
    "HubPort": 25565,
    "PollIntervalMs": 1500,
    "TransferRetryBaseMs": 1500,
    "TransferRetryMaxMs": 15000,
    "PauseTransfers": false,
    "EtaWindowSamples": 30,
    "MessageCooldownMs": 3000,
    "StatusUrl": "http://127.0.0.1:9010/pq/status",
    "ReserveUrl": "http://127.0.0.1:9010/pq/reserve",
    "HttpTimeoutMs": 1200
  }
}
```

Example (TARGET):
```json
{
  "Mode": "TARGET",
  "Target": {
    "MaxPlayersHard": 60,
    "ReservedSlots": 10,
    "RedirectDirectToHub": true,
    "AllowedSkewMs": 15000,
    "NonceTtlMs": 60000,
    "NonceCacheSize": 20000,
    "ReservationTtlMs": 15000,
    "CleanupIntervalMs": 1000,
    "HttpStatus": {
      "Enabled": true,
      "BindHost": "0.0.0.0",
      "BindPort": 9010
    },
    "StrictMaxHardCap": true
  }
}
```

## HUB flow

1. Players connect to the HUB and join the queue.
2. HUB polls `/pq/status` and requests `/pq/reserve` when capacity exists.
3. HUB transfers players to TARGET via `PlayerRef.referToServer(...)` with a signed payload.
4. If transfer fails or TARGET redirects back, the queue position is preserved according to config.

## TARGET flow

1. Direct joins without eligibility are redirected to HUB during handshake via `PlayerSetupConnectEvent.referToServer(...)`.
2. Reservation tokens are verified and consumed on connect.
3. Public joins are allowed only up to `PublicCap`.

## Permissions

- Admin: `priorityqueue.admin`
- Bypass: `priorityqueue.bypass` (configurable list)

## Commands

**HUB mode:**
- `/pq join` (alias `/priorityqueue`)
- `/pq leave`
- `/pq status`
- `/pq ranks`
- `/pq reload`
- `/pq dump`
- `/pq kick <user>`
- `/pq force <user>`
- `/pq pause on|off`

**TARGET mode:**
- `/pq reload`
- `/pq status`

## Troubleshooting

- **Queue not moving**: check HUB `StatusUrl`/`ReserveUrl`, target HTTP server bind, and shared secret.
- **Immediate redirects**: ensure the player has a valid token or that public capacity is available.
- **Signature failures**: make sure both servers use the same `SharedSecret`.

## License

MIT. See [LICENSE](LICENSE).
