<p align="center"><img src="docs/images/banner.png" alt="Immersive Atomic" width="520"></p>

# Immersive Atomic

![Minecraft](https://img.shields.io/badge/Minecraft-1.12.2-62b47a)
![Forge](https://img.shields.io/badge/Forge-14.23.5-e04e14)
![Immersive Engineering](https://img.shields.io/badge/Immersive%20Engineering-0.12--98-f5a623)
![Status](https://img.shields.io/badge/status-beta-yellow)
![License](https://img.shields.io/badge/license-All%20Rights%20Reserved-lightgrey)

An Immersive Engineering addon that brings the nuclear fuel cycle to life: process uranium through chemical multiblock machines, enrich it, run reactors and manage heat, power and waste, all in the Immersive style.

> **Beta.** The mod is under active development. Machines, recipes, numbers and registry names may still change between versions. Do not use it in worlds you care about yet.
>
> **Releases:** [0.2.1](../../releases/tag/v0.2.1) has the new name, rebuilt machines, the Acheson Furnace and the Reconversion Unit; [0.2.0](../../releases/tag/v0.2.0) completes **line 2** (yellowcake to enriched uranium hexafluoride); [0.1.0](../../releases/tag/v0.1.0) completed **line 1** (uranium powder to yellowcake). Fuel fabrication is next.

**Wiki:** [flipthunder2607.github.io/Immersive-Atomic-wiki](https://flipthunder2607.github.io/Immersive-Atomic-wiki/). Every machine, item and fluid, the production lines as interactive flow charts and the plans for enrichment and fuel fabrication (in Portuguese for now).

---

## About

Immersive Atomic follows the real nuclear fuel cycle, step by step, with big multiblock machines built in the world and formed with the Engineer's Hammer, just like Immersive Engineering's own.

Design goals:

- **Immersive first.** Machines look and behave like IE machines: real structures, animated parts, IE-style GUIs, JEI pages and sounds.
- **An ecosystem, not a black box.** No machine works alone. Each step needs products, energy and by-products from other IE machines and from the rest of the line.
- **Grounded, not a chemistry exam.** Processes are inspired by real uranium processing, simplified into game mechanics. Reagents are game abstractions.
- **IE is enough.** The whole line is playable with Immersive Engineering alone. Other mods (such as Immersive Petroleum) may offer better optional routes, never mandatory ones.

## Current content

Release 0.2.1 has the whole of lines 1 and 2 (see [Production line](#production-line)), the Reconversion Unit, the Acheson Furnace, the supplies line's ores, metals and alloys, and the Instrumentation Workbench. Items marked *Work in progress* in their tooltip have no use yet.

### Machines

| Machine | Size | What it does |
|---|---|---|
| **Chemical Processing Unit** | 4×6×4 | Batch leaching reactor; units side by side join into a row. Turns IE uranium powder, Processing Reagent and water into **Uranium Slurry**. |
| **Filtration Unit** | 3×3×9 | Filter press. Splits the slurry into **Crude Uranium Solution** and **Wet Mineral Residue**. Uses 28 replaceable filters that wear out, with ports to automate the swap. Fully animated: actuators, plates and a discharge conveyor. |
| **Chemical Separation Unit** | 5×4×7 | Solvent extraction in two mixer-settler stages. Turns the crude solution into **Purified Uranium Solution** and **Chemical Effluent**; the solvent goes round inside and only its losses are topped up. |
| **Metal Extractor** | 4×4×4 | Electrolytic cell. Plates the metals dissolved in the Chemical Effluent onto six electrode plates, which rise to be scraped over a tray: **Mixed Metal Deposit** and **Depleted Effluent**. Three electrode plates (steel, lead-silver, electrum-coated) with growing yield and life. Animated platform, tray and scraper. |
| **Precipitation Unit** | 5×7×5 | Agitated tank and screw dewaterer. Turns the purified solution and the Precipitating Agent into **Wet Uranium Concentrate** and **Chemical Effluent**. Animated agitator and liquid behind the tank's window. |
| **Industrial Dryer** | 5×7×4 | Paddle dryer with heaters and a condenser. Turns the wet concentrate into **Yellowcake**, the end of line 1, and collects the **Process Condensate**. A drum loading station beside it fills **Concentrate Drums** on an animated conveyor. Heaters that glow while they run, steam and dust. |

The effluent never has to be dumped: it goes back into the Chemical Processing Unit as recycled liquor (saving reagent), through the Metal Extractor, or is neutralized with quicklime in IE's Mixer. The Filtration Unit filters the neutralized sludge into Neutralization Cake and plain water, and the cake replaces clay in IE's concrete.

What sets them apart:

- **Animated GUIs** that draw the machine itself between riveted panels, with IE's own slots, tanks and status light
- **Animated 3D parts**: plates, agitators, conveyors, drums and gears that move while the machine works
- **Sounds** for the running machine and for every step of its process
- **Glowing parts** (heaters, signal lamps) that light up while it runs, without lighting the world
- **Hit boxes that follow the 3D model**, and Hwyla/Waila showing the machine itself

### Items, fluids and blocks

- **Ores:** Fluorite Ore (Overworld, and a vein of IE's Excavator); Fluorite and Fluorite Dust
- **Items:** Gypsum, Processing Reagent, Filter, Wet Mineral Residue, Neutralized Mineral Residue, Electrode Plates (steel, lead-silver, electrum-coated), Mixed Metal Deposit, Quicklime, Neutralization Cake, Precipitating Agent, Wet Uranium Concentrate, Uranium Concentrate (Yellowcake); for later stages, Fluorination Ash, Depleted Uranium Oxide and Depleted Uranium Ingot (IE's Arc Furnace)
- **Fluids** (animated, with buckets): Uranium Slurry, Crude Uranium Solution, Extraction Solvent, Stripping Solution, Purified Uranium Solution, Chemical Effluent, Neutralized Sludge, Depleted Effluent, Process Condensate, Sulfuric Acid, Steam, Hydrofluoric Acid, Hydrogen, Oxygen (the last five shared with other mods by name), and the five Uranium Hexafluorides of the enrichment line (natural, low, medium, high, depleted; registered, not used yet); every one can be poured from its bucket
- **Blocks:** Concentrate Drum, which keeps its yellowcake when broken; Impure Agglomerate, a heavy building block made from process waste, and the building blocks fired from it (Agglomerate Block, Tile, Bricks, Brick Stairs and Slab); the gypsum Plaster Block and its Tile, Bricks, Brick Stairs and Slab; five engineering blocks (precision, nuclear, control, radioactive handling, chemical), with recipes, that join into connected walls with the CTM mod; Lead Glass
- **Engineering parts:** Remote Manipulator, Precision Bearing, Electronic and Relay Modules
- **Computer parts** (in development, creative tab only): electronic and relay modules, core memory, punched card and paper tape, disk pack, magnetic tape, link cable, continuous form paper, link connector and link relay
- **Hazard tooltips** on materials: radioactive, corrosive, flammable, toxic, oxidizer, caustic, hot. They are informative only for now.

Some items and fluids are already registered for the next machines. Until those machines exist, they can only be stored.

## Production line

The mod follows uranium from powder to fuel in production lines. Each machine hands its product to the next one,
and the by-products go back into the line instead of being thrown away.

### Line 1: uranium powder to yellowcake (released in 0.1.0)

```
Uranium powder (IE)
  │
  ▼  Chemical Processing Unit ──────► Uranium Slurry
  ▼  Filtration Unit ───────────────► Crude Uranium Solution   (+ Wet Mineral Residue)
  ▼  Chemical Separation Unit ──────► Purified Solution        (+ Chemical Effluent)
  ▼  Precipitation Unit ────────────► Wet Uranium Concentrate  (+ Chemical Effluent)
  ▼  Industrial Dryer ──────────────► Yellowcake               (+ Process Condensate)
```

The **Metal Extractor** branches off the separation step and recovers the dissolved metals from the effluent before
it is treated. The effluent itself is recycled, neutralized with quicklime or filtered into building material.

### Line 2: conversion and enrichment (released in 0.2.0)

Line 2 makes its own supplies instead of depending on other mods, turns the yellowcake into uranium hexafluoride,
enriches it, and treats the tails:

| Machine | Status |
|---|---|
| **Sulfuric Acid Unit**: sulfur and water into sulfuric acid, with steam from its waste heat boiler | Released |
| **Hydrofluoric Acid Kiln**: fluorite dust and sulfuric acid into hydrofluoric acid (+ gypsum) | Released |
| **Electrolyzer**: water into hydrogen and oxygen | Released |
| **Conversion Unit**: yellowcake, hydrogen and hydrofluoric acid into uranium hexafluoride | Released; to be remade in three modules |
| **Enrichment Unit**: centrifuge cascades (2, 4 or 6 banks), natural hexafluoride into enriched and depleted hexafluoride | Released; to be remade as a modular cascade |
| **Deconversion Unit**: depleted hexafluoride and steam into depleted uranium oxide and hydrofluoric acid | Released |

## Roadmap

| Stage | Status |
|---|---|
| **Line 1**: uranium powder to yellowcake, with effluent treatment and the Concentrate Drum | Released in 0.1.0 |
| **Line 2**: supplies (sulfuric acid, hydrofluoric acid, hydrogen), conversion, enrichment and deconversion | Released in 0.2.0 |
| **Lines 1 and 2 rework**: new models, conversion in three modules, modular enrichment cascade | Planned |
| **Hazards**: contamination (radiological, chemical, particulate, physical), protective equipment, shielding, dosimetry, decontamination | Planned |
| **Materials**: the Acheson Furnace works (nuclear graphite, boron carbide); UHP electrodes next | In development |
| **Line 3, fuel fabrication**: the Reconversion Unit works; the Pellet Press is being built; sintering furnace and fuel assembly next | In development |
| **Reactors**: a graphite-moderated, light-water-cooled channel reactor (fuel in individual channels, boiling water, steam drums), with an analog control and automation system (see [`TODO_List_automation.md`](TODO_List_automation.md)). The reactor makes heat and steam; turbines and alternators turn it into power, and the steam is shared by name so other mods' turbines can use it too | Planned |
| **Spent fuel and waste management** | Planned |
| **Balancing pass** (energy, time and quantities are placeholders) | Planned |

## Requirements

| Dependency | Version |
|---|---|
| Minecraft | 1.12.2 |
| Minecraft Forge | 14.23.5.2847 or newer |
| [Immersive Engineering](https://www.curseforge.com/minecraft/mc-mods/immersive-engineering) | 0.12-98 or newer, **required** |
| [JEI](https://www.curseforge.com/minecraft/mc-mods/jei) | optional, for recipe pages |

## Installation

Download the JAR of the latest pre-release from [Releases](../../releases) (currently 0.2.1).

1. Install Minecraft Forge for 1.12.2.
2. Put Immersive Engineering and the Immersive Atomic JAR in the `mods` folder.
3. Start the game. The machines appear in the *Immersive Atomic* creative tab, and their structures are described on their JEI pages.

## Building from source

You need a **JDK 8**. Newer JDKs do not work with ForgeGradle 2.

```sh
git clone https://github.com/FlipThunder2607/Immersive-Atomic.git
cd Immersive-Atomic
./gradlew build        # Windows: gradlew.bat build
```

The JAR is written to `build/libs/immersiveatomic-1.12.2-<version>.jar`.

- The first build downloads Gradle, Forge, the Minecraft mappings and the dependencies, so it takes a while.
- `build` also runs the multiblock structure tests.
- To run a development client, use `./gradlew setupDecompWorkspace`, then `./gradlew runClient`, or generate IDE files with `./gradlew idea` / `./gradlew eclipse`.

## Contributing

Bug reports and suggestions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## License

Immersive Atomic is under its own [license](LICENSE), based on Blu's License of Common Sense (Immersive Engineering's): all rights reserved, with explicit permissions. You may read the code, contribute, use the mod in modpacks and servers and make addons; you may not repost or sell it, or reuse its code or art without permission. Versions up to 0.2.0 were released under the GPL-3.0 and remain under it.

**Official downloads:** GitHub, [CurseForge](https://www.curseforge.com/minecraft/mc-mods/immersive-atomic) and [Modrinth](https://modrinth.com/mod/immersive-atomic) only. Copies on other sites are not ours and may have been changed.

## Credits

- [Immersive Engineering](https://github.com/BluSunrize/ImmersiveEngineering) by BluSunrize and contributors. This addon builds on its API and references its textures at runtime.
- Some item icons and block textures (such as the furnace heater faces of the Industrial Dryer) are copies or remixes of Immersive Engineering textures. They are not covered by this mod's license: they stay under [Immersive Engineering's license](https://github.com/BluSunrize/ImmersiveEngineering/blob/master/LICENSE) and are used under its clause for addons.
