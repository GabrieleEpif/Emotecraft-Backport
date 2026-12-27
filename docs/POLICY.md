# Configuration

Run the game or dedicated server once to create `config/emotecraft.json`. Close it before editing the file. Keep a backup of the previous configuration and any custom emote directory. JSON Boolean values are lowercase and unquoted. Both policy switches default to `false` and are file-only settings.

| Setting | Default | Scope | Effect |
| --- | --- | --- | --- |
| `allowLocalEmotes` | `false` | Client | Enables loading, watching and importing personal files. |
| `restrictToServerEmotes` | `false` | Server | Uses only emotes from the approved server library for player requests. |
| `loadbuiltin` | `true` | Both | Makes the eleven bundled emotes available, including as approved server entries. |
| `emotesDirectory` | `"emotes"` | Both | Selects the base emote directory relative to the instance. |
| `emotesFolderOnLogicalServer` | `true` dedicated, `false` client | Server | Includes the root emote folder in addition to its server subfolder. |
| `oldChooseWheel` | `false` | Client | Restores the circular picker in place of the square layout. |

## Client

[Default configuration](examples/client-default.json) · [Local imports enabled](examples/client-local.json)

Personal files are left untouched when disabled. Built-in and server-provided entries still follow their own settings. Wheel assignments, shortcuts and favourites refer to UUIDs. An unavailable entry may show as `INVALID` until the original is available again. Enabling local emotes allows files and folders to be dropped on the emote menu. Preserve matching filenames for optional sidecar assets. Keep originals backed up.

## Dedicated server

[Default configuration](examples/server-default.json) · [Restricted library](examples/server-restricted.json)

For an explicit allowlist, use the restricted example. It enables `restrictToServerEmotes` and disables both `loadbuiltin` and `emotesFolderOnLogicalServer`. Place approved files in `emotes/server`. An empty approved library then rejects all ordinary player requests.

Restart after changing configuration. After adding or removing files, use `/emotes reload` with the appropriate permission and wait for the server library to be ready. Only the server's copy is played for an approved UUID. Client-side timing and animation content do not override it. The policy controls what the server relays. It cannot stop a modified client from displaying an independent local pose. Administrative commands have separate permissions.

## Upgrading and recovery

Keep explicit choices when upgrading. Missing policy keys use the disabled defaults, including for old 2.2.7 configurations. A settings reset returns both policies to their defaults. Back up files before migrating, as obsolete keys may disappear on save. If JSON parsing fails, stop and restore a valid backup before saving or resetting the in-memory defaults. Restore matching copies of the JARs and configuration to roll back.
