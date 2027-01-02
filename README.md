# ReTerraForged

TerraForged-style world generation for Minecraft **1.21.1 – 26.4.1** · **NeoForge** & **Fabric** · the generation of
ReTerraForged 0.0.6, fixed and ported.

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/reterraforged-from-the-ashes"><img src="docs/curseforge.png" alt="Available on CurseForge" height="56"></a>
  <a href="https://discord.gg/FPCQumm8kn"><img src="docs/discord.png" alt="Chat with us on Discord" height="56"></a>
  <a href="https://github.com/Vladeezyy/reterraforged/issues"><img src="docs/report-a-bug.png" alt="Report a bug" height="56"></a>
</p>

![A river in the desert between red badlands](docs/showcase-01.jpg)

| ![A sandy coast and a river mouth](docs/showcase-02.jpg) | ![A wide river between wooded shores](docs/showcase-03.jpg) |
|---|---|
| ![A lake in the plains](docs/showcase-04.jpg) | ![A lake by a village](docs/showcase-05.jpg) |
| ![A sea shore and a sandbank](docs/showcase-06.jpg) | ![Hills to the horizon](docs/showcase-07.jpg) |
| ![A desert river valley](docs/showcase-08.jpg) | ![Sunset over the mountains](docs/showcase-09.jpg) |
| ![A cherry grove on the slopes](docs/showcase-10.jpg) | ![A badlands canyon in a spruce forest](docs/showcase-11.jpg) |
| ![Terracotta hills in the meadows](docs/showcase-12.jpg) | ![A snowy peak above the forest](docs/showcase-13.jpg) |
| ![A river in the jungle](docs/showcase-14.jpg) | ![Under the trees of a forest](docs/showcase-15.jpg) |
| ![A beach at the edge of the jungle](docs/showcase-16.jpg) | ![A shipwreck in a lake on the plains](docs/showcase-17.jpg) |
| ![A flower forest](docs/showcase-18.jpg) | ![A lake under the mountains](docs/showcase-19.jpg) |
| ![A pillager outpost on the plains](docs/showcase-20.jpg) | ![Desert villages at night](docs/showcase-21.jpg) |
| ![Preset screen with the preview map](docs/preset-screen.jpg) |  |

<details>
<summary><b>🇬🇧 English — click to open</b></summary>

<sub>Shaders and long view distance are just for the looks: the mod does not depend on them.</sub>

TerraForged-style world generation: continents and oceans, mountain ranges, river networks with tributaries, lakes,
wetlands, slope erosion, rock strata, and a preset editor with a live map of the world to be. This is a working fork of
[ReTerraForged](https://github.com/racoonman2/ReTerraForged) by racoonman2, built on TerraForged by dags. The
generation is that of the original **ReTerraForged 0.0.6** for 1.20.1, without its bugs and on new game versions.

## Download

| Minecraft | Release | NeoForge | Fabric Loader / API | Java |
|---|---|---|---|---|
| 26.4, 26.4.1 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-26.4.1) | 26.4.1.5-beta | 0.20.1 / 0.169 | 25 |
| 26.3 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-26.3) | 26.3.0.76 | 0.19.5 / 0.162 | 25 |
| 26.2 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-26.2) | 26.2.0.90 | 0.19.5 / 0.161 | 25 |
| 26.1.2 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-26.1.2) | 26.1.2.116 | 0.19.5 / 0.155 | 25 |
| 1.21.11 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-1.21.11) | 21.11.45 | 0.17.3 / 0.141 | 21 |
| 1.21.10 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.10) | 21.10.64 | 0.17.3 / 0.138 | 21 |
| 1.21.8 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.8) | 21.8.54 | 0.17.2 / 0.136 | 21 |
| 1.21.5 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.5) | 21.5.98 | 0.16.14 / 0.128 | 21 |
| 1.21.4 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.4) | 21.4.158 | 0.16.14 / 0.119 | 21 |
| 1.21.3 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.3) | 21.3.97 | 0.16.14 / 0.114 | 21 |
| 1.21.1 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-1.21.1) | 21.1.201 | 0.16.3 / 0.102 | 21 |

Every release has a NeoForge jar, a Fabric jar (Fabric API required) and a preset datapack for servers.
New versions are released for 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4; 1.21.3 to 1.21.10 stay at 0.0.25.
Earlier versions stay on the [releases page](https://github.com/Vladeezyy/reterraforged/releases), and their source
on protected branches `release/<version>-<minecraft>` (for example `release/0.0.14-1.21.1`).

## Usage

**Singleplayer.** Create World: ReTerraForged is on by default with the Default preset. To pick another preset or change
settings, press **ReTerraForged Settings** on the Game tab, then Done. Since 0.0.50 the
game no longer asks about experimental settings for a ReTerraForged world (0.0.49 and older: press Proceed). A yellow line
on the Game tab names installed mods with known problems; the world can be made all the same.

**Server.** For a new world, put the datapack `reterraforged-preset-<Minecraft version>.zip` (from the release) into
`world/datapacks/` before the first start. Your own preset can be exported with the "Export As Datapack" button on the
preset screen. A datapack exported by this version works on NeoForge and on Fabric. One exported on NeoForge by an older
version works on Fabric too; one exported on Fabric by an older version gets no biome modifiers on NeoForge (see Known
limitations).

The mod only affects new worlds created with its preset. It does not change an existing world.

**Bug reports.** When the overworld loads, the log gets the world's details, and every crash report has them too: the
versions, the generation version, the tile size, the preset's differences from Default and the mods that touch
generation. The seed of a dedicated server is written only with `logSeed=true` in `config/reterraforged/diagnostics.conf`
(the default is `false`; single player always writes it). An operator can run `/reterraforged info` (permission level 2)
for the same details, with the seed. The preset list has a Copy World Info button, which copies the mod version, the seed
and the selected preset's settings.
An operator can also run `/reterraforged locate <place> [radius]` (0.0.50): the nearest `volcano`, `caldera_lake`,
`lava_flow`, `basalt_columns`, `plateau`, `canyon`, `delta`, `fjord`, `atoll`, `oasis`, `land_arch`, `jungle_pillars`,
`rock_spires`, `mushroom_rocks`, `tilted_strata`, `undercut_cliff`, `waterfall`, `hot_springs`, `large_lake`, `ice_spires`, `far_island`,
`underground_river`, `great_cavern`, `lava_tunnel` or `sky_island`, up to 10000 blocks away or the given radius (100 to 50000). The search runs in the background and does not stop the server.

## Features

- **TerraForged terrain:** continents with coastlines, shallows and bays, mountain chains, plateaus, hills, dales,
  steppes, badlands, volcanoes.
- **Water:** river networks with main rivers and tributaries, lakes on rivers, wetlands; riverbed depth and width are
  configurable.
- **Fake rivers on four more terrains** (0.0.32, the Fake Water Biomes page, off by default):
  land below sea level gets a river biome, as steppe and badlands already did, now also on plateaus, hills, mountains and plains.
  Before, a plateau canyon below sea level kept its land biome. Presets saved before have these switches off, so existing
  worlds keep their biomes. Island mountains and volcanoes are not changed: their land below the sea is seabed. On the
  test seed with Default, plateaus, hills and plains change about 1 % of the cells. Default's mountains go below sea level
  only at the coast, so the mountain switch changes nothing there.
- **Surface:** water droplet erosion simulation, rock and scree on steep slopes, rock strata, snow only where it would
  settle naturally.
- **Snow Line** (0.0.25, Miscellaneous page, off by default): snow on the ground and on the trees above a height,
  whatever the biome, so mountains in warm climates get snowy peaks; still water above it freezes. Snow Line Height
  and Snow Line Variation set where it lies and how far its edge goes up and down. Snow Line Height goes up to 1024
  (0.0.32, it was 512), the top of the tallest world. Since 0.0.26 the snow can be deeper:
  Snow Depth at the Line and Snow Depth on the Peaks (1 to 8 layers, 8 is a full block) and Snow Depth Growth (over how
  many blocks above the line the depth goes from one to the other).
  **Snow Line Rise (Warm)** (0.0.49, [#79](https://github.com/Vladeezyy/reterraforged/issues/79)): how many blocks higher the line lies in warm climates, half as much
  again in hot ones, so the hills of a savanna stay bare and only very high mountains there keep a white peak; it climbs
  gradually at the climate's border. 0 in presets saved before: one height everywhere.
- **River and lake valleys** (0.0.27, Rivers page, [#29](https://github.com/Vladeezyy/reterraforged/issues/29)): Valley
  Width, Steepest Valley Side (ground steeper than this beside a river or lake is cut back to that slope), Valley Follows
  Meanders (no dry valley floor beside a river where it bends away) and Gorge Chance. All keep the old valleys by
  default; with tall or stretched terrain they replace the sheer walls a river cut through a mountain range.
- **Deepslate Level** (0.0.27, World page, [#32](https://github.com/Vladeezyy/reterraforged/issues/32)): the height
  where stone gives way to deepslate; 0 is vanilla's.
- **Warm Oceans by Rainforests** (0.0.28, Climate page, [#35](https://github.com/Vladeezyy/reterraforged/issues/35)): the sea
  of tropical rainforest regions is warm ocean, with coral reefs; off by default (lukewarm, as in 0.0.6).
- **Generation Fixes** (0.0.30, World page, [#28](https://github.com/Vladeezyy/reterraforged/issues/28), [#38](https://github.com/Vladeezyy/reterraforged/issues/38)): fixes that change the
  terrain, on in new presets and off in presets saved before, so existing worlds keep their terrain. Islands differ from seed to seed, their beaches
  are above the water, and their horizontal scale changes only their terrain, not their outline. Swamp floors no longer repeat from chunk to chunk.
  Lowland Swamps also picks the swamps that biome mods such as Terralith keep on other climates, and reaches the mixed terrains it used to leave
  out, most of the terrain regions. It now also reaches dry and cold lowland, where Terralith keeps Orchid Swamp and Ice Marsh. The Infinite continent type has land. Another mod's
  dimension on the overworld's noise settings gets terrain instead of a flat sea. In new worlds it also turns on generation version 1: deep structures under rivers and lakes, rock strata that follow the world's seed, the full 64-bit seed, erosion that reads the biomes of each chunk (sand no longer stays on steep slopes by islands, [#38](https://github.com/Vladeezyy/reterraforged/issues/38)), and columns past 16.7 million blocks that no longer come in pairs. Worlds made before do not change.
- **Lowland Swamps and Highest Swamps** (0.0.29, Climate page, [#28](https://github.com/Vladeezyy/reterraforged/issues/28)): wet,
  flat lowlands can get wide swamps (off by default), and a swamp biome too high above the sea is picked again (12 blocks in
  new presets), which keeps Terralith's swamps off the hills.
- **Swamp Basins** (0.0.30, Climate page, [#28](https://github.com/Vladeezyy/reterraforged/issues/28)): this share of the terrain
  regions with a wet, not cold climate become flat land just above the sea, one big swamp each. With Highest Swamps at 12 and Biomes O'
  Plenty and Terralith, 25 % gives swamps on 5 to 7 % of the land, 36 to 46 % of them wide, in patches of 1 to 1.5 km². It changes the terrain, so it is
  off by default and presets saved before have none. Generation is 4 to 5 % slower at 25 %. Rivers still cross the basins.
- **Forests** (0.0.39, Climate page): how much of the temperate forest climate is forest rather than plains.
  ReTerraForged 0.0.6's biome pairs turned three quarters of the temperate forest regions (and nine tenths of the
  temperate rainforest regions) into plains: about 6 % of the land was forest against 36 % in vanilla. New presets:
  80 %, twice as much forest as plains as in vanilla (two of three forests are forest, one birch forest). 25 % is
  0.0.6's world; presets saved before read as 25 %, so their worlds stay the same. The preset map's Biome types mode
  colours the forest climate that became plains as grassland.
- **Snowy Tundra, Badlands and Plateau Biomes** (0.0.39, Climate page): Snowy Tundra (30 % in new presets): the tundra
  regions colder than this share of the tundra's temperatures are snowy, the warmer ones cold without snow. Badlands
  (30 %): this share of the desert regions get badlands (badlands, wooded and eroded badlands) on their flat and rolling
  land. Plateau Biomes (40 %): how far the plateaus reach into vanilla's plateau biomes (meadow, cherry grove, savanna
  plateau, wooded badlands). Presets saved before read as Snowy Tundra 100 %, Badlands 0 %, Plateau Biomes 0 %: their
  worlds keep their biomes.
- **Biome balance** (0.0.39, generation version 3, new worlds only): ReTerraForged's climate fed vanilla's biome table
  with an erosion and weirdness fixed per terrain type, a continentalness far inland for most of the land and a
  temperature piled up at both ends, so some biomes were far off vanilla's shares. Fixed in new worlds: valleys get the
  same weirdness as the land around them (0.0.6 left a third of the land on the variant biomes), the cold steppe is cold
  and dry without snow, mangroves grow in the savannas' wet lowlands, the torridonian hills reach the windswept biomes.
  Share of the land, before → after (vanilla), Default on 1.21.1, seed 20261013: swamp 0.40 → 1.71 % (1.63), mangrove
  swamp 0.15 → 0.94 % (1.36), snowy plains 10.97 → 5.72 % (3.37), ice spikes 2.21 → 0.70 % (0.24), badlands 0.63 →
  1.30 % (1.32), meadow 1.23 → 2.00 % (1.81), cherry grove 0.28 → 0.38 % (0.45). New presets also have Lowland Swamps at
  4 blocks.
- **Lowland Groves** (0.0.40, Climate page): this share of the regions with the climate of vanilla's cherry groves
  (cool and dry, temperate and dry) has them on flat and rolling land too, as vanilla does, not only on the plateaus;
  the groves of biome mods with that climate come with them. New presets: 5 %, cherry groves on 0.80 % of the land
  against 0.38 % before (vanilla 0.45 %); presets saved before read as off.
- **Latitude Climate** (0.0.40, Climate page): the warm and the cold regions follow the Z coordinate, as on a globe,
  instead of lying in patches. Equator at Z 0: the warmest at Z 0, colder to the north and to the south. Cold north,
  warm south: temperate at Z 0, cold towards -Z, warm towards +Z. Latitude Size (1000 to 50000 blocks, 10000) is the
  distance from the warmest latitude to the coldest, past it the climate turns back; Latitude Strength (75 %) is how
  much of a region's temperature comes from the latitude, the rest from the temperature noise. The temperature
  sliders, Snowy Tundra, the islands' climate, warm oceans and the cooling with height work as before. Deserts and
  badlands lie only in the hottest belt, with savannas and rainforests between them and the temperate forests. Off by
  default, in new presets too.
- **Terrain Size** (0.0.40, Terrain page, [#49](https://github.com/Vladeezyy/reterraforged/issues/49)): every terrain
  but the volcanoes is that many times wider and taller in proportion, while the terrain regions and the mountain
  chains stay where they were (Global Horizontal Scale moves them apart too). 0.25 to 4, 1 by default and in presets
  saved before. At 2 with a world height of 512 the mountains cover the same share of the land and reach 283 blocks
  above the sea instead of 142.
- **World Depth moves the lava level** (0.0.40, World page, [#50](https://github.com/Vladeezyy/reterraforged/issues/50)):
  when the lava level is below 0 or near the bottom, changing World Depth moves it by the same amount, so the caves
  still reach the bottom of a deeper world. A lava level set above 0 stays.
- **Tree Variety** (0.0.40, Miscellaneous page): the mod's trees differ from one another: a trunk up to 4 blocks taller
  and up to 40 % of the outer leaves of the crown missing in clusters; leaves next to the logs stay. Off by default (every
  tree is its template, as in 0.0.6). Needs Custom Biome Features; also for trees grown from saplings.
- **Mushroom Islands** (0.0.41, Islands page, [#53](https://github.com/Vladeezyy/reterraforged/issues/53)): this share
  of the archipelago is mushroom fields: mycelium, huge mushrooms and mooshrooms, with open sea around them. Before,
  ReTerraForged had no mushroom fields at all: vanilla puts them where the continentalness is lower than any the mod
  gives, and the original's mushroom islands were never finished. Mushroom islands have hills, but no mountains,
  volcanoes or beaches; the normal islands around them fade out before the open sea. 0 to 10 %, off by default and in
  presets saved before; needs Enable Archipelago. At 2 % about one island in fifty; at 10 % 29 of 227 islands on the
  test seed, their chunks 65 % mushroom fields with mycelium on top.
- **Desert Plant Density** (0.0.41, Miscellaneous page, [#54](https://github.com/Vladeezyy/reterraforged/issues/54)):
  cacti, saguaros, Joshua trees and dead bushes, of biome mods too, have their own slider (0 to 3, 1 by default and in
  presets saved before). Before, cacti went with Plant Density and Regions Unexplored's saguaros and Joshua trees with
  Tree Density, so more trees also filled the deserts. With Regions Unexplored, cactus blocks per chunk in its Saguaro
  Desert: 15 at 1, 28.5 at 2, none at 0; Tree and Plant Density at 2 leave them at 15. Needs Custom Biome Features.
- **Rivers page** (0.0.42, [#55](https://github.com/Vladeezyy/reterraforged/issues/55)): higher limits: river Bank Width up to 200 (was 50), Bed Width up to 80 (was 20), Bed Depth up to 20 (was 10), wetland sizes up to 2000 (was 500); the valley is at least as wide as the banks. Applies to main and branch rivers. The defaults keep the rivers as in 0.0.41.
- **Branch Amount** (0.0.42, Rivers page): how many branch rivers leave the rivers, 0 to 3 times the usual amount (1 = as before, 0 = none).
- **River Size Variance** (0.0.42, Rivers page): 0 to 100 %; at 100 % each main river system with its branches is from half to twice as wide as the sliders set. 0 = as before.
- **Cross-Continent Rivers** (0.0.42, Rivers page): 0 to 3 pairs of opposite main rivers joined into one river across the continent, as wide from end to end; a pair that would come close to another river, lake or the sea stays apart. Not used with the Experimental continent type.
- **Separate Lakes** (0.0.42, lakes section): the share of lakes that lie beside the rivers instead of on them.
- **Per-terrain Size** (0.0.42, [#52](https://github.com/Vladeezyy/reterraforged/issues/52), Terrain page): each of the nine terrain types (steppe, plains, hills, dales, plateau, badlands, torridonian, mountains, volcano) has a Size slider, 0.25 to 4, 1 by default: the terrain gets wider and taller together, keeping its shape, and is multiplied by the global Terrain Size. Big sizes need a higher World Height.
- **Volcanic surface up to the top** (0.0.47, generation version 6, [#76](https://github.com/Vladeezyy/reterraforged/issues/76), new worlds only): with Volcano Biome Usage the bare rock of the whole cone is basalt, and the crater is blackstone and basalt with patches of magma from below its rim to its middle. Before, the upper part of a volcano stayed ordinary stone and only the very middle of the crater had magma.
- **Mountain biomes on low ground** (0.0.46, generation version 5, [#74](https://github.com/Vladeezyy/reterraforged/issues/74), new worlds only): where a coast or a river valley lowers a mountain, the ground up to about 15 blocks above the sea has the ordinary biomes of its climate, and there are no peaks biomes below about 30 blocks.
- **Altitude Biomes** (0.0.42, [#52](https://github.com/Vladeezyy/reterraforged/issues/52), Climate page): 0 to 256 blocks, 55 in new presets, 0 = off. Land this many blocks above the sea and higher gets vanilla's mountain biomes by its height: plateau biomes and meadows, then snowy slopes and groves from 1.3 times as high (72 blocks at 55), then peaks from 1.7 times (94 blocks at 55); temperature and moisture pick which. Rivers, lakes, wetlands and volcanoes keep theirs. Tall hills and plateaus no longer show plains on top. Presets saved before read it as 0.
- **Rock Line Steepness** (0.0.42, [#52](https://github.com/Vladeezyy/reterraforged/issues/52), Surface page): 0 to 3, 0.4 in new presets, 0 = as before. Above the erosion rock line only steep ground turns to rock; flat high ground keeps its grass, snow and trees. Presets saved before read it as 0.
- **Sea Stacks** (0.0.43, [#51](https://github.com/Vladeezyy/reterraforged/issues/51), Miscellaneous page): 0 to 3, 0 = off (the default). Weathered, layered rocks stand in the sea off steep coasts and, since 0.0.45, are about as high as the cliff beside them: fangs, crowns of peaks, arches and a few blunt ones with grass on top, of stone, dark rock or, on hot coasts, sandstone. Right in front of a cliff many have a flat top, further out in the sea there are only pointed ones, and none stand in fjords ([#75](https://github.com/Vladeezyy/reterraforged/issues/75)). Low coasts have few, low ones. **Sea Stack Height** (10 to 120, default 45) is how high they are at most.
- **Ice Sheets** (0.0.43, [#51](https://github.com/Vladeezyy/reterraforged/issues/51), Miscellaneous page): 0 to 100 %, 0 = off (the default). Since 0.0.45 the ice lies close at the snowy coasts and splits into fewer and smaller floes farther out (up to 180 to 760 blocks), and packs of it drift in the cold oceans. **Ice Sheet Size** (12 to 200, default 32) is about how wide a floe is.
- **Coastal Cliffs** (0.0.45, [#51](https://github.com/Vladeezyy/reterraforged/issues/51), Miscellaneous page): 0 to 100 %, 0 = off (the default): how much of the continents' coasts are cliffs of 13 to 46 blocks that drop into deep water.
- **Fallen Trees** (0.0.43, Miscellaneous page): 0 to 3, 0 = off (the default). Trees lie in the woods, each of a kind that stands nearby (also of other mods), as thick as it, with a stump or torn up roots, broken branches, moss and mushrooms.
- **Boulders** (0.0.43, Miscellaneous page): 0 to 3, 0 = off (the default). Rocks and rubble lie at the foot of steep slopes and now and then in open land, of the rock under the ground there. With other mods that add fallen trees or boulders both kinds generate; lower the sliders if it is too much.
- **Dunes** (0.0.43, [#65](https://github.com/Vladeezyy/reterraforged/issues/65), Miscellaneous page): 0 to 100 %, 0 = off (the default): the share of the flat land of deserts with sand dunes, long ridges across the wind, gentle on one side and steep on the other. **Dune Height** (3 to 30, default 9) is how high the highest are.
- **Dry Riverbeds** (0.0.43, [#66](https://github.com/Vladeezyy/reterraforged/issues/66), Miscellaneous page): 0 to 100 %, 0 = off (the default): the share of the rivers in deserts that are dry, sandy beds. They have water again before the sea and outside the desert. Since 0.0.49 (generation version 7, new worlds) the dunes and the dry beds lie exactly on their desert; before, they were 16 blocks beside it.
- **Shingle Beaches** and **Black Beaches** (0.0.43, [#67](https://github.com/Vladeezyy/reterraforged/issues/67), Miscellaneous page): 0 to 100 %, 0 = off (the default). The first is the share of cold coasts, and of coasts with high land behind them, with gravel and stones instead of sand; the second the share of the coasts near volcanoes with black sand (concrete powder above the water, blackstone and basalt in it).
- **Beach Width** (0.0.49, Miscellaneous page): 0 to 1, 0.7 in Default, 0 in presets saved before. The low coasts have wide beaches, about 34 blocks at 0.7 (10 before, 42 in vanilla), so what needs a beach is found again: buried treasure, beached shipwrecks, the beach villages and lighthouses of other mods. Cliffs, steep shores and islands stay as they are.
- **The open sea** (0.0.49, Miscellaneous page), all three 0 in presets saved before: **Shallow Seas** is the share of the open sea with wide shallow banks, **Ocean Ridges** the share of the deep sea's mountain ridges that rise from its floor, and **Atolls** how many rings of reef with sandy islets lie in the warm seas. In Default about half of the sea is deep now, it was three quarters.
- **Oases** (0.0.49, Miscellaneous page): 0 to 1, 0 in presets saved before: ponds in the deserts with grass, palms and sugar cane around them.
- **Volcanoes and plateaus** (0.0.50, Miscellaneous page), four settings from 0 to 1, all 0.5 in Default, 0 in the other presets and in presets saved before: **Caldera Lakes** is the share of the volcanoes with a wide bowl and a lake on top, some with a cinder cone as an island, **Lava Flows** the share of the other volcanoes with flows of cooled rock down their slopes, some with live lava, **Basalt Columns** how many fields of six-sided columns stand on volcano slopes and the coasts beside them, and **Plateau Tiers** the share of the plateaus' tops with a second step, with gardens of moss, azaleas and flowers at the foot of its walls.
- **Rocks and cliffs** (0.0.50, Miscellaneous page), seven settings from 0 to 1, all 0.5 in Default, 0 in the other presets and in presets saved before: **Land Arches** and **Mushroom Rocks** stand in deserts and badlands and take the bands of the badlands around them, **Jungle Pillars** are groups of steep stone pillars with trees on top, **Rock Spires** lean with the wind in savannas, steppes and tundras, **Tilted Strata** are fields of sharp ridges in open land with a gentle slope on one side and a cliff on the other, **Undercut Cliffs** is the share of the sea cliffs with an overhang and grottoes at their foot, and **Weathering** how many dark and pale streaks run down the cliffs. **Rock Steps** (a switch, off in every preset) puts slabs on slopes of bare rock where the ground rises by less than a block. Arches, pillars, spires and mushroom rocks do not stand on villages or beside oases.
- **Water, heat and ice** (0.0.50, Miscellaneous page), six settings from 0 to 1, all 0.5 in Default, 0 in the other presets and in presets saved before: **Canyon Waterfalls** rise near the edge of a high bank, fall down the wall and run into the river, frozen in the coldest lands; their water stands still and costs the server nothing. **Hot Springs** are fields of pools with rings of colour on the land around volcanoes, some with a vent that smokes. **Large Lakes** are deep lakes with bays and islands in the cold lands, away from the rivers. **Ice Spires** are groups of spires of blue ice, up to 46 blocks high, in the snowy lands. **Dune Wind** bends the dunes (Dunes has to be above 0) in long curves instead of one direction in the whole world. **Far Islands** are rare islands far out in the ocean: a table of rock with a hidden valley, a broken volcano ring around a bay, a crowd of steep towers.
- **Under the ground** (0.0.50, Caves page), all 0 in every preset: **Underground Rivers** are winding tunnels with a river at the level of the sea that open into river valleys and at the coast, so a boat can go in. **Great Caverns** are halls up to 150 blocks wide deep under the land, with pillars and a lake, of bare stone, overgrown with moss or full of amethyst. **Lava Tunnels** run near the bottom of the world with a river of lava between walls of basalt and blackstone. **Caves Below Surface** (0 to 64 blocks) keeps caves and ravines away from the ground, so they do not break the land open. **Cave Themes** makes the caves near the surface of the blocks of the climate above: sandstone under deserts, ice under snow, moss under jungles, packed mud under savannas. All of it is made with the chunk and does nothing afterwards; the water and the lava stand still.
- **In the air** (0.0.50), off in every preset: **Sky Islands** (Miscellaneous page, 0 to 1) are groups of islands high above the open ocean, with forests and now and then a pond whose water falls over the edge into the sea. The preset **Floating Islands**, or **Floating World** on the World page, is a world without a sea and without ground below: the land floats over the void in pieces, with its mountains, rivers, forests and villages. Only for a new world.
- **Terrain Regions** (0.0.50, Terrain page): 0 to 1, 0 in every preset: how much terrains of one kind keep together, in countries of plains, of hills, of plateaus or of mountains several thousand blocks wide.
- **No loose blocks over the ground** (0.0.50, generation version 8, new worlds only): where a cave opens at the surface, single blocks of its thin roof could be left hanging in the air, most visible in the badlands. They are removed when the chunk is made.
- **Dimensions of mods** (0.0.50, generation version 8, new worlds only): a mod's dimension with its own ground that reads the overworld's climate or cave functions (The Undergarden, Ad Astra, Ratlantis of Rats) gets Minecraft's own ones again, not the preset's.
- **River deltas** (0.0.43, [#68](https://github.com/Vladeezyy/reterraforged/issues/68), Rivers page): **River Delta Chance** (0 to 100 %, 0 = off, the default) is the share of the main rivers that split into arms before the sea, over a fan of low land with pools and mud flats, which has swamps or mangroves where the climate allows. **River Delta Size** (100 to 800 blocks, default 400) is how far from the sea a river splits, **River Delta Arms** (2 to 7, default 5) into how many arms. A river with no room for a delta keeps its usual mouth.
- **Fjords** (0.0.43, [#69](https://github.com/Vladeezyy/reterraforged/issues/69), Miscellaneous page): 0 to 100 %, 0 = off (the default). Long, deep and narrow arms of the sea run between steep mountains into the land on cold coasts, some with an arm to one side.
- **The way of the rivers** (0.0.45, [#73](https://github.com/Vladeezyy/reterraforged/issues/73), Rivers page), all off by default: **Rivers Around Mountains** is the share of the rivers that go around mountains and hills, **River Curves** how wide the curves of all of them are, and **Plateau Canyons** the share of the main rivers that cut through the plateaus and badlands near them in canyons with stepped walls.
- **World Height up to 2032** (0.0.43, [#71](https://github.com/Vladeezyy/reterraforged/issues/71), World page), Minecraft's own limit; it was 1024. Experimental above 1024: chunks take longer to generate. The height alone does not make mountains higher: with Terrain Size 4 (Terrain page) the peaks reach about 550 blocks above the sea and fit in 1024, more is for a bigger Vertical Scale of the mountains.
- **Ores Follow World Depth** (0.0.43, [#72](https://github.com/Vladeezyy/reterraforged/issues/72), World page), off by default: in a world deeper than Y -64, ores with a fixed height range that starts near Y -64 (most ores of mods, vanilla's gold) are also placed below it, as densely as in their own range. Nothing changes above Y -64. Ores that already follow the bottom of the world, as diamonds do, and ores that start higher up, as copper does, stay as they are.
- **Faster height lookups** (0.0.43): finding the ground's height at a place without generating it (structures and `/locate` use it) is about 5 times faster, with the same result; in a tall world it took far too long.
- **Fixed: switches that are off needed two clicks** (0.0.43) on the preset settings pages; lists with several options skipped or repeated one on the first click.
- **Island settings** (0.0.30, Islands page, [#38](https://github.com/Vladeezyy/reterraforged/issues/38)): Coast Noise Octaves (1 to 8, default 5), Coast Noise Gain (0 to 1, default 0.5) and Coast Noise Lacunarity (1 to 4, default 2) make island coasts rough instead of always smooth. Island Seed Offset (with a button for a random one) moves the islands to another layout. Distance From Continents (0 to 1, default 0) keeps islands away from continents: at 1 the nearest island is about 190 blocks from a continent and the median island 860, against 30 and 610 at 0. Continent Mountains (off by default) gives islands the continents' mountain noise; with the island mountain sliders at maximum, the highest point is about 300 instead of 235.
- **Vegetation density** (0.0.30, Miscellaneous page, [#37](https://github.com/Vladeezyy/reterraforged/issues/37)): Grass Density (0 to 3), Tree Density (0 to 2) and Plant Density (0 to 3, flowers, bushes, mushrooms and other plants): 1 is the usual amount, 0 none. They need Custom Biome Features (on in Default). They also scale the vegetation of other mods' biomes, recognised by the names of their features (one with an unknown name stays as it is). At 1 they cost nothing. In new worlds they apply
- **River current** (0.0.36, [#47](https://github.com/Vladeezyy/reterraforged/issues/47)): the water of ReTerraForged's rivers flows from each river's source to its mouth along its bends, pushes items, boats, mobs and players downstream and is drawn as flowing water. Streams Reflowing 2.17.5 can't read ReTerraForged's rivers, so the current turns on by itself when Streams Reflowing is installed. `config/reterraforged/rivers.conf`: `riverCurrent=auto` (default), `on` (also without Streams Reflowing) or `off`. World generation does not change. Since 0.0.38 the current also wins over the flow Streams Reflowing gives the still water of river beds when a player is near, which mostly ran upstream ([#48](https://github.com/Vladeezyy/reterraforged/pull/48)).
  only where the preset builds the terrain, not in other dimensions that use the same biomes.
- **Saplings grow the mod's trees** (0.0.31, [#41](https://github.com/Vladeezyy/reterraforged/issues/41), with Custom Biome Features on, on in Default): an oak, birch, spruce, jungle, acacia or dark oak sapling, bone meal too, grows one of the mod's template trees instead of the vanilla one. Spruce, jungle and dark oak grow 2 × 2 from four saplings. Next to flowers a bee nest appears with a 5 % chance, as in vanilla. Vanilla still picks the tree and puts the saplings back when the tree does not fit: the mod's trees are taller (jungle 16–19 blocks, redwood about 20), so a sapling needs more room than in vanilla. Saplings of other mods, cherry, mangrove and azalea are unchanged. With Custom Biome Features off, saplings grow vanilla trees.
- **Rock strata** ([#1](https://github.com/Vladeezyy/reterraforged/issues/1)): bands of granite, diorite, andesite and
  stone under the ground. The number of layers and their relative thickness are sliders on the Miscellaneous page.
  Stones of other mods go in through the block tag `reterraforged:rock`; Quark's jasper, limestone and shale are in it
  already. "Ore Compatible Stone Only" (on by default, as in TerraForged) keeps the strata to the stones ores generate in
  (tag `reterraforged:ore_compatible`): on 1.18+ ores skip Quark's stones, so switch it off to get them, with fewer
  ores in their layers.
  Since 0.0.39 (generation version 2, new worlds) the strata start 12 blocks under level ground covered with soil, and
  cliffs and bare rock keep their layers up to the surface: William Wythers' Overhauled Overworld skips a tree with
  granite, diorite or andesite 3 to 6 blocks under it, which left about a quarter of its forests bare (WWOO 2.6.7,
  forest: 7.0 trees per 256 columns instead of 4.2, no bare 16 × 16 areas instead of 27 %).
- **The mod's own trees** from templates (oak, birch, spruce, redwood, willow, acacia, jungle), with bee nests like the
  vanilla ones.
- **Preset editor:** more than 160 settings on eleven pages (world, surface, caves, climate, terrain, islands, rivers,
  filters, structures and more) with a preview map that redraws on every change. Presets can be saved, copied and
  exported as a datapack. The preset list has three columns: the list, the selected preset's map and description, and
  the buttons. The map is 512 × 512 points of 25 blocks (12 800 blocks a side), in the colours of the settings preview's
  Biome Types mode, so it shows twice the detail of that preview. Under it is a view of the land in the white frame from the air (0.0.50): presets with much the same map differ in their mountains. A setting that differs from Default is marked (and its page in the menu), and a right click resets it. The
  search box finds settings on all pages. Done without changes does not export the datapack again.
- **Preset screen tools** (0.0.43):
  - **Undo and Redo** ([#60](https://github.com/Vladeezyy/reterraforged/issues/60)): buttons in the corner and Ctrl+Z / Ctrl+Y take back up to 200 changes of a preset and show the setting that changed.
  - **Copy as text / Paste preset** ([#61](https://github.com/Vladeezyy/reterraforged/issues/61)): a preset as a short text (250 to 1000 characters) to send in a chat.
  - **Slope and Rivers modes** of the preview ([#58](https://github.com/Vladeezyy/reterraforged/issues/58)): how steep the ground is and where the erosion makes bare rock; the river network with its valleys.
  - **Save map** ([#62](https://github.com/Vladeezyy/reterraforged/issues/62)): the preview as a 1024 × 1024 PNG in the screenshots folder.
  - **Random preset** ([#59](https://github.com/Vladeezyy/reterraforged/issues/59)): one of the built-in presets with its continents, climate, terrain and rivers changed by chance, within ranges that give playable worlds.
  - **Find seed** ([#57](https://github.com/Vladeezyy/reterraforged/issues/57)): looks for seeds with a big continent, an archipelago, mountains by the sea, a river in a desert, a lone island or a volcano at the spawn, and shows up to six maps to choose from.
- **Endless Continent has rivers everywhere** (0.0.43, generation version 4, [#70](https://github.com/Vladeezyy/reterraforged/issues/70)): the land is divided into basins, and the rivers of each flow to a lake in its middle. Before, all rivers of the world were short stubs at 0, 0. Existing worlds keep theirs.
- **`/reterraforged info` copies the full report** (0.0.43, [#63](https://github.com/Vladeezyy/reterraforged/issues/63)): click `[Copy to Clipboard]` under the lines in the chat.
- **Map styles on the preset screen**: the maps of the preset list, the settings pages and the seed finder in the look of
  JourneyMap or Xaero's maps (top block colors, woods, bare rock, snow and frozen seas, lit slopes), as a relief map, or as
  Biome types. The look of the installed map mod is picked at the start, JourneyMap's without one; a button switches between
  them. The maps are drawn by ReTerraForged itself, no map mod is needed.
- **Biomes mode of the preset preview** (0.0.39): the map shows the vanilla biome each place's climate picks, with its
  name under the mouse, so the climate sliders' effect is visible before the world is made.
- **Structures:** spacing, separation and salt for every structure set, or disable it. Villages and other surface
  structures are not placed on mountains, as in 0.0.6.
- **Fewer ocean monuments** (0.0.49, [#80](https://github.com/Vladeezyy/reterraforged/issues/80), new worlds): in the presets they are about as far apart as in vanilla for the same sea; before, there were about three times as many.
- **Preset maps do not blink** (0.0.49): a preset's map stays on the screen until the next one is drawn.
- **Presets:** 18 of them, reworked in 0.0.48. New to the mod? Take Easy Start or Scenic and leave the settings alone.
  Default is the balanced one for any pack and now has a modest amount of the newer details (cliffs, fjords, dunes, river
  bends, fallen trees and more). The others are Default with other settings. Default generates about as fast as before,
  Lite costs about a seventh less, Realistic and High Fantasy a quarter to a third more, the others at most a fifth more.
  Worlds made before keep their preset.
  - **Easy Start:** for a first world. Gentle hills, wide meadows, every biome nearer to the spawn.
  - **Scenic:** for a first world with a view. Mountains, cliffs, canyons, fjords, volcanoes and islands close together.
  - **Realistic:** big continents, real mountain ranges, a cold north and a hot south, snow and bare rock by height.
  - **Vanilla Friendly:** gentler land and none of the mod's own decorations, for packs with other world generation mods.
  - **High Fantasy:** steep plateaus, sea stacks, canyons, many volcanoes and cherry groves.
  - **Towering Peaks:** the tallest mountains, up to about 260 blocks above the sea, with wide valleys.
  - **Rugged Highlands:** plateaus, badlands, terraced hills, canyons and volcanoes. Little flat ground.
  - **Rolling Plains:** the most room to build: three fifths of the land is flat.
  - **River Valleys:** many winding rivers in wide valleys, with lakes and deltas.
  - **Wetlands:** swamps just above the sea, deltas, more lakes.
  - **Lush Wilds:** a wet climate, dense and varied forests.
  - **Archipelago:** many big islands between broken continents, the spawn on an island.
  - **Endless Continent:** one land without oceans.
  - **Frozen North:** snowy plains, taiga, fjords and sea ice.
  - **Desert Canyons:** dunes, dry river beds, badlands and canyons.
  - **Vast Lands:** larger continents, biomes and mountains, for long journeys.
  - **Lite:** the fastest to generate.
- **11 languages:** English, Russian, Ukrainian, Chinese, German, French, Spanish, Portuguese (Brazil), Japanese, Korean,
  Polish.

## What this fork fixes

**Generation as in 0.0.6.** The 1.21.1 port this fork started from changed the generation beyond what porting needed:
"Default", mountain climate (snowy peaks next to deserts), rivers, lakes, wetlands, structures on mountains, desert
slopes, bushes, cave biome depth. Every class of the mod was compared with the 0.0.6 source, and all of it is back. The
port's variant is gone (0.0.17): the "Original Generation (0.0.6)" switch was removed, every world generates as 0.0.6.
New chunks of worlds made with fork versions before 0.0.11 follow 0.0.6 too, so they may show a seam at the border.

**Bugs that broke the world:**
- a new world could not be created: generation crashed on a mixin error;
- on NeoForge the preset's trees and other features did not appear: the biome modifiers were in a registry that does
  not exist;
- on 26.x the mod's trees did not grow: since 26.1 grass is no longer in the `#dirt` tag, and since 26.3 the tree
  templates were read as air;
- a Fabric server hung while generating the Nether and the End, Fabric singleplayer hung on new chunks;
- `/locate`, explorer maps and dolphins froze the server for minutes;
- a memory leak: the generator's caches were never freed until the game was closed;
- extreme settings produced NaN terrain.

**Biome mods (Biomes O' Plenty and others through TerraBlender), 0.0.15:**
- a third of Biomes O' Plenty's biome kinds never generated (woodland, orchard, grassland, pasture, tundra and more);
  now 52 of 61 do, against 55 in a vanilla world;
- on Fabric 1.21.10 and 1.21.11 the regions of biome mods ignored the ReTerraForged map;
- on 26.3 chunks got other biomes than `/locate`, structures and the spawn expected, and the surfaces of biome mods
  (sand, mud, volcanic rock) seemed missing.

**Seams on cliffs, 0.0.17** ([#2](https://github.com/Vladeezyy/reterraforged/issues/2)): with mods that repaint
mountain surfaces, such as William Wythers' Overhauled Overworld, the rock of steep slopes came out in chunk-sized
squares and stripes.

**Snow on frozen seas with William Wythers' Overhauled Overworld, 0.0.40:** snow on frozen seas and snowy beaches
came out in chunk squares. WWOO lets snow lie on ice and turns it into snow blocks with features that reach into the
neighbouring chunks, so a chunk got a snow layer on its blocks or not depending on which chunk was made first. Every
bare snow block on ice where snow falls now gets its layer. Measured on 1.21.1 NeoForge with WWOO 2.6.7: snow layers
differ across chunk borders 3.37 times as often as inside a chunk before, 1.03 times now (0.90 without WWOO). Worlds
without such mods generate the same as before.

**Other fixes, 0.0.32**:
- **Swamp Basins in another region's climate** ([#42](https://github.com/Vladeezyy/reterraforged/issues/42), a possible cause): a piece of the world could get the swamp basin and the climate of another region, as whole chunks of swamp in the middle of a desert, for example. Region ids repeat, and the cache of each generation thread looked a region up by its id alone. It depended on the order of the threads and was gone when the world was made again. Not reproduced, so the cause is not proven.
- **Generation speed, the same world:** a cache of 16 swamp columns and 64 terrain cells per thread instead of one entry, a column's rounded height computed once per chunk column, tiles made outside the shared lock, the feature step no longer waiting for a tile, tree templates read without a shared lock per tree, and a tree checking the structures of its own chunk only. The world stays block for block the same as in 0.0.31: the chunk fingerprints of the Default preset and of the preset with Swamp Basins and Lowland Swamps are the same 4501 lines as in 0.0.31. Measured in Testing: a few percent faster, nothing a player would notice.
- **Leaving a world cancels its unfinished tiles**, so they do not delay the first tile of the next world.
- **Trees from saplings keep the blocks under their roots** (glass, water, flowers, saplings, rails). It touched tree templates from datapacks with blocks beside the trunk on the bottom layer; the mod's built-in trees are not affected.
- **Noise in datapacks:** the number of octaves and terrace steps is limited (a huge or negative value hung or crashed generation); a strata selector below 0 no longer crashes the game; the `simplex_ridge` type can be written.
- **Other mods:** injections that would conflict with another mod at the same place are replaced with compatible ones (wrap instead of redirect, no capture of local variables), mixin fields are unique, and the spawn point search is replaced only in worlds with a preset. TerraBlender is an optional dependency. TerraBlender's diagnostic counters, which ran on every biome pick and wrote lines to the log with Darker Depths or Deeper Darker installed, now run only with `-Drtf.tbdiag=true`.
- **Snow Line Follows World Height** works only in the dimension the preset builds. Before, one scale applied to the whole game, so snow and ice moved in other mods' dimensions too.
- **Tile size is stored in the world** (`reterraforged/generation.json` in the world folder). Before, changing `tileSize` in `performance.conf` (or another config on a server) gave erosion seams between old and new chunks. Now the config applies to new worlds.
- **Preset screen:** the datapack export no longer runs on the render thread, so opening Create World, Done and Export As Datapack no longer freezes the game (the vanilla loading screen shows during the export). A stale preview calculation is stopped. Five hints describe their settings again (Plain Stone Erosion, the two lake start distances, Mountain Biome Usage, Volcano Biome Usage): their texts from 0.0.21 were lost in all 11 languages.
- **Generation version 1, new worlds only** (worlds made before keep every block; a preset from the player's library gets it when a new world is created; it comes with Generation Fixes): deep structures are built under rivers and lakes (strongholds, ancient cities, trial chambers; the structure rule refused them at any depth, so there were fewer strongholds and the Eye of Ender skipped their point); the rock strata follow the world's seed (before, they were the same in every world); a 64-bit seed gives its own terrain (before, only the lower 32 bits counted; seeds that fit 32 bits, text seeds included, give the terrain they gave before).
- **Structure settings and the datapack:** they no longer write whole structure sets into the world's datapack, so a world
  that had changed structure settings no longer fails to load after a structure mod is removed. The sets of datapacks from
  0.0.12–0.0.31 are skipped, and the settings apply to the sets the game has. On both loaders: before, Fabric looked for
  the preset file on the NeoForge path, so a Fabric world with the set of a removed mod still did not load.
- **26.3 only: the Nether and the End no longer use the overworld's ReTerraForged context** (also in 0.0.30 and 0.0.31,
  in worlds with Generation Fixes). A check read a tag of the preset datapack, which every dimension sees, so the
  Nether's structure rule dropped fortresses and other starts where the overworld has a river, a lake or mountains (on a
  160 × 160 chunk test: 493 nether fossils instead of 526, and one fortress became a bastion), and each chunk of the
  Nether and the End built overworld tiles (structure starts on 128 × 128 chunks: Nether 5.5 s instead of 1.4 s, End
  13.9 s instead of 1.3 s). Now only the dimension's own noise router decides, as on 26.2. The terrain of the Nether and the
  End did not change (0 block differences), and their saplings are vanilla again. Other versions were not affected.
- **Preset datapack on both loaders:** exports write the biome modifiers for NeoForge and for Fabric. Before, a datapack of
  the other loader gave a world without the mod's trees, erosion, swamp surface and snow. Fabric also reads the NeoForge
  folder of an older datapack (see Known limitations for the other direction).
- **Erosion and island shores** ([#38](https://github.com/Vladeezyy/reterraforged/issues/38), generation version 1, new
  worlds): the erosion reads the biomes of the chunk, as the surface rules do, so sand no longer stays on steep slopes by
  islands.
- **Columns past 16.7 million blocks** (generation version 1, new worlds): they no longer come in pairs of equal columns.
- **Darker Depths and Deeper Darker** (behaviour change): in worlds without a preset, TerraBlender's own underground regions
  stay (see Compatibility).
- **Build:** the Loom and Architectury plugin versions are pinned (not snapshots); the CI token only reads.

**Other fixes, 0.0.31**:
- **Erosion leaves other mods' surface blocks alone** ([#40](https://github.com/Vladeezyy/reterraforged/issues/40)): the erodible tag lists vanilla's dirt blocks by name, not the whole dirt tag. Regions Unexplored's Chalk Cliffs kept 29.1 % chalk grass (was 11.2 %, with 18.3 % strata rock). A datapack can add a mod's block to the tag. An existing world keeps the tag of its preset datapack, so the fix is for new worlds.
- **Island Horizontal Scale** ([#38](https://github.com/Vladeezyy/reterraforged/issues/38)) no longer works backwards. **Steep shores** get a stony shore's climate, so beach sand stays off mountain slopes ([#38](https://github.com/Vladeezyy/reterraforged/issues/38)) and Regions Unexplored's Chalk Cliffs generate ([#40](https://github.com/Vladeezyy/reterraforged/issues/40)).
- **TerraBlender regions of other biome mods:** a biome's region is now a hash of its id, by the regions' weights. Regions Unexplored with Biomes O' Plenty: 89 of 121 biome kinds, was 76; on 26.x Biomes O' Plenty alone: 51 of 59, was 50. Worlds without TerraBlender are not affected.
- **Preset export on a started server** with Regions Unexplored or Biomes O' Plenty failed with `reterraforged:strata/depth is not valid in current registry set`. It works now.
- **Flower Forest** ([#37](https://github.com/Vladeezyy/reterraforged/issues/37)) has as many flowers as vanilla: 2.125 patches a chunk instead of 1.5. On 26.2, three seeds of 32 × 32 chunks gave 60.3 flowers per 256 columns, vanilla 60.0. Plant Density scales them.
- **Fabric: a world's biome modifiers no longer carry over to the next world** of the same game session. The preset's modifiers were added to Fabric API's own list, which lives for the whole game: after leaving a ReTerraForged world, a vanilla world opened next got the preset's trees, and another ReTerraForged world got its grass, erosion and vegetation density twice. They are now applied from a copy of the list.
- **No crash in other dimensions with the preset's trees:** a mod's or a datapack's dimension with a birch forest, grove, windswept hills or old growth taiga, but without ReTerraForged terrain, stopped the server with a "Feature placement" crash (UnsupportedOperationException). There the trees now keep their usual chance.
- **A sapling's tree leaves the saplings around it**, as vanilla's does (#41 in 0.0.31): a tree grown from a sapling could replace nearby saplings and flowers with its trunk or leaves, so a tree farm lost saplings. It now replaces only what vanilla's trees replace: on 1.21.1 flowers stay too; from 1.21.11 on vanilla's trees take small flowers, and so do the mod's. World generation is unchanged.
- **Preset export in a folder whose name ends in "!"** (an instance called "Pack!", a Windows user "Name!"): the zip was written to the wrong path, so the export failed, and with such a temporary folder new worlds were made without the preset. A cleanup failure after a working export (Windows, an antivirus holding a file) no longer hides the export either.
- **River maps:** a river map was dropped 5 minutes after it was made even while in use, and made again under a lock that every generation thread waited on (with an infinite continent one map covers the whole world). It now lives while it is used and is made without stopping the threads that need other maps.
- **Another mod's generator with the mod's terrain** (a random state no ChunkMap set up): chunks generated while its context was being built could come out with a height of 0 (a flat sea). Threads now wait for the context.

**Tree and grass density, 0.0.30** ([#37](https://github.com/Vladeezyy/reterraforged/issues/37), with Custom Biome Features on):
forests, taigas and jungles had half of vanilla's trees, because a tree could not grow on a column with grass or under
leaves. They now have about as many as vanilla's, evenly spaced, without large clearings. Groves (spruces), savannas
and bamboo jungles also have about as many trees as vanilla's, and birch forests are no longer mostly tall grass. New
sliders scale the grass, the trees and the other plants of all overworld biomes, those of other mods too (recognised by
the names of their features): 1 is the usual amount, 0 none. Trees per 256 columns of land (16 × 16 blocks), 0.0.29 → 0.0.30,
vanilla in brackets: taiga 2.95 → 5.58 (6.24), forest 2.49 → 5.62 (5.84), jungle 2.33 → 4.83 (5.14), grove 0.11 → 5.46 (5.55),
savanna 0.08 → 1.10 (0.94). The share of empty 16 × 16 squares in forests went from 3–5 % to 0.

**Other fixes, 0.0.30**:
- **1.21.11 with Terralith:** the terrain came out in steps of 8 blocks. The mod made a new density sampler on every pass over the noise settings, so Terralith's cached density function was split into several caches that each held one value per cell. Fixed on every version; only 1.21.11 showed it (newer lithostitched hides it). New chunks of an existing 1.21.11 world with Terralith will not match the old ones at the border.
- **26.2 with TerraBlender:** the preset could not be built, so a world could not be created; TerraBlender 26.2.0.0.2 wraps surface rules in its own rule, the mod now reads the rule inside.
- **26.1.2, 26.2, 26.3:** after a failed terrain tile the server never shut down; it now stops by itself in about a minute, as on 1.21.x.
- **Lowland Swamps** ([#28](https://github.com/Vladeezyy/reterraforged/issues/28)): it now also reaches dry and cold lowland. With Biomes O' Plenty and Terralith, Lowland Swamps 12 and Highest Swamps 12 (blocks), Terralith's Orchid Swamp went from 0.03 to 0.69 % of the land and Ice Marsh from 0.02 to 0.72 %; Biomes O' Plenty's swamps stay as they were; all swamps together 9.9 % of the land instead of 7.1 %.

**Forests, 0.0.29** ([#37](https://github.com/Vladeezyy/reterraforged/issues/37), with Custom Biome Features on): near the
edge of a climate region a wrong formula left bare strips in forests; forests and dark forests had lost their leaf litter
(1.21.11 and newer). Also in 0.0.29, all from 0.0.6: the large spruces of fir and
redwood forests were never placed, carver caves ignored the Lava Level slider, EXPERIMENTAL continents did not start.

**Trees and swamps, 0.0.28** ([#34](https://github.com/Vladeezyy/reterraforged/issues/34)): the trees of
swamps, plains, savannas, meadows, windswept hills and snowy plains all stood on the corner of their chunk, a 16-block
grid; rivers kept vanilla's oaks by the water; swamp huts (and other mods' swamp structures) never generated, because
the wetlands counted as river for structures.

**Preset screen:**
- on 1.21.11+ the sliders changed nothing;
- the selected preset was not highlighted, edits and a re-applied preset were lost;
- "back" skipped a page;
- on 1.21.6+ the screen crashed the game;
- "Export As Datapack" of a preset exported before kept in the archive what the new settings had switched off, such as
  the erosion decorator ([#5](https://github.com/Vladeezyy/reterraforged/issues/5)).

The structure page and the sliders that did nothing before now work (horizontal scale of hills, dales, plateaus,
badlands, volcano scales). Settings the generation does not use (nor did 0.0.6) are shown as inactive. Presets read
from files are held to valid values, and a broken file in the presets folder no longer crashes the game.

## Known limitations

- **Far from the center** (past 16.7 million blocks, 2^24) terrain coordinates lose precision. In worlds made without
  generation version 1 the ground comes in pairs of equal columns (steps of 2 blocks). New worlds have no pairs, but the
  float precision still leaves fine roughness. No crash and no holes. Old worlds keep the steps, since changing them would
  change their terrain. The coordinates are floats, as in the original ReTerraForged, and the noise distortion gets coarse
  already around 8 million blocks: keep the world border within 8 million blocks (`/worldborder`).
- **A Fabric world made with a preset datapack exported on NeoForge** (the preset zip of the releases is one) had none of the mod's trees, erosion, swamp surface or snow. With 0.0.32 its new chunks get them, so such a world can show a seam between the chunks made before and after the update.
- **A preset datapack exported on Fabric by an older version, used on NeoForge:** it has no NeoForge biome modifiers, so the
  world has no trees, erosion, swamp surface or snow of the mod. NeoForge logs a warning, and an operator who joins is told
  in chat. Export the preset again with this version. Not fixed: reading those modifiers would need a mixin into NeoForge's
  application of the modifiers.
- **Seeds:** in worlds made without generation version 1 the terrain uses the lower 32 bits of the seed, so seeds `x` and `x + 2^32` have nearly
  the same terrain there (99 % of the heights). Generation version 1 (new worlds, with Generation Fixes) uses the whole 64-bit seed. Switching old
  worlds to the upper bits would change every world made from a 64-bit seed.
- **`tileSize` in `performance.conf`** also changes a few surface blocks (7 to 11 % of the surface chunks have some difference), as erosion runs per
  tile. A world keeps the tile size it was made with (`reterraforged/generation.json`); the config applies to new worlds. Keep the same value on
  all machines of a modpack. Above 5 it is cut to 5: 8 needed about 9 GB.
- **Lowland Swamps with biome mods:** swamps go where the terrain is low, mostly river valleys, because the setting does not reshape the land. With
  Biomes O' Plenty and Terralith at 12 / 12 they cover about 10 % of the land and only about 3 % of them are wide. Wide swamps come from Swamp Basins (see
  [#28](https://github.com/Vladeezyy/reterraforged/issues/28)).
- **26.3 worlds made with 0.0.30 or 0.0.31 (Generation Fixes on):** the new Nether chunks get vanilla's structure choice. A
  fortress whose start falls on a new chunk at the edge of the explored area may be cut off (rare).
- **Worlds made on 26.3 do not open on 26.4** (0.0.37): the preset datapack in them uses `minecraft:interpolated`, which Minecraft 26.4 removed, and the game stops loading the world (`Unknown registry key ... minecraft:interpolated`). Keep playing such a world on 26.3, or make a new world on 26.4.
- **Mineshafts under river beds at sea level** are still not built: their start point is above the depth threshold.
- **The surface on beaches and slopes** sometimes takes a biome without the erosion of its tile, as in the original. Not fixed.

## Problems and fixes in detail

<details>
<summary><b>Swamp Basins: the climate of another region</b> (0.0.32, a possible cause of <a href="https://github.com/Vladeezyy/reterraforged/issues/42">#42</a>)</summary>

**Problem.** A piece of the world could get the swamp basin and the climate of another region: whole chunks of swamp in the middle of a desert, for example. It depended on the order of the generation threads and was gone when the world was made again.

**Cause.** Region ids repeat from region to region, and the cache of each generation thread looked a region up by its id alone.

**Fix.** Fixed in 0.0.32. The cause was not reproduced, so it is a possible cause of #42, not a proven one.

</details>

<details>
<summary><b>Strongholds under rivers and lakes</b> (0.0.32, generation version 1)</summary>

**Problem.** Under rivers and lakes no strongholds, ancient cities or trial chambers were built at any depth. There were fewer strongholds, and the Eye of Ender skipped their point.

**Cause.** The structure rule refused deep structures at any depth.

**Fix.** Generation version 1 builds them under rivers and lakes. It applies to new worlds only: a world made before keeps every block. Its rock strata also follow the seed (see below).

</details>

<details>
<summary><b>Rock strata and 64-bit seeds</b> (0.0.32, generation version 1)</summary>

**Problem.** The rock strata were the same in every world. The terrain of a 64-bit seed used only its lower 32 bits, so seeds `x` and `x + 2^32` had nearly the same terrain.

**Cause.** The strata did not depend on the seed, and the terrain read only the lower 32 bits of it.

**Fix.** In generation version 1 (new worlds) the strata follow the seed, and a 64-bit seed gives its own terrain. Seeds that fit 32 bits, text seeds included, give the terrain they gave before.

</details>

<details>
<summary><b>tileSize: seams after a config change</b> (0.0.32)</summary>

**Problem.** Changing `tileSize` in `performance.conf` (or another config on a server) gave erosion seams between the chunks made before and after the change.

**Cause.** The world did not store the tile size it was made with.

**Fix.** The tile size is stored in `reterraforged/generation.json` in the world folder. The config applies to new worlds.

</details>

<details>
<summary><b>Datapack noise: huge values hung the generation</b> (0.0.32)</summary>

**Problem.** A datapack with a huge or negative number of octaves or terrace steps hung or crashed the generation. A strata selector below 0 crashed the game.

**Cause.** The values were not limited.

**Fix.** The number of octaves and terrace steps is limited. A strata selector below 0 no longer crashes the game, and the `simplex_ridge` type can be written.

</details>

<details>
<summary><b>Sapling trees replaced the blocks under their roots</b> (0.0.32)</summary>

**Problem.** A tree grown from a sapling replaced the blocks under its roots (glass, water, flowers, saplings, rails). It happened with tree templates from datapacks that have blocks beside the trunk on the bottom layer.

**Cause.** Such templates have blocks in the bottom layer beside the trunk, and the tree replaced them.

**Fix.** The tree no longer replaces the blocks under its roots. The mod's built-in trees were not affected.

</details>

<details>
<summary><b>Other mods' mixins</b> (0.0.32)</summary>

**Problem.** Some injections would conflict with another mod's injections at the same place.

**Cause.** Redirects and captured local variables.

**Fix.** Wrap is used instead of redirect, local variables are not captured, and the mixin fields are unique.

</details>

<details>
<summary><b>Snow Line Follows World Height in other dimensions</b> (0.0.32)</summary>

**Problem.** The snow line moved in other mods' dimensions too: snow and ice shifted there.

**Cause.** The setting had one scale for the whole game.

**Fix.** The scale applies only in the dimension the preset builds.

</details>

<details>
<summary><b>Preset screen: the game froze on Create World and export</b> (0.0.32)</summary>

**Problem.** Opening Create World, Done or Export As Datapack froze the game.

**Cause.** The datapack was exported on the render thread.

**Fix.** The export runs off the render thread, and the vanilla loading screen shows while it runs. A stale preview calculation is stopped.

</details>

<details>
<summary><b>Structure settings: a world did not load after a mod was removed</b> (0.0.32)</summary>

**Problem.** A world with changed structure settings did not load after a structure mod was removed.

**Cause.** The settings wrote whole structure sets into the world's datapack. Such a file names every structure of the set and
the set of its exclusion zone, so the missing mod made the file fail.

**Fix.** The datapack has no structure sets. The preset's entries are applied to the sets that are loaded, and a set whose
mod is gone is skipped. The files of datapacks from 0.0.12–0.0.31 are left out. On both loaders: Fabric looked for the
preset file on the NeoForge path, so a Fabric world with the set of a removed mod did not load until this fix.

</details>

<details>
<summary><b>26.3: the Nether and the End used the overworld's context</b> (0.0.30 and 0.0.31 on 26.3, fixed in 0.0.32)</summary>

**Problem.** In worlds with Generation Fixes on 26.3, the Nether and the End were built with the overworld's ReTerraForged
context. The Nether's structure rule dropped fortresses and other starts where the overworld has a river, a lake or
mountains (on a 160 × 160 chunk test: 493 nether fossils instead of 526, one fortress became a bastion). Each chunk of the
Nether and the End built overworld tiles: structure starts on 128 × 128 chunks took 5.5 s in the Nether instead of 1.4 s,
and 13.9 s in the End instead of 1.3 s.

**Cause.** A check that decides whether a dimension uses the ReTerraForged context read a tag of the preset datapack. Every
dimension sees that tag, so the overworld's answer applied to the Nether and the End.

**Fix.** A dimension other than the overworld decides only by its own noise router, as on 26.2. The terrain of the Nether
and the End did not change (0 block differences). Existing 26.3 worlds: see Known limitations.

</details>

<details>
<summary><b>A preset datapack on the other loader had no trees or erosion</b> (0.0.32)</summary>

**Problem.** A preset datapack exported on one loader and used on the other gave a world without the mod's trees, erosion,
swamp surface and snow.

**Cause.** The export wrote the biome modifiers into one loader's folder only (`neoforge/biome_modifier` or
`forge/biome_modifier`), and each loader read only its own. The preset file of the releases is a NeoForge export.

**Fix.** Exports write both folders. Fabric also reads the NeoForge folder of an older datapack. An older Fabric export on
NeoForge is not fixed: NeoForge logs a warning, and an operator who joins is told in chat. Export the preset again.

</details>

<details>
<summary><b>Sand on steep island slopes</b> (0.0.32, generation version 1, <a href="https://github.com/Vladeezyy/reterraforged/issues/38">#38</a>)</summary>

**Problem.** Sand stayed on steep slopes by islands, and near shores and biome borders the surface took another biome than
the chunk's.

**Cause.** The erosion asked the biome source again, with the terrain computed without the tile, so it got another biome than
the surface rules, which read the chunk's own biomes.

**Fix.** In generation version 1 the erosion reads the biomes the chunk has, as the surface rules do. Older worlds keep the
old lookup.

</details>

<details>
<summary><b>Pairs of equal columns past 16.7 million blocks</b> (0.0.32, generation version 1)</summary>

**Problem.** Past 2^24 (16 777 216) blocks from the centre the ground came in pairs of equal columns up to the world border.

**Cause.** The terrain is computed with float coordinates. A float cannot hold an odd coordinate that far out, so it was
rounded to an even one, and the column had the cell of its neighbour.

**Fix.** In new worlds (generation version 1) a column the float cannot hold takes its cell from the floats on both sides of
it. Worlds made before keep the pairs. The float precision still leaves fine roughness beyond about 8 million blocks (see
Known limitations).

</details>

<details>
<summary><b>Differences between versions</b> (0.0.32)</summary>

- **1.21.5 and newer:** a tree grown from a sapling takes the small flower under its roots, as vanilla trees do: the `#replaceable_by_trees` tag includes `#small_flowers` there.
- **26.3:** the column height cache is not needed and is not ported: the engine computes such functions once per column itself.

</details>

<details>
<summary><b>Seams along chunk borders on cliffs</b> (0.0.17, <a href="https://github.com/Vladeezyy/reterraforged/issues/2">#2</a>)</summary>

**Problem.** With William Wythers' Overhauled Overworld the volcanic Stony Peaks had patches of diorite and stone cut
off along chunk borders in the middle of its blackstone, tuff and basalt; other mods that repaint slopes looked the
same. Higher vertical or horizontal scales made it worse.

**Cause.** The erosion decorator (rock, gravel and scree on steep slopes) ran as the first feature of each chunk and
rewrote up to 32 blocks of its columns. The features of neighbour chunks reach a few blocks into a chunk, and those
of neighbours generated earlier were already there: the erosion overwrote them, while those of neighbours generated
later stayed. Whether a patch survived depended on the order the chunks were generated in. 0.0.6 has the same bug.

**Fix.** The erosion runs as the chunk's surface is built, before any feature of it or of a neighbour. The terrain
does not change (the same heights everywhere); in a world without such mods about 0.1 - 0.2 % of the ground blocks
differ, all of them at chunk borders, where the result used to depend on the generation order. Worlds made before
keep their chunks; chunks whose surface an older version already built are eroded the old way, so there is no seam
at the edge of the explored area. On 12 x 12 chunks of Stony Peaks with the mod, the ground block changed across a
chunk border 1.41 times as often as inside a chunk before, 0.82 times after; with the vertical scale at 1.5 and the
mountains' at 2 (as in the report) 1.93 before, 0.82 after.

</details>

<details>
<summary><b>Biome mods through TerraBlender</b> (0.0.15)</summary>

ReTerraForged picks vanilla biomes by its own biome types, and gives the biome tables only some temperature and
humidity pairs: on land none is warm with neutral humidity. That suits vanilla's biomes, but Biomes O' Plenty places
woodland, old growth woodland, grassland, orchard and more exactly there: 39 of its 61 overworld kinds generated (55
in a vanilla world with the same seed). The regions of other mods are now searched with the temperature and humidity
moved by up to about one band by two smooth noises; vanilla's region and worlds without TerraBlender are unchanged.
Now 52 of 61.

On Fabric 1.21.10 and 1.21.11 the hook that gives TerraBlender the ReTerraForged biome regions was never applied
(its target stayed in Mojang names in the jar), and TerraBlender chose them by its own noise. On 26.3 the game fills
a chunk's biomes from climate volumes, past that hook, so chunks and `/locate` disagreed at 130 of 289 places with
Biomes O' Plenty. Both are fixed: 288 of 289 places agree.

Tested with Biomes O' Plenty on 1.21.1, 1.21.11 and 26.3, NeoForge and Fabric: `MODS=biomes-o-plenty
tools/servertest.sh` compares a ReTerraForged world with a vanilla world of the same seed and mods (biome kinds, their
share of the land, how much of them is under water, their own surface blocks).

</details>

<details>
<summary><b>Bee nests on the mod's trees</b> (0.0.12)</summary>

**Problem.** ReTerraForged trees never had bee nests, neither in the port nor in the original 0.0.6. Plains, flower
forests and meadows, where vanilla trees carry nests, had no bees at all.

**Cause.** The mod's trees are templates, not vanilla trees. The vanilla bee nest decorator only places a nest just
below the lowest leaves, and the templates have leaves all around the trunk there, so it never found a spot. On top of
that, per-biome decorators were looked up by the registry name instead of the biome name.

**Fix.** A bee nest decorator of its own for templates: the nest goes on the trunk, facing south, wherever there is
room, with 2–3 bees. The chances are vanilla's: plains 5 %, flower forests 2 %, forests and birch forests 0.2 %,
meadow trees always. Saplings next to flowers (bone-mealed ones too) get nests as usual. The self test checks both.

</details>

<details>
<summary><b>26.x: the mod's trees did not grow</b> (0.0.12)</summary>

**Problem.** On 26.1.2, 26.2 and 26.3 ReTerraForged trees almost never appeared and forests stood empty. On 26.x the
erosion did not touch grassy slopes either.

**Cause.** Two separate reasons. Since 26.1 Minecraft moved grass, podzol and mycelium out of the `#dirt` tag into
`#grass_blocks`: the mod checked the soil with `#dirt`, so it did not place trees on grass, and the erosion did not
consider grass erodible. Since 26.3 Minecraft reads blocks from NBT by the keys `id` and `properties` instead of `Name`
and `Properties`: every block of the tree templates became air, and pasting a tree placed nothing.

**Fix.** On 26.x the soil is checked with `#substrate_overworld`, which is exactly the old `#dirt`. The template
palette is converted to the new format when read. The self test now checks that trunks really stand in the forest, not
only that the biome lists the mod's trees: the old check passed while there were no trees.

</details>

<details>
<summary><b>The generation differed from the original 0.0.6</b> (0.0.11–0.0.12)</summary>

**Problem.** Worlds did not look like ReTerraForged: snowy peaks next to deserts, warm oceans right against deserts,
different rivers and lakes, villages on mountains.

**Cause.** The 1.21.1 port this fork started from changed the generation beyond what porting needed:
- "Default" was replaced by an unfinished second preset;
- a mountain region took a single biome from the climate at the region's center;
- plains and hills had another weirdness (it picks biome variants);
- rivers, lakes and wetlands faded out on high ground and in mountains;
- structures were placed on mountains;
- desert slopes turned into sandstone and terracotta;
- bushes were added to several biomes;
- cave biomes sat higher;
- the surface used another random source.

Comparing every class with the 0.0.6 source found two more: the slope gradient was no longer capped at 1 (rock and
snow lay differently), and skipped continents in the open ocean got another continent's rivermap.

**Fix.** All of it is back as in 0.0.6. Since 0.0.17 the port's variant is removed altogether (the "Original Generation
(0.0.6)" switch and its preset): every world generates as 0.0.6.

</details>

<details>
<summary><b>NeoForge: the preset's trees did not appear</b> (0.0.10)</summary>

**Problem.** On NeoForge a world with the preset grew vanilla trees instead of the mod's.

**Cause.** The biome modifiers (tree replacement, forest grass, removing vanilla springs) were in the
`forge:biome_modifier` registry. Forge had it, NeoForge does not, so the modifiers were silently never applied.

**Fix.** On NeoForge the modifiers are in its own `neoforge:biome_modifier` registry.

</details>

<details>
<summary><b>Preset screen: sliders, highlight, edits</b> (0.0.10)</summary>

**Problem.**
- On 1.21.11 and later no slider changed anything.
- The selected preset was not highlighted.
- A re-applied preset and edits of a built-in preset were lost.
- "<<" on the rivers page skipped a page, and on the world page it went back to the top of the list.

**Cause.**
- In 1.21.11 the vanilla slider's `setValue` became protected, and the mod's method of the same name overrode it, so
  values no longer reached the settings.
- The preset list did not draw its selection and dropped it on a click on any button.
- The create world screen did not apply a datapack with the same name a second time.

**Fix.**
- The sliders work on every version.
- The selected preset is highlighted with a yellow "»".
- Every applied preset gets its own datapack name, and edits of built-in presets are kept.
- "Back" goes exactly one page back and returns to the selected preset.

</details>

<details>
<summary><b>Sliders and pages that did nothing</b> (0.0.11)</summary>

**Problem.** The structure page (spacing, separation, salt, disabled) had no effect, neither in the port nor in 0.0.6.
The horizontal scale of hills, dales, plateaus, badlands and torridonian, and the base and vertical scale of volcanoes
changed nothing.

**Cause.** The structure settings never reached the world's datapack. Those terrains had their noise sizes hard-coded.

**Fix.** Changed structure sets are written into the preset datapack. The terrain and volcano scales work, and at 1 the
terrain is as before. Settings the generation does not use (nor did 0.0.6) are shown as inactive, with a tooltip.

</details>

<details>
<summary><b>/locate, explorer maps and dolphins froze the server</b> (0.0.11)</summary>

**Problem.** Finding a witch hut with `/locate` took more than 10 minutes. Explorer maps and dolphins froze the server.

**Cause.** For every place checked (thousands of them) the port built a whole terrain tile with erosion, when a single
height was needed.

**Fix.** The height of a place is read straight from its cell, as in 0.0.6. Finding every vanilla structure around the
spawn now takes about 40 seconds.

</details>

<details>
<summary><b>A new world could not be created</b></summary>

**Problem.** The game crashed right when creating a world with the preset.

**Cause.** The upstream's last commit added a non-`private` static method to the `MixinNoiseChunk` mixin, which Mixin
does not allow.

**Fix.** The method moved to a separate class, `C2MECompat`.

</details>

<details>
<summary><b>Fabric: hangs in the Nether, the End and on new chunks</b></summary>

**Problem.** A Fabric server hung while generating the Nether and the End. Fabric singleplayer hung on new chunks with
`Index -1 out of bounds`.

**Cause.** The mod's erosion and snow features got into the biomes of other dimensions and threw an exception there,
so the chunk never finished. Separately, Fabric did not rebuild the generator's feature list after the mod changed the
biomes.

**Fix.** Outside the ReTerraForged generator these features do nothing. The feature list is rebuilt after the biomes
change.

</details>

<details>
<summary><b>The preset screen crashed the game on 1.21.6+</b></summary>

**Problem.** On 1.21.6 and later the preset screen crashed with `Can only blur once per frame` and lost all its text. In
a small window the buttons were cut off.

**Cause.** The screen drew its background again on top of the one Minecraft had already drawn, so the blur ran twice
per frame, which 1.21.6 forbids. In a narrow window the right column shrank until the buttons did not fit.

**Fix.** The background is drawn once, and the right column is at least 150 pixels wide.

</details>

<details>
<summary><b>/reload did not reload the tree templates</b></summary>

**Problem.** After `/reload` or a datapack change the tree templates stayed the old ones, everywhere except
NeoForge 1.21.1.

**Cause.** The reload hooked the internal name of a compiled Minecraft lambda, which changes from version to version.

**Fix.** The templates are read again whenever the server's resource manager changes. Mixins tied to full constructor
signatures were replaced by version-independent ones.

</details>

<details>
<summary><b>The mod loaded on any Minecraft version</b></summary>

**Problem.** A jar for one version loaded on another and crashed there with an unclear error. `neoforge.mods.toml` said
the mod was version 0.0.6 instead of the real one.

**Fix.** The metadata has exact Minecraft and loader version ranges. A wrong version is rejected at once with a clear
message.

</details>

<details>
<summary><b>Broken preset files and extreme values</b> (0.0.9–0.0.10)</summary>

**Problem.** A foreign or damaged file in the presets folder crashed the game when the preset screen opened. Values no
slider gives (for example, edited by hand) broke the world.

**Fix.** A broken file is skipped with a message in the log, and the other presets load. Values from files are held to
the slider ranges, while the built-in presets stay as they are.

</details>

<details>
<summary><b>NaN terrain</b> (0.0.9)</summary>

**Problem.** Some settings broke the terrain: holes down to bedrock or a flat world at sea level.

**Cause.** A division by zero somewhere, and the resulting NaN spread through all later calculations. This happened
with a horizontal scale of zero, equal ocean/land transition points, rivers of zero length on tiny continents, and the
smallest global scale near the world border.

**Fix.** All of these are guarded, and a last check turns a height that is not a number into sea level. The stress test
runs every setting at its extremes and hundreds of random combinations.

</details>

<details>
<summary><b>Memory leak</b> (0.0.9)</summary>

**Problem.** The game's memory grew with every preview rebuild and every world joined. With heavy settings the game
ran out of memory.

**Cause.** The generator's caches (terrain tiles, rivermaps) were registered in a global list and in the cleanup
scheduler and were never freed until the game closed.

**Fix.** The scheduler holds the caches by a weak reference. A cache nobody needs any more (an old preview, a world
that was left) is garbage collected, and its cleanup stops.

</details>

<details>
<summary><b>ModernFix: a crash when creating a world</b> (0.0.23)</summary>

**Problem.** With ModernFix (or ModernFix-mVUS) the game crashed right after Create New World: "Exception initializing
level" ([#19](https://github.com/Vladeezyy/reterraforged/issues/19)).

**Cause.** The mod's access widener made `NoiseChunk.wrap` public. ModernFix replaces that method and keeps it
protected; Mixin does not allow lowering the access, so Minecraft could not load `NoiseChunk` at all.

**Fix.** The access widener no longer touches the method: the mod calls it only from its own mixin, which needs no
wider access. Tested on 26.1.2 Fabric with C2ME and ModernFix-mVUS.

</details>

<details>
<summary><b>C2ME's OpenCL module: a crash when creating a world</b> (0.0.24)</summary>

**Problem.** With C2ME's OpenCL module (C2ME OpenCL Acceleration) the game stopped right after Create New World:
"OpenCL codegen failed" ([#19](https://github.com/Vladeezyy/reterraforged/issues/19)).

**Cause.** The module compiles each world's terrain for the GPU and only knows vanilla's density functions. On
ReTerraForged's it gives up, and unless `allowIncompatibilityFallback` is set in `config/c2me.toml` (off by default) it
stops the server.

**Fix.** For a world with ReTerraForged terrain the mod makes the module fall back as if that setting were on: the
overworld generates on the CPU (still multi-threaded by C2ME), the Nether and the End keep the GPU. Nothing to set.
Tested on 1.21.1, 1.21.11, 26.1.2 and 26.2 servers (NeoForge and Fabric where the module exists). There is no 26.3
build of the module yet.

</details>

<details>
<summary><b>Ecliptic Seasons: no rain</b> (0.0.25)</summary>

**Problem.** With Ecliptic Seasons neither rain nor its sound came in ReTerraForged worlds, even with `/weather rain`
([#22](https://github.com/Vladeezyy/reterraforged/issues/22)).

**Cause.** ReTerraForged's presets use the legacy random source (the surface of 0.0.6). With it vanilla looks each
column's biome up at y 0 while building the surface, and Ecliptic Seasons keeps that biome as the column's surface
biome. Under most land in ReTerraForged's terrain y 0 is a cave biome (dripstone caves), so it decided there was no
precipitation.

**Fix.** Other mods now get the biome at the surface there; vanilla's own use of the y 0 biome is unchanged, so the
terrain is the same. Chunks generated before the update keep the biome Ecliptic Seasons stored for them. 26.3 looks
the biome up at the surface already.

</details>

## Compatibility

Performance and biome mods tested with ReTerraForged ([#64](https://github.com/Vladeezyy/reterraforged/issues/64)). Tested means: a
new world is made and the mod's self test passes in it (51 checks) with no errors in the log. For the mods added in 0.0.44 it
means a dedicated server (structures, server performance) or the client (preset screen, a new world 2032 blocks high) runs with
them without a crash.

| Mod | Tested | Result |
| --- | --- | --- |
| **Lithium** | 0.15.4 on 1.21.1, 0.27.1 on 26.4 (NeoForge and Fabric) | works |
| **Noisium** | 2.3.0 on 1.21.1 (NeoForge and Fabric), together with Lithium | works |
| **C2ME** | 0.4.0-alpha on 1.21.1 to 26.3, 0.4.2-alpha.0.159 on 26.4 Fabric | works, see below |
| **ModernFix** | 5.29.1 on 1.21.1 NeoForge, ModernFix-mVUS on 26.1.2 and 26.3 Fabric | works |
| **FastNoise**, **Structure Layout Optimizer**, **ServerCore**, **FerriteCore**, **Alternate Current**, **Quick Pack**, **Jasione**, **Ksyxis**, **Async**, **Immersive Optimization** | 1.21.1 NeoForge and 26.3 Fabric | works, the terrain is the same |
| **Krypton FNP**, **Redirected**, **AI Improvements**, **Does It Tick?**, **Saturn** | 1.21.1 NeoForge | works, the world is the same |
| **zMaterial Rule Compiler**, **VMP**, **Krypton**, **ScalableLux** | 26.3 Fabric | works, the terrain is the same |
| **Moonrise** | 1.21.1 NeoForge and 26.3 Fabric | works; some plants and ores stand elsewhere, the terrain is the same |
| **Noisium Forked** | 2.7.0 on 1.21.1 NeoForge | works; now and then the edge of a beach differs |
| **Sodium**, **Sodium Extra**, **Iris**, **MoreCulling**, **Dynamic FPS**, **BadOptimizations**, **Particle Core**, **Ixeris**, **Chloride**, **Cull Leaves**, **GPUTape**, **ImmediatelyFast**, **EntityCulling**, **AsyncParticles**, **Better Block Entities**, **Flerovium**, **Gnetum**, **Better Biome Blend**, **LightLoad**, **LightSpeedRe**, **Sodium Leaf Culling** | 1.21.1 NeoForge client | works (Chloride and Sodium Extra exclude each other) |
| **Epic Structures** (Villages, Witch Huts, Dungeons, Igloo, Jungle Temples), **Towers of the Wild Modded**, **FEUR Extension** (Jungle, Desert, Fossil), **Additional Structures** | 1.21.1 NeoForge | works, their structures generate |
| **Castle in the Sky** | 1.21.1 NeoForge | works; the castle is always at Y 174, raise `castle_height` in a world with higher mountains |
| **YUNG's** (Dungeons, Mineshafts, Strongholds, Ocean Monuments, Desert and Jungle Temples, Witch Huts, Bridges, Extras), **When Dungeons Arise**, **Towns and Towers**, **Dungeons and Taverns**, **ChoiceTheorem's Overhauled Village**, **Structory** and its **Towers**, **Explorify**, **Moog's Voyager Structures**, **Trek**, **Philip's Ruins**, **Villages & Pillages**, **Waystones** | together on 1.21.1 NeoForge | works, their structures generate; those that need a beach are rarer than in a vanilla world: with the Beach Width of the Default preset (0.0.49) buried treasure and beached shipwrecks come about half as often, without it 10 to 20 times less often |
| **Cobblemon** | 1.8.4 on 1.21.1 NeoForge | works, Pokémon spawn in every biome as in a vanilla world |
| **L_Ender's Cataclysm**, **Mowzie's Mobs**, **Naturalist**, **Friends & Foes**, **Creeper Overhaul**, **Enderman Overhaul**, **Species**, **Critters and Companions**, **Hybrid Aquatic**, **Mutant Monsters**, **Wilder Nature**, **Illager Invasion**, **Aquamirae**, **Spawn**, **Legendary Monsters**, **Bosses of Mass Destruction**, **Deeper and Darker**, **The Graveyard**, **Ribbits**, **Guard Villagers** | together on 1.21.1 NeoForge | works, their mobs find places to spawn; the Naga of Mowzie's Mobs (stony shores from Y 68 up) found none in the test, lower its `height_min` |
| **Create**, **Mekanism**, **Applied Energistics 2**, **Refined Storage**, **Immersive Engineering**, **Industrial Foregoing**, **Mystical Agriculture**, **Oritech**, **ProjectE**, **Occultism**, **Ars Nouveau** (Additions, Creo, Elemental, Ocultas), **Iron's Spells 'n Spellbooks**, **Apotheosis**, **Gateways to Eternity**, **Artifacts**, **Ice and Fire**, **Rats**, **Aquaculture 2**, **Dungeon Crawl**, **Moog's Nether Structures**, **Let's Do** (Bakery, Beachparty, Bloomingnature, Brewery, Camping, Candlelight, Farm & Charm, Furniture, HerbalBrews, Meadow, Vinery, WilderNature), **Supplementaries**, **Goblin Traders**, **Immersive Aircraft**, **TacZ**, **Nature's Compass**, **Explorer's Compass** | 82 mods together on 1.21.1 NeoForge (0.0.50) | works: ores, plants, structures and mobs compared with a vanilla world of the same seed, nothing is missing. The Floating Islands preset has no sea, so nothing that needs one either (Aquamirae, sea fish) |
| **The Twilight Forest**, **The Undergarden**, **Ad Astra**, **Rats** (Ratlantis) | 1.21.1 NeoForge | their dimensions are the same as without ReTerraForged in new worlds since 0.0.50; before, the Undergarden, the planets of Ad Astra and Ratlantis took their climate and caves from the overworld's map, and some of the Undergarden's biomes never came up |
| **Large Ore Deposits** (with ForgeEndertech) | 9.1.7.1 on 1.21.1 and 26.4.1.0 on 26.4.1 (NeoForge) | works; on 1.21.1 measured: its deposits generate as often as in a vanilla world. The flowers that mark them grow only on grass, so there are none on beaches and in the sea |
| **Tectonic** | 3.0.28 on 1.21.1 NeoForge | not together: both make the terrain. In singleplayer the world gets ReTerraForged's. On a server Tectonic's datapack is loaded after the preset and replaces it; for ReTerraForged's land set `initial-enabled-packs=vanilla,mod_data,tectonic,file/reterraforged-preset.zip` (your preset's file name) in `server.properties` before the first start |
| **RoadWeaver**, **Featurify**, **Structure Compass** | 1.21.1 NeoForge | works; RoadWeaver takes about a minute when a world is made |
| **Biome Sizes** | 1.6 on 1.21.1 NeoForge | loads, but does not change ReTerraForged's overworld: set the biome size in the preset |
| **Biomes O' Plenty**, **Terralith** | together on 1.21.1 to 26.3 (NeoForge and Fabric) | works, their biomes generate |
| **William Wythers' Overhauled Overworld** | 2.6.7 on 1.21.1 (NeoForge and Fabric) | works, its biomes generate |
| **Dynamic Trees** | 1.7.2 on 1.21.1 and 26.1.2 (NeoForge and Fabric) | works, only its own trees grow |
| **Climatic Biomes** | not tested | it has world types of its own, so a world is either its or ReTerraForged's |

C2ME changes some blocks of a world by itself, without ReTerraForged too: kelp, seagrass, ores and now and then the water in
caves differ from a world of the same seed without C2ME. The terrain and the biomes stay the same.

- Works with **Distant Horizons**, **Iris** and **Sodium**. With Distant Horizons 3.5 or newer the land it draws from the
  seed, before the chunks exist, has the mod's forests, rock on slopes and volcanoes and the right heights (0.0.48).
- **Ecliptic Seasons**: rain, snow and their sound work since 0.0.25 (tested with 0.15.5 on 1.21.1 NeoForge).
- **TerraBlender** and biome mods using it are supported: biome regions follow the ReTerraForged map. Tested with
  **Biomes O' Plenty** and **Terralith** together on 1.21.1, 1.21.11, 26.1.2, 26.2 and 26.3 (NeoForge and Fabric), not yet on 26.4. On
  26.3 install TerraBlender yourself: Biomes O' Plenty needs it but its Modrinth page does not list it. With Terralith
  the vanilla forests grow Terralith's trees instead of the ReTerraForged ones: Terralith rewrites their feature lists.
- For cave biome mods there is a cave compatibility mode on the Caves page.
- **William Wythers' Overhauled Overworld** 2.6.7 (1.21.1 NeoForge and Fabric): its biomes and surfaces generate,
  no seams on cliffs since 0.0.17 and no chunk squares in the snow of its frozen seas since 0.0.40. Its forests grow its
  own trees instead of the ReTerraForged ones. On Fabric it needs Fabric Loader 0.18.5 and Fabric API 0.116.12 or newer.
- **Dynamic Trees** 1.7.2 (1.21.1 and 26.1.2, NeoForge and Fabric): the world generates and the self test passes; the
  forests grow only Dynamic Trees' trees, since it removes the vanilla tree features before ReTerraForged replaces them.

- **ModernFix** and **C2ME**: work together with the mod since 0.0.23 (tested on 26.1.2 Fabric with C2ME 0.4.0-alpha
  and ModernFix-mVUS 5.27.19). C2ME's **OpenCL module** (C2ME OpenCL Acceleration) only accelerates vanilla terrain:
  since 0.0.24 a ReTerraForged world falls back on its own, the overworld generates on the CPU (still multi-threaded
  by C2ME) and the Nether and the End keep the GPU. With 0.0.23 set `allowIncompatibilityFallback = true` under
  `[openclAccel]` in the existing `config/c2me.toml` (a file written from scratch without `version = 3` is reset by
  C2ME). On 1.21.1 (0.0.32) the self test passes with C2ME.
- **TerraBlender** is an optional dependency since 0.0.32: the mod loads without it, and worlds without it are not affected.
- **Other mods' mixins** (0.0.32): injections that would conflict with another mod at the same place are replaced with compatible ones (wrap instead of redirect, no capture of local variables).
- **Spawn point** (0.0.32): the search is replaced only in worlds with a ReTerraForged preset; other worlds keep vanilla's.
- **Darker Depths and Deeper Darker** (0.0.32): with either installed, TerraBlender's diagnostic counters ran on every biome pick and wrote lines to the log. They run only with `-Drtf.tbdiag=true` now. In worlds without a preset (vanilla generation with TerraBlender) the mod no longer
  replaces their underground regions: TerraBlender's own choice stays, as without the mod. Before, the mod replaced them there
  too. Worlds with a preset are unchanged.

## Testing

Every release is checked on every Minecraft version it is published for (currently five) and both loaders before it is published. The tests are part
of the mod (`rtf` commands, enabled only in test runs) and of the repository (`tools/*.sh`), so anyone can repeat them.

The CI (`.github/workflows/build.yml`) runs on every push that changes more than the docs, and on every pull request. A world
made by the last release for the same Minecraft version opens with this build, and the last release's preset gives the same
world with this build as with the release jar on the same runner. A preset exported on one loader runs on the other. The self
test runs on the Fabric Loader and Fabric API the mod is built against, as well as on the newest ones. NeoForge and Fabric
must make the same world. `tools/extramods.sh` installs the other mods of the test runs (`MODS=`); Biomes O' Plenty comes
with TerraBlender and GlitchCore on every version.

<details>
<summary><b>1. Server self test</b>: <code>tools/servertest.sh</code>, 50 checks</summary>

A real dedicated NeoForge or Fabric server is installed, the preset datapack is exported, a new world is created with
the "Default" preset and `rtf selftest` runs in it. Output of 1.21.11 NeoForge (the list below is not complete: it shows 18 of the 42 checks):

```
[RTF selftest] ok   overworld uses the ReTerraForged generator
[RTF selftest] ok   the forest grows ReTerraForged trees, not vanilla ones [reterraforged:forest_trees]
[RTF selftest] ok   trees stand in the forest at -1920, 384 (150 trunk columns)
[RTF selftest] ok   the structure page sets the villages' spacing, separation and salt
[RTF selftest] 289 height samples in 11988 ms, ground 10 .. 154, water at 194 of 289 points
[RTF selftest] 81 chunks fully generated in 2608 ms
[RTF selftest] ok   terrain has relief (ground 10 .. 154)
[RTF selftest] ok   terrain reaches above sea level
[RTF selftest] ok   there is water (194/289)
[RTF selftest] ok   terrain stays inside the world height
[RTF selftest] ok   overworld bedrock floor is whole (holes: 0)
[RTF selftest] ok   spawn is on dry land (2640, 93, 672: Sand)
[RTF selftest] ok   bee nests grow on the mod's trees
[RTF selftest] ok   saplings grown next to flowers get bee nests (7 of 199)
[RTF selftest] ok   a village is found
[RTF selftest] ok   the village stands on land above the sea
[RTF selftest] ok   nether bedrock floor is whole (holes: 0)
[RTF selftest] ok   nether bedrock roof is whole (holes: 0)
[RTF selftest] ok   nether is made of netherrack as usual (22/90)
[RTF selftest] ok   the end island is there
[RTF selftest] PASS all 18
```

The script also fails on any error of the mod in the server log.

</details>

<details>
<summary><b>2. Structure test</b>: <code>rtf structures</code></summary>

Every vanilla structure is searched for near the spawn, generated and measured: how many pieces float in the air or
are buried, and for villages, how many path blocks the streets have. A structure "not near" is fine (biomes decide
that); a floating or buried village is a failure.

```
[RTF structures] village_plains at 3323 52 -819: 110 pieces, 0 floating, 0 buried, 1420 path blocks, terrain badlands
[RTF structures] village_desert at 2177 53 549: 79 pieces, 0 floating, 0 buried, 1040 path blocks, terrain coast
[RTF structures] village_taiga at 4199 67 -1020: 92 pieces, 0 floating, 0 buried, 558 path blocks, terrain hills
[RTF structures] monument at 1632 39 816: 1 pieces, terrain deep_ocean
[RTF structures] stronghold at 1758 2 -1201: 168 pieces, terrain deep_ocean
[RTF structures] trial_chambers at 2222 -56 574: 254 pieces, terrain coast
[RTF structures] PASS: 15 of 26 structures found in 49 s
```

The client test then flies to the village and takes a picture (1.21.11 NeoForge):

![Desert village found by the structure test](docs/test-village.jpg)

</details>

<details>
<summary><b>3. Preset screen click test</b>: <code>tools/clienttest.sh &lt;loader&gt; gui</code></summary>

A real game client is started and driven by mouse events, as a player would: World tab → Customize → click
"Default" → a click on the continent scale slider → `>>` through every page (each scrolled down first) → `<<` back,
checking that every page is still scrolled where it was left → Done → the world is created, and the generator must
use the value set by the click. Then a second round with another value. 12 screenshots per run.

```
[RTF clienttest] click Button 'Customize' at 480 80 on CreateWorldScreen
[RTF clienttest] selected after the click: Default
[RTF clienttest] continent scale 3000 -> 2530 (slider click)
[RTF clienttest] pages with >>: [WorldSettingsPage, SurfaceSettingsPage, CaveSettingsPage, ClimateSettingsPage, ...]
[RTF clienttest] round 0: the world will use the preset with continent scale 2530
```

| After the slider click | The last page |
|---|---|
| ![](docs/test-gui-slider.jpg) | ![](docs/test-gui-last-page.jpg) |

</details>

<details>
<summary><b>4. Stress test</b>: <code>tools/stresstest.sh</code></summary>

`rtf stress` runs inside a real server. Every setting of the preset screen is tried at both ends of its slider, along with every built-in preset, everything at minimum, everything at maximum and random combinations. Each variant goes through the preset codec, the datapack registries of a new world, the preview and the world tiles with every filter, under a time limit. Results of 0.0.13 (1.21.1 NeoForge):

| Mode | Variants | OK | Failed | Hung | Time |
|---|---:|---:|---:|---:|---:|
| default: every slider end, the presets, 40 random combinations | 404 | 404 | 0 | 0 | 65 s |
| `abuse`: NaN, ±infinity, negative and huge numbers, as a broken preset file can hold them | 935 | 935 | 0 | 0 | 126 s |

```
stress: 404 variants in 65 s: 404 ok, 0 failed, 0 hung; slowest terrain().general.terrainSeedOffset = 0 (1338 ms)
stress: 935 variants in 126 s: 935 ok, 0 failed, 0 hung; slowest world().continent.continentSkipping = 0.0 (720 ms)
```

`effects` checks that every setting reaches the world: each value is compared with Default in the terrain cells and in the datapack. 153 of 167 settings change the world. The other 14 do nothing in the original 0.0.6 either, and the preset screen shows them as inactive: ore compatible stone only, plain stone erosion, mountain and volcano biome usage, five branch river sizes, the lake start distances, the island control points and the lava level.

</details>

<details>
<summary><b>5. Performance</b>: <code>tools/benchmark.sh</code>, spark and Java Flight Recorder</summary>

`tools/benchmark.sh` starts a real NeoForge server twice on the same seed: with the "Default" preset (ReTerraForged) and without it (vanilla generation, the baseline). In each world `rtf bench` first warms up, then generates a square of chunks far from the spawn to the full status, with one thread per core asking for chunks while the server keeps ticking. The server runs with [spark](https://spark.lucko.me) (`spark tps` during the generation, printed to the console, nothing uploaded) and a Java Flight Recorder recording.

![World generation speed](docs/benchmark.png)

On 1.21.1 ReTerraForged is about 9 % slower than vanilla. The mod computes a whole continent map, erosion and filters on top of vanilla's work. 0.0.13 closed a part of the gap: the erosion asked every cell's terrain for its erosion modifier through a chain of delegates, which took 4.5 % of all generation time in 0.0.12. On 26.3, with Mojang's new compiled density functions, it is as fast as vanilla.

| One run | Chunks | Time | Chunks/s | Per chunk | Heap in use |
|---|---:|---:|---:|---:|---:|
| 1.21.1 vanilla | 2304 | 27.1 s | 84.9 | 11.8 ms | 958 MB |
| 1.21.1 ReTerraForged 0.0.13 | 2304 | 30.0 s | 76.7 | 13.0 ms | 1193 MB |
| 26.3 vanilla | 4096 | 15.5 s | 264.0 | 3.8 ms | 1101 MB |
| 26.3 ReTerraForged 0.0.13 | 4096 | 15.2 s | 270.1 | 3.7 ms | 1165 MB |

**Generation speed, 0.0.32** (1.21.1 NeoForge, 1024 chunks on 16 cores, the builds alternated; ms per chunk): the Default preset 15.2 in 0.0.31 against 14.8 in 0.0.32 (−2.6 %, within the spread of the runs); the preset with Swamp Basins and Lowland Swamps 15.3 against 14.6 (−4.6 %); vanilla on the same machine 13.4. A 4-core server: no change (25.1 against 25.4 on average over 5 runs, spread 2 ms). The generation is a few percent faster, nothing a player would notice, and the world stays block for block the same.

**Tile cache, 0.0.30.** A tile used to be thrown out after its 64th chunk, and the neighbours made it again: 47 % of the tiles in `rtf bench 96` were
made twice. Now none are: at 2 GB 53.1 chunks/s against 44.6 (heap peak 1615 MB against 1664), at 3 GB 60.2 against 58.8 (1786 MB against 2575). `rtf bench 32` at
3 GB, four runs each in turns: 54.2 chunks/s against 50.6, within the noise of a run that short. Vanilla in the same conditions: 61.0 chunks/s, ReTerraForged 55.7
(TPS over the minute 17.76 and 17.74, tick median 5.3 and 5.7 ms, 95 % 49.4 and 58.9 ms).

Since 0.0.36 the terrain cache holds at most 128 areas with the default settings and never more than an eighth of the game's memory, dropping the areas used longest ago first (about 0.85 GB instead of 1.25 GB with default settings in our test).

Since 0.0.37 ReTerraForged's final density reads Minecraft's sloped cheese once per block instead of twice (on 26.3 Minecraft already does): pregeneration with Chunky is 2–5 % faster in our test (1.21.1), and the world is the same.

**spark during the generation** (`spark tps`, the same runs). 16 threads ask for chunks at once, far more than any player flying with elytra does, so TPS drops for the time of the test in vanilla as well and is back to 20 right after it:

| | TPS 5 s / 10 s / 1 min | Tick min / median / 95 % / max, ms | CPU (process) |
|---|---|---|---|
| 1.21.1 vanilla | 7.4 / 10.8 / 17.5 | 0.3 / 9.2 / 81.0 / 110.3 | 28 % |
| 1.21.1 ReTerraForged | 8.2 / 11.6 / 17.8 | 0.3 / 7.6 / 102.2 / 121.2 | 31 % |
| 26.3 vanilla | 10.2 / 13.5 / 18.5 | 0.1 / 3.5 / 20.3 / 45.7 | 49 % |
| 26.3 ReTerraForged | 9.7 / 13.0 / 18.4 | 0.1 / 3.9 / 21.5 / 42.8 | 50 % |

Raw output of spark (26.3, ReTerraForged):

```
> TPS from last 5s, 10s, 1m, 5m, 15m:
 9.65, 13.02, 18.36, 19.65, 19.88

> Tick durations (min/med/95%ile/max ms) from last 10s, 1m:
 0.1/3.9/21.5/42.8;  0.1/3.9/21.5/42.8

> CPU usage from last 10s, 1m, 15m:
 57%, 53%, 53%  (system)
 50%, 53%, 53%  (process)
```

**Where the time goes** (Java Flight Recorder, `jfr view hot-methods`, share of all samples). Vanilla's aquifers and noise still take most of the time. The hottest method of the mod is the erosion filter:

| Method | 1.21.1 | 26.3 |
|---|---:|---:|
| vanilla `Aquifer.computeSubstance` | 15.0 % | 4.4 % |
| vanilla `Beardifier.compute` (structures) | 6.1 % | 1.6 % |
| ReTerraForged `Erosion.applyDrop` | 5.0 % | 6.0 % |
| ReTerraForged `Perlin.compute` | 1.7 % | 2.9 % |
| ReTerraForged `ITerrain$Delegate.erosionModifier` | 4.5 % in 0.0.12, gone in 0.0.13 | – |

</details>

### 0.0.32, five versions

On 1.21.1, 1.21.11, 26.1.2, 26.2 and 26.3, NeoForge and Fabric, on real dedicated servers:

- **Self test:** 50 checks pass on each version and loader (49 with biome mods: one check needs a world without them).
- **Structures:** checked on each version and loader.
- **Two loaders:** the worlds of NeoForge and Fabric match in heights and biomes.
- **Fingerprint of the new world against the NeoForge reference:** on 1.21.1, 26.1.2, 26.2 and 26.3 all 4501 of 4501 lines match. On 1.21.11 the surface and the base match, and one whole chunk out of 96 differs (vegetation across the chunk border).
- **Fabric fingerprint:** before and after the new switches of this build, the surface and the base match on 1.21.11, 26.1.2, 26.2 and 26.3. The Fabric references were taken again.
- **Fingerprint against 0.0.31:** a preset from 0.0.31 on this build gives the same surface and heights. On 1.21.1 all 4501 lines match on both loaders, and on 1.21.11 and 26.2 all 4501 match. On 26.1.2 and 26.3, 1 and 4 whole chunks out of 96 differ: there the features cross the chunk border and depend on the order in which the neighbours are generated.
- **Biomes O' Plenty with TerraBlender** on NeoForge (26.2, 26.3): the self test (49 of 49) and the biome kinds of the mods pass. With Terralith added (every version, both loaders) the biome kinds pass; two checks of the self test fail because of Terralith, as with 0.0.31: its forest grows its own trees, and five of its biomes have no vanilla dungeons (on 26.3 also: cherry saplings have room for 5 of 12 trees there).
- **A tile that fails to generate:** the server stops by itself (Fabric, every version).
- **Client GUI test** in Russian on NeoForge: 35 screenshots on 1.21.1, 34 on 1.21.11, 26.2 and 26.3.
- **Unit tests:** 167 on 1.21.1, 1.21.11, 26.1.2 and 26.2; 159 on 26.3.

Only on 1.21.1:

- **Widget test:** every widget of the preset screen, 697 actions, all checks passed.
- **GUI test:** in Russian on Fabric and in English on NeoForge.
- **C2ME** on Fabric, every version: the self test passes (50 of 50); on NeoForge and with ModernFix: 1.21.1.
- **Biomes O' Plenty with Regions Unexplored** on NeoForge 1.21.1: 89 of 121 biome kinds, as in 0.0.31.
- **Stress test:** 483 preset variants, no failures.
- **A world made by 0.0.31** opened by this build gives the same ground as a new one (NeoForge, every version: 324 of 324 samples).

Not checked: Biomes O' Plenty with Regions Unexplored on Fabric 1.21.1. Lithostitched 1.8.1 does not load with Fabric Loader 0.18.3, and Regions Unexplored 0.6.3 needs Fabric Loader 0.17 or newer.


### Results of 0.0.13

| Minecraft | Self test, NeoForge | Self test, Fabric | Structure test | Click test, NeoForge | Click test, Fabric |
|---|:-:|:-:|:-:|:-:|:-:|
| 1.21.1 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |
| 1.21.3 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |
| 1.21.4 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |
| 1.21.5 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |
| 1.21.8 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |
| 1.21.10 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |
| 1.21.11 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |
| 26.1.2 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |
| 26.2 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |
| 26.3 | ✅ 18/18 | ✅ 18/18 | ✅ 15 of 26 found | ✅ 12 screenshots | ✅ 12 screenshots |

Zero errors of the mod in every server and client log. The tests found two things on the way to this table: on 26.3 the left mouse button is number 1 instead of 0, so the click test clicked nothing until it was fixed, and on 1.21.4 Fabric the click test failed once and passed on every rerun.

## Source

The `main` branch is Minecraft 1.21.1, the other versions are `mc/<version>` branches, one port commit each on top of
the previous one.

## Credits and license

TerraForged by dags; ReTerraForged by racoonman2; this fork by Vladeezyy.

License: **LGPL-3.0-only** ([LICENSE](LICENSE), with the GPL-3.0 text in [COPYING](licenses/COPYING)), Copyright (c) 2026 Vladeezyy. Forks and modified versions must stay open under the same license and credit the authors. The code taken from the upstream projects keeps its MIT license and copyright notices ([LICENSE-MIT](licenses/LICENSE-MIT)). Please download the mod only from the official release pages.

</details>

<details>
<summary><b>🇷🇺 Русский — нажмите, чтобы открыть</b></summary>

<sub>Шейдеры и большая дальность прорисовки — только для красоты, мод от них не зависит.</sub>

Генерация мира в духе TerraForged: материки и океаны, горные хребты, речные сети с притоками, озёра, болота, эрозия
склонов, пласты горных пород — и редактор пресетов с живой картой будущего мира. Это рабочий форк
[ReTerraForged](https://github.com/racoonman2/ReTerraForged) от racoonman2, поверх TerraForged от dags. Генерация —
как в оригинальном **ReTerraForged 0.0.6** для 1.20.1, только без его ошибок и на новых версиях игры.

## Скачать

| Minecraft | Релиз | NeoForge | Fabric Loader / API | Java |
|---|---|---|---|---|
| 26.4, 26.4.1 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-26.4.1) | 26.4.1.5-beta | 0.20.1 / 0.169 | 25 |
| 26.3 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-26.3) | 26.3.0.76 | 0.19.5 / 0.162 | 25 |
| 26.2 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-26.2) | 26.2.0.90 | 0.19.5 / 0.161 | 25 |
| 26.1.2 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-26.1.2) | 26.1.2.116 | 0.19.5 / 0.155 | 25 |
| 1.21.11 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-1.21.11) | 21.11.45 | 0.17.3 / 0.141 | 21 |
| 1.21.10 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.10) | 21.10.64 | 0.17.3 / 0.138 | 21 |
| 1.21.8 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.8) | 21.8.54 | 0.17.2 / 0.136 | 21 |
| 1.21.5 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.5) | 21.5.98 | 0.16.14 / 0.128 | 21 |
| 1.21.4 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.4) | 21.4.158 | 0.16.14 / 0.119 | 21 |
| 1.21.3 | [0.0.25](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.25-1.21.3) | 21.3.97 | 0.16.14 / 0.114 | 21 |
| 1.21.1 | [0.0.49](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.49-1.21.1) | 21.1.201 | 0.16.3 / 0.102 | 21 |

В каждом релизе — jar для NeoForge, jar для Fabric (нужен Fabric API) и датапак пресета для серверов.
Новые версии выходят для 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3 и 26.4; 1.21.3–1.21.10 остаются на 0.0.25.
Прошлые версии остаются на [странице релизов](https://github.com/Vladeezyy/reterraforged/releases), а их исходники —
в защищённых ветках `release/<версия>-<minecraft>` (например, `release/0.0.14-1.21.1`).

## Как пользоваться

**Одиночная игра.** При создании мира ReTerraForged включён сразу, с пресетом «По умолчанию». Чтобы выбрать другой
пресет или изменить настройки, нажмите **«Настройки ReTerraForged»** на вкладке «Игра», затем «Готово». С 0.0.50
игра больше не спрашивает об экспериментальных настройках для мира ReTerraForged (в 0.0.49 и старше нажмите «Продолжить»).
Жёлтая строка на вкладке «Игра» называет установленные моды с известными проблемами; создать мир она не мешает.

**Сервер.** Для нового мира положите датапак `reterraforged-preset-<версия Minecraft>.zip` (из релиза) в
`world/datapacks/` до первого запуска. Свой пресет можно выгрузить кнопкой «Экспорт в датапак» на экране пресетов. Датапак, выгруженный этой версией, работает на NeoForge и на Fabric. Выгруженный на NeoForge более старой версией работает и на Fabric; выгруженный на Fabric более старой версией не получает модификаторов биомов на NeoForge (см. «Известные ограничения»).

Мод влияет только на новые миры, созданные с его пресетом. Обычный мир он не меняет.

**Отчёты об ошибках.** Когда загружается верхний мир, в лог пишутся сведения о мире, и такие же есть в каждом отчёте о сбое: версии, версия генерации, размер тайла, отличия пресета от «По умолчанию» и моды, которые влияют на генерацию. Сид выделенного сервера записывается только при `logSeed=true` в `config/reterraforged/diagnostics.conf` (по умолчанию `false`; одиночная игра записывает его всегда). Оператор может выполнить `/reterraforged info` (уровень прав 2), чтобы получить те же сведения вместе с сидом. Команда `/reterraforged locate <место> [радиус]` (0.0.50) ищет ближайший `volcano`, `caldera_lake`, `lava_flow`, `basalt_columns`, `plateau`, `canyon`, `delta`, `fjord`, `atoll`, `oasis`, `land_arch`, `jungle_pillars`, `rock_spires`, `mushroom_rocks`, `tilted_strata`, `undercut_cliff`, `waterfall`, `hot_springs`, `large_lake`, `ice_spires`, `far_island`, `underground_river`, `great_cavern`, `lava_tunnel` или `sky_island` не дальше 10000 блоков или заданного радиуса (от 100 до 50000); поиск идёт в фоне и не останавливает сервер. В списке пресетов есть кнопка «Копировать сведения», которая копирует версию мода, сид и настройки выбранного пресета.
- **Измерения модов** (0.0.50, версия генерации 8, только новые миры): измерение мода со своей землёй, которое читает функции климата или пещер верхнего мира (The Undergarden, Ad Astra, Ратлантида из Rats), снова получает ванильные, а не функции пресета.

## Возможности

- **Рельеф TerraForged:** материки с береговыми линиями, отмелями и заливами, горные цепи, плато, холмы, долины,
  степи, бесплодные земли, вулканы.
- **Вода:** речные сети с главными реками и притоками, озёра на реках, болота, глубина и ширина русла настраиваются.
- **Ложные реки на четырёх других рельефах** (0.0.32, страница «Ложные водные биомы», по умолчанию выключено): суша ниже уровня моря получает речной биом, как уже было у степей и пустошей; теперь так же на плато, холмах, горах и равнинах. Раньше плато-каньон ниже уровня моря оставался с сухопутным биомом. Пресеты, сохранённые раньше, выключают эти переключатели, поэтому существующие миры сохраняют свои биомы. Горы островов и вулканы не меняются: их суша ниже моря — морское дно. На тестовом сиде с «По умолчанию» плато, холмы и равнины меняют около 1 % клеток. Горы «По умолчанию» опускаются ниже моря только у побережья, поэтому переключатель гор там ничего не меняет.
- **Поверхность:** симуляция эрозии каплями воды, камень и осыпи на крутых склонах, пласты горных пород, снег только
  там, где он лёг бы естественно.
- **Снеговая линия** (0.0.25, страница «Прочее», по умолчанию выключена): снег на земле и деревьях выше заданной
  высоты в любом биоме, так что у гор в тёплом климате появляются снежные вершины; стоячая вода выше неё замерзает.
  «Высота снеговой линии» и «Разброс снеговой линии» задают, где она проходит и насколько неровен её край. «Высота снеговой линии» идёт до 1024 (в 0.0.32 было 512), до верха самого высокого мира. С 0.0.26
  снег может быть глубже: «Глубина снега у линии» и «Глубина снега на вершинах» (от 1 до 8 слоёв, 8 — полный блок) и
  «Нарастание снега» (за сколько блоков над линией глубина меняется от одного значения к другому).
  **«Подъём линии в тепле»** (0.0.49, [#79](https://github.com/Vladeezyy/reterraforged/issues/79)): на сколько блоков выше лежит линия в тёплом климате, в жарком — в
  полтора раза больше. Холмы саванны остаются без снега, белые вершины там только у очень высоких гор; на границе
  климата линия поднимается постепенно. В сохранённых раньше пресетах 0: одна высота везде.
- **Долины рек и озёр** (0.0.27, страница «Реки», [#29](https://github.com/Vladeezyy/reterraforged/issues/29)):
  «Ширина долин», «Крутизна склонов долин» (земля круче заданного угла у реки или озера срезается до него), «Долина по
  излучинам» (без сухого дна долины там, где река уходит в сторону) и «Доля ущелий». По умолчанию долины прежние; при
  высоком или растянутом рельефе настройки убирают отвесные стены, которые река прорезала в горах.
- **Уровень глубинного сланца** (0.0.27, страница «Мир», [#32](https://github.com/Vladeezyy/reterraforged/issues/32)):
  высота, на которой камень сменяется глубинным сланцем; 0 — как в ванилле.
- **Тёплые океаны у тропических лесов** (0.0.28, страница «Климат», [#35](https://github.com/Vladeezyy/reterraforged/issues/35)): море
  в регионах тропических лесов — тёплый океан с коралловыми рифами; по умолчанию выключено (умеренно тёплый, как
  в 0.0.6).
- **Исправления генерации** (0.0.30, страница «Мир», [#28](https://github.com/Vladeezyy/reterraforged/issues/28), [#38](https://github.com/Vladeezyy/reterraforged/issues/38)): исправления, которые меняют
  рельеф. В новых пресетах включены, в сохранённых раньше выключены, поэтому существующие миры не меняются. Острова разные у разных сидов, их пляжи
  над водой, горизонтальный масштаб меняет только их рельеф, а не очертания. Дно болот не повторяется от чанка к чанку. «Болота в низинах»
  подбирают и те болота, которые моды биомов вроде Terralith держат в другом климате, и доходят до смешанных областей рельефа, которые раньше пропускали, а это большинство областей. Теперь «Болота в низинах» доходят и до сухих и холодных низин, где Terralith держит Orchid Swamp и Ice Marsh. У типа материков «Бесконечный» появляется суша. Измерение
  другого мода на шуме верхнего мира получает рельеф вместо ровного моря. В новых мирах оно также включает версию генерации 1: глубокие структуры под реками и озёрами, пласты камня по сиду мира и полный 64-битный сид, эрозию, которая читает биомы каждого чанка (песок больше не остаётся на крутых склонах у островов, [#38](https://github.com/Vladeezyy/reterraforged/issues/38)), и колонки дальше 16,7 млн блоков, которые больше не идут парами. Миры, созданные раньше, не меняются.
- **Болота в низинах и Самые высокие болота** (0.0.29, страница «Климат», [#28](https://github.com/Vladeezyy/reterraforged/issues/28)):
  на влажных ровных низинах могут появляться широкие болота (по умолчанию выключено), а болотный биом слишком высоко над морем
  выбирается заново (12 блоков в новых пресетах), поэтому болота Terralith не забираются на холмы.
- **Болотные низины** (0.0.30, страница «Климат», [#28](https://github.com/Vladeezyy/reterraforged/issues/28)): такая доля областей рельефа
  с влажным, не холодным климатом становится ровной сушей чуть выше моря, каждая одним большим болотом. С «Самыми высокими болотами» на 12 и с Biomes O'
  Plenty и Terralith 25 % дают болота на 5–7 % суши, из них широких 36–46 %, участками по 1–1,5 км². Настройка меняет рельеф, поэтому по умолчанию
  выключена, а в сохранённых раньше пресетах её нет. Генерация при 25 % медленнее на 4–5 %. Реки по-прежнему идут и через низины.
- **Леса** (0.0.39, страница «Климат»): какая доля климата умеренного леса покрыта лесом, а не равнинами. Пары биомов
  ReTerraForged 0.0.6 превращали три четверти регионов умеренного леса (и девять десятых регионов умеренного дождевого
  леса) в равнины: лесом было около 6 % суши против 36 % в ванили. В новых пресетах 80 %: лесов вдвое больше, чем
  равнин, как в ванили (из трёх лесов два — обычный лес, один — берёзовый). 25 % — мир 0.0.6; пресеты, сохранённые
  раньше, читаются как 25 %, поэтому их миры не меняются. Режим «Типы биомов» на карте пресета окрашивает лесной климат,
  ставший равнинами, в цвет травяных равнин.
- **Снежная тундра, Бесплодные земли и Биомы плато** (0.0.39, страница «Климат»): «Снежная тундра» (в новых пресетах
  30 %): регионы тундры холоднее этой доли температур тундры покрыты снегом, более тёплые — холодные без снега.
  «Бесплодные земли» (30 %): такая доля регионов пустыни получает бесплодные земли (обычные, лесистые и выветренные) на
  своей ровной и холмистой суше. «Биомы плато» (40 %): насколько далеко плато заходят в ванильные биомы плато (луга,
  вишнёвые рощи, плато саванны, лесистые бесплодные земли). Пресеты, сохранённые раньше, читаются как «Снежная тундра»
  100 %, «Бесплодные земли» 0 %, «Биомы плато» 0 %: их миры сохраняют свои биомы.
- **Баланс биомов** (0.0.39, версия генерации 3, только новые миры): климат ReTerraForged передавал таблице биомов
  ванили эрозию и странность, заданные для каждого типа рельефа, континентальность, которая на большей части суши уходит
  далеко вглубь материка, и температуру, сбитую к обоим концам шкалы, поэтому доли некоторых биомов сильно отличались от
  ванильных. В новых мирах исправлено: долины получают ту же странность, что и окружающая суша (в 0.0.6 треть суши
  оставалась на вариантных биомах), холодная степь холодная и сухая без снега, мангровые болота растут в сырых низинах
  саванн, холмы торридонского типа доходят до продуваемых биомов. Доля суши, до → после (ванили), «По умолчанию» на
  1.21.1, сид 20261013: болото 0,40 → 1,71 % (1,63), мангровое болото 0,15 → 0,94 % (1,36), заснеженные равнины 10,97 →
  5,72 % (3,37), ледяные шипы 2,21 → 0,70 % (0,24), бесплодные земли 0,63 → 1,30 % (1,32), луг 1,23 → 2,00 % (1,81),
  вишнёвая роща 0,28 → 0,38 % (0,45). В новых пресетах также «Болота в низинах» на 4 блока.
- **Рощи на равнинах** (0.0.40, страница «Климат»): эта доля регионов с климатом ванильных вишнёвых рощ (прохладный и
  сухой, умеренный и сухой) получает их и на ровной и холмистой земле, как в ванили, а не только на плато; рощи
  биомных модов с тем же климатом появляются вместе с ними. В новых пресетах 5 %: вишнёвые рощи на 0,80 % суши против
  0,38 % раньше (ваниль 0,45 %); пресеты, сохранённые раньше, читаются как «выкл.».
- **Широтный климат** (0.0.40, страница «Климат»): тёплые и холодные регионы идут по координате Z, как на глобусе, а
  не пятнами. «Экватор на Z 0»: теплее всего на Z 0, холоднее к северу и к югу. «Холодный север, тёплый юг»: умеренно
  на Z 0, холоднее к -Z, теплее к +Z. «Размер широты» (от 1000 до 50000 блоков, 10000) — расстояние от самой тёплой
  широты до самой холодной, дальше климат идёт обратно; «Сила широты» (75 %) — какая доля температуры региона идёт от
  широты, остальное от шума температуры. Ползунки температуры, «Снежная тундра», климат островов, тёплые океаны и
  похолодание с высотой работают как раньше. По умолчанию выключен, в новых пресетах тоже.
- **Размер рельефа** (0.0.40, страница «Рельеф», [#49](https://github.com/Vladeezyy/reterraforged/issues/49)): весь
  рельеф, кроме вулканов, во столько раз шире и выше пропорционально, а регионы рельефа и горные цепи остаются на своих
  местах («Общий горизонтальный масштаб» раздвигает и их). От 0,25 до 4, по умолчанию и в старых пресетах 1. При 2 и
  высоте мира 512 горы занимают ту же долю суши и поднимаются на 283 блока над морем вместо 142.
- **«Глубина мира» двигает уровень лавы** (0.0.40, страница «Мир», [#50](https://github.com/Vladeezyy/reterraforged/issues/50)):
  если уровень лавы ниже 0 или у дна, при изменении глубины мира он сдвигается на столько же, и пещеры доходят до дна
  более глубокого мира. Уровень лавы выше 0 не меняется.
- **Разнообразие деревьев** (0.0.40, страница «Прочее»): деревья мода отличаются друг от друга: ствол выше до 4 блоков,
  до 40 % внешних листьев кроны нет пучками; листья у брёвен остаются. По умолчанию выключено (каждое дерево как его
  шаблон, как в 0.0.6). Нужны «Свои элементы биомов»; работает и для деревьев из саженцев.
- **Грибные острова** (0.0.41, страница «Острова», [#53](https://github.com/Vladeezyy/reterraforged/issues/53)): эта
  доля архипелага — грибные поля: мицелий, огромные грибы и грибные коровы, вокруг открытое море. Раньше грибных полей в
  ReTerraForged не было совсем: ваниль ставит их там, где континентальность ниже любой, которую даёт мод, а грибные
  острова оригинала так и не были доделаны. На грибных островах есть холмы, но нет гор, вулканов и пляжей; обычные
  острова рядом с ними сходят на нет до открытого моря. От 0 до 10 %, по умолчанию и в сохранённых раньше пресетах
  выключено; нужны «Архипелаги». При 2 % примерно один остров из пятидесяти; при 10 % на тестовом сиде 29 из 227
  островов, их чанки на 65 % грибные поля с мицелием сверху.
- **Плотность пустынных растений** (0.0.41, страница «Прочее», [#54](https://github.com/Vladeezyy/reterraforged/issues/54)):
  у кактусов, сагуаро, деревьев Джошуа и сухих кустов, в том числе из биомных модов, свой ползунок (от 0 до 3, 1 по
  умолчанию и в сохранённых раньше пресетах). Раньше кактусы шли с «Плотностью растений», а сагуаро и деревья Джошуа из
  Regions Unexplored — с «Плотностью деревьев», поэтому больше деревьев засаживало и пустыни. С Regions Unexplored в его
  Saguaro Desert блоков кактусов на чанк: 15 при 1, 28,5 при 2, ни одного при 0; «Плотность деревьев» и «Плотность
  растений» на 2 оставляют их на 15. Нужны «Свои элементы биомов».
- **Страница «Реки»** (0.0.42, [#55](https://github.com/Vladeezyy/reterraforged/issues/55)): выше пределы: «Ширина берегов» до 200 (было 50), «Ширина русла» до 80 (было 20), «Глубина русла» до 20 (было 10), размеры болот до 2000 (было 500); долина не уже берегов. Относится к главным и ответвлённым рекам. По умолчанию реки как в 0.0.41.
- **Количество притоков** (0.0.42, страница «Реки»): сколько ответвлённых рек отходит от рек, от 0 до 3 от обычного количества (1 — как раньше, 0 — ни одной).
- **Разброс ширины рек** (0.0.42, страница «Реки»): от 0 до 100 %; при 100 % каждая система главной реки с ответвлениями от половины до двойной ширины заданной ползунками. 0 — как раньше.
- **Реки через континент** (0.0.42, страница «Реки»): от 0 до 3 пар противоположных главных рек соединяются в одну реку через весь континент, одинаково широкую от конца до конца; пара, которая подошла бы близко к другой реке, озеру или морю, остаётся раздельной. Не используется с типом континента «Экспериментальный».
- **Отдельные озёра** (0.0.42, раздел «Озёра»): доля озёр рядом с реками, а не на них.
- **Размер по типу рельефа** (0.0.42, [#52](https://github.com/Vladeezyy/reterraforged/issues/52), страница «Рельеф»): у каждого из девяти типов рельефа (степь, равнины, холмы, долы, плато, бэдлендс, торридоньян, горы, вулкан) свой ползунок «Размер», от 0,25 до 4, по умолчанию 1: рельеф становится шире и выше одновременно, форма сохраняется; умножается на общий «Размер рельефа». Большие размеры требуют большей «Высоты мира».
- **Вулканическая поверхность до самого верха** (0.0.47, версия генерации 6, [#76](https://github.com/Vladeezyy/reterraforged/issues/76), только новые миры): с Volcano Biome Usage голая скала всего конуса — базальт, а кратер от кромки до середины — чёрный камень и базальт с пятнами магмы. Раньше верх вулкана оставался обычным камнем, а магма была только в самой середине кратера.
- **Горные биомы на низкой земле** (0.0.46, версия генерации 5, [#74](https://github.com/Vladeezyy/reterraforged/issues/74), только новые миры): где берег или долина реки опускает гору, до 15 блоков над морем стоят обычные биомы климата, а биомы пиков начинаются примерно с 30 блоков.
- **Биомы по высоте** (0.0.42, [#52](https://github.com/Vladeezyy/reterraforged/issues/52), страница «Климат»): от 0 до 256 блоков, в новых пресетах 55, 0 — выключено. Суша на такой высоте над морем и выше получает горные биомы ванили по высоте: биомы плато и луга, затем заснеженные склоны и рощи с 1,3 раза выше (72 блока при 55), затем пики с 1,7 раза (94 блока при 55); температура и влажность выбирают, какие. Реки, озёра, болота и вулканы сохраняют свои. Высокие холмы и плато больше не показывают равнину сверху. В сохранённых раньше пресетах — 0.
- **Крутизна у линии камня** (0.0.42, [#52](https://github.com/Vladeezyy/reterraforged/issues/52), страница «Поверхность»): от 0 до 3, в новых пресетах 0,4, 0 — как раньше. Выше каменной линии эрозии в камень превращается только крутой склон; ровная высокая местность сохраняет траву, снег и деревья. В сохранённых раньше пресетах — 0.
- **Морские скалы** (0.0.43, [#51](https://github.com/Vladeezyy/reterraforged/issues/51), страница «Прочее»): от 0 до 3, 0 = выключено (по умолчанию). В море у крутых берегов стоят выветренные слоистые скалы, с 0.0.45 примерно той же высоты, что и обрыв рядом: клыки, короны из вершин, арки и немного тупых с травой наверху; из камня, тёмной породы, а у жарких берегов из песчаника. С 0.0.46 прямо у обрывов многие скалы плоские, дальше в море только острые, а во фьордах их нет ([#75](https://github.com/Vladeezyy/reterraforged/issues/75)). У низких берегов их мало, и они низкие. **Высота морских скал** (от 10 до 120, по умолчанию 45): наибольшая высота над морем.
- **Ледяные щиты** (0.0.43, [#51](https://github.com/Vladeezyy/reterraforged/issues/51), страница «Прочее»): от 0 до 100 %, 0 = выключено (по умолчанию). С 0.0.45 лёд лежит плотно у снежных берегов, а дальше от них (до 180–760 блоков) льдины реже и мельче; в холодных океанах дрейфуют скопления льдин. **Размер льдин** (от 12 до 200, по умолчанию 32): примерная ширина льдины.
- **Береговые обрывы** (0.0.45, [#51](https://github.com/Vladeezyy/reterraforged/issues/51), страница «Прочее»): от 0 до 100 %, 0 = выключено (по умолчанию): какая часть берегов континентов обрывается в глубокую воду стенами высотой от 13 до 46 блоков.
- **Поваленные деревья** (0.0.43, страница «Прочее»): от 0 до 3, 0 = выключено (по умолчанию). В лесах лежат деревья тех же пород, что растут рядом (и из других модов), такой же толщины, с пнём или вывернутыми корнями, обломанными сучьями, мхом и грибами.
- **Валуны** (0.0.43, страница «Прочее»): от 0 до 3, 0 = выключено (по умолчанию). Камни и осыпь лежат под крутыми склонами и изредка на открытых местах, из породы, что под землёй в этом месте. С другими модами, которые добавляют поваленные деревья или валуны, генерируются и те, и другие; если их слишком много, уменьшите ползунки.
- **Дюны** (0.0.43, [#65](https://github.com/Vladeezyy/reterraforged/issues/65), страница «Прочее»): от 0 до 100 %, 0 = выключено (по умолчанию): доля ровной земли пустынь с песчаными дюнами — длинными грядами поперёк ветра, пологими с одной стороны и крутыми с другой. **Высота дюн** (от 3 до 30, по умолчанию 9) — высота самых больших.
- **Сухие русла** (0.0.43, [#66](https://github.com/Vladeezyy/reterraforged/issues/66), страница «Прочее»): от 0 до 100 %, 0 = выключено (по умолчанию): доля рек в пустынях, от которых осталось сухое песчаное русло. Перед морем и за пределами пустыни вода в них есть. С 0.0.49 (версия генерации 7, новые миры) дюны и сухие русла лежат точно на своей пустыне, раньше они были сдвинуты на 16 блоков.
- **Галечные пляжи** и **Чёрные пляжи** (0.0.43, [#67](https://github.com/Vladeezyy/reterraforged/issues/67), страница «Прочее»): от 0 до 100 %, 0 = выключено (по умолчанию). Первое — доля холодных берегов и берегов с высокой сушей за ними, где вместо песка гравий и камни; второе — доля берегов рядом с вулканами с чёрным песком (сухой бетон над водой, чернит и базальт в воде).
- **Ширина пляжей** (0.0.49, страница «Прочее»): от 0 до 1, в Default 0,7, в сохранённых раньше пресетах 0. На низких берегах лежат широкие пляжи, при 0,7 около 34 блоков (раньше 10, в ванили 42), поэтому снова находится то, чему нужен пляж: клады, выброшенные корабли, пляжные деревни и маяки других модов. Обрывы, крутые берега и острова прежние.
- **Открытое море** (0.0.49, страница «Прочее»), в сохранённых раньше пресетах все три 0: **Мелкие моря** — доля открытого моря с широкими отмелями, **Океанские хребты** — доля горных хребтов глубокого моря, которые поднимаются со дна, **Атоллы** — сколько колец рифов с песчаными островками лежит в тёплых морях. В Default глубокая теперь примерно половина моря, раньше было три четверти.
- **Оазисы** (0.0.49, страница «Прочее»): от 0 до 1, в сохранённых раньше пресетах 0: пруды в пустынях, вокруг них трава, пальмы и тростник.
- **Вулканы и плато** (0.0.50, страница «Прочее»), четыре настройки от 0 до 1, в Default все 0,5, в остальных и в сохранённых раньше пресетах 0: **Озёра в кальдерах** — доля вулканов с широкой чашей и озером наверху, у части посередине остров из шлакового конуса; **Потоки лавы** — доля остальных вулканов с потоками застывшей породы на склонах, у части с живой лавой; **Базальтовые колонны** — сколько полей шестигранных колонн стоит на склонах вулканов и берегах рядом; **Ярусы плато** — доля вершин плато со второй ступенью, у подножия её стен сады из мха, азалий и цветов.
- **Скалы и обрывы** (0.0.50, страница «Прочее»), семь настроек от 0 до 1, в Default все 0,5, в остальных и в сохранённых раньше пресетах 0: **Каменные арки** и **Грибы-останцы** стоят в пустынях и бесплодных землях и продолжают полосы породы вокруг; **Столбы в джунглях** — группы крутых каменных столбов с деревьями наверху; **Каменные шпили** наклонены по ветру в саваннах, степях и тундрах; **Накренённые пласты** — поля острых гряд на открытых местах, с одной стороны пологий склон, с другой обрыв; **Подмытые обрывы** — доля морских обрывов с навесом и гротами у подножия; **Выветривание** — сколько тёмных и светлых потёков идёт вниз по скалам. **Каменные ступени** (переключатель, выключен во всех пресетах) кладут плиты на склоны из голого камня там, где земля поднимается меньше чем на блок. Арки, столбы, шпили и грибы не встают на деревни и рядом с оазисами.
- **Вода, тепло и лёд** (0.0.50, страница «Прочее»), шесть настроек от 0 до 1, в Default все 0,5, в остальных и в сохранённых раньше пресетах 0: **Водопады в каньонах** начинаются у края высокого берега, падают по стене и стекают в реку, в самых холодных краях они замёрзшие; вода в них стоит и ничего не стоит серверу. **Горячие источники** — поля озерец с цветными кольцами на земле вокруг вулканов, у некоторых дымит жерло. **Большие озёра** — глубокие озёра с заливами и островами в холодных краях, в стороне от рек. **Ледяные пики** — группы пиков из синего льда высотой до 46 блоков в заснеженных краях. **Ветер в дюнах** поворачивает дюны (настройка «Дюны» должна быть больше 0) длинными дугами вместо одного направления на весь мир. **Дальние острова** — редкие острова далеко в океане: столовая скала со скрытой долиной, разбитое кольцо вулкана вокруг бухты, скопление крутых башен.
- **Под землёй** (0.0.50, страница «Пещеры»), во всех пресетах 0: **Подземные реки** — извилистые туннели с рекой на уровне моря, которые выходят в речные долины и к берегу, так что внутрь можно заплыть на лодке. **Огромные пещеры** — залы шириной до 150 блоков глубоко под сушей, с колоннами и озером: каменные, заросшие мхом или с аметистом. **Лавовые туннели** идут у дна мира, в них река лавы между стенами из базальта и чернита. **Пещеры вдали от поверхности** (от 0 до 64 блоков) не подпускает пещеры и ущелья к земле, чтобы они не портили рельеф. **Пещеры по климату** складывает пещеры у поверхности из блоков климата над ними: песчаник под пустыней, лёд под снегами, мох под джунглями, утрамбованная грязь под саванной. Всё это создаётся вместе с чанком и потом ничего не стоит; вода и лава стоят.
- **В воздухе** (0.0.50), во всех пресетах выключено: **Парящие острова** (страница «Прочее», от 0 до 1) — группы островов высоко над открытым океаном, с лесами, а иногда и с прудом, вода из которого падает с края в море. Пресет **«Летающие острова»**, или **«Парящий мир»** на странице «Мир», — мир без моря и без земли внизу: суша кусками парит над пустотой, со своими горами, реками, лесами и деревнями. Только для нового мира.
- **Области рельефа** (0.0.50, страница «Рельеф»): от 0 до 1, во всех пресетах 0: насколько сильно похожий рельеф держится вместе — краями равнин, холмов, плато или гор шириной в несколько тысяч блоков.
- **Нет висящих блоков над землёй** (0.0.50, версия генерации 8, только новые миры): там, где пещера выходит на поверхность, от её тонкой крыши могли оставаться отдельные блоки в воздухе, заметнее всего в бесплодных землях. Теперь они убираются при создании чанка.
- **Дельты рек** (0.0.43, [#68](https://github.com/Vladeezyy/reterraforged/issues/68), страница «Реки»): **Шанс дельты** (от 0 до 100 %, 0 = выключено, по умолчанию) — доля главных рек, которые перед морем делятся на рукава на веере низкой земли с лужами и илистыми отмелями; где позволяет климат, там болота или мангры. **Размер дельты** (от 100 до 800 блоков, по умолчанию 400) — как далеко от моря река разделяется, **Рукава дельты** (от 2 до 7, по умолчанию 5) — на сколько рукавов. Если для дельты нет места, устье остаётся обычным.
- **Фьорды** (0.0.43, [#69](https://github.com/Vladeezyy/reterraforged/issues/69), страница «Прочее»): от 0 до 100 %, 0 = выключено (по умолчанию). Длинные, глубокие и узкие заливы уходят в сушу между крутыми горами на холодных берегах, у некоторых есть боковой рукав.
- **Путь рек** (0.0.45, [#73](https://github.com/Vladeezyy/reterraforged/issues/73), страница «Реки»), по умолчанию всё выключено: **Реки в обход гор**: доля рек, которые огибают горы и холмы; **Изгибы рек**: насколько широки изгибы у всех рек; **Каньоны в плато**: доля главных рек, которые прорезают ближайшие плато и бесплодные земли каньонами со ступенчатыми стенами.
- **Высота мира до 2032** (0.0.43, [#71](https://github.com/Vladeezyy/reterraforged/issues/71), страница «Мир») — предел самого Minecraft; раньше было 1024. Больше 1024 — экспериментально: чанки создаются дольше. Сама высота мира горы не поднимает: при размере рельефа 4 (страница «Рельеф») пики доходят примерно до 550 блоков над морем и помещаются в 1024, больше нужно для увеличенного вертикального масштаба гор.
- **Руды следуют за глубиной мира** (0.0.43, [#72](https://github.com/Vladeezyy/reterraforged/issues/72), страница «Мир»), по умолчанию выключено: в мире глубже Y -64 руды с жёстким диапазоном высот, который начинается около Y -64 (большинство руд из модов, ванильное золото), появляются и ниже, так же густо, как в своём диапазоне. Выше Y -64 ничего не меняется. Руды, которые и так идут за дном мира (алмазы), и руды, которые начинаются выше (медь), остаются как были.
- **Быстрее поиск высоты** (0.0.43): высота земли в месте без его генерации (ею пользуются структуры и `/locate`) считается примерно в 5 раз быстрее с тем же результатом; в высоком мире это занимало слишком много времени.
- **Исправлено: выключенные переключатели срабатывали со второго клика** (0.0.43) на страницах настроек пресета; у списков с несколькими вариантами первый клик попадал не на следующий вариант.
- **Настройки островов** (0.0.30, страница «Острова», [#38](https://github.com/Vladeezyy/reterraforged/issues/38)): «Октавы шума берегов» (от 1 до 8, по умолчанию 5), «Усиление шума берегов» (от 0 до 1, по умолчанию 0,5) и «Лакунарность шума берегов» (от 1 до 4, по умолчанию 2) делают берега островов неровными, а не всегда гладкими. «Смещение сида островов» (с кнопкой для случайного значения) переносит острова на другое расположение. «Расстояние от континентов» (от 0 до 1, по умолчанию 0) держит острова дальше от континентов: при 1 ближайший остров примерно в 190 блоках от континента, а медианный остров — в 860, против 30 и 610 при 0. «Горы континентов» (по умолчанию выключено) дают островам шум гор континентов; при максимальных ползунках гор островов самая высокая точка около 300 вместо 235.
- **Плотность растительности** (0.0.30, страница «Прочее», [#37](https://github.com/Vladeezyy/reterraforged/issues/37)): «Плотность травы» (от 0 до 3), «Плотность деревьев» (от 0 до 2) и «Плотность растений» (от 0 до 3; цветы, кусты, грибы и другие растения): 1 — обычное количество, 0 — ни одного. Нужны «Свои элементы биомов» (включены в «По умолчанию»). Они меняют и растительность биомов других модов, которых узнают по именам элементов (элемент с неизвестным именем остаётся как есть). При 1 ничего не стоят. В новых мирах они действуют только там, где пресет строит рельеф, а не в других измерениях, которые используют те же биомы.
- **Течение рек** (0.0.36, [#47](https://github.com/Vladeezyy/reterraforged/issues/47)): вода рек ReTerraForged течёт от истока к устью по изгибам русла, сносит вниз по течению предметы, лодки, мобов и игроков и рисуется текущей водой. Streams Reflowing 2.17.5 не умеет читать реки ReTerraForged, поэтому течение включается само, когда установлен Streams Reflowing. `config/reterraforged/rivers.conf`: `riverCurrent=auto` (по умолчанию), `on` (и без Streams Reflowing) или `off`. Генерация мира не меняется. С 0.0.38 течение берёт верх и над течением, которое Streams Reflowing даёт стоячей воде русел рядом с игроком и которое чаще шло вверх по реке ([#48](https://github.com/Vladeezyy/reterraforged/pull/48)).
- **Саженцы выращивают деревья мода** (0.0.31, [#41](https://github.com/Vladeezyy/reterraforged/issues/41), при включённых «Своих элементах биомов», в «По умолчанию» они включены): саженец дуба, берёзы, ели, джунглей, акации или тёмного дуба, в том числе с костной мукой, вырастает одним из деревьев-шаблонов мода вместо ванильного. Ель, джунгли и тёмный дуб растут 2 × 2 из четырёх саженцев. Рядом с цветами с шансом 5 % появляется улей, как в ванили. Ваниль по-прежнему выбирает дерево и возвращает саженцы, если дерево не помещается: деревья мода выше (джунгли 16–19 блоков, секвойя около 20), поэтому саженцу нужно больше места, чем в ванили. Саженцы других модов, вишня, мангровое дерево и азалия не меняются. При выключенных «Своих элементах биомов» саженцы растят ванильные деревья.
- **Пласты горных пород** ([#1](https://github.com/Vladeezyy/reterraforged/issues/1)): слои гранита, диорита, андезита
  и камня под землёй. Число слоёв и их относительная толщина настраиваются ползунками на странице «Прочее». Камни
  других модов добавляются через тег блоков `reterraforged:rock`; jasper, limestone и shale из Quark уже в нём.
  «Только камень для руд» (включено по умолчанию, как в TerraForged) оставляет в пластах только камни, в которых
  появляются руды (тег `reterraforged:ore_compatible`): с 1.18 руды не появляются в камнях Quark, поэтому чтобы они
  были в пластах, выключите его, руд в их слоях не будет.
  С 0.0.39 (версия генерации 2, только новые миры) пласты начинаются на 12 блоков под уровнем земли, покрытой почвой, а
  обрывы и голый камень сохраняют свои слои до самой поверхности: William Wythers' Overhauled Overworld пропускал дерево
  с гранитом, диоритом или андезитом на 3–6 блоков под ним, и около четверти его лесов оставались голыми (WWOO 2.6.7,
  лес: 7,0 дерева на 256 столбцов вместо 4,2, голых участков 16 × 16 не осталось вместо 27 %).
- **Деревья мода** из шаблонов — дубы, берёзы, ели, секвойи, ивы, акации, джунгли — с ульями, как у ванильных.
- **Редактор пресетов:** больше 160 настроек на одиннадцати страницах — мир, поверхность, пещеры, климат, рельеф, острова, реки,
  фильтры, структуры и прочее — с картой-превью, которая перерисовывается при каждом изменении. Пресеты сохраняются,
  копируются и выгружаются как датапак. Список пресетов в три колонки: сам список, карта выбранного пресета и его описание, и кнопки. Карта — 512 × 512 точек по 25 блоков (12 800 блоков по стороне) в цветах превью настроек в режиме «Типы биомов», то есть вдвое подробнее этого превью. Под ней вид с воздуха на землю в белой рамке (0.0.50): у пресетов с почти одинаковой картой видно, чем различаются их горы. Настройка, которая отличается от «По умолчанию», отмечается (как и её страница в меню), а правый клик сбрасывает её. Поле поиска находит настройки на всех страницах. «Готово» без изменений не выгружает датапак повторно.
- **Инструменты экрана пресета** (0.0.43):
  - **Отмена и повтор** ([#60](https://github.com/Vladeezyy/reterraforged/issues/60)): кнопки в углу и Ctrl+Z / Ctrl+Y возвращают до 200 изменений пресета и показывают изменённую настройку.
  - **Скопировать текстом / Вставить пресет** ([#61](https://github.com/Vladeezyy/reterraforged/issues/61)): пресет коротким текстом (от 250 до 1000 знаков), который можно отправить в чат.
  - **Режимы «Крутизна» и «Реки»** на превью ([#58](https://github.com/Vladeezyy/reterraforged/issues/58)): насколько крут склон и где эрозия оставит голый камень; сеть рек с долинами.
  - **Сохранить карту** ([#62](https://github.com/Vladeezyy/reterraforged/issues/62)): превью как PNG 1024 × 1024 в папке скриншотов.
  - **Случайный пресет** ([#59](https://github.com/Vladeezyy/reterraforged/issues/59)): один из встроенных пресетов, у которого наугад изменены континенты, климат, рельеф и реки, в пределах, пригодных для игры.
  - **Найти сид** ([#57](https://github.com/Vladeezyy/reterraforged/issues/57)): ищет сиды, где у точки появления большой континент, архипелаг, горы у моря, река в пустыне, одинокий остров или вулкан, и показывает до шести карт на выбор.
- **На «Бесконечном континенте» реки есть везде** (0.0.43, версия генерации 4, [#70](https://github.com/Vladeezyy/reterraforged/issues/70)): суша разделена на бассейны, реки каждого текут в озеро в его середине. Раньше все реки мира были короткими обрубками у точки 0, 0. Существующие миры не меняются.
- **`/reterraforged info` копирует полный отчёт** (0.0.43, [#63](https://github.com/Vladeezyy/reterraforged/issues/63)): нажмите «Скопировать в буфер» под строками в чате.
- **Режим «Биомы» на превью пресета** (0.0.39): карта показывает ванильный биом, который выбирает климат в каждом месте,
  а его название — под курсором, так что действие ползунков климата видно до создания мира.
- **Структуры:** для каждого набора структур можно задать расстояние, разнос и salt или отключить его. Деревни и
  другие наземные структуры не ставятся на горы, как в 0.0.6.
- **Меньше подводных крепостей** (0.0.49, [#80](https://github.com/Vladeezyy/reterraforged/issues/80), новые миры): в пресетах они стоят примерно так же далеко друг от друга, как в ванили на таком же море; раньше их было втрое больше.
- **Карты пресетов не мигают** (0.0.49): карта пресета остаётся на экране, пока не нарисована следующая.
- **Пресеты:** их 18, переработаны в 0.0.48. Впервые с модом? Берите «Лёгкий старт» или «Живописный» и не трогайте настройки.
  «По умолчанию» — уравновешенный пресет для любой сборки, теперь в нём понемногу есть и новые детали (обрывы, фьорды, дюны, изгибы
  рек, упавшие деревья и другое). Остальные — «По умолчанию» с другими настройками. По скорости «По умолчанию» такой же, как раньше, «Лёгкий» дешевле примерно на
  седьмую часть, «Реалистичный» и «Высокое фэнтези» дороже на 25–30 %, остальные — не больше чем на пятую часть. Уже созданные миры сохраняют свой пресет.
  - **Лёгкий старт:** для первого мира. Пологие холмы, широкие луга, все биомы ближе к месту появления.
  - **Живописный:** для первого мира с видами. Горы, обрывы, каньоны, фьорды, вулканы и острова рядом.
  - **Реалистичный:** большие континенты, настоящие горные хребты, холодный север и жаркий юг, снег и голая скала по высоте.
  - **Почти ванильный:** рельеф мягче и без собственных украшений мода, для сборок с другими модами генерации.
  - **Высокое фэнтези:** крутые плато, скалы в море, каньоны, много вулканов и вишнёвые рощи.
  - **Высокие пики:** самые высокие горы, примерно до 260 блоков над морем, с широкими долинами.
  - **Суровое нагорье:** плато, бесплодные земли, ступенчатые холмы, каньоны и вулканы. Ровной земли мало.
  - **Пологие равнины:** больше всего места для построек: ровные три пятых суши.
  - **Речные долины:** много извилистых рек в широких долинах, с озёрами и дельтами.
  - **Болота:** болота чуть выше моря, дельты, больше озёр.
  - **Буйная зелень:** влажный климат, густые и разные леса.
  - **Архипелаг:** много больших островов между расколотыми материками, появление на острове.
  - **Бесконечный континент:** одна суша без океанов.
  - **Ледяной север:** снежные равнины, тайга, фьорды и лёд на море.
  - **Пустынные каньоны:** дюны, сухие русла, бесплодные земли и каньоны.
  - **Бескрайние земли:** континенты, биомы и горы крупнее, для долгих путешествий.
  - **Лёгкий:** генерируется быстрее всех.
- **11 языков:** русский, украинский, английский, китайский, немецкий, французский, испанский,
  португальский (Бразилия), японский, корейский, польский.

![Экран пресетов на русском](docs/preset-screen-ru.jpg)

## Что исправлено в форке

**Генерация как в 0.0.6.** Порт на 1.21.1, с которого начинался этот форк, менял генерацию сверх нужного: «Default»,
климат гор (ледяные пики рядом с пустыней), реки, озёра, болота, структуры на горах, склоны пустынь, кусты, глубину
пещерных биомов. Каждый класс мода сверен с исходником 0.0.6, и всё это возвращено. Вариант порта удалён (0.0.17):
переключателя «Оригинальная генерация (0.0.6)» больше нет, все миры генерируются как в 0.0.6. Новые чанки миров,
созданных на версиях форка до 0.0.11, тоже идут по 0.0.6, поэтому на границе возможен шов.

**Ошибки, из-за которых мир не работал:**
- новый мир не создавался — генерация падала из-за ошибки в миксине;
- на NeoForge деревья и другие элементы пресета не появлялись: модификаторы биомов лежали в несуществующем реестре;
- на 26.x деревья мода не росли: с 26.1 трава вышла из тега `#dirt`, а с 26.3 шаблоны деревьев читались как воздух;
- сервер на Fabric зависал при генерации Незера и Энда, одиночная игра на Fabric — на новых чанках;
- `/locate`, карты картографа и дельфины надолго вешали сервер;
- утечка памяти: кэши генератора не освобождались до закрытия игры;
- крайние значения настроек давали NaN в рельефе.

**Моды на биомы (Biomes O' Plenty и другие через TerraBlender), 0.0.15:**
- треть видов биомов Biomes O' Plenty не генерировалась (woodland, orchard, grassland, pasture, tundra и другие);
  теперь 52 из 61, в ванильном мире 55;
- на Fabric 1.21.10 и 1.21.11 регионы модов на биомы не следовали карте ReTerraForged;
- на 26.3 в чанках оказывались не те биомы, что ждали `/locate`, структуры и спаун, и поверхность модов на биомы
  (песок, грязь, вулканическая порода) будто пропадала.

**Швы на склонах, 0.0.17** ([#2](https://github.com/Vladeezyy/reterraforged/issues/2)): с модами, которые
перекрашивают поверхность гор, например William Wythers' Overhauled Overworld, камень крутых склонов выходил
квадратами и полосами по чанкам.

**Снег на замёрзших морях с William Wythers' Overhauled Overworld, 0.0.40:** снег на замёрзших морях и снежных пляжах
лежал квадратами по чанкам. WWOO разрешает снегу лежать на льду и превращает его в блоки снега фичами, которые
заходят в соседние чанки, поэтому слой снега на блоках чанка появлялся или нет в зависимости от того, какой чанк
сгенерировался первым. Теперь каждый открытый блок снега на льду там, где идёт снег, получает свой слой. Замер на 1.21.1
NeoForge с WWOO 2.6.7: слои снега через границы чанков различались в 3,37 раза чаще, чем внутри чанка, теперь в 1,03 раза
(без WWOO 0,90). Миры без таких модов генерируются как раньше.

**Прочие исправления, 0.0.32**:
- **Болотные низины в климате другого региона** ([#42](https://github.com/Vladeezyy/reterraforged/issues/42), возможная причина): участок мира мог получить болотную низину и климат другого региона, например целые чанки болота посреди пустыни. Идентификаторы регионов повторяются, а кэш каждого потока генерации искал регион только по идентификатору. Зависело от порядка работы потоков и пропадало при пересоздании мира. Воспроизведением не подтверждено, поэтому причина не доказана.
- **Скорость генерации при том же мире:** кэш на каждый поток (16 столбцов болот и 64 ячейки рельефа вместо одной записи), округлённая высота столбца считается раз на столбец чанка, тайлы создаются вне общей блокировки, шаг фич не ждёт тайл, шаблоны деревьев читаются без общей блокировки на каждое дерево, а дерево проверяет структуры только своего чанка. Мир остаётся блок в блок тем же: отпечатки чанков пресета Default и пресета с «Болотными низинами» и «Болотами в низинах» дают те же 4501 строку, что и в 0.0.31. Замеры в разделе «Проверка»: на несколько процентов быстрее, заметного игроку ускорения нет.
- **Выход из мира** отменяет его незаконченные тайлы, поэтому они не задерживают первый тайл следующего мира.
- **Деревья из саженцев не заменяют блоки под корнями** (стекло, воду, цветы, саженцы, рельсы). Касалось шаблонов деревьев из датапаков, у которых на нижнем слое есть блоки в стороне от ствола; встроенные деревья мода не затронуты.
- **Шум в датапаках:** число октав и ступеней террасы ограничено (огромное или отрицательное значение вешало или роняло генерацию); селектор пластов меньше 0 больше не роняет игру; тип `simplex_ridge` можно записать.
- **Другие моды:** инъекции, которые конфликтовали бы с другим модом в том же месте, заменены на совместимые (wrap вместо redirect, без захвата локальных переменных), поля миксинов уникальны, а поиск точки спавна подменяется только в мирах с пресетом (в остальных ванильный). TerraBlender объявлен необязательной зависимостью. Диагностические счётчики TerraBlender, которые при установленных Darker Depths или Deeper Darker работали на каждом выборе биома и писали строки в лог, теперь включаются только с `-Drtf.tbdiag=true`.
- **«Снеговая линия по высоте мира»** действует только в измерении, которое строит пресет: раньше масштаб был один на всю игру, и снег и лёд сдвигались и в измерениях других модов.
- **Размер тайла хранится в мире** (`reterraforged/generation.json` в папке мира): раньше смена `tileSize` в `performance.conf` или другом конфиге на сервере давала швы эрозии между старыми и новыми чанками. Теперь конфиг действует на новые миры.
- **Экран пресета:** экспорт датапака идёт не в потоке рендера, поэтому «Создать мир», «Готово» и «Экспорт в датапак» больше не замораживают игру (на время экспорта показывается ванильный экран подготовки). Устаревший расчёт превью останавливается. Пять подсказок снова описывают свои настройки («Эрозия обычным камнем», две дистанции озёр, «Горные биомы» и «Вулканические биомы»): их тексты из 0.0.21 были потеряны во всех 11 языках.
- **Версия генерации 1, только для новых миров** (миры, созданные раньше, сохраняют каждый блок; пресет из библиотеки игрока получает её при создании нового мира; включается вместе с «Исправлениями генерации»): под реками и озёрами строятся глубокие структуры (крепости, древние города, испытательные камеры: раньше правило структур отказывало им на любой глубине, поэтому крепостей было меньше, а око Эндера пропускало их точку); пласты горных пород зависят от сида мира (раньше были одинаковыми во всех мирах); 64-битный сид даёт свой рельеф (раньше учитывались только младшие 32 бита; сиды, которые помещаются в 32 бита, включая все текстовые, дают тот же рельеф, что и раньше).
- **Настройки структур и датапак:** они больше не записывают целые наборы структур в датапак мира, поэтому мир, в котором менялись настройки структур, больше не перестаёт загружаться после удаления мода структур. Наборы из датапаков 0.0.12–0.0.31 пропускаются, а настройки применяются к наборам, которые есть в игре. На обоих загрузчиках: раньше Fabric искал файл пресета по пути NeoForge, поэтому мир на Fabric с набором удалённого мода не загружался.
- **Только 26.3: Нижний мир и Край больше не используют контекст генератора обычного мира** (то же было в 0.0.30 и 0.0.31, в мирах с «Исправлениями генерации»). Проверка читала тег датапака пресета, который виден из любого измерения, поэтому структурное правило Нижнего мира убирало старты там, где в обычном мире река, озеро или горы (на тесте 160 × 160 чанков: 493 окаменелости Нижнего мира вместо 526, одна крепость стала бастионом), а каждый чанк Нижнего мира и Края строил тайлы обычного мира (старты структур на 128 × 128 чанков: Нижний мир 5,5 с вместо 1,4 с, Край 13,9 с вместо 1,3 с). Теперь решает только собственный роутер шума измерения, как на 26.2. Рельеф Нижнего мира и Края не менялся (0 отличий по блокам), саженцы в них снова ванильные. Другие версии не страдали.
- **Датапак пресета на обоих загрузчиках:** экспорт записывает модификаторы биомов для NeoForge и для Fabric. Раньше датапак другого загрузчика давал мир без деревьев мода, эрозии, поверхности болот и снега. Fabric также читает папку NeoForge старого датапака (о другом направлении см. в «Известных ограничениях»).
- **Эрозия и берега островов** ([#38](https://github.com/Vladeezyy/reterraforged/issues/38), версия генерации 1, новые миры): эрозия читает биомы чанка, как правила поверхности, поэтому песок больше не остаётся на крутых склонах у островов.
- **Колонки дальше 16,7 млн блоков** (версия генерации 1, новые миры): они больше не идут парами одинаковых колонок.
- **Darker Depths и Deeper Darker** (изменение поведения): в мирах без пресета подземные регионы TerraBlender остаются его собственными (см. «Совместимость»).
- **Сборка:** версии Loom и плагина Architectury закреплены (не снапшоты); токен CI только читает.

**Прочие исправления, 0.0.31**:
- **Эрозия не трогает поверхностные блоки других модов** ([#40](https://github.com/Vladeezyy/reterraforged/issues/40)): тег размываемых блоков перечисляет земляные блоки ванили по именам, а не весь тег земли. Chalk Cliffs из Regions Unexplored держали 29,1 % мелового травяного блока (было 11,2 %, при 18,3 % породы пластов). Датапак может добавить блок мода в тег. Существующий мир сохраняет тег из датапака своего пресета, поэтому исправление действует в новых мирах.
- **Горизонтальный масштаб островов** ([#38](https://github.com/Vladeezyy/reterraforged/issues/38)) больше не работает наоборот. **Крутые берега** получают климат каменистого берега, поэтому песок пляжа не выходит на склоны гор ([#38](https://github.com/Vladeezyy/reterraforged/issues/38)), а Chalk Cliffs из Regions Unexplored генерируются ([#40](https://github.com/Vladeezyy/reterraforged/issues/40)).
- **Регионы TerraBlender у других модов биомов:** регион биома теперь хэш его id по весам регионов. Regions Unexplored с Biomes O' Plenty: 89 из 121 вида биомов (было 76); на 26.x один Biomes O' Plenty: 51 из 59 (было 50). Миры без TerraBlender не меняются.
- **Экспорт пресета на запущенном сервере** с Regions Unexplored или Biomes O' Plenty падал с ошибкой `reterraforged:strata/depth is not valid in current registry set`. Теперь работает.
- **Flower Forest** ([#37](https://github.com/Vladeezyy/reterraforged/issues/37)) имеет столько же цветов, сколько ваниль: 2,125 участка на чанк вместо 1,5. На 26.2 по трём сидам по 32 × 32 чанка вышло 60,3 цветка на 256 колонок, в ванили 60,0. «Плотность растений» их масштабирует.
- **Fabric: модификаторы биомов одного мира больше не переходят в следующий мир** той же игровой сессии. Модификаторы пресета добавлялись в общий список Fabric API, который живёт всю игру: после выхода из мира ReTerraForged следующий открытый ванильный мир получал деревья пресета, а другой мир ReTerraForged получал траву, эрозию и плотность растительности дважды. Теперь они применяются из копии списка.
- **Нет краша в других измерениях с деревьями пресета:** измерение мода или датапака с берёзовым лесом, рощей, ветреными холмами или старой тайгой, но без рельефа ReTerraForged, останавливало сервер с ошибкой «Feature placement» (UnsupportedOperationException). Теперь там деревья сохраняют свой обычный шанс.
- **Дерево из саженца не сносит соседние саженцы**, как у ванили (#41 в 0.0.31): дерево, выросшее из саженца, могло заменить соседние саженцы и цветы своим стволом или листвой, и ферма деревьев теряла саженцы. Теперь оно заменяет только то, что заменяют деревья ванили: на 1.21.1 цветы остаются; с 1.21.11 деревья ванили берут мелкие цветы, и деревья мода тоже. Генерация мира не меняется.
- **Экспорт пресета в папку, название которой заканчивается на «!»** (экземпляр «Pack!», пользователь Windows «Name!»): zip записывался по неверному пути, экспорт падал, а при такой временной папке новые миры создавались без пресета. Ошибка очистки после успешного экспорта (Windows, антивирус держит файл) больше не скрывает экспорт.
- **Карты рек:** карта рек удалялась через 5 минут после создания, даже пока использовалась, и создавалась заново под блокировкой, которую ждали все потоки генерации (при бесконечном континенте одна карта покрывает весь мир). Теперь она живёт, пока используется, и создаётся, не останавливая потоки, которым нужны другие карты.
- **Чужой генератор с рельефом мода** (случайное состояние, для которого ChunkMap не настроил контекст): чанки, сгенерированные во время сборки контекста, могли получить высоту 0 (плоское море). Потоки теперь ждут контекст.

**Плотность деревьев и травы, 0.0.30** ([#37](https://github.com/Vladeezyy/reterraforged/issues/37), при включённых «Своих элементах биомов»):
в лесах, тайге и джунглях было вдвое меньше деревьев, чем в ванили: дерево не вырастало в колонке с травой и под листвой. Теперь
их примерно столько же, сколько в ванили, стоят ровно и без больших пустот. В рощах теперь растут ели, в саваннах и бамбуковых
джунглях деревьев примерно как в ванили, а берёзовые леса больше не заросли высокой травой. Новые ползунки меняют
количество травы, деревьев и прочих растений во всех биомах Верхнего мира, в том числе из других модов (их узнают по именам
элементов): 1 — обычное количество, 0 — нет совсем. Деревьев на 256 колонок земли (16 × 16 блоков), 0.0.29 → 0.0.30,
в ванили в скобках: тайга 2,95 → 5,58 (6,24), лес 2,49 → 5,62 (5,84), джунгли 2,33 → 4,83 (5,14), роща 0,11 → 5,46 (5,55),
саванна 0,08 → 1,10 (0,94). Доля пустых квадратов 16 × 16 в лесах упала с 3–5 % до 0.

**Прочие исправления, 0.0.30**:
- **1.21.11 с Terralith:** рельеф выходил ступенями по 8 блоков. Мод создавал новый сэмплер плотности на каждом проходе по настройкам шума, поэтому кэшируемая функция плотности Terralith делилась на несколько кэшей, и каждый хранил по одному значению на ячейку. Исправлено на всех версиях; только 1.21.11 это показывал (новый lithostitched скрывает). Новые чанки уже созданного мира 1.21.11 с Terralith на границе не совпадут со старыми.
- **26.2 с TerraBlender:** пресет не собирался, поэтому мир создать было нельзя; TerraBlender 26.2.0.0.2 оборачивает правила поверхности в собственное правило, мод теперь читает правило внутри.
- **26.1.2, 26.2, 26.3:** после неудачного тайла рельефа сервер никогда не выключался. Теперь он останавливается сам примерно за минуту, как на 1.21.x.
- **Болота в низинах** ([#28](https://github.com/Vladeezyy/reterraforged/issues/28)): теперь доходят и до сухих и холодных низин. С Biomes O' Plenty и Terralith, «Болота в низинах» 12 и «Самые высокие болота» 12 (блоки), Orchid Swamp у Terralith выросло с 0,03 до 0,69 % суши, Ice Marsh — с 0,02 до 0,72 %; болота Biomes O' Plenty остались прежними; все болота вместе 9,9 % суши вместо 7,1 %.

**Леса, 0.0.29** ([#37](https://github.com/Vladeezyy/reterraforged/issues/37), при включённых «Своих элементах биомов»): у края
климатического региона ошибка в формуле оставляла в лесах голые полосы; из лесов и тёмных лесов пропадала опавшая листва
(1.21.11 и новее). Ещё в 0.0.29, всё из 0.0.6: большие ели в пихтовых и секвойных лесах никогда
не ставились, пещеры карверов не слушались ползунка уровня лавы, континенты EXPERIMENTAL не запускались.

**Деревья и болота, 0.0.28** ([#34](https://github.com/Vladeezyy/reterraforged/issues/34)): деревья
болот, равнин, саванн, лугов, ветреных холмов и заснеженных равнин стояли в углу своего чанка, сеткой через 16 блоков;
у рек оставались ванильные дубы у воды; хижины ведьм (и болотные постройки других модов) не генерировались: для
построек заболоченные земли считались рекой.

**Экран пресетов:**
- на 1.21.11+ ползунки ничего не меняли;
- выбранный пресет не подсвечивался, правки и повторно применённый пресет терялись;
- «назад» перескакивал через страницу;
- на 1.21.6+ экран ронял игру;
- «Экспорт в датапак» уже экспортированного пресета оставлял в архиве то, что новые настройки выключили, например
  эрозию ([#5](https://github.com/Vladeezyy/reterraforged/issues/5)).

Ещё заработали страница структур и ползунки, которые раньше ничего не делали (горизонтальный масштаб холмов, долин,
плато, бесплодных земель, масштабы вулканов). Настройки, которые генерация не использует (и в 0.0.6 тоже), показаны
неактивными. Пресеты из файлов приводятся к допустимым значениям, сломанный файл в папке пресетов больше не роняет игру.

## Известные ограничения

- **Далеко от центра** (за 16,7 млн блоков, 2^24) координаты рельефа теряют точность. В мирах, созданных без версии генерации 1, земля идёт парами одинаковых колонок (ступенями по 2 блока). В новых мирах пар нет, но точность float всё равно оставляет мелкую неровность. Сбоев и дыр нет. Старые миры сохраняют ступени: их изменение изменило бы рельеф. Координаты считаются во float, как в оригинальном ReTerraForged, а искажения шума грубеют уже около 8 млн блоков: держите границу мира не дальше 8 млн блоков (`/worldborder`).
- **Мир на Fabric с датапаком пресета, выгруженным на NeoForge** (архив пресета из релизов как раз такой): в нём не было деревьев мода, эрозии, поверхности болот и снега. В 0.0.32 его новые чанки их получают, поэтому на границе между чанками, созданными до и после обновления, может быть шов.
- **Датапак пресета, выгруженный на Fabric старой версией, на NeoForge:** в нём нет модификаторов биомов NeoForge, поэтому в мире нет деревьев, эрозии, поверхности болот и снега мода. NeoForge пишет предупреждение, а оператор, который заходит, получает сообщение в чат. Выгрузите пресет заново этой версией. Не исправлено: чтение этих модификаторов потребовало бы миксина в применение модификаторов NeoForge.
- **Сиды:** в мирах, созданных без версии генерации 1, рельеф использует младшие 32 бита сида, поэтому у сидов `x` и `x + 2^32` там почти
  одинаковый рельеф (99 % высот). Версия генерации 1 (новые миры с «Исправлениями генерации») использует весь 64-битный сид. Переход старых
  миров на старшие биты изменил бы рельеф всех миров с 64-битным сидом.
- **`tileSize` в `performance.conf`** меняет и часть блоков поверхности (различия есть в 7–11 % поверхностных чанков), потому что эрозия считается по
  тайлам. Мир хранит размер тайла, с которым создан (`reterraforged/generation.json`), а конфиг действует на новые миры. Держите одно значение
  на всех машинах модпака. Больше 5 обрезается до 5: для 8 требовалось около 9 ГБ.
- **«Болота в низинах» с модами биомов:** болота идут туда, где рельеф низкий, в основном в долины рек, потому что настройка не меняет форму суши. С
  Biomes O' Plenty и Terralith при 12 / 12 они занимают около 10 % суши, и широких среди них только около 3 %. Широкие болота даёт настройка «Болотные низины» (см.
  [#28](https://github.com/Vladeezyy/reterraforged/issues/28)).
- **26.3, миры, созданные 0.0.30 или 0.0.31 (включены «Исправления генерации»):** новые чанки Нижнего мира получают ванильный выбор структур. Крепость, чей старт придётся на новый чанк у самой границы исследованного, может оказаться обрезанной (редко).
- **Миры, созданные на 26.3, на 26.4 не открываются** (0.0.37): датапак пресета в них использует `minecraft:interpolated`, которого в Minecraft 26.4 больше нет, и игра не загружает мир (`Unknown registry key ... minecraft:interpolated`). Играйте в такой мир на 26.3 или создайте новый мир на 26.4.
- **Шахты под руслами рек у уровня моря** по-прежнему не строятся: точка старта выше порога глубины.
- **Поверхность у пляжей и на склонах** местами берёт биом без учёта эрозии тайла, как в оригинале. Не исправлено.

## Проблемы и исправления подробно

<details>
<summary><b>Болотные низины: климат другого региона</b> (0.0.32, возможная причина <a href="https://github.com/Vladeezyy/reterraforged/issues/42">#42</a>)</summary>

**Проблема.** Участок мира мог получить болотную низину и климат другого региона: например, целые чанки болота посреди пустыни. Зависело от порядка работы потоков и пропадало при пересоздании мира.

**Причина.** Идентификаторы регионов повторяются от региона к региону, а кэш каждого потока генерации искал регион только по идентификатору.

**Исправление.** Исправлено в 0.0.32. Воспроизведением причина не подтверждена, поэтому это возможная причина #42, а не доказанная.

</details>

<details>
<summary><b>Крепости под реками и озёрами</b> (0.0.32, версия генерации 1)</summary>

**Проблема.** Под реками и озёрами не строились крепости, древние города и испытательные камеры на любой глубине. Крепостей было меньше, а око Эндера пропускало их точку.

**Причина.** Правило структур отказывало глубоким структурам на любой глубине.

**Исправление.** Версия генерации 1 строит их под реками и озёрами. Действует только в новых мирах: мир, созданный раньше, сохраняет каждый блок. Её пласты горных пород тоже зависят от сида (см. ниже).

</details>

<details>
<summary><b>Пласты пород и 64-битные сиды</b> (0.0.32, версия генерации 1)</summary>

**Проблема.** Пласты горных пород были одинаковыми во всех мирах. Рельеф 64-битного сида использовал только младшие 32 бита, поэтому у сидов `x` и `x + 2^32` рельеф был почти одинаковым.

**Причина.** Пласты не зависели от сида, а рельеф читал только младшие 32 бита сида.

**Исправление.** В версии генерации 1 (новые миры) пласты следуют за сидом, а 64-битный сид даёт свой рельеф. Сиды, которые помещаются в 32 бита, включая все текстовые, дают тот же рельеф, что и раньше.

</details>

<details>
<summary><b>tileSize: швы после смены конфига</b> (0.0.32)</summary>

**Проблема.** Смена `tileSize` в `performance.conf` (или другого конфига на сервере) давала швы эрозии между чанками, созданными до и после смены.

**Причина.** Мир не хранил размер тайла, с которым был создан.

**Исправление.** Размер тайла хранится в `reterraforged/generation.json` в папке мира. Конфиг действует на новые миры.

</details>

<details>
<summary><b>Шум в датапаке: огромные значения вешали генерацию</b> (0.0.32)</summary>

**Проблема.** Датапак с огромным или отрицательным числом октав или ступеней террасы вешал или ронял генерацию. Селектор пластов меньше 0 ронял игру.

**Причина.** Значения не ограничивались.

**Исправление.** Число октав и ступеней террасы ограничено. Селектор пластов меньше 0 больше не роняет игру, а тип `simplex_ridge` можно записать.

</details>

<details>
<summary><b>Деревья из саженцев заменяли блоки под корнями</b> (0.0.32)</summary>

**Проблема.** Дерево, выросшее из саженца, заменяло блоки под корнями (стекло, воду, цветы, саженцы, рельсы). Так бывало с шаблонами деревьев из датапаков, у которых на нижнем слое есть блоки в стороне от ствола.

**Причина.** На нижнем слое таких шаблонов есть блоки рядом со стволом, и дерево их заменяло.

**Исправление.** Дерево больше не заменяет блоки под корнями. Встроенные деревья мода не затрагивались.

</details>

<details>
<summary><b>Миксины других модов</b> (0.0.32)</summary>

**Проблема.** Некоторые инъекции конфликтовали бы с инъекциями другого мода в том же месте.

**Причина.** Redirect и захват локальных переменных.

**Исправление.** Вместо redirect используется wrap, локальные переменные не захватываются, поля миксинов уникальны.

</details>

<details>
<summary><b>«Снеговая линия по высоте мира» в других измерениях</b> (0.0.32)</summary>

**Проблема.** Снеговая линия сдвигалась и в измерениях других модов: там сдвигались снег и лёд.

**Причина.** Настройка имела один масштаб на всю игру.

**Исправление.** Масштаб действует только в измерении, которое строит пресет.

</details>

<details>
<summary><b>Экран пресета: игра замирала при создании мира и экспорте</b> (0.0.32)</summary>

**Проблема.** При открытии «Создать мир», «Готово» или «Экспорт в датапак» игра замирала.

**Причина.** Датапак экспортировался в потоке рендера.

**Исправление.** Экспорт идёт вне потока рендера, на время экспорта показывается ванильный экран подготовки. Устаревший расчёт превью останавливается.

</details>

<details>
<summary><b>Настройки структур: мир не загружался после удаления мода</b> (0.0.32)</summary>

**Проблема.** Мир с изменёнными настройками структур не загружался после удаления мода структур.

**Причина.** Настройки записывали в датапак мира целые наборы структур. Такой файл называет каждую структуру набора и набор её зоны исключения, поэтому отсутствующий мод ломал файл.

**Исправление.** В датапаке нет наборов структур. Записи пресета применяются к загруженным наборам, а набор, чей мод удалён, пропускается. Файлы датапаков 0.0.12–0.0.31 пропускаются. На обоих загрузчиках: раньше Fabric искал файл пресета по пути NeoForge, поэтому мир на Fabric с набором удалённого мода не загружался.

</details>

<details>
<summary><b>26.3: Нижний мир и Край использовали контекст обычного мира</b> (0.0.30 и 0.0.31 на 26.3, исправлено в 0.0.32)</summary>

**Проблема.** В мирах с «Исправлениями генерации» на 26.3 Нижний мир и Край строились с контекстом генератора ReTerraForged обычного мира. Структурное правило Нижнего мира убирало старты там, где в обычном мире река, озеро или горы (на тесте 160 × 160 чанков: 493 окаменелости Нижнего мира вместо 526, одна крепость стала бастионом). Каждый чанк Нижнего мира и Края строил тайлы обычного мира: старты структур на 128 × 128 чанков занимали 5,5 с в Нижнем мире вместо 1,4 с и 13,9 с в Крае вместо 1,3 с.

**Причина.** Проверка, нужен ли измерению контекст ReTerraForged, читала тег из датапака пресета. Его видит каждое измерение, поэтому ответ обычного мира действовал и в Нижнем мире, и в Крае.

**Исправление.** Измерение, кроме обычного мира, решает только по собственному роутеру шума, как на 26.2. Рельеф Нижнего мира и Края не изменился (0 отличий по блокам). Существующие миры 26.3: см. «Известные ограничения».

</details>

<details>
<summary><b>Датапак пресета с другого загрузчика без деревьев и эрозии</b> (0.0.32)</summary>

**Проблема.** Датапак пресета, выгруженный на одном загрузчике и использованный на другом, давал мир без деревьев мода, эрозии, поверхности болот и снега.

**Причина.** Экспорт записывал модификаторы биомов только в папку одного загрузчика (`neoforge/biome_modifier` или `forge/biome_modifier`), а каждый загрузчик читал лишь свою. Файл пресета из релизов — экспорт NeoForge.

**Исправление.** Экспорты записывают обе папки. Fabric также читает папку NeoForge старого датапака. Старый экспорт Fabric на NeoForge не исправлен: NeoForge пишет предупреждение, а оператор, который заходит, получает сообщение в чат. Выгрузите пресет заново.

</details>

<details>
<summary><b>Песок на крутых склонах островов</b> (0.0.32, версия генерации 1, <a href="https://github.com/Vladeezyy/reterraforged/issues/38">#38</a>)</summary>

**Проблема.** Песок оставался на крутых склонах у островов, а у берегов и на границах биомов поверхность брала биом, отличный от биома чанка.

**Причина.** Эрозия заново запрашивала источник биомов, с рельефом, посчитанным без тайла, поэтому получала другой биом, чем правила поверхности, которые читают биомы самого чанка.

**Исправление.** В версии генерации 1 эрозия читает биомы чанка, как правила поверхности. Старые миры сохраняют прежний поиск.

</details>

<details>
<summary><b>Пары одинаковых колонок за 16,7 млн блоков</b> (0.0.32, версия генерации 1)</summary>

**Проблема.** За 2^24 (16 777 216) блоков от центра земля шла парами одинаковых колонок до границы мира.

**Причина.** Рельеф считается с координатами float. Float не может хранить нечётную координату так далеко, поэтому её округляли до чётной, и колонка получала ячейку соседней колонки.

**Исправление.** В новых мирах (версия генерации 1) колонка, которую float не может хранить, берёт ячейку по значениям float с обеих сторон от неё. Миры, созданные раньше, сохраняют пары. Мелкая неровность из-за точности float остаётся за пределами около 8 млн блоков (см. «Известные ограничения»).

</details>

<details>
<summary><b>Различия между версиями</b> (0.0.32)</summary>

- **1.21.5 и новее:** дерево, выросшее из саженца, забирает мелкий цветок под корнями, как ванильные деревья: тег `#replaceable_by_trees` там включает `#small_flowers`.
- **26.3:** кэш высоты столбца не нужен и не перенесён: движок сам считает такие функции раз на столбец.

</details>

<details>
<summary><b>Швы по границам чанков на склонах</b> (0.0.17, <a href="https://github.com/Vladeezyy/reterraforged/issues/2">#2</a>)</summary>

**Проблема.** С William Wythers' Overhauled Overworld на вулканических Stony Peaks посреди блэкстоуна, туфа и
базальта оставались пятна диорита и камня, обрезанные по границам чанков; с другими модами, которые перекрашивают
склоны, то же самое. С увеличенным вертикальным или горизонтальным масштабом заметнее.

**Причина.** Эрозия (камень, гравий и осыпи на крутых склонах) шла первой фичей каждого чанка и переписывала до 32
блоков его колонок. Фичи соседних чанков заходят в чанк на несколько блоков, и фичи соседей, сгенерированных раньше,
там уже были: эрозия их затирала, а фичи соседей, сгенерированных позже, оставались. Уцелеет ли пятно, зависело от
порядка генерации чанков. В 0.0.6 та же ошибка.

**Как исправлено.** Эрозия идёт при постройке поверхности чанка, до любых фич его и соседей. Рельеф не меняется
(высоты те же везде); в мире без таких модов отличается около 0,1–0,2 % блоков поверхности, все у границ чанков, где
результат раньше зависел от порядка генерации. Старые миры сохраняют свои чанки; чанки, поверхность которых уже
построила старая версия, эродируются по-старому, поэтому шва на краю исследованной области нет. На 12 × 12 чанках
Stony Peaks с модом блок поверхности на границе чанков менялся в 1,41 раза чаще, чем внутри чанка, теперь в 0,82; с
вертикальным масштабом 1,5 и масштабом гор 2 (как в отчёте) было 1,93, стало 0,82.

</details>

<details>
<summary><b>Моды на биомы через TerraBlender</b> (0.0.15)</summary>

ReTerraForged выбирает ванильные биомы по своим типам биомов и отдаёт таблицам биомов только некоторые пары
температуры и влажности: на суше нет ни одной «тепло + средняя влажность». Ванильным биомам это подходит, а Biomes
O' Plenty ставит туда woodland, old growth woodland, grassland, orchard и другие: генерировалось 39 видов из 61 (в
ванильном мире с тем же сидом 55). Теперь для регионов других модов температура и влажность сдвигаются двумя
плавными шумами примерно на одну полосу; ванильный регион и миры без TerraBlender не меняются. Стало 52 из 61.

На Fabric 1.21.10 и 1.21.11 хук, который передаёт TerraBlender регионы ReTerraForged, не применялся (его цель
осталась в jar в мохжанговых именах), и TerraBlender выбирал регионы по своему шуму. На 26.3 игра заполняет биомы
чанка по объёмам климата, мимо этого хука, поэтому с Biomes O' Plenty чанки и `/locate` расходились в 130 местах из
289. Оба исправлены: совпадают 288 из 289.

Проверено с Biomes O' Plenty на 1.21.1, 1.21.11 и 26.3, NeoForge и Fabric: `MODS=biomes-o-plenty
tools/servertest.sh` сравнивает мир ReTerraForged с ванильным миром с тем же сидом и модами (виды биомов, их доля
суши, сколько их под водой, свои верхние блоки).

</details>

<details>
<summary><b>Ульи на деревьях мода</b> (0.0.12)</summary>

**Что было.** На деревьях ReTerraForged никогда не было ульев — ни в порте, ни в оригинальном 0.0.6. В равнинах,
цветочных лесах и на лугах, где у ванильных деревьев ульи есть, пчёл не было вообще.

**Почему.** Деревья мода — это шаблоны, а не ванильные деревья. Ванильный декоратор ульев ставит улей только под самыми
нижними листьями, а у шаблонов там вокруг ствола сплошные листья — места не находилось. Вдобавок декораторы для
отдельных биомов искались по имени реестра вместо имени биома.

**Как исправлено.** Свой декоратор ульев для шаблонов: улей ставится у ствола, лицом на юг, там, где есть место, с 2–3
пчёлами. Шансы как в ванилле: равнины 5 %, цветочные леса 2 %, леса и березняки 0,2 %, деревья на лугах — всегда.
Саженцы рядом с цветами (в том числе выращенные костной мукой) дают ульи как обычно. Самотест проверяет и то, и другое.

</details>

<details>
<summary><b>26.x: деревья мода не росли</b> (0.0.12)</summary>

**Что было.** На 26.1.2, 26.2 и 26.3 деревья ReTerraForged почти не появлялись, леса стояли пустыми. На 26.x
эрозия не трогала травяные склоны.

**Почему.** Две разные причины. С 26.1 Minecraft вынес траву, подзол и мицелий из тега `#dirt` в отдельный
`#grass_blocks` — мод проверял почву по `#dirt` и не ставил деревья на траву, а эрозия не считала траву размываемой.
С 26.3 Minecraft читает блоки из NBT по ключам `id` и `properties` вместо `Name` и `Properties`: каждый блок шаблонов
деревьев превращался в воздух, и вставка дерева ничего не ставила.

**Как исправлено.** Почва на 26.x проверяется по `#substrate_overworld` — он совпадает со старым `#dirt`. Палитра
шаблонов переводится в новый формат при чтении. Самотест теперь проверяет, что в лесу реально стоят стволы, а не только
что в биоме записаны деревья мода: прежняя проверка проходила, хотя деревьев не было.

</details>

<details>
<summary><b>Генерация отличалась от оригинального 0.0.6</b> (0.0.11–0.0.12)</summary>

**Что было.** Миры не были похожи на ReTerraForged: ледяные пики рядом с пустыней, тёплый океан вплотную к пустыне,
другие реки и озёра, деревни на горах.

**Почему.** Порт на 1.21.1, с которого начинался форк, менял генерацию сверх нужного для переноса:
- «Default» был заменён недоделанным вторым пресетом;
- горный регион брал один биом из климата центра региона;
- у равнин и холмов был другой weirdness (от него зависят варианты биомов);
- реки, озёра и болота затухали на высоте и в горах;
- структуры ставились на горы;
- склоны пустынь превращались в песчаник и терракоту;
- в некоторые биомы добавлялись кусты;
- пещерные биомы были выше;
- был другой генератор случайности поверхности.

Сверка каждого класса с исходником 0.0.6 нашла ещё два отличия: крутизна склонов не ограничивалась единицей (камень и
снег ложились иначе), а пропущенные материки в открытом океане получали чужую карту рек.

**Как исправлено.** Всё возвращено как в 0.0.6. С 0.0.17 вариант порта удалён совсем (переключатель «Оригинальная
генерация (0.0.6)» и его пресет): все миры генерируются как в 0.0.6.

</details>

<details>
<summary><b>NeoForge: деревья пресета не появлялись</b> (0.0.10)</summary>

**Что было.** На NeoForge в мире с пресетом росли ванильные деревья, а не деревья мода.

**Почему.** Модификаторы биомов (замена деревьев, трава в лесах, отключение ванильных источников) лежали в реестре
`forge:biome_modifier`. Такой реестр был в Forge, в NeoForge его нет, и модификаторы молча не применялись.

**Как исправлено.** На NeoForge модификаторы лежат в его собственном реестре `neoforge:biome_modifier`.

</details>

<details>
<summary><b>Экран пресетов: ползунки, подсветка, правки</b> (0.0.10)</summary>

**Что было.**
- На 1.21.11 и новее ни один ползунок ничего не менял.
- Выбранный пресет никак не подсвечивался.
- Повторно применённый пресет и правки встроенного пресета терялись.
- «<<» со страницы рек перескакивал через страницу, а со страницы мира уводил в начало списка.

**Почему.**
- В 1.21.11 метод ванильного ползунка `setValue` стал protected, и одноимённый метод мода его подменил — значения
  перестали доходить до настроек.
- Список пресетов не рисовал выделение и сбрасывал его при клике по любой кнопке.
- Экран создания мира не применял датапак с тем же именем второй раз.

**Как исправлено.**
- Ползунки работают на всех версиях.
- Выбранный пресет подсвечен жёлтым «»».
- Каждое применение пресета получает своё имя датапака, правки встроенных пресетов сохраняются.
- «Назад» ведёт ровно на страницу назад и возвращает к выбранному пресету.

</details>

<details>
<summary><b>Ползунки и страницы, которые ничего не делали</b> (0.0.11)</summary>

**Что было.** Страница структур (расстояние, разнос, salt, отключение) не действовала — ни в порте, ни в 0.0.6.
Горизонтальный масштаб холмов, долин, плато, бесплодных земель и торридона, базовый и вертикальный масштаб вулканов не
меняли ничего.

**Почему.** Настройки структур не попадали в датапак мира. У этих рельефов размеры шумов были зашиты в код.

**Как исправлено.** Изменённые наборы структур записываются в датапак пресета. Масштабы рельефов и вулканов работают, а
при значении 1 рельеф прежний. Настройки, которые генерация не использует (и в 0.0.6 тоже), показаны неактивными, с
подсказкой.

</details>

<details>
<summary><b>/locate, карты картографа и дельфины вешали сервер</b> (0.0.11)</summary>

**Что было.** Поиск хижины ведьмы командой `/locate` шёл больше 10 минут. Карты картографа и дельфины подвешивали сервер.

**Почему.** Для каждой проверяемой точки (а их тысячи) порт строил целый тайл рельефа с эрозией, хотя нужна была одна
высота.

**Как исправлено.** Высота точки читается напрямую из ячейки, как в 0.0.6. Поиск всех ванильных структур вокруг спавна
теперь занимает около 40 секунд.

</details>

<details>
<summary><b>Новый мир не создавался</b></summary>

**Что было.** Игра падала сразу при создании мира с пресетом.

**Почему.** В последнем коммите апстрима в миксин `MixinNoiseChunk` добавили не-`private` статический метод, а Mixin
такое запрещает.

**Как исправлено.** Метод вынесен в отдельный класс `C2MECompat`.

</details>

<details>
<summary><b>Fabric: зависания в Незере, Энде и на новых чанках</b></summary>

**Что было.** Сервер на Fabric зависал при генерации Незера и Энда. Одиночная игра на Fabric зависала на новых чанках с
ошибкой `Index -1 out of bounds`.

**Почему.** Фичи эрозии и снега мода попадали в биомы других измерений и бросали исключение — чанк так и не
догенерировался. Отдельно Fabric не пересчитывал у генератора список фич после того, как мод менял биомы.

**Как исправлено.** Вне генератора ReTerraForged эти фичи ничего не делают. Список фич пересчитывается после изменения
биомов.

</details>

<details>
<summary><b>Экран пресетов ронял игру на 1.21.6+</b></summary>

**Что было.** На 1.21.6 и новее экран пресетов падал с `Can only blur once per frame` и терял все надписи. В маленьком
окне кнопки обрезались.

**Почему.** Экран рисовал фон ещё раз поверх того, что уже нарисовал Minecraft, и размытие срабатывало дважды за кадр —
с 1.21.6 это запрещено. Правая колонка в узком окне сжималась так, что кнопки не помещались.

**Как исправлено.** Фон рисуется один раз, правая колонка не уже 150 пикселей.

</details>

<details>
<summary><b>/reload не перезагружал шаблоны деревьев</b></summary>

**Что было.** После `/reload` или смены датапаков шаблоны деревьев оставались старыми — везде, кроме NeoForge 1.21.1.

**Почему.** Перезагрузка держалась на внутреннем имени скомпилированной лямбды Minecraft, которое меняется от версии к
версии.

**Как исправлено.** Шаблоны перечитываются, когда меняется менеджер ресурсов сервера. Миксины, завязанные на полные
сигнатуры конструкторов, заменены устойчивыми.

</details>

<details>
<summary><b>Мод грузился на любой версии Minecraft</b></summary>

**Что было.** Jar для одной версии загружался на другой и падал там с непонятной ошибкой. В `neoforge.mods.toml` версия
мода была 0.0.6 вместо настоящей.

**Как исправлено.** В метаданных точные диапазоны версий Minecraft и загрузчика. Неподходящая версия сразу отклоняется
с понятным сообщением.

</details>

<details>
<summary><b>Сломанные файлы пресетов и крайние значения</b> (0.0.9–0.0.10)</summary>

**Что было.** Чужой или повреждённый файл в папке пресетов ронял игру при открытии экрана. Значения, которые не даёт
ни один ползунок (например, отредактированные вручную), ломали мир.

**Как исправлено.** Сломанный файл пропускается с сообщением в логе, остальные пресеты загружаются. Значения из файлов
приводятся к диапазонам ползунков, а встроенные пресеты при этом не меняются.

</details>

<details>
<summary><b>NaN в рельефе</b> (0.0.9)</summary>

**Что было.** При некоторых настройках рельеф ломался: дыры до бедрока или плоский мир на уровне моря.

**Почему.** В расчётах появлялось деление на ноль, а дальше по всем расчётам расползался NaN. Так было при нулевом
горизонтальном масштабе, совпадающих точках перехода «океан — суша», реках нулевой длины на крошечных материках и
минимальном глобальном масштабе у границы мира.

**Как исправлено.** Все эти места защищены, а последний рубеж заменяет нечисловую высоту уровнем моря. Стресс-тест
прогоняет каждую настройку на крайних значениях и сотни случайных комбинаций.

</details>

<details>
<summary><b>Утечка памяти</b> (0.0.9)</summary>

**Что было.** Память игры росла с каждым перестроением превью и каждым входом в мир. С тяжёлыми настройками игра
вылетала по нехватке памяти.

**Почему.** Кэши генератора (тайлы рельефа, карты рек) регистрировались в глобальном списке и в планировщике очистки и
не освобождались никогда — до закрытия игры.

**Как исправлено.** Планировщик держит кэши по слабой ссылке. Кэш, который больше никому не нужен (старое превью,
покинутый мир), собирается сборщиком мусора, и его очистка останавливается.

</details>

<details>
<summary><b>ModernFix: вылет при создании мира</b> (0.0.23)</summary>

**Проблема.** С ModernFix (или ModernFix-mVUS) игра вылетала сразу после «Создать мир»: «Exception initializing
level» ([#19](https://github.com/Vladeezyy/reterraforged/issues/19)).

**Почему.** Access widener мода делал `NoiseChunk.wrap` публичным. ModernFix подменяет этот метод и оставляет его
protected; Mixin не разрешает сужать доступ, и Minecraft вообще не мог загрузить `NoiseChunk`.

**Как исправлено.** Access widener больше не трогает этот метод: мод вызывает его только из своего миксина, которому
расширенный доступ не нужен. Проверено на 26.1.2 Fabric с C2ME и ModernFix-mVUS.

</details>

<details>
<summary><b>Модуль OpenCL у C2ME: вылет при создании мира</b> (0.0.24)</summary>

**Проблема.** С модулем OpenCL у C2ME (C2ME OpenCL Acceleration) игра останавливалась сразу после «Создать мир»:
«OpenCL codegen failed» ([#19](https://github.com/Vladeezyy/reterraforged/issues/19)).

**Почему.** Модуль переводит рельеф каждого мира на видеокарту и знает только ванильные функции плотности. На
функциях ReTerraForged он отказывается и, если в `config/c2me.toml` не включён `allowIncompatibilityFallback` (по
умолчанию выключен), останавливает сервер.

**Как исправлено.** Для мира с рельефом ReTerraForged мод заставляет модуль откатиться, как будто эта настройка
включена: обычный мир генерируется на процессоре (C2ME всё равно распараллеливает генерацию), Незер и Энд остаются на
видеокарте. Настраивать ничего не нужно. Проверено на серверах 1.21.1, 1.21.11, 26.1.2 и 26.2 (NeoForge и Fabric, где
модуль есть). Сборки модуля для 26.3 пока нет.

</details>

<details>
<summary><b>Ecliptic Seasons: нет дождя</b> (0.0.25)</summary>

**Проблема.** С Ecliptic Seasons в мирах ReTerraForged не было ни дождя, ни его звука, даже после `/weather rain`
([#22](https://github.com/Vladeezyy/reterraforged/issues/22)).

**Почему.** Пресеты ReTerraForged используют старый источник случайности (поверхность 0.0.6). С ним ваниль при
построении поверхности берёт биом столбца на y 0, а Ecliptic Seasons запоминает его как биом поверхности. Под
большей частью суши ReTerraForged на y 0 пещерный биом (капельниковые пещеры), и мод решал, что осадков нет.

**Как исправлено.** Другим модам здесь теперь отдаётся биом на поверхности; сама ваниль по-прежнему берёт биом на
y 0, так что рельеф не меняется. Чанки, созданные до обновления, сохраняют биом, который Ecliptic Seasons для них
запомнил. На 26.3 биом и так берётся на поверхности.

</details>

## Совместимость

Моды на производительность и биомы, проверенные с ReTerraForged ([#64](https://github.com/Vladeezyy/reterraforged/issues/64)). «Проверено» значит:
создан новый мир, и самотест мода (51 проверка) проходит в нём без ошибок в логе. Для модов, добавленных в 0.0.44: с ними без
вылета работает сервер (структуры, серверная производительность) или клиент (экран пресета, новый мир высотой 2032).

| Мод | Проверено | Результат |
| --- | --- | --- |
| **Lithium** | 0.15.4 на 1.21.1, 0.27.1 на 26.4 (NeoForge и Fabric) | работает |
| **Noisium** | 2.3.0 на 1.21.1 (NeoForge и Fabric), вместе с Lithium | работает |
| **C2ME** | 0.4.0-alpha на 1.21.1–26.3, 0.4.2-alpha.0.159 на 26.4 Fabric | работает, см. ниже |
| **ModernFix** | 5.29.1 на 1.21.1 NeoForge, ModernFix-mVUS на 26.1.2 и 26.3 Fabric | работает |
| **FastNoise**, **Structure Layout Optimizer**, **ServerCore**, **FerriteCore**, **Alternate Current**, **Quick Pack**, **Jasione**, **Ksyxis**, **Async**, **Immersive Optimization** | 1.21.1 NeoForge и 26.3 Fabric | работают, рельеф тот же |
| **Krypton FNP**, **Redirected**, **AI Improvements**, **Does It Tick?**, **Saturn** | 1.21.1 NeoForge | работают, мир тот же |
| **zMaterial Rule Compiler**, **VMP**, **Krypton**, **ScalableLux** | 26.3 Fabric | работают, рельеф тот же |
| **Moonrise** | 1.21.1 NeoForge и 26.3 Fabric | работает; часть растений и руд на других местах, рельеф тот же |
| **Noisium Forked** | 2.7.0 на 1.21.1 NeoForge | работает; изредка отличается край пляжа |
| **Sodium**, **Sodium Extra**, **Iris**, **MoreCulling**, **Dynamic FPS**, **BadOptimizations**, **Particle Core**, **Ixeris**, **Chloride**, **Cull Leaves**, **GPUTape**, **ImmediatelyFast**, **EntityCulling**, **AsyncParticles**, **Better Block Entities**, **Flerovium**, **Gnetum**, **Better Biome Blend**, **LightLoad**, **LightSpeedRe**, **Sodium Leaf Culling** | клиент 1.21.1 NeoForge | работают (Chloride и Sodium Extra исключают друг друга) |
| **Epic Structures** (Villages, Witch Huts, Dungeons, Igloo, Jungle Temples), **Towers of the Wild Modded**, **FEUR Extension** (Jungle, Desert, Fossil), **Additional Structures** | 1.21.1 NeoForge | работают, их структуры появляются |
| **Castle in the Sky** | 1.21.1 NeoForge | работает; замок всегда на высоте 174, в мире с горами выше поднимите `castle_height` |
| **YUNG's** (Dungeons, Mineshafts, Strongholds, Ocean Monuments, Desert and Jungle Temples, Witch Huts, Bridges, Extras), **When Dungeons Arise**, **Towns and Towers**, **Dungeons and Taverns**, **ChoiceTheorem's Overhauled Village**, **Structory** and its **Towers**, **Explorify**, **Moog's Voyager Structures**, **Trek**, **Philip's Ruins**, **Villages & Pillages**, **Waystones** | вместе на 1.21.1 NeoForge | работают, их структуры появляются; те, которым нужен пляж, встречаются реже, чем в ванильном мире: с шириной пляжей из пресета Default (0.0.49) клады и корабли на берегу попадаются примерно вдвое реже, без неё в 10–20 раз |
| **Cobblemon** | 1.8.4 на 1.21.1 NeoForge | работает, покемоны появляются во всех биомах, как в ванильном мире |
| **L_Ender's Cataclysm**, **Mowzie's Mobs**, **Naturalist**, **Friends & Foes**, **Creeper Overhaul**, **Enderman Overhaul**, **Species**, **Critters and Companions**, **Hybrid Aquatic**, **Mutant Monsters**, **Wilder Nature**, **Illager Invasion**, **Aquamirae**, **Spawn**, **Legendary Monsters**, **Bosses of Mass Destruction**, **Deeper and Darker**, **The Graveyard**, **Ribbits**, **Guard Villagers** | вместе на 1.21.1 NeoForge | работают, их мобам есть где появиться; нага из Mowzie's Mobs (каменистый берег от высоты 68) в проверке места не нашла, уменьшите её `height_min` |
| **Create**, **Mekanism**, **Applied Energistics 2**, **Refined Storage**, **Immersive Engineering**, **Industrial Foregoing**, **Mystical Agriculture**, **Oritech**, **ProjectE**, **Occultism**, **Ars Nouveau** (Additions, Creo, Elemental, Ocultas), **Iron's Spells 'n Spellbooks**, **Apotheosis**, **Gateways to Eternity**, **Artifacts**, **Ice and Fire**, **Rats**, **Aquaculture 2**, **Dungeon Crawl**, **Moog's Nether Structures**, **Let's Do** (Bakery, Beachparty, Bloomingnature, Brewery, Camping, Candlelight, Farm & Charm, Furniture, HerbalBrews, Meadow, Vinery, WilderNature), **Supplementaries**, **Goblin Traders**, **Immersive Aircraft**, **TacZ**, **Nature's Compass**, **Explorer's Compass** | 82 мода вместе на 1.21.1 NeoForge (0.0.50) | работают: руды, растения, структуры и мобы сверены с ванильным миром того же сида, ничего не пропало. В пресете Floating Islands нет моря, поэтому нет и того, чему оно нужно (Aquamirae, морская рыба) |
| **The Twilight Forest**, **The Undergarden**, **Ad Astra**, **Rats** (Ratlantis) | 1.21.1 NeoForge | их измерения такие же, как без ReTerraForged, в новых мирах с 0.0.50; раньше Undergarden, планеты Ad Astra и Ратлантида брали климат и пещеры с карты верхнего мира, и часть биомов Undergarden не встречалась |
| **Large Ore Deposits** (с ForgeEndertech) | 9.1.7.1 на 1.21.1 и 26.4.1.0 на 26.4.1 (NeoForge) | работает; на 1.21.1 измерено: залежи встречаются так же часто, как в ванильном мире. Цветы-указатели растут только на траве, поэтому на пляжах и в море их нет |
| **Tectonic** | 3.0.28 на 1.21.1 NeoForge | вместе не нужны: оба строят рельеф. В одиночной игре мир получает рельеф ReTerraForged. На сервере датапак Tectonic загружается после пресета и заменяет его; чтобы остался рельеф ReTerraForged, до первого запуска укажите в `server.properties` `initial-enabled-packs=vanilla,mod_data,tectonic,file/reterraforged-preset.zip` (имя файла вашего пресета) |
| **RoadWeaver**, **Featurify**, **Structure Compass** | 1.21.1 NeoForge | работают; RoadWeaver около минуты считает при создании мира |
| **Biome Sizes** | 1.6 на 1.21.1 NeoForge | запускается, но верхний мир ReTerraForged не меняет: размер биомов задаётся в пресете |
| **Biomes O' Plenty**, **Terralith** | вместе на 1.21.1–26.3 (NeoForge и Fabric) | работают, их биомы появляются |
| **William Wythers' Overhauled Overworld** | 2.6.7 на 1.21.1 (NeoForge и Fabric) | работает, его биомы появляются |
| **Dynamic Trees** | 1.7.2 на 1.21.1 и 26.1.2 (NeoForge и Fabric) | работает, растут только его деревья |
| **Climatic Biomes** | не проверялся | у него свои типы мира: мир либо его, либо ReTerraForged |

C2ME сам меняет часть блоков мира, и без ReTerraForged тоже: ламинария, морская трава, руды и изредка вода в пещерах
отличаются от мира с тем же сидом без C2ME. Рельеф и биомы остаются прежними.

- Работает вместе с **Distant Horizons**, **Iris** и **Sodium**. С Distant Horizons 3.5 и новее даль, которую он рисует по
  сиду ещё до появления чанков, показывает леса мода, скалы на склонах и вулканах и верные высоты (0.0.48).
- **Ecliptic Seasons**: дождь, снег и их звук работают с 0.0.25 (проверено с 0.15.5 на 1.21.1 NeoForge).
- **TerraBlender** и моды на биомы через него поддерживаются: регионы биомов берутся из карты ReTerraForged.
  Проверено с **Biomes O' Plenty** и **Terralith** вместе на 1.21.1, 1.21.11, 26.1.2, 26.2 и 26.3 (NeoForge и Fabric), на 26.4 пока нет.
  На 26.3 TerraBlender ставьте сами: Biomes O' Plenty он нужен, но на его странице Modrinth не указан. С Terralith
  в ванильных лесах растут деревья Terralith, а не ReTerraForged: Terralith переписывает их списки фич.
- Для модов на пещерные биомы есть режим совместимости пещер на странице «Пещеры».
- **William Wythers' Overhauled Overworld** 2.6.7 (1.21.1 NeoForge и Fabric): его биомы и поверхности генерируются,
  швов на склонах нет с 0.0.17, квадратов в снегу его замёрзших морей нет с 0.0.40. В лесах растут его деревья вместо
  деревьев ReTerraForged. На Fabric ему нужны Fabric Loader 0.18.5 и Fabric API 0.116.12 или новее.
- **Dynamic Trees** 1.7.2 (1.21.1 и 26.1.2, NeoForge и Fabric): мир генерируется, self test проходит; в лесах растут
  только деревья Dynamic Trees: он убирает ванильные фичи деревьев раньше, чем ReTerraForged их заменяет.

- **ModernFix** и **C2ME**: работают вместе с модом с 0.0.23 (проверено на 26.1.2 Fabric с C2ME 0.4.0-alpha и
  ModernFix-mVUS 5.27.19). **Модуль OpenCL** у C2ME (C2ME OpenCL Acceleration) ускоряет только ванильный рельеф: с
  0.0.24 мир ReTerraForged откатывается сам, обычный мир генерируется на процессоре (C2ME всё равно распараллеливает
  генерацию), а Незер и Энд остаются на видеокарте. С 0.0.23 поставьте `allowIncompatibilityFallback = true` в разделе
  `[openclAccel]` уже созданного `config/c2me.toml` (файл, написанный с нуля без `version = 3`, C2ME сбрасывает). На 1.21.1 (0.0.32) самотест с C2ME проходит.
- **TerraBlender** с 0.0.32 необязательная зависимость: мод запускается без неё, миры без неё не меняются.
- **Миксины других модов** (0.0.32): инъекции, которые конфликтовали бы с другим модом в том же месте, заменены на совместимые (wrap вместо redirect, без захвата локальных переменных).
- **Точка спавна** (0.0.32): поиск подменяется только в мирах с пресетом ReTerraForged; в остальных мирах ванильный.
- **Darker Depths и Deeper Darker** (0.0.32): при их установке диагностические счётчики TerraBlender работали на каждом выборе биома и писали строки в лог. Теперь только с `-Drtf.tbdiag=true`. В мирах без пресета (ванильная генерация с TerraBlender) мод больше не заменяет их подземные регионы: остаётся выбор самого TerraBlender, как без мода. Раньше мод заменял их и там. Миры с пресетом не меняются.

## Проверка

Каждый релиз перед публикацией проверяется на каждой версии Minecraft, для которой он выходит (сейчас пять), и на обоих загрузчиках. Тесты встроены в мод
(команды `rtf`, включаются только в тестовых запусках) и лежат в репозитории (`tools/*.sh`), так что их может
повторить кто угодно.

CI (`.github/workflows/build.yml`) запускается на каждый push, который меняет не только документацию, и на каждый pull request. Мир, созданный последним релизом для той же версии Minecraft, открывается этой сборкой, а пресет последнего релиза даёт с этой сборкой тот же мир, что и релизный jar на том же раннере. Датапак пресета, выгруженный на одном загрузчике, работает на другом. Самопроверка запускается на Fabric Loader и Fabric API, под которые собран мод, а также на самых новых. NeoForge и Fabric должны создавать один и тот же мир. `tools/extramods.sh` ставит остальные моды тестовых запусков (`MODS=`); Biomes O' Plenty идёт вместе с TerraBlender и GlitchCore на каждой версии.

<details>
<summary><b>1. Самопроверка на сервере</b>: <code>tools/servertest.sh</code>, 50 пунктов</summary>

Ставится настоящий выделенный сервер NeoForge или Fabric, экспортируется датапак пресета, создаётся новый мир с
пресетом «По умолчанию», и в нём запускается `rtf selftest`. Вывод на 1.21.11 NeoForge (список ниже неполный: он показывает 18 из 42 проверок):

```
[RTF selftest] ok   overworld uses the ReTerraForged generator
[RTF selftest] ok   the forest grows ReTerraForged trees, not vanilla ones [reterraforged:forest_trees]
[RTF selftest] ok   trees stand in the forest at -1920, 384 (150 trunk columns)
[RTF selftest] ok   the structure page sets the villages' spacing, separation and salt
[RTF selftest] 289 height samples in 11988 ms, ground 10 .. 154, water at 194 of 289 points
[RTF selftest] 81 chunks fully generated in 2608 ms
[RTF selftest] ok   terrain has relief (ground 10 .. 154)
[RTF selftest] ok   terrain reaches above sea level
[RTF selftest] ok   there is water (194/289)
[RTF selftest] ok   terrain stays inside the world height
[RTF selftest] ok   overworld bedrock floor is whole (holes: 0)
[RTF selftest] ok   spawn is on dry land (2640, 93, 672: Sand)
[RTF selftest] ok   bee nests grow on the mod's trees
[RTF selftest] ok   saplings grown next to flowers get bee nests (7 of 199)
[RTF selftest] ok   a village is found
[RTF selftest] ok   the village stands on land above the sea
[RTF selftest] ok   nether bedrock floor is whole (holes: 0)
[RTF selftest] ok   nether bedrock roof is whole (holes: 0)
[RTF selftest] ok   nether is made of netherrack as usual (22/90)
[RTF selftest] ok   the end island is there
[RTF selftest] PASS all 18
```

Ещё скрипт падает на любой ошибке мода в логе сервера.

</details>

<details>
<summary><b>2. Тест структур</b>: <code>rtf structures</code></summary>

Каждая ванильная структура ищется рядом со спавном, генерируется и измеряется: сколько частей висят в воздухе или
закопаны, а у деревень — сколько блоков тропинок на улицах. «Не рядом» — нормально (это решают биомы); висящая или
закопанная деревня — ошибка.

```
[RTF structures] village_plains at 3323 52 -819: 110 pieces, 0 floating, 0 buried, 1420 path blocks, terrain badlands
[RTF structures] village_desert at 2177 53 549: 79 pieces, 0 floating, 0 buried, 1040 path blocks, terrain coast
[RTF structures] village_taiga at 4199 67 -1020: 92 pieces, 0 floating, 0 buried, 558 path blocks, terrain hills
[RTF structures] monument at 1632 39 816: 1 pieces, terrain deep_ocean
[RTF structures] stronghold at 1758 2 -1201: 168 pieces, terrain deep_ocean
[RTF structures] trial_chambers at 2222 -56 574: 254 pieces, terrain coast
[RTF structures] PASS: 15 of 26 structures found in 49 s
```

Потом клиентский тест летит к деревне и делает снимок (1.21.11 NeoForge):

![Пустынная деревня, найденная тестом структур](docs/test-village.jpg)

</details>

<details>
<summary><b>3. Тест экрана пресетов кликами</b>: <code>tools/clienttest.sh &lt;загрузчик&gt; gui</code></summary>

Запускается настоящий клиент игры, и им управляют события мыши, как игрок: вкладка «Мир» → «Настроить» → клик по
«По умолчанию» → клик по ползунку масштаба континентов → `>>` по всем страницам (каждая сначала прокручена вниз) →
`<<` обратно с проверкой, что каждая страница прокручена туда же, где её оставили → «Готово» → создаётся мир, и
генератор должен использовать значение, выставленное кликом. Потом второй круг с другим значением. 12 скриншотов за
прогон.

```
[RTF clienttest] click Button 'Customize' at 480 80 on CreateWorldScreen
[RTF clienttest] selected after the click: Default
[RTF clienttest] continent scale 3000 -> 2530 (slider click)
[RTF clienttest] pages with >>: [WorldSettingsPage, SurfaceSettingsPage, CaveSettingsPage, ClimateSettingsPage, ...]
[RTF clienttest] round 0: the world will use the preset with continent scale 2530
```

| После клика по ползунку | Последняя страница |
|---|---|
| ![](docs/test-gui-slider.jpg) | ![](docs/test-gui-last-page.jpg) |

</details>

<details>
<summary><b>4. Стресс-тест</b>: <code>tools/stresstest.sh</code></summary>

`rtf stress` работает внутри настоящего сервера. Каждая настройка экрана пресетов проверяется на обоих концах ползунка, вместе с каждым встроенным пресетом, «всё на минимуме», «всё на максимуме» и случайными комбинациями. Каждый вариант проходит через кодек пресета, регистры датапака нового мира, превью и тайлы мира со всеми фильтрами, с ограничением по времени. Результаты 0.0.13 (1.21.1 NeoForge):

| Режим | Вариантов | Успешно | Ошибок | Зависаний | Время |
|---|---:|---:|---:|---:|---:|
| обычный: каждый конец ползунка, пресеты, 40 случайных комбинаций | 404 | 404 | 0 | 0 | 65 с |
| `abuse`: NaN, ±бесконечность, отрицательные и огромные числа, как в сломанном файле пресета | 935 | 935 | 0 | 0 | 126 с |

```
stress: 404 variants in 65 s: 404 ok, 0 failed, 0 hung; slowest terrain().general.terrainSeedOffset = 0 (1338 ms)
stress: 935 variants in 126 s: 935 ok, 0 failed, 0 hung; slowest world().continent.continentSkipping = 0.0 (720 ms)
```

`effects` проверяет, что каждая настройка доходит до мира: каждое значение сравнивается с Default в ячейках рельефа и в датапаке. 153 из 167 настроек меняют мир. Остальные 14 ничего не делают и в оригинальном 0.0.6, и экран пресетов показывает их неактивными: камень только для руд, эрозия простого камня, доля горных и вулканических биомов, пять размеров рек-притоков, расстояния начала озёр, контрольные точки островов и уровень лавы.

</details>

<details>
<summary><b>5. Производительность</b>: <code>tools/benchmark.sh</code>, spark и Java Flight Recorder</summary>

`tools/benchmark.sh` дважды запускает настоящий сервер NeoForge на одном сиде: с пресетом «По умолчанию» (ReTerraForged) и без него (ванильная генерация, точка отсчёта). В каждом мире `rtf bench` сначала прогревается, потом генерирует квадрат чанков далеко от спавна до полного статуса: по одному потоку на ядро запрашивают чанки, а сервер продолжает тикать. Сервер работает со [spark](https://spark.lucko.me) (`spark tps` во время генерации, вывод в консоль, ничего не загружается) и с записью Java Flight Recorder.

![Скорость генерации мира](docs/benchmark.png)

На 1.21.1 ReTerraForged примерно на 9 % медленнее ванили. Мод считает целую карту континентов, эрозию и фильтры поверх работы ванили. 0.0.13 сократил часть разрыва: эрозия спрашивала у рельефа каждой ячейки модификатор эрозии через цепочку делегатов, и в 0.0.12 на это уходило 4.5 % всего времени генерации. На 26.3, с новыми скомпилированными функциями плотности Mojang, мод работает так же быстро, как ваниль.

| Один прогон | Чанков | Время | Чанков/с | На чанк | Занято кучи |
|---|---:|---:|---:|---:|---:|
| 1.21.1 ваниль | 2304 | 27.1 с | 84.9 | 11.8 мс | 958 МБ |
| 1.21.1 ReTerraForged 0.0.13 | 2304 | 30.0 с | 76.7 | 13.0 мс | 1193 МБ |
| 26.3 ваниль | 4096 | 15.5 с | 264.0 | 3.8 мс | 1101 МБ |
| 26.3 ReTerraForged 0.0.13 | 4096 | 15.2 с | 270.1 | 3.7 мс | 1165 МБ |

**Скорость генерации, 0.0.32** (1.21.1 NeoForge, 1024 чанка на 16 ядрах, сборки чередовались; мс на чанк): Default — 15,2 в 0.0.31 против 14,8 в 0.0.32 (−2,6 %, разница в пределах разброса прогонов); пресет с «Болотными низинами» и «Болотами в низинах» — 15,3 против 14,6 (−4,6 %); ваниль на той же машине — 13,4. Сервер с 4 ядрами: без изменений (в среднем по 5 прогонам 25,1 против 25,4, разброс 2 мс). Генерация стала быстрее на несколько процентов, заметного игроку ускорения нет, мир тот же блок в блок.

**Кэш тайлов, 0.0.30.** Раньше тайл выбрасывался после 64-го чанка, и соседи считали его заново: в `rtf bench 96` 47 % тайлов считались дважды. Теперь таких нет: при
2 ГБ 53,1 чанка/с против 44,6 (пик кучи 1615 МБ против 1664), при 3 ГБ 60,2 против 58,8 (1786 МБ против 2575). `rtf bench 32` при 3 ГБ, по четыре прогона по очереди: 54,2
чанка/с против 50,6, в пределах шума такого короткого прогона. Ваниль в тех же условиях: 61,0 чанка/с, ReTerraForged 55,7 (TPS за минуту 17,76 и 17,74, медиана тика 5,3 и
5,7 мс, 95 % 49,4 и 58,9 мс).

С 0.0.36 кэш рельефа держит не больше 128 областей при настройках по умолчанию и никогда не больше восьмой части памяти игры, сначала выбрасывая области, которыми дольше всего не пользовались (около 0,85 ГБ вместо 1,25 ГБ при настройках по умолчанию в нашем тесте).

С 0.0.37 итоговая плотность ReTerraForged читает ванильный sloped cheese один раз на блок вместо двух (на 26.3 это уже делает сама игра): прегенерация Chunky в нашем тесте на 2–5 % быстрее (1.21.1), мир тот же.

**spark во время генерации** (`spark tps`, те же прогоны). 16 потоков запрашивают чанки одновременно, гораздо больше, чем игрок на элитрах, поэтому TPS на время теста проседает и у ванили и сразу после него возвращается к 20:

| | TPS 5 с / 10 с / 1 мин | Тик мин / медиана / 95 % / макс, мс | CPU (процесс) |
|---|---|---|---|
| 1.21.1 ваниль | 7.4 / 10.8 / 17.5 | 0.3 / 9.2 / 81.0 / 110.3 | 28 % |
| 1.21.1 ReTerraForged | 8.2 / 11.6 / 17.8 | 0.3 / 7.6 / 102.2 / 121.2 | 31 % |
| 26.3 ваниль | 10.2 / 13.5 / 18.5 | 0.1 / 3.5 / 20.3 / 45.7 | 49 % |
| 26.3 ReTerraForged | 9.7 / 13.0 / 18.4 | 0.1 / 3.9 / 21.5 / 42.8 | 50 % |

Сырой вывод spark (26.3, ReTerraForged):

```
> TPS from last 5s, 10s, 1m, 5m, 15m:
 9.65, 13.02, 18.36, 19.65, 19.88

> Tick durations (min/med/95%ile/max ms) from last 10s, 1m:
 0.1/3.9/21.5/42.8;  0.1/3.9/21.5/42.8

> CPU usage from last 10s, 1m, 15m:
 57%, 53%, 53%  (system)
 50%, 53%, 53%  (process)
```

**Куда уходит время** (Java Flight Recorder, `jfr view hot-methods`, доля всех сэмплов). Больше всего времени по-прежнему занимают ванильные водоносные слои и шум. Самый горячий метод мода — фильтр эрозии:

| Метод | 1.21.1 | 26.3 |
|---|---:|---:|
| ванильный `Aquifer.computeSubstance` | 15.0 % | 4.4 % |
| ванильный `Beardifier.compute` (структуры) | 6.1 % | 1.6 % |
| ReTerraForged `Erosion.applyDrop` | 5.0 % | 6.0 % |
| ReTerraForged `Perlin.compute` | 1.7 % | 2.9 % |
| ReTerraForged `ITerrain$Delegate.erosionModifier` | 4.5 % в 0.0.12, убран в 0.0.13 | – |

</details>

### 0.0.32, пять версий

На 1.21.1, 1.21.11, 26.1.2, 26.2 и 26.3, NeoForge и Fabric, на настоящих выделенных серверах:

- **Самотест:** 50 проверок проходят на каждой версии и загрузчике (49 с модами биомов: одной проверке нужен мир без них).
- **Структуры:** проверены на каждой версии и загрузчике.
- **Два загрузчика:** миры NeoForge и Fabric совпадают по высотам и биомам.
- **Отпечаток нового мира относительно эталона NeoForge:** на 1.21.1, 26.1.2, 26.2 и 26.3 совпадают все 4501 из 4501 строк. На 1.21.11 совпадают поверхность и основа, а один полный чанк из 96 отличается (растительность через границу чанка).
- **Отпечаток Fabric:** до и после новых переключателей этой сборки совпадают поверхность и основа на 1.21.11, 26.1.2, 26.2 и 26.3. Эталоны Fabric сняты заново.
- **Отпечаток относительно 0.0.31:** пресет из 0.0.31 на этой сборке даёт ту же поверхность и высоты. На 1.21.1 все 4501 строка совпадают на обоих загрузчиках, а на 1.21.11 и 26.2 все 4501 тоже совпадают. На 26.1.2 и 26.3 отличаются 1 и 4 полных чанка из 96: там фичи пересекают границу чанка и зависят от порядка генерации соседей.
- **Biomes O' Plenty с TerraBlender** на NeoForge (26.2, 26.3): самотест (49 из 49) и биомы модов проходят. Вместе с Terralith (каждая версия, оба загрузчика) биомы модов проходят; две проверки самотеста не проходят из-за Terralith, как и с 0.0.31: в его лесу растут его собственные деревья, а в пяти его биомах нет ванильных данжей (на 26.3 ещё: саженцам вишни там хватает места на 5 деревьев из 12).
- **Отказ генерации тайла:** сервер завершается сам (Fabric, каждая версия).
- **GUI-тест клиента** на русском на NeoForge: 35 скриншотов на 1.21.1, 34 на 1.21.11, 26.2 и 26.3.
- **Юнит-тесты:** 167 на 1.21.1, 1.21.11, 26.1.2 и 26.2; 159 на 26.3.

Только на 1.21.1:

- **Тест всех виджетов** экрана пресетов: 697 действий, все проверки прошли.
- **GUI-тест:** на русском на Fabric и на английском на NeoForge.
- **C2ME** на Fabric, каждая версия: самотест проходит (50 из 50); на NeoForge и с ModernFix: 1.21.1.
- **Biomes O' Plenty с Regions Unexplored** на NeoForge 1.21.1: 89 из 121 вида биомов, как в 0.0.31.
- **Стресс-тест:** 483 варианта пресета, без сбоев.
- **Мир, созданный 0.0.31,** открытый этой сборкой, даёт ту же землю, что и новый (NeoForge, каждая версия: 324 из 324 точек).

Не проверено: Biomes O' Plenty с Regions Unexplored на Fabric 1.21.1. Lithostitched 1.8.1 не грузится с Fabric Loader 0.18.3, а Regions Unexplored 0.6.3 требует Fabric Loader 0.17 или новее.


### Результаты 0.0.13

| Minecraft | Самопроверка, NeoForge | Самопроверка, Fabric | Тест структур | Тест кликами, NeoForge | Тест кликами, Fabric |
|---|:-:|:-:|:-:|:-:|:-:|
| 1.21.1 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |
| 1.21.3 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |
| 1.21.4 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |
| 1.21.5 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |
| 1.21.8 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |
| 1.21.10 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |
| 1.21.11 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |
| 26.1.2 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |
| 26.2 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |
| 26.3 | ✅ 18/18 | ✅ 18/18 | ✅ найдено 15 из 26 | ✅ 12 скриншотов | ✅ 12 скриншотов |

Ноль ошибок мода во всех логах серверов и клиентов. По дороге к этой таблице тесты нашли две вещи: на 26.3 левая кнопка мыши имеет номер 1 вместо 0, поэтому тест кликами ничего не нажимал, пока это не исправили, а на 1.21.4 Fabric тест кликами один раз упал и проходил при каждом повторе.

## Исходники

Ветка `main` — Minecraft 1.21.1, остальные версии — ветки `mc/<версия>`, по одному коммиту порта поверх предыдущей.

## Авторы и лицензия

TerraForged — dags; ReTerraForged — racoonman2; этот форк — Vladeezyy.

Лицензия: **LGPL-3.0-only** ([LICENSE](LICENSE), текст GPL-3.0 в [COPYING](licenses/COPYING)), Copyright (c) 2026 Vladeezyy. Форки и изменённые версии обязаны оставаться открытыми под той же лицензией и указывать авторов. Код, взятый из исходных проектов, сохраняет лицензию MIT и копирайты авторов ([LICENSE-MIT](licenses/LICENSE-MIT)). Пожалуйста, скачивайте мод только со страниц официальных релизов.

</details>
