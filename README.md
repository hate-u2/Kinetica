# Kinetica

**Crystal PvP, but it feels like a movie :3**

Kinetica is a client side Fabric mod that aims to make your PvP experience more interesting: the camera kicks, the audio hits harder when enabled in the settings, and every explosion comes with weight.

> **Beta release.** Bug reports are very welcome in the discord server.

## Features

### Camera
- Impact kick when explosions happen around you :3
- Strafe roll and sprint FOV for a sense of speed
- Panic side tilt when you're close to dying if enabled in your settings

### Blast effects
- Crystal telegraph and crystal explosion effects
- Anchor shockwave, impact, and FOV pulses to make it stand out more
- Improved ender pearl and totem pop effects
- Shockwaves glow, exposure flash, and better explosions

### Health feedback
- Low and critical health visuals which can be tweaked for how sensitive they are in the config
- Directional damage
- Configurable panic health threshold along side other settings

### Audio
- Improved explosion sounds (off by default)
- Ambient ducking, so the fight cuts through the surrounding noise

### Cart PvP
- Short, punchy TNT cart blast in the same style as the crystal and anchor effects, with the same camera kick
- Clean fire arrow trail and a ring under TNT carts that lights up when fire gets close
- With Music on, the blast echoes on the next beat and arrows pulse with the song

### Finishers
- A short sign-off when you get the kill: crystal, anchor, cart, mace, spear, sword, axe and bow each have their own
- Experimental: a sky ripple from where they died, in your own hex colour that stays 5 to 10 seconds (off by default)
- Optional UHC style lightning strike on the dead, for your kills or every death
- With Music on, each one echoes on the next beat. Toggles and previews are in the Finishers tab

### Kinetica badge
- Players using Kinetica get a small icon on their nametag and in the tab list. Turning off "Show badges" only hides them on your screen, others still see yours. Needs a free badge server, see `cloudflare/SETUP.md` (that file also lists what gets sent)

### Music sync (Windows)
- Effects follow the beat of your music player or browser
- Optional timed lyrics from [LRCLIB](https://lrclib.net) with words that light up as they play, on your screen or placed in the world. Off by default; when on, the song name and artist are sent to lrclib.net
- Voice chat apps like Discord aren't listened to. Discord opened in a browser still is

- A bass wave that grows while the low end holds and bursts when it lets go

- Custom sky colour (Visuals tab), with optional music ripples and rainbow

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

### Planned Features
- More versions
- Config screen updates
- Easier configurations without spending hours editing
- More effects for more gamemodes
- Custom particle editor

## Configuration
Everything is adjustable in game from the **Effects Settings** screen, with separate strength sliders for Camera, Audio, Visual, and HUD. There's also a **Toggle Panic Effects** keybind. Find both under the *Kinetica* category in Controls.

*Made by hateu2.*
*Assisted by Mwruff.*
## Building
Install JDK 21 and Gradle 8.14.3, then run `gradle build`. Your jar ends up in `dist/`.
