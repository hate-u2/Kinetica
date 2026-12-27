# Porting Kinetica from 1.21.11 to 26.3

## How a port normally goes
1. Read the porting notes for every version in between (26.1, 26.2, 26.3).
2. Update the build files, so Gradle downloads the new Minecraft.
3. Apply the simple renames.
4. Build. Fix compile errors one group at a time, reading the real Minecraft code
   (`gradle genSources`, then "Go to definition" in your editor).
5. Launch the game. Mixin mistakes often show up only here.

## Step 2: build files (done)
| Setting | 1.21.11 | 26.3 | Why |
|---|---|---|---|
| Loom plugin | fabric-loom-remap | fabric-loom | 26.x ships readable names, nothing to remap |
| `mappings` line | present | removed | same reason |
| `modImplementation` | used | `implementation` | same reason |
| Java | 21 | 25 | required by 26.x |
| Jar task | `remapJar` | `jar` | same reason |

Also updated: `minecraft_version`, `fabric_api_version`, `mod_version`,
`fabric.mod.json` and the mixin config's Java level.

## Step 3: renames (done, not yet compiled)
- `GuiGraphics` -> `GuiGraphicsExtractor`; `drawCenteredString` -> `centeredText`
- Screen `render` -> `extractRenderState`; `renderBackground` -> `extractBackground`
- `setScreen` / `screen` / `getToastManager` moved to `minecraft.gui`
- `getMainCamera` -> `mainCamera`; `getMainRenderTarget` -> `gameRenderer.mainRenderTarget()`
- `KeyBindingHelper` -> `KeyMappingHelper`
- 26.3 replaced GLFW with SDL, so raw key numbers became `InputConstants.KEY_*`

## Step 4: still to do
- World drawing: Fabric's `WorldRenderContext` is now `LevelRenderContext`, and
  `consumers()` is gone. Shapes go through `submitNodeCollector().submitCustomGeometry(...)`.
- HUD mixin: the HUD moved from `Gui` to `Hud`, and `render*` became `extract*`.
- Other mixins: camera, field of view, night mode, post effects, name tags.
- 3D lyrics: `Font.drawInBatch` was removed.

## Sources
- https://github.com/neoforged/.github/tree/main/primers
- https://github.com/FabricMC/fabric-api/tree/26.3
- https://fabricmc.net/2026/09/15/263.html
