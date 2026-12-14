# Slate

Client utilities for Hypixel SkyBlock on Minecraft **26.2 and 26.3**, using
Fabric and Java 25.

- `/slate` opens module settings.
- `/slate hud` edits HUD positions.
- `/slate macros` edits chat macros and their bindings.
- `/pu` and `/pa` remain shortcuts for existing bindings.

Chat messages use `[slate]`, with white brackets and light blue text (`#55AAFF`).
Each module keeps its existing settings and behavior.

On the first launch after upgrading, Slate copies existing settings and the
party kick list into its new config filenames. Original files stay available
for rollback. Existing Slate settings take precedence. Keep only the new Slate
JAR in the mods folder; remove the previous mod JAR before launching.

Run `tools/build-supported.ps1` to build both supported versions without
launching Minecraft. The latest checked JAR for each version lives in `releases`.

Historical review notes describe the original release names and validation
results. See `THIRD_PARTY_NOTICES.md` and the packaged `third-party` notices for
upstream credits and license information.
