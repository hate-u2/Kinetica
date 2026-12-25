# Kinetica 4.2.26 (Minecraft 1.21.11, Fabric) by hateu2

Build (needs Java 21 or newer): `gradlew.bat build` on Windows, `./gradlew build` elsewhere.
The finished mod is `dist/kinetica-4.2.26.jar`. The first run downloads Gradle.

- `src/main/java`  editable source: settings screen, totem pop and wind charge effects
- `base/compiled-parts.jar`  the rest of the mod, already compiled, merged in at build time (do not put this in your mods folder)
- `reference/`  decompiled copy of the rest, for reading only (not compiled)
- `src/stubs/java`  stand-ins for Minecraft methods. To call a new Minecraft method, add it here.

Minecraft names are in Fabric "intermediary" form (class_310 = MinecraftClient).
This project does not use Fabric Loom.
