# source layout

Java packages live under `src/main/java/com/peter/slate`:

| Package | Contents |
| --- | --- |
| `bootstrap` | Client initialization, commands and prelaunch setup |
| `compat` | Minecraft version differences and GUI access |
| `config` | Migration of existing configuration files |
| `integration` | Mod Menu integration |
| `ui/settings` | Settings screen, module adapter, renderer and GUI preferences |
| `ui/screens` | HUD editor, macro editors, color picker and clipboard screen base |
| `slayer/common` | Shared slayer boss names and highlight styles |
| `slayer/<feature>` | Individual slayer modules and their settings |
| `dungeons/<feature>` | Dungeon modules and their settings |
| `f7/<feature>` | Floor 7 and M7 modules and their settings |
| `general/<feature>` | Other modules and feature helpers, including `general/chat/ChatMessages` |
| `mixin/<feature>` | Minecraft hooks grouped by feature |

The version-specific `MinecraftGuiAccess` implementations use the same
`com.peter.slate.compat` package under their existing `src/compat` source roots.
Gradle selects the implementation for the build target.

New features should have their own package beside similar modules. Register
them in `bootstrap/SlateClient.java` and expose their settings through
`ui/settings/SlateGuiAdapter.java`. Fabric entrypoints are declared in
`src/main/resources/fabric.mod.json`.

The portable GUI library remains under `com/carnage/modernui`. Existing
configuration filenames, commands, assets and module identifiers are unchanged.
