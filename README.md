# Kinetica

**Crystal PvP, but it feels like a movie :3**

Kinetica is a client side Fabric mod that aims to make your PvP experience more intresting: the camera kicks, the audio hits harder when enabled in the settings, and every explosion come with weight.

> **Beta release.** Bug reports are very welcome in the discord server.

## Features

### Camera
- Impact kick when explosions happen around you :3
- Strafe roll and sprint FOV for a sense of speed
- Panic side tilt when you're close to dying if enabled in your settings

### Blast effects
- Crystal telegraph and crystal explosion effects
- Anchor shockwave, impact, and FOV pulses to make it stand out more
- Ender pearls and totem pop effects is improved
- Shockwaves glow, exposure flash, and better explosions

### Health feedback
- Low and critical health visuals which can be tweaked no how sensetive they are in the config
- Directional damage
- Configurable panic health threshold along side other settings

### Audio
- Improved explosion sounds (off by default)
- Ambient ducking, so the fight cuts through the surrounding noise

### Cart PvP
- Mine-style TNT cart blast drawn by Kinetica: flash, shockwaves, rising blast cloud, sparks, cracks, sound and ground shake
- Fire arrow trail and a marker under TNT carts

### Night toggle
- Keeps your sky at midnight (Visuals tab)

### Hitboxes
- Player-only hitboxes in your own colour or following your music, toggled with H

### Motion Blur
- Motion blur, off by default (Advanced menu)
- Trail, light trail and zoom styles, your own trail colour with 3 presets, and a clear middle for aiming
- Blur only when turning or moving, or pulse it with your music

### HUD
- Hit marker and intensity meter can be used during combat
- Minimal HUD during combat (Optional)
- Optional hide chat, titles and scoreboards while fighting

### Planed Features
- More versions
- Config screen updates
- Easier configurations without spending hours editing
- Music integration? (Not Decided)
- More effects for more gamemodes
- Custom particle editor

## Configuration
Everything is adjustable in game from the **Effects Settings** screen, with separate strength sliders for Camera, Audio, Visual, and HUD. There's also a **Toggle Panic Effects** keybind. Find both under the *Kinetica* category in Controls.

*Made by hateu2.*
*Assisted by Mwruff.*
## Building
Install JDK 21 and Gradle 8.14.3, then run `gradle build`. Your jar ends up in `dist/`.
