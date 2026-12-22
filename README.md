# Fast 3.0 — Minecraft 26.3

## Build and installation

- Minecraft **26.3**, Java **25**, Fabric Loader **0.19.5+** and Fabric API **0.168.0+26.3**.
- Build with `./gradlew build` (on Windows `gradlew.bat build`); use the non-sources JAR in `build/libs`.
- Put the mod and the matching Fabric API into the client's `mods` folder.

This branch is based on `fast-2.0`. It retains the original Fast screens, modules, profiles, shaders and assets. The source now uses Minecraft's unobfuscated Mojang names, SDL-backed input, extracted GUI rendering and submitted world geometry. Legacy numeric Fast bindings continue to map to their original physical keys where SDL supports them.

`./gradlew check` runs the landscape, world-style and input smoke checks. A launch in the actual 26.3 client is still needed to verify the visual effects, key interaction and behavior in-game.

## License

This template is available under the CC0 license. Feel free to learn from it and incorporate it in your own projects.


## Fast second menu

The original Studio, interface, profiles, themes, World effects and search from
`feature/fast-gui` are retained. Right Alt opens Fast; three PageDown presses
unlock the additional sections. Combat appears in the original sidebar, using
the same themed buttons and inline bindings. Left-click toggles a module;
right-click or its arrow opens settings inside the same panel. Search can
jump to a combat module's settings after unlocking.

Fine Saturation (in Combat) is a session override from 0–300% in 10% increments.
It does not replace the first menu's saved presets; disabling the override
restores the original preset and Bloom continues to work.

Combat modules are independent Fast implementations; server-specific bypass
profiles are not included. AimDayz and Xbox are not included.
