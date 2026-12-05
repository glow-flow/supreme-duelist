# Overdrive Duelist

A native Android stickman fighting game written from scratch in pure Java 8 and `SurfaceView` Canvas.

No game engine, no Gradle, no ads, no PNG sprites, and no audio files. Every ragdoll joint, character silhouette, weapon trail, arena hazard, and sound effect is generated procedurally in ~4,700 lines of code and built directly on-device in Termux.

## Technical Overview

- **Rendering & Display**: Hardware-accelerated `SurfaceView` targeting the highest native display refresh rate via `Display.Mode` (90Hz/120Hz AMOLED), locked to `sensorLandscape` in sticky immersive fullscreen.
- **Physics**: 12-node active ragdoll skeleton (`Head`, `Neck`, `Pelvis`, `Elbows`, `Hands`, `Knees`, `Feet`, `Weapon Tip`), 3-node Verlet capes/headbands, 12-frame slash trails, hitstop, KO slow-motion, and a dynamic zoom camera.
- **Zero-GC Loop**: Pre-allocated primitive pools (`12` fighters, `256` particles, `48` projectiles/zones, `24` combat text entries) to avoid GC pauses during 4-player and zombie horde fights.
- **Audio**: Real-time 8-voice PCM synthesizer (`AudioTrack`, 22,050 Hz mono, ~120 KB RAM) generating 11 procedural SFX at startup (slash, metallic FM clash, bass boom, beam surge, ice freeze, bounce, shield hum, KO gong, Nokia 3310 monophonic beep, UI click, goal horn).
- **Controls**: Zone-locked multi-touch floating joysticks (`pointerId` tracked per corner) for 1P–4P local play on one screen, plus an optional dedicated skill button.

## Game Modes

- **1P Duel**: Play against 4 AI tiers (`easy`, `normal`, `hard`, `boss`) with Hard CPU win-streak tracking.
- **2P Split / 3P–4P Local**: Side-by-side 2P or 4-corner 3P/4P Free-For-All and 2v2.
- **Zombie Survival**: 1P or 2P co-op wave survival (Zombies, Skeletons, Pumpkin Ghosts) with roguelike wave upgrades (`+25% Damage`, `+35 Max HP & Heal`, `Skill CD -20%`, `Vampiric +6 HP/Hit`, `Giant Weapon`).
- **Ragdoll Soccer**: Physics soccer with toggleable goalkeeper, turrets, and weapons.
- **Double Trouble**: 2v2 team battles.

**Battle Modifiers**: `Classic`, `Giant Weapon`, `Mutate`, `Random Gravity`, `Super Jump`, `No Health Bar`, `Same Weapon`, `Boots Fight`.

**Settings & Tuning**: Energy Shield vs. Bend Down, Instant KO vs. Damage Recovery, Gravity (`Normal` / `Low-G` / `Zero-G`), Character Passives, Big Head, One-Hit KO, Sudden Death, plus live sliders for Damage (`0.5x–2.0x`), Jump (`0.7x–1.6x`), and Skill Cooldown Speed (`0.5x–2.0x`).

## Content

20 weapons with color-cycling abilities (`Red` burst, `Purple` dash/pull, `Green` shield/control, `Blue` zone/freeze), 16 procedural characters with 3-part Mix & Match (Head, Body, Cape) and optional passives, and 10 dynamic arenas (+ Soccer & Survival stages).

<details>
<summary>Weapons (20)</summary>

**Classic & Melee**

| Weapon | Skill | DMG | Reach | KB | CD | Rotation |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| Dual Katana | Flash Cross-Slash | 18 | 92 | 520 | 3.6s | Red, Purple |
| Gravity Hammer | Singularity Slam | 28 | 98 | 860 | 4.8s | Purple, Red |
| Chain Scythe | Reaper Hook | 20 | 108 | 560 | 4.0s | Purple, Green |
| Portal Blade | Blink Rift | 17 | 88 | 480 | 4.2s | Blue, Purple |
| Power Pole | Nyoibo Extend 3x | 19 | 118 | 640 | 3.2s | Red, Green |
| Twin Lightsaber | Saber Boomerang | 21 | 96 | 540 | 3.8s | Blue, Red |
| Boomerang Axe | Orbit Cleave | 23 | 90 | 680 | 4.0s | Red, Purple |
| Yo-Yo Sawblade | Grinder Lock | 19 | 95 | 520 | 4.1s | Red, Green |
| Ice Lance | Glacier Freeze | 20 | 112 | 560 | 4.5s | Blue, Purple |
| Lightning Whip | Thunder Snap | 18 | 115 | 500 | 3.9s | Blue, Green |

**Anime, Sci-Fi & Chaos**

| Weapon | Skill | DMG | Reach | KB | CD | Rotation |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| Serious Gloves | Wind Cannon | 30 | 70 | 980 | 4.6s | Red, Purple |
| Kame Gauntlets | Hyper Beam Clash | 22 | 74 | 680 | 4.8s | Blue, Red |
| Hollow Void Orb | Blue / Red / Purple | 21 | 84 | 720 | 4.5s | Blue, Red, Purple |
| Domain Katana | Delayed Cut Zone | 22 | 98 | 600 | 4.4s | Red, Purple |
| Black Hole Gun | Singularity Pull | 16 | 80 | 520 | 5.2s | Purple, Blue |
| Chrono Watch | Time-Stop Field | 18 | 76 | 560 | 5.5s | Blue, Green |
| Magnet Claws | Pull & Catapult | 19 | 82 | 690 | 3.8s | Purple, Red |
| Uno Reverse | NO U! Parry 1.4x | 15 | 78 | 740 | 3.5s | Green, Red |
| Nokia 3310 | Concrete Cracker | 29 | 88 | 920 | 4.6s | Red, Blue |
| Banana Cannon | Slip-ocalypse | 16 | 84 | 540 | 3.8s | Green, Red |

</details>

<details>
<summary>Characters (16)</summary>

| Character | Passive | Notes |
| :--- | :--- | :--- |
| Goku | Auto SSJ/UI + Dash 15% | Auto-transforms at <65% HP (SSJ) and <30% HP (UI) |
| Saitama | Serious KB +18% | Specular bald head, white cape |
| Gojo Satoru | Mini-Infinity 7s | Blindfold + cyan Six Eyes glint |
| Luffy Gear 5 | Rubber Bounce +20% | Cloud hair silhouette |
| Naruto Kyuubi | Chakra Regen +2% | Fox ears, red eyes |
| Sukuna | Cleave Bleed +5% | Quad red eyes |
| Vergil | Quick Sheathe +15% | Blue coat + cape |
| JoJo | Menacing Poise +20% | Visor cap with gold emblem |
| Shadow Ninja | Shadow Air-Jump +12% | Red headband + scarf |
| Cyber Mecha | Nano Armor -10% | Cyan visor |
| Skeleton King | Undying 1HP 1.2s | Crown + purple cape |
| Astronaut | Low Gravity -12% | Gold visor |
| Void Knight | Soul Parry +4% HP | Horned white mask |
| Spartan | Blood Fury +18% LowHP | Red war-stripe + cape |
| Demon Hunter | Breathing CD -12% | Emerald palette + cape |
| Glitch OG | Phase Flicker 10% | Live sinusoidal RGB ghosting |

</details>

<details>
<summary>Arenas (10 + 2 Mode Stages)</summary>

All stages run on a `1600x900` logical coordinate space.

- **Lava Pit Classic** (Lava): 3-platform dueling arena.
- **Sky Platforms** (Void): 4 oscillating horizontal/vertical platforms.
- **Ice Slippery Rink** (Water): Low-friction ice surfaces.
- **Low-G Moon** (Void): `0.45x` gravity.
- **Sawblade Factory** (Lava): Dual oscillating spinning sawblades.
- **Glass Bridge** (Lava): Crackable glass panels that break and respawn.
- **Rising Acid Lab** (Acid): Vertical multi-tier climb.
- **Trampoline Chaos** (Lava): High-bounce platforms across the stage.
- **Conveyor Belt** (Lava): Motorized platforms pushing fighters outward.
- **Portal Arena** (Void): Linked warp portals on opposite flanks.
- **Soccer Stadium** & **Zombie Horde**: Dedicated mode stages.

</details>

## Structure

```text
AndroidManifest.xml                       # API 26-33, sensorLandscape, hardwareAccelerated
build.sh                                  # Termux CLI build (aapt -> javac -> d8 -> zipalign -> apksigner)
res/drawable/ic_launcher.xml              # Vector launcher icon
src/id/rn11/supremeduelist/
├── MainActivity.java                     # Refresh rate selection, immersive fullscreen, lifecycle
├── audio/SoundSynth.java                 # 22050 Hz 8-voice procedural PCM AudioTrack mixer
├── content/
│   ├── ArenaDef.java                     # Stage geometry, hazards, spawns
│   ├── CharacterDef.java                 # 16 procedural characters + Canvas head renderer
│   └── WeaponDef.java                    # 20 weapons, color rotations + Canvas weapon renderer
├── core/Settings.java                    # SharedPreferences persistence for toggles, sliders, stats
├── game/
│   ├── Fighter.java                      # 12-node active ragdoll, Verlet cape, slash trails
│   └── GameWorld.java                    # Physics, AI, skills, survival, soccer, zero-GC pools
└── ui/GameView.java                      # SurfaceView render loop, menus, loadout, multi-touch HUD
```

## Build

Requires `aapt`, `javac` (Java 8 target), `d8`, `zipalign`, `apksigner`, `android.jar`, and `framework-res.apk` (standard Termux/Android CLI toolchain). Edit the paths at the top of `build.sh` to match your environment.

```bash
git clone https://github.com/glow-flow/supreme-duelist.git
cd supreme-duelist
chmod +x build.sh

./build.sh            # build & sign APK
./build.sh --install  # build, sign & install via ADB
```
