# ⚔️ Overdrive Duelist

**Ultra-lightweight, zero-asset, pure native Android stickman fighting game — engineered in Java 8 + `SurfaceView` Hardware Canvas for 90fps+ AMOLED chaos, zero ads, and instant 1P–4P local multiplayer.**

`id.rn11.supremeduelist` · **v1.0.0** · **Android 8.0+ (API 26–33)** · **Pure Java 8 (Zero Dependencies)** · **0 KB PNG / Audio Assets**

> Built as a passion project from scratch without Unity, Godot, Gradle bloat, sprite sheets, or audio files. Every ragdoll limb, anime aura, weapon slash trail, arena hazard, and sound effect is generated 100% procedurally in ~4,700 lines of Java and compiled directly on-device via Termux.

## ✨ Highlights & Technical Architecture

- **12-Node Active Ragdoll + Verlet Physics** — Full articulated stickman skeleton (`Head`, `Neck`, `Pelvis`, `Elbows`, `Hands`, `Knees`, `Feet`, `Weapon Tip`) paired with a 3-node Verlet cape/headband simulation and 12-frame weapon slash trails.
- **Zero-GC Real-Time Game Loop** — Pre-allocated primitive object pools (`12` fighters, `256` particles, `48` projectiles/zones, `24` floating combat texts) eliminate garbage-collection micro-stutters during intense 4-player and zombie horde fights.
- **Auto High Refresh Rate & Sticky Immersive Mode** — Automatically queries `Display.Mode` to lock the highest native refresh rate (90Hz / 120Hz AMOLED) in `sensorLandscape` with full-screen sticky immersive bars.
- **Anti-Collision Multi-Touch Controls** — `pointerId`-locked floating joysticks per screen zone allow clean 2P side-by-side and 3P–4P 4-corner local battles on a single phone, plus an optional dedicated Skill button.
- **Zero-Asset Procedural PCM Audio Synth** — Real-time 8-voice `AudioTrack` mixer (22,050 Hz mono, ~120 KB RAM, **0 KB APK audio footprint**) synthesizing 11 distinct SFX on startup: Slash, Metallic FM Clash, Heavy Bass Boom, Kamehameha Surge, Ice Crystal Freeze, Trampoline Bounce, Energy Shield Hum, KO Gong, Retro Monophonic Nokia 3310 Beep, UI Click, and Goal Horn.
- **Tactile Ragdoll Combat Feel** — Energy Shield vs. Bend Down, Instant KO Hazards vs. Damage Recovery, Hitstop, KO Slow-Motion, Dynamic Zoom Camera, and full persistent settings via `SharedPreferences`.

## 🎮 Game Modes & Battle Modifiers

### 6 Core Game Modes

| Mode | Players | Description |
| :--- | :--- | :--- |
| **1P Arcade / Duel** | 1P vs AI | Face 4 AI tiers (`easy`, `normal`, `hard`, `boss`) with Hard CPU win-streak tracking. |
| **2P Split** | 2P Local | Classic side-by-side single-device duel with independent floating joysticks. |
| **3P / 4P Chaos** | 3P–4P Local | 4-corner multi-touch Free-For-All or Team 2v2 on one screen. |
| **Zombie Survival** | 1P / 2P Co-op | Endless wave survival against Zombies, Skeletons, and Pumpkin Ghosts with roguelike upgrades between waves (`+25% Damage`, `+35 Max HP & Heal`, `Skill CD -20%`, `Vampiric +6 HP/Hit`, `Giant Weapon`). |
| **Ragdoll Soccer** | 1P–4P | Physics-driven stadium showdown with toggleable **Goalkeeper**, **Turrets**, and **Weapons**. |
| **Double Trouble** | 2v2 | Fast-paced team synergy battles with shared team protection. |

### 8 Battle Modes & Live Tuning

- **Battle Modes:** `Classic` · `Giant Weapon` · `Mutate` · `Random Gravity` · `Super Jump` · `No Health Bar` · `Same Weapon` · `Boots Fight`
- **Toggles:** Energy Shield, Instant KO, Gravity (`Normal` / `Low-G` / `Zero-G`), Character Passives, Health Numbers, Dynamic Camera, SFX, Dedicated Skill Button, Big Head, One-Hit KO, Sudden Death.
- **Sliders:** Damage Multiplier (`0.5x–2.0x`), Jump Multiplier (`0.7x–1.6x`), Skill Cooldown Speed (`0.5x–2.0x`).

## 🗡️ The Arsenal — 20 Unique Weapons

Every weapon uses a **Multi-Color Ability Rotation** that cycles dynamically on each cast:
- 🔴 **RED** — Burst / High Damage
- 🟣 **PURPLE** — Dash / Teleport / Pull
- 🟢 **GREEN** — Shield / Control / Recovery
- 🔵 **BLUE** — Zone / Freeze / Beam

### Classic & Melee (10)

| Weapon | Signature Skill | DMG | Reach | Knockback | CD | Ability Rotation |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| **Dual Katana** | Flash Cross-Slash | 18 | 92 | 520 | 3.6s | 🔴 → 🟣 |
| **Gravity Hammer** | Singularity Slam | 28 | 98 | 860 | 4.8s | 🟣 → 🔴 |
| **Chain Scythe** | Reaper Hook | 20 | 108 | 560 | 4.0s | 🟣 → 🟢 |
| **Portal Blade** | Blink Rift | 17 | 88 | 480 | 4.2s | 🔵 → 🟣 |
| **Power Pole** | Nyoibo Extend 3x | 19 | 118 | 640 | 3.2s | 🔴 → 🟢 |
| **Twin Lightsaber** | Saber Boomerang | 21 | 96 | 540 | 3.8s | 🔵 → 🔴 |
| **Boomerang Axe** | Orbit Cleave | 23 | 90 | 680 | 4.0s | 🔴 → 🟣 |
| **Yo-Yo Sawblade** | Grinder Lock | 19 | 95 | 520 | 4.1s | 🔴 → 🟢 |
| **Ice Lance** | Glacier Freeze | 20 | 112 | 560 | 4.5s | 🔵 → 🟣 |
| **Lightning Whip** | Thunder Snap | 18 | 115 | 500 | 3.9s | 🔵 → 🟢 |

### Anime, Sci-Fi & Meme Chaos (10)

| Weapon | Signature Skill | DMG | Reach | Knockback | CD | Ability Rotation |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| **Serious Gloves** | Wind Cannon | 30 | 70 | 980 | 4.6s | 🔴 → 🟣 |
| **Kame Gauntlets** | Hyper Beam Clash | 22 | 74 | 680 | 4.8s | 🔵 → 🔴 |
| **Hollow Void Orb** | Blue / Red / Purple | 21 | 84 | 720 | 4.5s | 🔵 → 🔴 → 🟣 |
| **Domain Katana** | Delayed Cut Zone | 22 | 98 | 600 | 4.4s | 🔴 → 🟣 |
| **Black Hole Gun** | Singularity Pull | 16 | 80 | 520 | 5.2s | 🟣 → 🔵 |
| **Chrono Watch** | Time-Stop Field | 18 | 76 | 560 | 5.5s | 🔵 → 🟢 |
| **Magnet Claws** | Pull & Catapult | 19 | 82 | 690 | 3.8s | 🟣 → 🔴 |
| **Uno Reverse** | NO U! Parry 1.4x | 15 | 78 | 740 | 3.5s | 🟢 → 🔴 |
| **Nokia 3310** | Concrete Cracker | 29 | 88 | 920 | 4.6s | 🔴 → 🔵 |
| **Banana Cannon** | Slip-ocalypse | 16 | 84 | 540 | 3.8s | 🟢 → 🔴 |

## 🥷 The Roster — 16 Procedural Characters (0 KB PNG)

All 16 fighters are drawn in real time via Android `Canvas` primitives and support **3-Part Mix & Match** (Head, Body, Cape) plus toggleable balanced passives. Several characters feature dynamic visual effects—such as **Goku** auto-transforming from Base (`>65% HP`) → Super Saiyan Gold (`30–65% HP`) → Ultra Instinct Silver (`<30% HP`), and **Glitch OG** rendering live RGB chromatic ghosting.

| # | Character | Balanced Passive | Signature Procedural Visual |
| :---: | :--- | :--- | :--- |
| 1 | **Goku** | Auto SSJ/UI + Dash 15% | Spiky hair + live HP-based SSJ/UI aura |
| 2 | **Saitama** | Serious KB +18% | Specular shiny bald head + white cape |
| 3 | **Gojo Satoru** | Mini-Infinity 7s | White spikes, blindfold & neon Six Eyes glint |
| 4 | **Luffy Gear 5** | Rubber Bounce +20% | Cloud hair silhouette & crimson eyes |
| 5 | **Naruto Kyuubi** | Chakra Regen +2% | Glowing golden fox ears & red eyes |
| 6 | **Sukuna** | Cleave Bleed +5% | Pink hair & quad crimson eyes |
| 7 | **Vergil** | Quick Sheathe +15% | Royal blue coat & flowing cape |
| 8 | **JoJo** | Menacing Poise +20% | Visor cap with golden emblem |
| 9 | **Shadow Ninja** | Shadow Air-Jump +12% | Crimson headband & flowing scarf |
| 10 | **Cyber Mecha** | Nano Armor -10% | Glowing cyan tactical visor |
| 11 | **Skeleton King** | Undying 1HP 1.2s | Skull silhouette, golden crown & royal cape |
| 12 | **Astronaut** | Low Gravity -12% | Reflective amber helmet visor |
| 13 | **Void Knight** | Soul Parry +4% HP | White horned mask & dark cape |
| 14 | **Spartan** | Blood Fury +18% LowHP | Crimson eye war-stripe & battle cape |
| 15 | **Demon Hunter** | Breathing CD -12% | Emerald haori palette & cape |
| 16 | **Glitch OG** | Phase Flicker 10% | Live sinusoidal Cyan/Magenta RGB ghosting |

## 🌋 Arenas — 10 Dynamic Stages + 2 Mode Stadiums

All arenas run in a unified `1600 × 900` logical coordinate space with responsive camera framing.

| Arena | Hazard | Signature Mechanic |
| :--- | :--- | :--- |
| **Lava Pit Classic** | Lava | Classic 3-platform dueling layout over molten lava |
| **Sky Platforms** | Void | 4 oscillating horizontal & vertical moving platforms |
| **Ice Slippery Rink** | Water | Low-friction ice surfaces for high-speed slide combos |
| **Low-G Moon** | Void | `0.45x` lunar gravity for extended aerial duels |
| **Sawblade Factory** | Lava | Dual oscillating spinning circular sawblades |
| **Glass Bridge** | Lava | Crackable, breakable glass panels that respawn over time |
| **Rising Acid Lab** | Acid | Multi-tier vertical climb above corrosive acid |
| **Trampoline Chaos** | Lava | High-bounce launch platforms across the entire stage |
| **Conveyor Belt** | Lava | Motorized belt platforms pushing fighters toward the edge |
| **Portal Arena** | Void | Linked twin warp portals across opposite flanks |
| **Soccer Stadium** *(Mode)* | Void | Enclosed pitch with ceiling, goals, and optional turrets |
| **Zombie Horde** *(Mode)* | Lava | 4-platform survival fortress built for kiting waves |

## 🗂️ Project Structure

```text
supreme-duelist/
├── AndroidManifest.xml                       # API 26–33, sensorLandscape, hardwareAccelerated
├── build.sh                                  # Pure CLI Termux build pipeline (aapt -> javac -> d8 -> zipalign -> apksigner)
├── res/
│   └── drawable/ic_launcher.xml              # Vector adaptive launcher icon
└── src/id/rn11/supremeduelist/
    ├── MainActivity.java                     # High refresh rate lock, sticky immersive mode, lifecycle
    ├── audio/
    │   └── SoundSynth.java                   # 22050 Hz 8-voice procedural PCM AudioTrack synthesizer
    ├── content/
    │   ├── ArenaDef.java                     # 10 dynamic arenas + Soccer & Survival stadiums
    │   ├── CharacterDef.java                 # 16 procedural characters, passives & Canvas head renderer
    │   └── WeaponDef.java                    # 20 weapons, ability color rotations & Canvas weapon renderer
    ├── core/
    │   └── Settings.java                     # Persistent toggles, sliders, battle modes & high scores
    ├── game/
    │   ├── Fighter.java                      # 12-node active ragdoll, 3-node Verlet cape & slash trail
    │   └── GameWorld.java                    # Physics engine, AI, skills, survival waves, soccer & zero-GC pools
    └── ui/
        └── GameView.java                     # SurfaceView 90fps renderer, crisp arcade UI, loadout & multi-touch HUD
```

## 🛠️ Building & Installing (Termux / CLI Android SDK)

This project requires **no Android Studio and no Gradle**—it compiles straight from the command line using standard Android build tools in Termux (or any Linux environment with Android SDK CLI tools).

### Prerequisites

- `aapt` (Android Asset Packaging Tool)
- `javac` (JDK supporting `-source 1.8 -target 1.8`)
- `d8` (DEX compiler)
- `zipalign` & `apksigner`
- `android.jar` & `framework-res.apk`
- `adb` *(optional, for `--install`)*

### Quick Build

1. Clone the repository:
   ```bash
   git clone https://github.com/glow-flow/supreme-duelist.git
   cd supreme-duelist
   ```
2. Update the local paths (`ROOT`, `ANDROID_JAR`, `KEYSTORE`, `BACKUP_DIR`) at the top of `build.sh` to match your environment.
3. Compile, package, align, and sign the APK:
   ```bash
   chmod +x build.sh
   ./build.sh
   ```
4. Build and install directly via ADB:
   ```bash
   ./build.sh --install
   ```

The script runs a 5-stage native pipeline (`aapt package` → `javac` → `d8` → `zipalign` → `apksigner`) and outputs a signed `SupremeDuelistLite-v1.0.0.apk`.

## 🤝 Contributing

Ideas for new procedural weapons, arena hazards, AI behaviors, or optimization tricks are always welcome—feel free to fork the repository and open a Pull Request.
