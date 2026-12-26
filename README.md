<p align="center"><img src="docs/images/banner.png" alt="Immersive Atomic" width="520"></p>

# Immersive Atomic

![Minecraft](https://img.shields.io/badge/Minecraft-1.12.2-62b47a)
![Forge](https://img.shields.io/badge/Forge-14.23.5-e04e14)
![Immersive Engineering](https://img.shields.io/badge/Immersive%20Engineering-0.12--98-f5a623)
![Status](https://img.shields.io/badge/status-beta-yellow)
![License](https://img.shields.io/badge/license-All%20Rights%20Reserved-lightgrey)

An Immersive Engineering addon that brings the nuclear fuel cycle to life: process uranium through big multiblock machines, enrich it, make fuel and run reactors, all in the Immersive style.

> **Beta.** Machines, recipes and numbers may still change between versions. Do not use it in worlds you care about yet.

**Wiki:** [flipthunder2607.github.io/Immersive-Atomic-wiki](https://flipthunder2607.github.io/Immersive-Atomic-wiki/): every machine, item and fluid, and the production lines as interactive flow charts.

**Downloads:** [CurseForge](https://www.curseforge.com/minecraft/mc-mods/immersive-atomic), [Modrinth](https://modrinth.com/mod/immersive-atomic) and [Releases](../../releases) only.

## About

The mod follows the real nuclear fuel cycle, simplified into game mechanics, with machines built in the world and formed with the Engineer's Hammer, like IE's own:

- **Immersive first:** animated machines, IE-style GUIs, JEI pages and sounds.
- **An ecosystem:** each step needs products, energy and by-products from other machines; waste goes back into the line.
- **IE is enough:** everything is playable with Immersive Engineering alone; other mods only add optional routes.

## Roadmap

| Stage | Status |
|---|---|
| **Line 1**: uranium powder to yellowcake | Released in 0.1.0, rebuilt in 0.2.2 |
| **Line 2**: conversion, enrichment and deconversion | Released in 0.2.0, rebuilt in 0.2.2 |
| **Support machines**: acids, hydrogen, oils, salt, graphite, neutralization | Released in 0.2.2 |
| **Line 3**: fuel fabrication | In development |
| **Radiation**: detectors, dose and a creative test source | First part in 0.2.2 |
| **Reactors**, **spent fuel and waste**, what radiates and protection from it | Planned |

## Branches

| Branch | Minecraft |
|---|---|
| `1.12.2` | 1.12.2 (Forge, IE 0.12): main development |
| `1.21.1` | 1.21.1 port, in progress |

## Updating from 0.2.1

**Take your machines apart before you change the JAR.** Almost all of them have a new structure in 0.2.2; the [changelog](CHANGELOG.md) lists which.

## Requirements and installation

Minecraft 1.12.2, Forge 14.23.5.2847 or newer, [Immersive Engineering](https://www.curseforge.com/minecraft/mc-mods/immersive-engineering) 0.12-98 or newer (required), [JEI](https://www.curseforge.com/minecraft/mc-mods/jei) (optional). Put IE and the Immersive Atomic JAR in the `mods` folder.

## Building from source

Needs a **JDK 8** (ForgeGradle 2 does not run on newer ones).

```sh
git clone https://github.com/FlipThunder2607/Immersive-Atomic.git
cd Immersive-Atomic
./gradlew build        # Windows: gradlew.bat build
```

The JAR goes to `build/libs/`. Read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## License

Immersive Atomic is under its own [license](LICENSE), based on Blu's License of Common Sense (IE's): all rights reserved, with explicit permissions. You may read the code, contribute, use the mod in modpacks and servers and make addons; you may not repost or sell it, or reuse its code or art without permission. Versions up to 0.2.0 remain under the GPL-3.0.

## Credits

- [Immersive Engineering](https://github.com/BluSunrize/ImmersiveEngineering) by BluSunrize and contributors: this addon builds on its API and references its textures at runtime.
- Some icons and textures are copies or remixes of IE's; they stay under [IE's license](https://github.com/BluSunrize/ImmersiveEngineering/blob/master/LICENSE), used under its clause for addons.
