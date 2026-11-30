# Jupiter (IAFEnvoy): a config library, and what Project Nublar can take from it

Scope: the config library Jupiter 2.4.3 (Minecraft 26.1.2 and 26.2, NeoForge and Fabric), its server sync, its "Extra Config System" for other mods' configs, its screens, and its use in Ice and Fire CE. Read as a study for Project Nublar's M0.B00 config. No code is copied. Nothing from the clone was built or run.

Label key: `[v]` verified in source at the stated commit, `[doc]` from README or docs, `[inf]` inference. Every `[v]` links the file at the commit with line numbers. Mechanisms are described in words and steps.

Link bases (GitHub accepts the 7-character commit prefix):

- J = `https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/` followed by a path under it. Resource files use `.../1d4dfc2/src/main/resources/`.
- IAF = `https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/` followed by a path.

Fact about the licence: Jupiter is LGPL-3.0. `[v]` [gradle.properties L10](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/gradle.properties#L10)

---

## Q0. Repository facts

- Branch `main`, commit `1d4dfc2` (2026-08-11, "fix loading loop"), mod version 2.4.3. `[v]` [gradle.properties L8-L10](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/gradle.properties#L8-L10)
- One source tree for both loaders and both Minecraft versions (Stonecutter). `versions/26.2` pins Minecraft 26.2, NeoForge 26.2.0.45-beta, Fabric Loader 0.19.2, Fabric API 0.156.0+26.2, Mod Menu 20.0.1, Cloth Config 26.2.155. `[v]` [versions/26.2/gradle.properties L1-L11](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/versions/26.2/gradle.properties#L1-L11)
- The same source feeds `versions/26.1.2` (NeoForge `[26.1,26.2)`). `[v]` [versions/26.1.2/gradle.properties](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/versions/26.1.2/gradle.properties)
- So Jupiter is built for Minecraft 26.2 and Java 25 (mixin config says `JAVA_25`). `[v]` [jupiter.mixins.json L5](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/resources/jupiter.mixins.json#L5)
- V2 is not compatible with mods built on V1. `[doc]` [README.md](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/README.md). `CHANGELOG.md` is empty. `[v]` (file has 0 lines)
- The docs site (`docs.iafenvoy.com/docs/library/jupiter`) returned only a language selector to my fetch tool. No `[doc]` claim below comes from it. `[v]` (fetch result)

## Q1. Architecture

### Containers and sides
- A "container" is one config file with a list of tabs. A tab is a `ConfigGroup`. A group holds entries. `[v]` [config/container/AbstractConfigContainer.java L24-L30](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/AbstractConfigContainer.java#L24-L30), [config/ConfigGroup.java L13-L28](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/ConfigGroup.java#L13-L28)
- Container kinds:
  - `FileConfigContainer`: a JSON file at a path the mod gives. `[v]` [config/container/FileConfigContainer.java L12-L47](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/FileConfigContainer.java#L12-L47)
  - `AutoInitConfigContainer`: finds public fields of a category type by reflection and adds their entries as a tab. `[v]` [config/container/AutoInitConfigContainer.java L22-L27](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/AutoInitConfigContainer.java#L22-L27), [L44-L56](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/AutoInitConfigContainer.java#L44-L56)
  - `ExtraConfigWrapper`: wraps a config that another system owns (Q4). Its `load()` does nothing; `save()` calls the other system's saver. `[v]` [config/container/wrapper/ExtraConfigWrapper.java L31-L43](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/wrapper/ExtraConfigWrapper.java#L31-L43)
  - `RemoteConfigWrapper`: a copy of a container's tabs that sends itself to the server on `save()`. `[v]` [config/container/wrapper/RemoteConfigWrapper.java L8-L25](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/wrapper/RemoteConfigWrapper.java#L8-L25)
- Sides are an enum: COMMON, CLIENT, SERVER, STARTUP, UNKNOWN. It is a label for badges and for screen buttons, not a loading rule. `[v]` [config/ConfigSide.java L3-L8](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/ConfigSide.java#L3-L8)
- For a native Jupiter container the side is guessed: it is "common" if the container was registered as a server config, else "client". `[v]` [config/interfaces/ConfigMetaProvider.java L14-L16](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/interfaces/ConfigMetaProvider.java#L14-L16)
- A config source tag (Jupiter, Night Config, Cloth Config) is a second badge. `[v]` [config/ConfigSource.java L5-L9](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/ConfigSource.java#L5-L9)

### Entry types
- Single: boolean, integer, long, float, double, string, identifier (`RESOURCE_LOCATION`), enum, separator, nested group. `[v]` [config/type/ConfigTypes.java L11-L36](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/type/ConfigTypes.java#L11-L36)
- Lists of boolean, integer, long, double, string, enum. Maps with string keys and string, integer or double values. `[v]` same file, L27-L35.
- Number entries take `min`, `max` or `range`. Their codec is a range codec. `[v]` [config/entry/IntegerEntry.java L19-L23](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/entry/IntegerEntry.java#L31-L33), [L56-L59](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/entry/IntegerEntry.java#L56-L59)
- An entry has a name, a default, an optional JSON key, a tooltip, a visible flag, a restart-required flag and a list of callbacks. `[v]` [config/entry/BaseEntry.java L13-L33](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/entry/BaseEntry.java#L13-L33)
- "Codec-based" extension: each entry exposes a Mojang `Codec`, so a mod can add an entry for any value. `[v]` [config/interfaces/ConfigEntry.java L14-L35](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/interfaces/ConfigEntry.java#L14-L35). The screen needs a registered widget builder for the type, or it shows an "unregistered widget" text row. `[v]` [render/screen/WidgetBuilderManager.java L60-L72](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/WidgetBuilderManager.java#L60-L72)

### File format and location
- Native Jupiter files are JSON, pretty-printed by Gson. The file path is the string the mod passes (Jupiter's own: `./config/jupiter.json`). `[v]` [config/container/AbstractConfigContainer.java L23](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/AbstractConfigContainer.java#L23), [internal/JupiterSettings.java L16](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/internal/JupiterSettings.java#L16)
- JSON layout: one object per tab id, inside it one key per entry. Entries without a key are not saved. `[v]` [config/ConfigGroup.java L77-L84](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/ConfigGroup.java#L77-L84)
- JSON has no comments. The comment text for a player is the entry tooltip in the screen, from the mod's language file. `[inf]` from the format and the tooltip code.
- Load: read the file, parse by the codec. On any exception, log it and write the file from the in-memory values. `[v]` [config/container/FileConfigContainer.java L31-L38](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/FileConfigContainer.java#L31-L38). `[inf]` A file with broken JSON is overwritten with defaults, and the user's text is lost.
- Decode ignores keys it does not know, and an entry that fails its codec keeps its old value (logged). `[v]` [config/interfaces/ConfigEntry.java L41-L43](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/interfaces/ConfigEntry.java#L41-L43), [config/ConfigGroup.java L87-L90](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/ConfigGroup.java#L87-L90)
- Reload: a resource-manager reload listener reloads every registered container. Client side it is registered on the client reload; server side on the data reload. `[v]` [ConfigManager.java L42-L47](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/ConfigManager.java#L42-L47), [ServerConfigManager.java L47-L50](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/ServerConfigManager.java#L47-L50)

### How a mod declares a config
1. Subclass `FileConfigContainer` (or `AutoInitConfigContainer`), give an id, a title key and a path. `[v]` [IAF config/IafClientConfig.java L9-L22](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafClientConfig.java#L9-L22)
2. Declare entries as final fields with builders; set the JSON key. In `init()`, create a tab and add the entries. `[v]` same file.
3. Call `ConfigManager.registerConfigHandler(container)`. It stores the container by id, then runs `init()` and `load()`. `[v]` [ConfigManager.java L23-L27](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/ConfigManager.java#L23-L27)
4. For server editing, also call `registerServerConfig(container, checker)`, or `registerServerConfigHandler` for both steps. `[v]` [ConfigManager.java L33-L40](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/ConfigManager.java#L33-L40)

### Loader split
- Platform differences sit behind three interfaces: `Platform` (mod-loaded check, mod-name lookup), `ClientNetworkHelper`, `ServerNetworkHelper`. Loader packages `_loader/fabric` and `_loader/neoforge` implement them and set static proxies at start-up. `[v]` [JupiterNeoForge.java L26-L32](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/_loader/neoforge/JupiterNeoForge.java#L26-L32), [JupiterFabric.java L15-L24](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/_loader/fabric/JupiterFabric.java#L15-L24)
- One jar holds both loaders' entry points (`fabric.mod.json` and `neoforge.mods.toml`). `[v]` [fabric.mod.json L15-L25](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/resources/fabric.mod.json#L15-L25)
- Fabric depends on Fabric API only; NeoForge needs NeoForge and Minecraft only. Neither requires Cloth Config or Forge Config API Port. `[v]` [fabric.mod.json L26-L29](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/resources/fabric.mod.json#L26-L29), [neoforge.mods.toml L14-L24](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/resources/META-INF/neoforge.mods.toml#L14-L24)
- Mod Menu is the Fabric screen entry. It gives Jupiter's own list screen and one screen per mod that the Extra system found. `[v]` [_loader/fabric/compat/ModMenu.java L11-L22](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/_loader/fabric/compat/ModMenu.java#L11-L22)
- NeoForge uses the `IConfigScreenFactory` extension point. `[v]` [_loader/neoforge/JupiterNeoForgeClient.java L34-L49](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/_loader/neoforge/JupiterNeoForgeClient.java#L34-L49)

## Q2. Server sync

### Payloads
- `ConfigRequestPayload`: client to server. Holds one config id. `[v]` [network/payload/ConfigRequestPayload.java L12-L14](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/payload/ConfigRequestPayload.java#L12-L14)
- `ConfigSyncPayload`: both ways. Holds an id, an "allow" flag and one NBT compound with the whole container. `[v]` [network/payload/ConfigSyncPayload.java L13-L24](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/payload/ConfigSyncPayload.java#L13-L24)
- `ConfigErrorPayload`: server to client, no fields. `[v]` [network/payload/ConfigErrorPayload.java L12-L14](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/payload/ConfigErrorPayload.java#L12-L14)
- All three register as play payloads in both directions. `[v]` [_loader/fabric/network/FabricServerNetworkHelper.java L17-L21](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/_loader/fabric/network/FabricServerNetworkHelper.java#L17-L21), [JupiterNeoForge.java L40-L44](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/_loader/neoforge/JupiterNeoForge.java#L40-L44)

### When it syncs
- The README says "auto sync". `[doc]` [README.md](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/README.md)
- In the code, nothing is pushed at join. The client asks. It asks in two places only: when the player opens a mod's config-select screen, and when the player selects a row in Jupiter's own list screen while connected to a dedicated server. `[v]` [render/screen/ConfigSelectScreen.java L87-L103](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigSelectScreen.java#L87-L103), [render/internal/JupiterConfigListScreen.java L67-L85](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/internal/JupiterConfigListScreen.java#L67-L85)
- So "sync" means "remote edit". No server value is applied to the client's game logic. `[inf]` from the two call sites.

### Request flow
1. Client stores a callback under the id and sends the request. `[v]` [network/ClientConfigNetwork.java L28-L31](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/ClientConfigNetwork.java#L28-L31)
2. Server logs the request, runs the permission check with `modify=false`. `[v]` [network/ServerConfigNetwork.java L22-L24](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/ServerConfigNetwork.java#L22-L24)
3. If allowed and the id is registered: it sends the whole container as NBT with allow=true. If not allowed or unknown: it sends an empty compound with allow=false. `[v]` same file L25-L35.
4. Client calls the callback with the NBT, or with null when allow=false. The select screen then shows "disabled by server" and keeps the remote button grey. `[v]` [network/ClientConfigNetwork.java L38-L43](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/ClientConfigNetwork.java#L38-L43), [ConfigSelectScreen.java L90-L92](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigSelectScreen.java#L90-L92)

### Edit flow and permission check
1. The player edits a copy (`RemoteConfigWrapper`) and leaves the screen. Leaving always calls "save then load" on the container, so the copy is sent even if nothing changed. `[v]` [render/screen/ConfigContainerScreen.java L72-L76](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigContainerScreen.java#L72-L76), [config/container/AbstractConfigContainer.java L60-L63](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/AbstractConfigContainer.java#L60-L63), [RemoteConfigWrapper.java L21-L25](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/wrapper/RemoteConfigWrapper.java#L21-L25)
2. Server receives a `ConfigSyncPayload`, runs the check with `modify=true`. `[v]` [network/ServerConfigNetwork.java L37-L40](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/ServerConfigNetwork.java#L37-L40)
3. If allowed: decode the NBT into the live container (no extra validation beyond each entry's codec), then save and load. If not allowed: send `ConfigErrorPayload`. `[v]` same file L41-L49.
4. The check: a holder exists for the id, and either (read only and the holder allows manual sync) or the holder's predicate passes. `[v]` [ServerConfigManager.java L36-L40](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/ServerConfigManager.java#L36-L40)
5. Built-in predicates: always true, always false, is dedicated server, is local game (singleplayer owner), is operator (owner, or permission level at least the server's operator level). `[v]` [ServerConfigManager.java L55-L59](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/ServerConfigManager.java#L55-L59). A LAN-guest hole was fixed in PR 5 (merged 2026-03-09). `[v]` (`gh pr view 5`)

### Errors and limits
- Error handling: the server reply is one empty payload. The client shows a system toast "upload config error". No reason is given. `[v]` [network/ClientConfigNetwork.java L45-L47](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/ClientConfigNetwork.java#L45-L47)
- A bad value inside an accepted payload is not reported to the client. The decode keeps the old value for that entry and logs it on the server. `[inf]` from [config/interfaces/ConfigEntry.java L41-L43](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/interfaces/ConfigEntry.java#L41-L43).
- The server also logs the whole incoming NBT string at info level. `[v]` [network/ServerConfigNetwork.java L43](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/ServerConfigNetwork.java#L43)
- Size limits: Jupiter sets none and does not split payloads. `[v]` (no size code in the three payload files). The Minecraft limits apply: `[inf]` about 32 KiB for a client-to-server custom payload, about 1 MiB for server-to-client, and the default NBT read budget. These numbers are from my knowledge of vanilla, not from a file I read. A config with hundreds of list entries could hit the 32 KiB upload limit.
- There is no revision or conflict check. Two operators editing at once: the later upload wins. `[inf]`
- Issue 2 (closed): "when remote editing forge configs, it will apply but then reset to previous values". `[v]` (`gh issue view 2`)

### A client without the mod
- NeoForge: the payloads register through a registrar with no `optional` call, and the mod has no client-optional setting. `[v]` [JupiterNeoForge.java L40-L44](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/_loader/neoforge/JupiterNeoForge.java#L40-L44), [neoforge.mods.toml L6-L19](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/resources/META-INF/neoforge.mods.toml#L6-L19). `[inf]` A NeoForge client without Jupiter is refused by a server with Jupiter, as with any required payload. Not tested.
- Fabric: `fabric.mod.json` sets `environment: "*"` and no client requirement. `[v]` [fabric.mod.json L16](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/resources/fabric.mod.json#L16). `[inf]` Such a client joins; it just has no screen to ask.

## Q3. `ConfigDataFixer`

- It is a key renamer, nothing more. It holds two ordered maps: exact old key to new key, and regex to a rename function. `fixKey` returns the exact match, else the first regex that finds a match, else the key unchanged. `[v]` [config/ConfigDataFixer.java L9-L31](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/ConfigDataFixer.java#L9-L31)
- There is no config version number, no value migration and no type conversion. `[v]` (the file is 32 lines and has none)
- Each container owns one fixer. It runs on tab ids and entry keys when decoding. `[v]` [AbstractConfigContainer.java L27](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/AbstractConfigContainer.java#L27), [config/ConfigGroup.java L87-L90](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/ConfigGroup.java#L87-L90)
- Nested groups use a fresh empty fixer, so a rename inside a nested group never applies. `[v]` [config/entry/ConfigGroupEntry.java L28](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/entry/ConfigGroupEntry.java#L28)
- The field is `protected` with no public registration method on the container. A mod must subclass to add rules. `[v]` [AbstractConfigContainer.java L27](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/container/AbstractConfigContainer.java#L27). Ice and Fire CE registers no rules. `[v]` (no `registerKeyRule` call anywhere in the IAF source)
- It never runs for the Extra (Night Config, Cloth) containers; those keys come from the other system. `[inf]`

## Q4. The Extra Config System

### What it is
- Scanners per source are registered at Jupiter start-up. Each scan returns, per mod id, a map side to container. `[v]` [compat/ExtraConfigManager.java L18-L34](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/ExtraConfigManager.java#L18-L34)
- The Night Config scanner is registered when the mod ids `forge`, `neoforge` or `forgeconfigapiport` are loaded. The Cloth scanner when any of four Cloth ids is loaded. `[v]` [Jupiter.java L30-L45](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/Jupiter.java#L30-L45)
- A scan runs on every client resource reload, on every server data reload, and in the constructor of Jupiter's list screen. `[v]` [ConfigManager.java L44](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/ConfigManager.java#L44), [ServerConfigManager.java L49](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/ServerConfigManager.java#L49), [JupiterConfigListScreen.java L30-L34](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/internal/JupiterConfigListScreen.java#L30-L34)
- Two switches in Jupiter's own file turn the Forge scan and the Cloth scan off; both default to on. `[v]` [internal/JupiterSettings.java L28-L29](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/internal/JupiterSettings.java#L28-L29)

### `ConfigSpecLoader` (steps)
1. Take every `ModConfig` from `ModConfigs.getFileMap()` (FML class). `[v]` [compat/forgeconfigspec/ConfigSpecLoader.java L32](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/ConfigSpecLoader.java#L32)
2. Skip a config whose spec is not a `ModConfigSpec`, or whose loaded config is null (not loaded yet). `[v]` same file L36-L38.
3. Map the type COMMON, CLIENT, SERVER, STARTUP to the side. `[v]` L39-L44.
4. Build an `ExtraConfigWrapper` around a `NightConfigHolder` (spec defaults, live values, the loaded config's `save`). Register it as a Jupiter container. `[v]` L45-L49.
5. For every type except CLIENT, also register it as a server config with the operator check, no manual sync. `[v]` L50-L51.
6. Store it under mod id and side. One container per mod id and side: a second file of the same type from one mod replaces the first. `[inf]` from L52 and the id built in [NightConfigHolder.java L43-L45](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/NightConfigHolder.java#L43-L45).

### `NightConfigHolder` (what becomes what)
1. Walk the spec tree. A value spec becomes an entry. A sub-config becomes a nested group. `[v]` [NightConfigHolder.java L82-L112](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/NightConfigHolder.java#L82-L112)
2. Name: the spec's translation key if any, else the TOML key, with a title-case fallback. `[v]` L89-L91.
3. Tooltip: the spec comment. `[v]` L95-L98.
4. Type by the Java class of the default value: Boolean, Integer, Long, Double, String, enum. `[v]` L117-L124. (There is no Float case.)
5. A collection: guess the element type by calling the spec's own validator with a test list in this order: one string, one boolean, one integer, one long, one double. The first that the validator accepts decides. `[v]` L126-L137.
6. If none accepts, look at the first default element. If it is an enum, build an enum-list entry. Otherwise show a text row "cannot process list" and count it in a warning log. `[v]` L138-L146, [ConfigSpecLoader.java L57-L58](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/ConfigSpecLoader.java#L57-L58).
7. Each edit writes the new value straight into the live Night Config tree, then the loaded config is saved. `[v]` [NightConfigHolder.java L151-L157](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/NightConfigHolder.java#L151-L157), [L67-L70](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/NightConfigHolder.java#L67-L70)
8. The source comment on the class says "DO NOT try to understand how these code work". `[v]` L24.

### What breaks or is lost
- Ranges: the builders are made with name, default and value only. No min or max is read from `defineInRange`. The number field then accepts any value of the Java type. `[v]` [NightConfigHolder.java L118-L121](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/NightConfigHolder.java#L118-L121), [L151-L157](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/NightConfigHolder.java#L151-L157). The spec's own test is only used for the list guess (L91, L128-L137). `[inf]` An out-of-range number is written to the file. What the spec does at the next reload (clamp, or reset to default) is NeoForge's job and I did not verify it.
- Restart flags: no read of the spec's restart flags anywhere in Jupiter. `[v]` (grep for restart finds only Jupiter's own entries: `BaseEntry`, `JupiterSettings`, `TestConfig`.) So "needs restart" values give no warning.
- Comments: shown only as a hover tooltip, not as text in the row. `[v]` [render/screen/ConfigListScreen.java L146-L148](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigListScreen.java#L146-L148)
- Enums: work if the default is an enum and the stored value is a string. `[v]` [NightConfigHolder.java L160-L167](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/NightConfigHolder.java#L160-L167)
- Lists with a strict element validator: the guess fails if the validator rejects the empty string, `false`, `0`, `0L` and `0.0`. `[inf]` from L126-L146.
- Keys that contain a dot: open issue 9. The loader throws a null-pointer error for each such key, and the entry is missing from the screen. `[v]` (`gh issue view 9`, open, 2026-09-07, written against 2.3.7 on NeoForge 1.21.1; I did not check whether 2.4.3 fixes it)
- Server-type files when no world is loaded: a config whose loaded config is null is skipped, so it has no local row in the main menu. `[v]` [ConfigSpecLoader.java L37-L38](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/ConfigSpecLoader.java#L37-L38).
- Dedicated-server timing: Jupiter scans on the server data reload. `[inf]` In vanilla the first data load happens before the server object starts, and NeoForge loads SERVER-type files at server start. If so, the first scan on a dedicated server finds no SERVER files, and only a later `/reload` adds them. I did not verify this order in NeoForge or Forge Config API Port source. It needs a test.
- A client scanning its own SERVER files exists only inside a world; remote editing of a server file uses the container the server registered. `[inf]`

### Does it work with NO Nublar code?
- NeoForge, Nublar's `COMMON` and `SERVER` specs: `[inf]` yes in principle. The scanner reads `ModConfigs.getFileMap()` and needs only a `ModConfigSpec`. `NublarConfig` builds two such specs. `[v]` local file `common/src/main/java/net/dumbcode/projectnublar/config/NublarConfig.java`, the static block that builds `COMMON_SPEC` and `SERVER_SPEC`.
- Fabric: the scanner imports NeoForge package names (`net.neoforged.fml.config.ModConfigs`, `net.neoforged.neoforge.common.ModConfigSpec`). `[v]` [ConfigSpecLoader.java L12-L15](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/forgeconfigspec/ConfigSpecLoader.java#L12-L15). Nublar's Fabric build already uses those names through Forge Config API Port. Local file: `common/.../NublarConfig.java` imports `net.neoforged.neoforge.common.ModConfigSpec`. `[inf]` Whether the 26.2 port also provides `ModConfigs.getFileMap()` is not verified.
- Reflection: none for this path. It reads the spec object directly. (Reflection is only in `AutoInitConfigContainer`.) `[v]`
- Mixins: only for Cloth (Q7). None for Forge specs. `[v]`
- Jupiter on 26.2: yes, there is a `versions/26.2` build (see Q0). `[v]`
- A player-visible result for Nublar `[inf]`, from the code above:
  - `features.breeding`, `size.use_scale_attribute`, `power.team_reborn_energy_bridge`, `worldgen.fossil_ore`: boolean buttons. Work.
  - `processor.base_run_time_ticks`, `fossils.column_*`, `period` and `weight` ints, `rarity_mod` doubles: text fields with no range check.
  - String `pieces`: text field.
  - Lists `periods`, `biomes` (element test is only "is a String"): string list. Works.
  - Lists `special_weights` (element test is "is an Integer"): integer list. Works.
  - Lists `pieces` and `special_pieces` (element test is "a known piece name"): the guess fails on the test values, so each shows the "cannot process list" row. Not editable.
  - Sections: nested groups. Works.
  - `fence_sensor_interval_ticks` (SERVER file): appears only in a world, and for remote edit only after the server scan sees it.
- Dedicated-server editing with no Nublar code: `[inf]` yes for operators, through steps in Q2, if the SERVER-file timing above is not a problem. COMMON files are in the file map at mod init, so they are found.

### Cloth Config part
- It reads Cloth's `AutoConfig` holders through a mixin accessor on the private `holders` field, registers each as a server config with the operator check, side UNKNOWN. `[v]` [compat/clothconfig/ClothConfigLoader.java L23-L37](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/compat/clothconfig/ClothConfigLoader.java#L23-L37), [mixin/AutoConfigAccessor.java L12-L18](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/mixin/AutoConfigAccessor.java#L12-L18)
- Not relevant to Nublar: Nublar does not use Cloth Config. `[inf]` (no Cloth import in the config package)

## Q5. Config screen design

- Entry flow: Jupiter's list screen shows all containers (title, id, file name, two badges). A search box filters this list by title, id, path, source and side. Then "edit local" or "edit remote" opens the container. `[v]` [render/internal/JupiterConfigListScreen.java L36-L65](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/internal/JupiterConfigListScreen.java#L36-L65), [render/internal/JupiterConfigListWidget.java L38-L47](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/internal/JupiterConfigListWidget.java#L38-L47), [L75-L86](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/internal/JupiterConfigListWidget.java#L75-L86), [L103-L109](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/internal/JupiterConfigListWidget.java#L103-L109)
- Per-mod screen (`ConfigSelectScreen`): up to five buttons: local common, remote common, local server, remote server, client. A button is grey with a tooltip ("unavailable", "need remote server", "disabled by server", "checking"). `[v]` [render/screen/ConfigSelectScreen.java L35-L85](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigSelectScreen.java#L35-L85)
- Config screen: a header (back "<" button, title path, "currently editing client / local server / dedicated server" text), a row list, a vertical scroll bar. If the container has more than one tab, a row of tab buttons with a horizontal scroll bar sits above. `[v]` [render/screen/ConfigListScreen.java L53-L64](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigListScreen.java#L53-L64), [L137-L149](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigListScreen.java#L137-L149), [render/screen/ConfigContainerScreen.java L33-L54](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigContainerScreen.java#L33-L54), [render/screen/JupiterScreen.java L23-L27](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/JupiterScreen.java#L23-L27)
- A row is: a text label at x=20, a value widget, a Reset button (50 px) on the right. The reset button is active only when the value differs from the default. `[v]` [render/widget/WidgetBuilder.java L43-L64](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/widget/WidgetBuilder.java#L43-L64)
- Value widgets: boolean = a button showing coloured true or false; numbers, strings and identifiers = a text box; enum = a button that opens an enum dialog; lists and maps = a button that opens a list or map dialog (rows with a "remove" button); nested group = a button that opens a sub-screen with a title stack. `[v]` [render/screen/WidgetBuilderManager.java L34-L58](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/WidgetBuilderManager.java#L34-L58), [render/screen/dialog/AbstractListDialog.java](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/dialog/AbstractListDialog.java)
- Error text field: on each keystroke the entry parses the text. A parse or range failure turns the text red and keeps the previous valid value. `[v]` [render/widget/builder/TextFieldWidgetBuilder.java L25-L35](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/widget/builder/TextFieldWidgetBuilder.java#L25-L35), [render/widget/TextFieldWithErrorWidget.java L16-L24](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/widget/TextFieldWithErrorWidget.java#L16-L24)
- A `canSave` flag is set by that code but nothing reads it, so the screen never blocks leaving. `[v]` [render/widget/WidgetBuilder.java L92-L94](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/widget/WidgetBuilder.java#L92-L94) (only definition; a search for `canSave()` finds no caller). `[inf]` Typing a bad number, then pressing Esc, silently keeps the old value.
- Badges: small filled rectangles with white text, colour per source and side. `[v]` [render/BadgeRenderer.java L8-L26](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/BadgeRenderer.java#L8-L26)
- Search: only on the container list. Inside a config there is no search. `[v]` (the only filter code is in `render/internal`)
- Restart flag: a "(restart required)" text is appended to the label. Only for Jupiter-native entries (Q4). `[v]` [config/entry/BaseEntry.java L51-L54](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/entry/BaseEntry.java#L51-L54)
- Saving: no Save button. The container saves when the screen closes. `[v]` [ConfigContainerScreen.java L72-L76](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigContainerScreen.java#L72-L76). `[inf]` A crash before close loses the edit; Cancel does not exist.
- Drawing: scroll bars, badges and the row layout are drawn with `fill` calls, not sprites. Buttons are vanilla. `[v]` [render/screen/scrollbar/VerticalScrollBar.java L51-L64](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/scrollbar/VerticalScrollBar.java#L51-L64)

### Narration and accessibility
- Jupiter writes no narration code of its own. The only narration hits are: one tab button using the default narration, and two list-row `getNarration` methods, one of which returns an empty text. `[v]` [ConfigContainerScreen.java L113](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigContainerScreen.java#L113), [JupiterConfigListWidget.java L98-L101](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/internal/JupiterConfigListWidget.java#L98-L101)
- The label is a separate `StringWidget`, not tied to the value widget, and the text boxes get an empty message. `[v]` [TextFieldWithErrorWidget.java L12-L14](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/widget/TextFieldWithErrorWidget.java#L12-L14), [WidgetBuilder.java L45-L47](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/widget/WidgetBuilder.java#L45-L47). `[inf]` A screen reader hears an unlabelled box.
- Tooltips show on mouse hover only, not on keyboard focus. `[v]` [ConfigListScreen.java L146-L148](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigListScreen.java#L146-L148)
- The error state is shown by colour only (red text), no text message. `[v]` TextFieldWithErrorWidget.
- Entries outside the visible page are kept as hidden widgets. `[v]` [ConfigListScreen.java L83-L91](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigListScreen.java#L83-L91). `[inf]` Tab-key focus may still reach them. Not tested.
- Scrolling: mouse wheel (two rows per step) and bar drag. No keyboard scrolling code. `[v]` [ConfigListScreen.java L108-L117](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigListScreen.java#L108-L117)

### Small GUI sizes
- Fixed 20 px rows with 5 px gaps. Rows per page = (height - top border - 10) / 25, floor, minimum 0. `[v]` [ConfigListScreen.java L78-L81](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigListScreen.java#L78-L81), [JupiterScreen.java L19-L21](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/JupiterScreen.java#L19-L21)
- The tab screen takes 60 px at the top, so at a small window height few or no rows fit. `[inf]`
- The value box width is the window width minus the label column, with a floor of 10 px. The label column is clamped between width/2 and width-150, which has min greater than max under about 300 px of width. `[v]` [ConfigListScreen.java L59](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigListScreen.java#L59), [L62](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/screen/ConfigListScreen.java#L62). `[inf]` The result is a narrow or overlapping layout at high GUI scales. Not run.

## Q6. Callbacks, validation, ranges, restart

- Callback signature: new value, "was reset", "equals default". It fires on `setValue` and on `reset`. `[v]` [config/interfaces/ValueChangeCallback.java](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/interfaces/ValueChangeCallback.java), [config/entry/BaseEntry.java L40-L44](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/entry/BaseEntry.java#L40-L44), [L71-L75](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/config/entry/BaseEntry.java#L71-L75)
- It fires also on file loads and on server NBT decode (both call `setValue`). `[inf]` So a callback is not a "player edited this" signal.
- Validation: number range only, by the entry's min and max. Used by the text box and by the codec (file load, NBT). A failing codec keeps the old value. `[v]` IntegerEntry L31-L33 and L56-L59 (above).
- No custom validator hook on the entry, no cross-field check. `[inf]` from the interface (no such method).
- Restart: a boolean on the entry, shown as label text only. Nothing in Jupiter reacts to it. `[v]` BaseEntry L51-L54.
- The Night Config bridge writes values into the live tree. The spec's own correction is NeoForge's. Edits through the bridge do not run the spec's validator (only the Jupiter number range, which is unbounded there). `[inf]`

## Q7. Code quality facts

- Tests: none. No test source set; the only "test" is a `TestConfig` class that registers when the mod runs in a dev environment. `[v]` [test/TestConfig.java](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/test/TestConfig.java), [Jupiter.java L27](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/Jupiter.java#L27)
- CI: no `.github` folder in the tree. `[v]` (`ls -a` of the repo root)
- Mixins: two, both `@Pseudo` and Cloth-only. `AutoConfigAccessor` reads Cloth's private `holders` map. `AutoConfigClientMixin` injects at the return of `AutoConfigClient.getConfigScreen` and swaps in Jupiter's screen when a Jupiter setting is on (default off). `[v]` [mixin/AutoConfigAccessor.java](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/mixin/AutoConfigAccessor.java), [mixin/AutoConfigClientMixin.java L18-L27](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/mixin/AutoConfigClientMixin.java#L18-L27), [jupiter.mixins.json L6-L11](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/resources/jupiter.mixins.json#L6-L11), [JupiterSettings.java L31](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/internal/JupiterSettings.java#L31)
- Commits: 70 in total. By month: 2025-12: 51, 2026-01: 4, 2026-02: 2, 2026-03: 8, 2026-05: 1, 2026-08: 4. Last commit 2026-08-11. The last three are "fix loading loop", "fix env", "fix publish". `[v]` (`git log`)
- Issues (7, from `gh issue list`):
  - 9 (open): NPE on a config key that contains a dot.
  - 8 (closed): `NoSuchMethodError` during resource reload with `loadClothConfigs` on, loading screen stuck.
  - 7 (closed): crash report with Music and Melody.
  - 4 (closed): error log whenever Jupiter is present with Guard Villagers.
  - 3 (closed): crash on start with Rollable.
  - 2 (closed): Forge-config remote edit applies, then resets.
  - 1 (closed): Jupiter on a server called a client GUI class.
  - Theme: nearly all are other-mod interop in the Extra system. `[v]` (`gh issue list`)
- Code health signs: a "FIXME::WTF" comment on the list search method; a `canSave` flag nobody reads; an `IntegerEntry` slider flag that is a constant false; no `volatile` or lock on the static client callback map (`HashMap`). `[v]` [JupiterConfigListWidget.java L103](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/render/internal/JupiterConfigListWidget.java#L103), [ClientConfigNetwork.java L21](https://github.com/IAFEnvoy/Jupiter/blob/1d4dfc2/src/main/java/com/iafenvoy/jupiter/network/ClientConfigNetwork.java#L21)
- V1 line: branch `origin/1.x`; V2 is incompatible with V1. `[doc]` README. I did not read the V1 branch.

## Q8. Ice and Fire CE as a consumer

- Two containers: common (`iaf-common.json`) and client (`iaf-client.json`) under `./config/iceandfire/`. `[v]` [IAF config/IafCommonConfig.java L39](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L39), [config/IafClientConfig.java L15](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafClientConfig.java#L15)
- No server-type container. The common file is the one registered for remote edit, with the operator check. `[v]` [IceAndFire.java L46-L47](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/IceAndFire.java#L46-L47)
- Size: 216 entry builder calls in the common file (400 lines) and 3 in the client file. `[v]` (`grep -c`)
- Grouping: 20 category classes as public fields, one tab each: dragon, hippogryphs, pixie, cyclops, siren, gorgon, deathworm, cockatrice, stymphalianBird, troll, amphithere, seaSerpent, lich, hydra, hippocampus, ghost, tools, armors, worldGen, misc. Separator rows split blocks inside a tab. `[v]` [IafCommonConfig.java L16-L35](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L16-L35)
- Entries use range limits (`min`, `range`) on numbers, and integer lists for armour values. `[v]` [IafCommonConfig.java L43-L60](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L43-L60), [L354-L355](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/config/IafCommonConfig.java#L354-L355)
- Reading values: through a static `INSTANCE`, field, then `getValue()`. This is a plain field read of the entry's value. 281 read sites. They appear in goals and entity methods, for example a target goal and a stamina method that run every tick or every goal check. `[v]` [entity/ai/StymphalianBirdAITargetGoal.java L24](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/ai/StymphalianBirdAITargetGoal.java#L24), [entity/AmphithereEntity.java L834](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L834), [L1042](https://github.com/IAFEnvoy/IceAndFire-CE/blob/820ce75/src/main/java/com/iafenvoy/iceandfire/entity/AmphithereEntity.java#L1042)
- No separate cache is needed: the entry already holds the value in a field. `[inf]` The cost is a field read plus a boxed number.
- Jupiter's own list screen needs no IAF code. IAF also uses the NeoForge screen entry through Jupiter. `[inf]`

## Q9. Fit for Nublar

Nublar's state, from the code: two specs (common and server), registered on NeoForge with `registerConfig` and on Fabric with Forge Config API Port. `[v]` local `neoforge/.../ProjectNublarNeoForge.java` lines 46-49 and `fabric/.../ProjectNublarFabric.java` lines 61-64. The M0.B00 plan text says three files (a client file too), but the code has no client spec yet. `[v]` (`NublarConfig` builds only `COMMON_SPEC` and `SERVER_SPEC`). A low-effects client config is planned later (`docs/plan/engineering-backlog.md` near line 6593) and "the config screen shows a cost label" (line 6597). No config screen exists on either loader. `[v]` (search of `common`, `fabric`, `neoforge` source for `IConfigScreenFactory`, `ConfigurationScreen` found nothing)

### (a) What Jupiter does that Nublar lacks and a server owner or player would notice
1. A config screen at all. Nublar has none; players edit TOML by hand. Jupiter gives one with no Nublar code, but with the gaps in Q4 (no ranges, two list rows not editable, no restart note, bare look). This gap is real and still open.
2. In-game remote editing by operators on a dedicated server. Nublar has none. Open gap. Whether Nublar wants it is a lead decision; the plan so far says "edit the TOML". Risks in Q2 apply (no size check, whole-file upload, no conflict check).
3. Mod Menu entry on Fabric (Nublar has none). Same gap as item 1.
4. Tooltip text from the spec comment is shown for free. Nublar's comments are already long and written for the TOML. `[inf]`

### (b) What Nublar does better or on purpose
- TOML files with comments, written for the server owner; Jupiter's JSON has none. `[v]` local `NublarConfig.java` comments.
- Ranges, element validators and a clamp-on-load rule are in the spec itself (`defineInRange`, `defineListAllowEmpty`). Jupiter's bridge drops the ranges (Q4). So the file stays safe, and the screen would be the weak point.
- Species values are data-pack JSON and reload with `/reload`; the config holds balance numbers only. Jupiter has no equivalent of this split. `[v]` local plan, Architecture line.
- Nublar's own small clientbound payload carries the client projection and the feature switch, so gameplay sync does not depend on a config editor. `[v]` local plan, Architecture line. Jupiter's sync never changes what the client uses (Q2).
- Cached reads are NeoForge's per-value cache; reload reaches the next call. Both designs read cheaply (Q8).
- A clear "which getter throws before load" rule and thread note in `NublarConfig`. Jupiter has no such rule.
- No mixins, no reflection. Jupiter's Cloth path needs a mixin on a private field and has an issue history from it.

### (c) Faults and risks in Jupiter that Nublar should avoid
1. Dropping range and restart info when a screen is generated from a spec. If Nublar builds its own screen, read `ModConfigSpec` range and restart data and show them.
2. Guessing list types by feeding test values to the spec's validator. It fails for strict validators, and Nublar has two such lists (`pieces`, `special_pieces`).
3. A screen that sets a "cannot save" flag no code reads, and keeps silent when text is invalid.
4. Overwriting the user's file with defaults when parsing fails (JSON path). Nublar's TOML path keeps NeoForge's own rule.
5. Upload of the whole file in one payload with no size check and no field check. If Nublar adds remote edit, send only changed keys, check size, validate server-side with the spec, and tell the client why a change failed.
6. Sending the upload on every screen close, even with no change.
7. Logging the full uploaded NBT at info level.
8. Static, non-thread-safe callback map and a screen-open-triggered rescan.
9. Dotted keys and one-container-per-side limits (issue 9; Q4 step 6). Nublar's keys have no dots today. `[v]` local `NublarConfig.java` keys.
10. No narration on its own widgets, tooltips on hover only, colour-only errors, `fill`-drawn bars. This conflicts with the Nublar GUI rules in `CLAUDE.md` (sprites, working narration). A Jupiter-generated screen for Nublar would not meet them.
11. Small project risk: one author, no tests, no CI, 4 commits in the last quarter, most issues about other mods' interop. A hard dependency on it would put those on Nublar. `[v]` Q7.

### Suggested use `[inf]`
- Do not replace NeoForge config or Forge Config API Port. The plan's choice stands.
- Cheapest useful result: tell testers that if they install Jupiter, a screen for Nublar's TOML appears on NeoForge (and Fabric with Mod Menu), with the Q4 gaps. Test it first on both loaders, and on a dedicated server, before saying so. This is a note for testers, not code.
- For Nublar's own planned screen (D356, low-effects client switches), use the vanilla/NeoForge screen path or an own `nublar-gui` screen. Take only these ideas from Jupiter: the "local, remote, client" split in one entry screen, per-row Reset, the side and source badges, and the greyed button with a reason tooltip.

## Not read / unknown

- The docs site: the fetch returned no content, so no `[doc]` claim comes from it.
- The `origin/1.x` (V1) branch; the V1 vs V2 differences beyond the README sentence.
- Dialog classes (`AbstractListDialog`, `EnumSelectDialog`, `MapDialog`, `HorizontalScrollBar`) beyond their names and line counts.
- Whether Jupiter 2.4.3 fixes issue 9 (it is open; I read no fix).
- NeoForge and Forge Config API Port source: the order of SERVER-file loading versus the first server data reload; whether the 26.2 port provides `ModConfigs.getFileMap()`; what the spec does with an out-of-range value written to the file.
- Vanilla and NeoForge payload size limits are from my memory, not from a file I read.
- Nothing was run: no test of Jupiter next to Nublar on either loader, no dedicated-server test, no screen at a small GUI scale.
- `CLAUDE.md` says the Nublar plan lists three TOML files; the code has two. I did not check whether a third file is planned for M0.B00 itself or a later package.
