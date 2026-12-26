# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). While the major version is 0 the mod is in development and every
release is a GitHub pre-release; a release marks a milestone (a whole production line), a new milestone bumps the minor
number and fixes between milestones bump the patch number. The tag, the JAR and
the release title always carry the same version.

## [0.2.2] - 2026-12-25

Every machine of lines 1 and 2 rebuilt, the Conversion Unit split into three, and new support machines for the oils, the salt and the waste.

### Before updating a world: take these machines apart
Every machine of 0.2.1 but the Reconversion Unit has a new structure. **Before you change the JAR, empty them and take them apart, then build
them again from the manual:**
- **Line 1:** Chemical Processing Unit, Filtration Unit, Chemical Separation Unit, Metal Extractor, Precipitation Unit, Industrial Dryer.
- **Line 2 and its supplies:** Sulfuric Acid Unit, Hydrofluoric Acid Kiln, Electrolyzer, Acheson Furnace, Deconversion Unit.
- **Enrichment Unit** (all three sizes) and **Conversion Unit**: the most important ones. The Conversion Unit and the two larger Enrichment
  Units no longer exist, so the blocks and contents of one left standing are lost.

Leave the **Reconversion Unit** standing: it goes on working, but it cannot be formed again in this version. Its two outputs changed places (see Fixed).
Back up the world first.

### Added
- **Config, machines**: each machine's tab also sets its energy buffer, tank sizes, output flow and standby energy, and where it
  applies the reactor's flows, the recycled effluent per batch, the insulating oil's wear, the heavy water per cycle, the
  furnace's heating time and the fast mode's loss. The defaults are the numbers the machines already had; the server's are sent
  to its players.
- **Config, performance**: how far away the machines' moving parts, lights and particles are drawn, particles on or
  off, how far the machines are heard, and how many sounds the game plays at once (64, up from Minecraft's 28).
- **CraftTweaker**: scripts can add and remove recipes of the Acheson Furnace (`mods.immersiveatomic.AchesonFurnace`) and the
  Instrumentation Workbench (`mods.immersiveatomic.InstrumentationWorkbench`).
- **Reduction Unit**, the first of the three machines that replace the Conversion Unit: a 9x11x13 multiblock (547 blocks) that
  turns yellowcake and hydrogen into uranium dioxide powder and water. Yellowcake goes in only inside Concentrate Drums: a hoist tips
  each one into the hopper and sends it back empty. The hydrogen lifts the powder bed before the work starts; without power or
  hydrogen the bed settles and the cycle waits. A comparator on the redstone block reads the hopper. The powder goes to the Hydrofluorinator.
- **Hydrofluorinator**, the second of the three: a 9x11x12 multiblock (581 blocks) that turns the dioxide powder and hydrofluoric acid
  into green salt and dilute acid. Its two screw reactors take half a minute to heat, shown on a bar in the interface and on the
  glowing heaters; without power they cool slowly and the cycle goes on where it stopped. Standing against the Reduction Unit it takes
  the powder straight from it.
- **Fluorination Unit**, the last of the three: a 9x11x13 multiblock (528 blocks) that turns the green salt and hydrofluoric acid into
  uranium hexafluoride, with some hydrogen and now and then fluorination ash. Three cells with a graphite electrode each make the fluorine:
  they fill the machine first, shown on a bar in the interface and in the light and bubbles of the baths, and only then the flame burns.
  Without power the fluorine falls slowly and the cycle waits. The electrodes wear out and the transformer uses insulating oil. A comparator on the
  redstone block reads the fluorine.
- **The conversion in a row**: the Reduction Unit, the Hydrofluorinator and the Fluorination Unit side by side join their pipes. Powder and salt
  go straight on, the last two share their hydrofluoric acid, and with all three the hydrogen goes back to the reduction.
- **Precipitation Unit**: a crystal bed. A layer of crystals stays in the thickener after each batch and seeds the next: batches in a
  row of the same material precipitate up to 25% faster (a setting), and a full bed saves one agent a batch. Another material or a
  long wait loses it.
- **Hydrofluoric Acid Kiln**: a new model and structure (151 blocks). The drum heats up
  before it works, shown on a bar in the interface and on the glowing coils, and cools slowly. It recovers the Hydrofluorinator's dilute acid. 1,000 mB of it and 250 mB of sulfuric acid give 400 mB of
  hydrofluoric acid, without fluorite or gypsum. The dilute acid has its own port, at the back, and is used before fluorite.
- **Neutralizer**: a 5x7x9 multiblock (149 blocks) that neutralizes acid residues with quicklime, one at a time. 1,000 mB of chemical or
  depleted effluent give as much neutralized sludge; 1,000 mB of dilute hydrofluoric acid give 1 fluorite dust and 750 mB of water; 1,000 mB
  of sulfuric acid give 1 gypsum and 750 mB of water. 5 seconds, 32 IF/t. The liquid's level and colour in the vat follow the tank.
- **Downs Cell**: a 5x9x7 multiblock (217 blocks) that melts salt and splits it with the current: 8 salt give 1,000 mB of liquid sodium and
  1,000 mB of chlorine in 60 seconds, 256 IF/t. The bath has to melt first; it keeps its heat between batches and cools slowly while the
  cell stands (2 minutes to cold), seen in its crust and glow and heard as it warms up. It stops when either tank is full.
- **Distiller**: a 5x9x8 multiblock (177 blocks) that boils a liquid apart. 1,000 mB of water give 900 mB of distilled water in 5 seconds, and a salt
  every 4 batches; 500 mB of bleached oil and 200 mB of steam give 450 mB of insulating oil in 20 seconds. 128 IF/t; steam saves energy on the water.
- **The oils' chain**: castor oil is degummed and neutralized in the Chemical Processing Unit, bleached with clay, filtered in the Filtration
  Unit and distilled into the insulating oil of the transformers. The Chemical Processing Unit also makes the tricresyl phosphate of the hydraulic
  oil, hydrogenated castor oil and thickener soap, and the Chemical Separation Unit parts creosote into cresol and dephenolized creosote.
- **Heavy water**: the Electrolyzer collects a little from each batch of water. Nothing uses it yet.
- **Calcium chloride**: made in the Neutralizer from 1,000 mB of chlorine and a quicklime. An optional flux for the Downs Cell, in a slot of its
  own: the salt melts in half the time and the cell uses 20% less energy. One lasts 8 batches; the numbers are in the config.
- **Salt**: halite ore underground and as a vein of IE's Excavator, and a salt crust on the ocean floor, all in the config. The cell takes any `dustSalt`.
- **Tungsten**: wolframite ore in small, deep veins and as a vein of IE's Excavator, all in the config. IE's Crusher gets two dusts out of an
  ore and IE's Arc Furnace makes the ingot. The Assembly Station's welding head module takes a tungsten ingot in place of the graphite electrode.
- **Titanium**: there is no ore of it. IE's Crusher gets a titanium dust out of half of the zircon ores (a config number), besides the zircon, and
  IE's Arc Furnace makes the ingot.
- Tungsten and titanium come with nugget, plate, block, sheet metal and slab, under the ore dictionary names of the other mods
  (`oreTungsten`, `dustTitanium`, `blockSheetmetalTungsten`...).
- **Blocks of graphite and of nuclear graphite**, nine ingots each. The blocks of nuclear graphite, nuclear zirconium, hafnium and depleted
  uranium have a riveted plate on top with the element's symbol and number.
- **UHP Electrode**: a graphite electrode that lasts 8 times as long as IE's (a config number), for the Acheson Furnace, the Fluorination
  Unit and IE's Arc Furnace. The Acheson Furnace makes it from IE's electrode, 2 nuclear graphite and 250 mB of dephenolized creosote, and
  makes a worn one whole again for 1 nuclear graphite and as much creosote. Its tank takes either liquid, one at a time.
- **Chimneys**: the Reduction Unit's gives off steam and a small hydrogen flame while it works, the Fluorination Unit's a thin haze.
- **Ladders of the models**: in the Reduction Unit, the Hydrofluorinator and the Fluorination Unit the model's own ladders can be climbed; the builds need no
  ladder blocks.
- **Chromite Bricks**, a refractory of chromite dust, sand and clay fired in a furnace, with stairs and a slab; a steel plate
  makes them **Reinforced Chromite Bricks**, with a slab.
- **Radiation, first part**: the instruments and the dose. For now only the **Test Radiation Source** radiates, a creative block whose interface
  sets how much; uranium, machines and fuel do not radiate yet. Radiation falls with the square of the distance, and concrete, leaded glass, lead
  and formed machines stop part of it. The dose builds up in the body and makes the player ill in four steps, from hunger to constant
  damage; it goes down slowly by itself. A config tab sets it all, or turns it off.
- **Field Detector**: in the hand it hangs on the chest, with its probe on a cable; three scales, a needle and clicks that turn into a roar
  when the tube saturates. Placed on a floor or a wall it goes on measuring and gives a redstone signal that follows the needle.
- **Portable Counter**: only clicks, from anywhere in the inventory or from Baubles' belt slot.
- **Pocket Dosimeter**: one reading of the dose in the body, through its lens.

### Changed
- **Heating apart from the work**: the Distiller, the Hydrofluoric Acid Kiln, the Hydrofluorinator and the Industrial Dryer heat up as soon as they have power,
  even when empty, and stay hot while they wait, for a fraction of the energy; the Downs Cell keeps its bath molten the same way, and the Fluorination Unit fills with fluorine without waiting for the salt. A redstone signal lets them
  go cold. Their panels have a yellow LED: heating up; with the green one, hot and waiting.
- The creative tab and JEI list the items in one order, by topic: building, minerals, metals, chemicals, uranium, fuel, castor, machine
  parts, assembly, electronics, computers, then the fluids. New items no longer land at the end of JEI's list in an old world.
- **Enrichment Unit**: one machine that grows instead of three sizes. New model and structure: a head and one to four centrifuge
  modules (281 blocks, and 151 for each other module), added with the hammer without taking it apart. Each module opens a
  grade: 3, 5, 20 and now 90%; a key in the interface picks it, and spare modules raise the output. The centrifuges take a
  minute to spin up, need nearly full power for it (two HV connectors from three modules on) and stop in 30 seconds without power. New interface, with the rotation on a bar; the lamps show
  the four states (stopped, spinning up, full speed, working) and the sounds follow the real speed. The autoclave's heater glows while it works and the motors' coils with the speed.
- The effluents are neutralized in the Neutralizer; the two recipes for it in Immersive Engineering's Mixer are gone.
- **Metal Extractor**: brass bearings on its shafts, and the pump's own face.
- The arrow of the interfaces fills with the batch under way.
- **Engineering blocks:** new textures for the five, in the same colours: layered pipes with bigger parts, lightly worn.
- The Instrumentation Workbench's id is `instrumentation_workbench` (it was `in_workbench`); worlds convert on their own.
- Less work per frame near machines: only a machine's master block is asked to draw its moving parts and lights, not every block of it.
- The Filter Press and the Chemical Separation Unit form with the hammer on any side of the redstone block, like the other machines.
- Our recipes in Immersive Engineering's machines are added earlier, so CraftTweaker scripts can remove them.
- **Filter Press**: new 9x5x6 model with the plate pack, cloths that darken as they wear, the opening carriage and its own
  sounds, and the simple interface (water and hydraulic oil in; crude solution, chemical effluent and residue out). Idle with
  power it draws 1 IF/t for its gauges and lamps.
- **Deconversion Unit**: new model and structure (9x11x11, 491 blocks) and two and a half times the output: 1,000 mB of depleted
  hexafluoride and 500 mB of steam give 2 depleted uranium oxide and 600 mB of hydrofluoric acid in 10 s, at 192 IF/t, so one keeps up
  with a Fluorination Unit. Its candle filters fill with oxide dust, in view through their windows; when full, steam blown back through
  them cleans them and gives one more oxide. Without the steam for that it runs slower (a setting). A comparator on the redstone block
  reads the dust.
- **Industrial Dryer**: remade as a 6x6x9 multiblock (189 blocks).
  The chamber's temperature is a state now, shown on a bar in the interface: it dries only when hot, keeps its heat between batches and cools slowly
  while it stands. Steam can heat it in place of the heaters, and stripping solution washes the vapour's dust: one more yellowcake every 4 washed batches
  (no longer for free). A batch gives 750 mB of water. Conveyors can join the machine's own at both ends: empty drums in, full ones out.
  Fan, drums and conveyor move, the heaters glow, and the interface and the recipe pages follow the others.
- **Sulfuric Acid Unit**: new model and structure (5x9x8, 202 blocks). The sulfur
  goes from its pit by bucket elevator into the burner, one body with the boiler; then the converter and the absorption tower. While it works the
  fan turns, the blue flame burns, the catalyst heats up from the top down with the gas passing over it, and the acid drips in the tower. The heap in the pit is as high as there is sulfur in the machine. The recipe and the ports' places are the same.
- **Precipitation Unit**: new 5x9x7 model and structure (145 blocks, one pump): the crystalliser with its sight glass, the raised
  thickener and an octagonal drum filter. The solid and the liquid take the colour of the material. Selection and collision follow
  the model. The interface shows its 16,000 mB input tank instead of the batch in the vessel, and a batch only starts with
  all its solution and agent in.
- **Chemical Processing Unit**: new model. Units built side by side keep the frames between them and share the recycled liquor
  down to the last millibuckets; different liquors never mix.
- **Acheson Furnace**: heating the cold bed takes 30 seconds, up from 8 (a setting), and it takes 2 minutes to cool.
- **Acheson Furnace**: new model and structure (183 blocks), a hollow furnace of reinforced chromite bricks. Its transformer
  needs insulating oil, which wears with the energy used; without oil the furnace stops.
- **Filter Press**, **Electrolyzer** and **Metal Extractor**: the wiring now rests on the machine; no more copper bars in the air.
- Structures of six machines, so that each engineering block stands where its work is done. **Chemical Processing Unit**: eight chemical engineering blocks are the reactor's core.
  **Chemical Separation Unit** (165 blocks): the solvent's and stripping solution's inputs are chemical engineering, and the mixers
  are closed on top with steel sheetmetal. **Metal Extractor** (129 blocks): six chemical engineering blocks at the bottom of the vat.
  **Precipitation Unit**: the drum filter's trough is iron sheetmetal. **Electrolyzer**: chemical engineering fills the electrolyte tank,
  and its water tank, coolers and gas separators are aluminium sheetmetal instead of iron.
  **Hydrofluoric Acid Kiln** (151 blocks): nickel sheetmetal, which stands the acid, for the drum, the condenser and the acid tank, and
  chemical engineering in the drum's heated middle.
- Main machine tanks hold 16,000 mB.

### Fixed
- Seen from afar, the bases of the large machines no longer show dots and gaps with the ground through them.
- With many machines running, their sounds no longer cut each other: a machine too far to be heard takes no sound channel, and when
  the channels run out the nearest machines play first.
- Machines: long pipes, beams and tank walls no longer vanish when the block that draws them is out of view.
- **Metal Extractor:** the whole machine vanished from 64 blocks away; its body is part of the blocks now, like the other machines'.
- On a server, a machine's interface showed wrong numbers for more than 32,767 IF or mB.
- The manual's list of materials of the Industrial Dryer missed five kinds of block.
- A fluid whose name is shared with another mod could be taken for a different one in worlds where the other mod owns the name: with Immersive
  Technology, the Distiller stopped after the first batch. All machines now compare fluids by name.
- The Filter Press lost whole batches of slurry when the power went out as the filtering started.
- Output ports no longer load the chunk next to them, nor keep it loaded.
- The interfaces of the Conversion Unit and the largest Enrichment Unit closed at once when opened from their far end.
- A broken part gives back the block that was there when the machine was formed, even if the structure changed since.
- The Acheson Furnace and the Chemical Processing Unit could refuse hydrofluoric acid registered by another mod.
- The Reconversion Unit's two outputs were swapped: the acid now leaves by the fluid port (front) and the product by the item port
  (back), as the model shows. Pipes and conveyors on that end have to be swapped in existing worlds.
- Frame drops near the Filter Press and the Metal Extractor: their moving parts were rebuilt with the world's smooth light every
  frame; they are now compiled once and keep the block shading by face direction.
- Thin rims of the wrong colour on the Filter Press's faces (texture bleeding at the faces' borders).

### Removed
- **Reconversion Unit**: left out while line 3 is in development, as it will be remade; it cannot be built for now. One that already stands goes on
  working, but do not take it apart: it will not form again. Line 3's items stay in the game, marked "Work in progress".
- **Conversion Unit**: the Reduction Unit, the Hydrofluorinator and the Fluorination Unit do its work.
- **Process Condensate**: the Industrial Dryer's vapour becomes water.
- **Fluorinated Effluent**, which only the Conversion Unit made, and its recipe in IE's Bottling Machine. What is stored in tanks is lost.

## [0.2.1] - 2026-12-08

The first version named Immersive Atomic: rebuilt machines, the Acheson Furnace and the first machine of the fuel line.

### Added
- **Acheson Furnace**, the electric graphitization furnace: a 5x9 multiblock, 6 high (193 blocks), that makes nuclear graphite
  (IE's HOP graphite, coke dust and hydrofluoric acid, with slag left over) and boron carbide (boric acid and coke dust). It
  takes two of IE's graphite electrodes, which wear while the current flows. The bed heats up first, then all twelve material
  slots work at once, one item at a time in each; the material spreads itself over them (or with a button).
  The bed and the electrodes glow with the heat, fumes are drawn into the hood, sparks fly at the electrodes. Its own sounds, interface, JEI page, config section and manual entry.
- **Nuclear Graphite**, for the reactor's moderator.
- **Reconversion Unit**, the first working machine of the fuel line: a 4x9x4 multiblock (113 blocks) that turns enriched
  hexafluoride, steam and hydrogen into enriched uranium dioxide powder and hydrofluoric acid. The reactors fill a silo and the
  cabin empties it, as loose powder or in drums, each with its own start/pause key. With the Robotic Arm and Feeder modules the
  cabin opens, fills, labels and closes each drum in view; lubricating oil makes the modules last twice as long. Live status
  LEDs, gauges, hot coils and reactor windows, its own sounds, interface, JEI page and manual entry.
- **Powder drums**: the empty drum (steel plates and a lead plate) and the drum with up to 16 enriched powder of one grade. Both
  can be placed in the world, with the radiation sign and a band in the grade's colour; broken, a drum keeps its powder.
- **Config by topic**: ores (one section per mineral), machines (one per machine: energy and time modifiers, filter, electrode
  and module life) and crops. The server's machine settings are sent to the players.
- **Castor plant**, the crop behind the plant oils: three blocks tall, crossed sprites, five stages (seedling, young, adult,
  green pods, ripe pods). Seeds sometimes drop from tall grass; right-clicking the ripe pods picks them and sets the plant back
  to adult; left unpicked, the pods burst and scatter seeds. Bone meal works up to adult.
- Castor items: Castor Seeds, Castor Pods, Dried Castor Pods and Castor Cake (a fertiliser, used like bone meal).
- Castor recipes: pods dry in a furnace; IE's Crusher hulls the dried pods into seeds; IE's Squeezer presses the seeds into
  castor oil and castor cake (extra recipes; IE's own are untouched).
- New fluids for the power plant and its oils: chlorine, liquid sodium, castor oil, hydraulic oil, lubricating oil,
  insulating oil, phosphoric acid, cresol, tricresyl phosphate, superheated steam, distilled water, warm water and
  compressed air.
- Fuel pellets show their enrichment grade in the icon, like the enriched uranium dioxide.

### Changed
- **Chemical Processing Unit rebuilt**: a new 4x4 structure, 6 high (82 blocks), formed with the hammer on the redstone engineering
  block at the back, with a new model. The agitator turns and the batch rises, reacts and drains behind the reactor's window; LEDs,
  gauges and a steaming stack. Units side by side, facing the same way, join and share the water and the recycled liquor, so
  the pipes at the leftmost feed the whole row. The effluent has its own port, beside the water's. New interface and JEI
  page; liquids only go in and out through the ports (no buckets). A new agitator sound; draining takes 8 s. It draws
  1 IF/t while it waits. Units formed in older versions come apart by themselves: the blocks and the items are given back.
- Boron carbide is now made in the Acheson Furnace; the extra recipe in IE's Arc Furnace is gone.
- **New models** for the Sulfuric Acid Unit, Hydrofluoric Acid Kiln, Electrolyzer and Deconversion Unit, with octagonal
  vessels, coloured pipe bands and one kind of chimney, shared with the Reconversion Unit and the Acheson Furnace.
- **Sulfuric Acid Unit**: new structure (5x9x8, 187 blocks, with reinforced blast bricks for the burner). The converter's
  three catalyst beds light up one after another, the tower's window shows the acid level, and the panel has red and green LEDs.
- **Deconversion Unit**: a smaller structure (5x9x7, 156 blocks). The electric furnace has a glass window with the kiln and the
  glowing rods behind it, and the acid tank a level window. Both structures have to be rebuilt in existing worlds.
- The Acheson Furnace draws 1 IF/t while it is stopped, and the energy tooltips are shorter.
- The level windows of the Sulfuric Acid and Deconversion Units show a hollow tank with the liquid in it; lit LEDs, gauges and
  coils no longer stand out from their parts when seen from the side. The shared pump sound lost its click.
- **New interfaces and JEI pages** for the Deconversion Unit, Electrolyzer, Sulfuric Acid Unit and Hydrofluoric Acid Kiln: one
  graphite panel with the tanks, slots and energy. These machines now take fluids only by pipe.
- Upright tanks in those four machines are now square with a chamfered top, and their start and stop sounds lost the click.
- **New name, Immersive Atomic, and a new logo**: the trefoil as the nucleus of an atom. The mod id is now
  `immersiveatomic`; worlds from 0.2.0 open with their blocks and items converted. Back them up first: the machines with a new
  structure have to be rebuilt.
- The computers and the Modular Assembly Station, which are not finished, are left out of the releases: they cannot be formed or crafted and are not in
  the creative tab, JEI or the manual. Those already in a world stay.
- The Engineer's Manual categories have no prefix any more (Nuclear resources, Support machines, Ore purification...).
- **License:** from this version on, Immersive Atomic is under its own license, based on Blu's License of Common
  Sense (Immersive Engineering's): all rights reserved, with explicit permissions (modpacks, servers, addons, contributions).
  Versions up to 0.2.0 remain under the GPL-3.0.
- New icons for the green and sintered fuel pellets (one squat pellet, as the real ones) and for the enriched uranium
  dioxide (the standard dust in the grade's colour).
- **Electrolyzer remade** as a 5x9x5 multiblock (147 blocks): the long battery of two HV-capacitor cell stacks with the
  electrolyte channel between them and the electrolyte tank over them, the rectifier and the control cabinet at the back,
  the gas separators along the back. Water in at the rectifier's end, oxygen and hydrogen out at the other end; energy only
  through the top of the control cabinet, where the model shows the power plate. New model, with tank bases, manometers and
  red/green panel LEDs (red: powered but not running; green: running; the manometers are backlit while it has power). Its
  control systems use 1 IF/t while it does not run, like the other line 2 machines. New interface in the current standard,
  and new sounds without bubbling.
- **IN Workbench renamed Instrumentation Workbench**, with its new model and an inventory icon the size of IE's Engineer's
  Workbench.
- **Interfaces:** one motor size for every machine; every pipe bend has its fitting and parallel pipes keep a gap; the
  pipes no longer show the fluid flowing in them. The Sulfuric Acid Unit's blower redrawn (pedestal, motor, turbine).
- New icons for the Zircaloy tube, fuel rod, fuel element and hafnium control rod; a banner in the mod list and
  the data cable coil on the creative tab.
- **Concentrate Drum**: a new model, matte dark steel with the radiation sign on its yellow band.
- Machine models updated: Sulfuric Acid Unit, Hydrofluoric Acid Kiln and Deconversion Unit.

### Fixed
- Glowing parts (cells, lamps, LEDs, gauges, coils) no longer flicker up close nor show through what covers them from afar:
  each glowing copy now sits a hair off its face.
- The Instrumentation Workbench's legs showed their texture turned the wrong way.
- Immersive Petroleum's projector shows the machines by name.
- The Reconversion Unit and the Acheson Furnace can be seen formed in the Engineer's Manual.

## [0.2.0] - 2026-11-16

Line 2 is complete: from yellowcake to enriched uranium hexafluoride, with the line's own supplies (sulfuric acid,
hydrofluoric acid, hydrogen) and the treatment of the depleted tails. The Conversion Unit and the Enrichment Unit work
as they are and will be remade later (a conversion in three modules and a modular centrifuge cascade); items made for
that and for the computers already exist and are marked *Work in progress*.

### Added
- **Line 2 complete:** Sulfuric Acid Unit, Hydrofluoric Acid Kiln and Electrolyzer (the line's supplies), Conversion Unit
  (yellowcake, hydrogen and hydrofluoric acid into uranium hexafluoride), Enrichment Unit with 2, 4 or 6 centrifuge banks
  (low, medium and high grade) and Deconversion Unit (the depleted tails into oxide and hydrofluoric acid; the oxide into a
  depleted uranium ingot in IE's Arc Furnace).
- **Engineer's Manual by stage:** Immersive Atomic's pages are split into categories as the mod's stages (Resources,
  General machines, Ore purification, Uranium enrichment, Fuel fabrication, Reactor, Power generation, Control and
  automation); each opens with its related items, picture and text. Long texts continue on the next page.
- **Work in progress** line in the tooltip of the items that do nothing yet: the computers' blocks, the station's
  modules and jigs, the panel modules, the computer parts without a use, the station-only blueprints and the next
  conversion's items and fluids (uranium dioxide, green salt, dilute hydrofluoric acid, 90% hexafluoride).
- **Supplies (line 0):** zircon, borax, tin (cassiterite) and chromite ores with their veins and Excavator veins; zirconium, nuclear zirconium, hafnium, tin, ferroboron, ferrochrome, stainless steel, borated steel, Zircaloy and depleted uranium ingots, nuggets, plates, storage and sheet metal blocks; the alloys made in IE's Arc Furnace (Zircaloy with tin and ferrochrome).
- **Line 1 runs more materials:** the Chemical Processing Unit, Chemical Separation and Precipitation Unit take zircon, borax and hafnium besides uranium, one material per batch.
- **Silicon:** quartz dust dissolved in hydrofluoric acid (Chemical Processing Unit) into fluorosilicic acid, precipitated into pure silica (Precipitation Unit), reduced with coke in IE's Arc Furnace into silicon, sliced into wafers by IE's Metal Press with the new wafer mold. Ore names shared with Immersive Intelligence.
- **Ferrite:** iron and nickel dust in IE's Arc Furnace.
- **IN Workbench:** one block that takes two, like IE's Engineer's Workbench. With a sepia blueprint on its drafting board it makes, by hand, the ten electronic components (resistor, capacitor, ferrite core, inductor, diode, transistor, integrated circuit, crystal oscillator, relay, Nixie tube), the empty reel and the component tape, the electronic and relay modules, the nine Modular Assembly Station modules and the four jigs. Choices it cannot make are dimmed, their tooltip lists what is missing. With no item chosen it loads the component tape (up to 128 of one component). JEI page for its recipes.
- **Sepia blueprints** (crafted like IE's), **component tapes**, **station modules** and **jigs** for the coming Modular Assembly Station; the station-only blueprints list what they will make.
- **Fuel line items:** enriched uranium dioxide, green and sintered pellets, Zircaloy tube (IE's Metal Press with the tube mold), fuel rod, fuel element and hafnium control rod, carrying their enrichment grade.

### Changed
- The electronic module and the relay module are now made on the IN Workbench (no longer on the crafting table).
- New models of the Conversion Unit, the Sulfuric Acid Unit, the Hydrofluoric Acid Kiln and the Deconversion Unit.
- JEI and the creative tab list the new items by kind.

### Performance
- Machine parts that have nothing to do leave the world's ticking list (on the client after 2 s idle), which lightens
  big bases; the machines' shared part code lives in one class.
- At load the mod checks that every input of its own recipes matches an item and writes the result to the log.

### Fixed
- The Control Engineering Block and the Remote Manipulator recipes asked for ore names that do not exist (IE's electron tube is `electronTube`; IE's steel and iron components have no ore name).
- The formed machines in the Engineer's Manual were drawn back to front.
- The Hydrofluoric Acid Kiln's coil glowed much brighter than the other machines.

### Added (computers)
- **Computers, first appearance (models only, no function yet):** six single-block devices you can place on the ground and that face you (Card Reader, Card Punch, Paper Tape Reader/Punch, CRT Terminal, Chart Recorder, Wall Panel), ten multiblocks formed with the Engineer's Hammer (Mainframe, I/O Processor, Memory Cabinet, Disk Unit, Tape Unit, Operator Console, Printer, Teletype, Power Cabinet, Data Cabinet), the Data Cable Coil Block, the Power Wire (laid with the Link Cable through the conduits, from one computer port to another; connections only for now) and 28 panel modules (commands, indicators and the universal text/colour ones) in the creative tab and JEI.
- **Conduit:** the computers' cable tray. It connects by itself to the conduits on all six sides and to the back of the devices, runs vertically as a closed duct, takes a support on the face it was placed on, and the Engineer's Hammer cuts and rejoins each connection. No wires yet.

### Planned (not started)
- The mod's own computers: multiblocks built with the Control Engineering Block, a data network with player-named
  variables, operator console with modules, analogue gauge panel, digital signal board, and expansion chips that make
  the machines report every phase of their process.

### Line 2: Sulfuric Acid Unit and Hydrofluoric Acid Kiln remade (built 2026-11-14)

Both machines get new models with octagonal vessels, new multiblocks, interfaces and lights.

### Changed
- **Sulfuric Acid Unit**: a new model and multiblock (5x9x8, 174 blocks): the sulfur now goes into a sulfur melter
  (its copper steam jacket glows faintly while it runs) beside a lying burner. The burner is hollow: its blue flame burns
  inside the firebox, seen through a smoked glass window; cold, the window shows the firebrick lining. Sulfur in at the
  back, water in at the blower's end, sulfuric acid out of the chemical engineering block at the absorption tower's end,
  steam beside it, energy on top of the electrical cabinet, the trigger at the cabinet's foot. The manometers have a
  faint backlight. New interface: the blower, the lying burner with its flame and the melter under the sulfur's slot.
- **Hydrofluoric Acid Kiln**: a new model and multiblock (5x9x5, 153 blocks): a bucket elevator lifts the fluorite into
  the feed head, the drum turns inside three heating coil rings, driven by the girth gear at the feed end, a pinion on
  the gearbox and an orange motor; panels on both hoods with a red LED (power, not producing), a green one (running) and
  backlit manometers. Fluorite in at the elevator's foot, sulfuric acid in at the feed end, gypsum and hydrofluoric acid
  out at the discharge end, energy on top of the electrical cabinet. Softer heater sound (a light electric hum). New
  interface: the drive and the three coils as on the model; the fluorite's and the gypsum's slots without boxes.
- **Deconversion Unit**: octagonal support rollers; the multiblock's tanks are metal barrels, the steam port a light
  engineering block and the hydrofluoric acid port a chemical engineering block (6x9x7, 164 blocks).
- The Sulfuric Acid Unit, the Hydrofluoric Acid Kiln and the Deconversion Unit draw 1 IF/t while they are stopped, for
  their controls: once the energy runs out their panels go dark.

### Fixed
- The ends of octagonal vessels no longer flicker (two faces on one plane in every octagon).

### Line 2: Deconversion Unit (built 2026-11-13)

The tails of the enrichment turned into a stable oxide, and their fluorine back into acid for the Conversion Unit.

### Added
- **Deconversion Unit** (6×9×6, 158 blocks, with lead sheetmetal round the kiln): depleted uranium hexafluoride and
  steam meet in the hydrolysis reactor on the feed hood; the powder goes down a rotary kiln through an electric furnace
  and leaves as **Depleted Uranium Oxide**; the acid gas goes through the candle filters and the condenser into its
  tank. Each 10 s cycle takes 400 mB of depleted hexafluoride and 400 mB of steam and gives 1 oxide and 250 mB of
  hydrofluoric acid, drawing 96 IF/t (provisional numbers). The hexafluoride and the steam go in at the feed end, the
  acid comes out at the discharge end (pushed into what stands there), the oxide at the back.
- The kiln, its girth gear, the pinion and the support rollers turn while it runs, spinning up and down; the furnace's
  heating slots and the reactor's heater bands are dark when cold and glow while it runs; on the panel a red LED shows
  power without production and a green one that it runs; the tanks' manometers have a faint backlight.
- Sounds for the kiln, the electric furnace, the hydrolysis reactor and the candle filters' cleaning pulse (the drive
  uses the Hydrofluoric Acid Kiln's).
- Animated interface in the interface standard, JEI page (click the kiln in the interface), Engineer's Manual page.
- The depleted uranium oxide makes **Depleted Uranium Ingots** in IE's Arc Furnace (with coke dust).

### Changed
- The Conversion Unit's model, with the latest changes to it.
- The steel fluid pipe texture is the steel grey of IE's steel block.

### Fixed
- Machine sounds that went quiet for good when the game ran out of sound channels (rain, many machines) start again.

### Line 2, part 3: Electrolyzer and new interfaces (built 2026-11-01)

The hydrogen of line 2, and a new look for every machine's interface and JEI page.

### Added
- **Electrolyzer** (5×7×5, 106 blocks): splits water into **Hydrogen**, for the Conversion Unit, and **Oxygen**. Each
  5 s cycle takes 250 mB of water and gives 500 mB of hydrogen and 250 mB of oxygen, drawing 160 IF/t; steam works
  too, with 110 IF/t (provisional numbers). A full hydrogen tank stops it; a full oxygen tank lifts the relief valve,
  which vents the gas. The cell stacks glow and bubble while it runs; sounds for the cells, the rectifier, the pumps,
  the feed and the vent; animated GUI; JEI page; Engineer's Manual page.
- **Hydrogen** and **Oxygen** fluids (gases, shared with other mods by name).
- For the next stages (registered, not used yet): the five **Uranium Hexafluoride** fluids (natural, low, medium,
  high, depleted), **Fluorination Ash**, **Depleted Uranium Oxide** and **Depleted Uranium Ingot** (IE's Arc Furnace:
  the oxide with coke dust).
- **Chemical Engineering Block**, a fifth engineering block, used in the line 1 and line 2 structures.
- Hit boxes that follow each machine's 3D model (selection, collision and aim).
- Hwyla/Waila shows a formed machine's name and 3D model.

### Changed
- Every machine's interface redrawn: the machine itself between riveted side panels, with IE's inventory in the
  middle, shaded pipes and vessels, one status lamp and a single grid for tanks, slots and energy.
- Every JEI page redrawn as a simplified copy of the machine's interface, within JEI's window.
- The structures of the Filtration Unit, the Chemical Separation Unit, the Metal Extractor, the Precipitation Unit, the
  Industrial Dryer, the Sulfuric Acid Unit and the Hydrofluoric Acid Kiln, rebuilt with Chemical Engineering Blocks
  and steel (see each machine's page in the Engineer's Manual or JEI).
- New 3D models of the Chemical Processing Unit, the Sulfuric Acid Unit and the Hydrofluoric Acid Kiln.
- Machine models in the inventory face the player.
- Pick-block on a formed machine gives the block that part replaced; the machine items are no longer in the creative
  tab, which lists the mod's items by groups.

### Line 2, part 2: Fluorite and Hydrofluoric Acid Kiln (built 2026-10-31)

The hydrofluoric acid of line 2, made in the mod from its own fluorite; machines that glow, look and sound alive.

### Added
- **Fluorite ore** in the Overworld's stone (layers 10 to 60, veins of about 8 blocks), breaking into 1-2 Fluorite
  (more with Fortune); IE's Crusher grinds the ore into 3 Fluorite Dust (a crystal into 1); a furnace smelts the ore
  into Fluorite. Also a new vein of IE's Excavator (fluorite with galena and quartz). Shared ore dictionary names
  (`oreFluorite`, `gemFluorite`, `dustFluorite`), so other mods' fluorite works too. `config/immersiveatomic.cfg`
  turns the generation or the Excavator vein off, or changes the veins.
- **Hydrofluoric Acid Kiln** (5×7×3, 84 blocks): a rotary kiln. Each 10 s cycle takes 1 Fluorite Dust and 500 mB of
  Sulfuric Acid and gives 500 mB of Hydrofluoric Acid and 1 Gypsum, drawing 64 IF/t (provisional numbers). Its copper
  drum turns on its rollers, driven by the motor, the pinion and the girth gear; its heating coils and heaters glow
  while it runs. Sounds for the drum, the gears and the coil; animated GUI; JEI page; Engineer's Manual page.
- **Hydrofluoric Acid** fluid (corrosive and toxic) and **Gypsum**, with three uses: back to Quicklime and sulfur in
  IE's Arc Furnace with coke dust; in IE's Mixer in place of the clay of concrete, for more concrete; and building
  blocks: 4 Gypsum make a Plaster Block, which becomes Plaster Tiles, Plaster Bricks, and their slab and stairs.
- Every fluid of the mod can be poured from its bucket (steam rises).
- Glowing parts, shining in the dark without lighting the world: the dryer's heaters, the Sulfuric Acid Unit's flame
  and instrument lamp, the Filtration Unit's and the kiln's signal lamps.

### Changed
- Every interface lined up on one grid (tanks, process parts, slots, energy bar and button).
- JEI and the creative tab list the mod's items in order: machines, line 1, line 2, building blocks, engineering,
  computers.
- Steam is grey; steam and hydrofluoric acid animate more slowly.

### Line 2, part 1: Sulfuric Acid Unit (built 2026-10-31)

The first machine of line 2 (enrichment): the mod now makes its own sulfuric acid, the start of its own
hydrofluoric acid, so the line does not depend on other mods.

### Added
- **Sulfuric Acid Unit**: the contact process in a 5×7×8 multiblock (126 blocks). The sulfur burns with a blue flame
  in the air from the blower, a waste heat boiler cools the gas and makes steam, a converter with four catalyst beds
  makes sulfur trioxide and an absorption tower turns it into sulfuric acid; the clean gas leaves by the stack. Each
  5 s cycle takes 1 sulfur and 500 mB of water and gives 500 mB of Sulfuric Acid and 250 mB of Steam, drawing 32 IF/t
  (provisional numbers). Sulfur from any mod is taken (dust, gem or crystal); a block of sulfur makes one cycle nine
  times as long, with nine times the water and the output.
- Its GUI, an animated flow diagram (flame, glowing boiler tubes, the gas passing through the catalyst beds, acid
  trickling down the packing), with bucket slots for every tank; JEI page; Engineer's Manual page.
- Burner flame that lights only while the machine runs; smoke from the stack; with the steam tank full, the steam
  drum's relief valve vents with a hiss. Sounds for the burner, the pump and the vent.
- **Sulfuric Acid** and **Steam** fluids, animated, with buckets. The steam is shared with other mods by name
  (`steam`), so their steam machines can take it.
- Hazard tooltips: sulfuric acid is corrosive and an oxidizer; steam is hot.

## [0.1.0] - 2026-10-27

Line 1 is complete: from uranium dust to yellowcake, five machines plus a branch, all as Immersive Engineering style
multiblocks.

### Added
- **Chemical Processing Unit**, **Filtration Unit** (filter press) and **Chemical Separation Unit** (two-stage solvent
  extraction), with the reagents, solvents and fluids they need.
- **Metal Extractor**: recovers metals from the effluent.
- **Precipitation Unit**: turns the purified solution into wet uranium concentrate.
- **Industrial Dryer** with a drum loading station: wet concentrate becomes yellowcake, packed into **Concentrate Drums**.
- Four engineering blocks, Agglomerate building blocks, link cables and the first computer parts.
- Animated interfaces, sounds, glowing parts, JEI pages and Engineer's Manual entries for every machine. Energy, time
  and amounts are provisional.

[Unreleased]: https://github.com/FlipThunder2607/Immersive-Atomic/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/FlipThunder2607/Immersive-Atomic/releases/tag/v0.1.0
