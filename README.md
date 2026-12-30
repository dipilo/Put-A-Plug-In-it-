# Put A Plug In it! (PAPI)
PAPI started as a fix for a memory leak I found in [Sophisticated Core](https://github.com/P3pp3rF1y/SophisticatedCore) while playing the "[NightfallCraft - The Casket of Reveries](https://www.curseforge.com/minecraft/modpacks/nightfallcraft-the-casket-of-reveries)" modpack by [P1nero](https://www.curseforge.com/members/p1nero/projects).
Sophisticated Core has since fixed that leak itself in its Forge and NeoForge versions for 1.20.1 and up, but its older versions and its Fabric version still have it, and PAPI fixes it there.

PAPI now aims to fix as many memory leaks as it can find, and to bring the fixes from other memory mods to more Minecraft versions and mod loaders, so one mod covers them all.

<img width="400" height="400" alt="image" src="https://github.com/user-attachments/assets/e544085f-9efb-40b7-b0d4-fc025f7313fa" />

###### Icon and name by lyftos, inspired by [Plug & Play](https://store.steampowered.com/app/353560/Plug__Play/) by Morio von Rickenbach and Michael Frei ([Playables](https://store.steampowered.com/developer/Playables))

## Core Features

- Fixes the [Sophisticated Core](https://github.com/P3pp3rF1y/SophisticatedCore) memory leak in the versions that still have it
- Fixes [YUNG's Better Caves](https://github.com/YUNG-GANG/YUNGs-Better-Caves) keeping cave liquid data for every chunk ever generated
- Optional: clears cached block models when you leave a world (off by default)
- `/papi leak report` writes a memory report to a file: how much memory the game is using and what is holding on to it
  - `/papi leak dumpHeap` (off by default) saves a full memory snapshot (a heap dump) for mod developers to inspect
- Prevents known crashes between [RaphiMC](https://github.com/RaphiMC)'s [ImmediatelyFast](https://github.com/RaphiMC/ImmediatelyFast) and [FxMorin](https://github.com/FxMorin)'s [MemoryLeakFix](https://github.com/FxMorin/MemoryLeakFix)
- Prevents a screen freeze [ImmediatelyFast](https://github.com/RaphiMC/ImmediatelyFast) causes on Intel graphics
- Every fix can be turned off in the config file, and Forge and NeoForge have an in-game config menu


## Features Taken or Adapted From Other Mods

### [FxMorin](https://github.com/FxMorin)'s [MemoryLeakFix](https://github.com/FxMorin/MemoryLeakFix)

Merged with the author's explicit permission, on the condition that MemoryLeakFix is credited.

- Biomes stop keeping a separate temperature cache for every part of the game that asks
- Mobs forget what they remembered when they unload, so they stop holding on to other mobs and players
- Tags nothing uses anymore can be cleaned up instead of being kept forever
- Drowned stop holding on to the world after they're gone ([MC-202246](https://bugs.mojang.com/browse/MC-202246))
- The block or entity you were looking at is let go when you leave a world
- Memory used by a huge screenshot is freed if the screenshot fails
- Memory used to read a texture is freed if reading it fails

### [pietro-lopes](https://github.com/pietro-lopes)'s [AllTheLeaks](https://github.com/pietro-lopes/AllTheLeaks)

- Removed entities stop lingering in the world's update list
- A mob that was hurt once stops holding on to its attacker, and that attacker's world, forever
- A player who opened an F3 debug chart no longer stays subscribed to it, and held in memory, until the server stops (1.21-1.21.8)
- Fixes for leaks in other mods:
  - [EMI](https://github.com/emilyploszaj/emi): forgets your recipe history when you respawn
  - [JEI](https://github.com/mezz/JustEnoughItems): lets go of the menus and screens it kept after you closed them or left the world
  - [Jade](https://github.com/Snownee/Jade): clears what it remembered about the last thing you looked at
  - [Iceberg](https://github.com/AHilyard/Iceberg): clears its saved entities and item drawings
  - [Sophisticated Core](https://github.com/P3pp3rF1y/SophisticatedCore): clears its saved storage data when you leave a world, and with [Crafting Tweaks](https://github.com/TwelveIterations/CraftingTweaks) installed, lets go of the screen you left
  - [Supplementaries](https://github.com/MehVahdJukaar/Supplementaries): clears its caches when the server stops
  - [Entity Texture Features](https://github.com/Traben-0/Entity_Texture_Features): lets go of player skin data when you respawn
  - [Entity Model Features](https://github.com/Traben-0/Entity_Model_Features) and Entity Texture Features: drop leftover drawing data after each frame
  - [GeckoLib](https://github.com/bernie-g/geckolib): lets go of animated blocks, the last entity each armor piece was drawn on, and on 4.6.x the last entity its animation scripts used
  - [NeoForge](https://neoforged.net/): removes leftover event listeners after a server stops
  - [Athena](https://github.com/terrarium-earth/Athena): lets go of every block model file it kept loaded (Athena fixed this itself in its 1.21.3 version and up)
  - [Ars Affinity](https://github.com/zeroregard/Ars-Affinity), [EnderStorage](https://github.com/TheCBProject/EnderStorage) and [Genetics Resequenced](https://github.com/Berry-Club/Genetics-Resequenced): stop holding on to your old player after you respawn
  - 41 more mods let go of the world you left or the server you stopped:
    - [Ars Nouveau](https://github.com/baileyholl/Ars-Nouveau)
    - [BadPackets](https://github.com/badasintended/badpackets)
    - [Building Gadgets 2](https://github.com/Direwolf20-MC/BuildingGadgets2)
    - [Connectivity](https://github.com/someaddons/connectivity)
    - [Cooking for Blockheads](https://github.com/TwelveIterations/CookingForBlockheads)
    - [Crafting Tweaks](https://github.com/TwelveIterations/CraftingTweaks)
    - [Doggy Talents](https://github.com/DashieDev/DoggyTalentsNext)
    - [Draconic Evolution](https://github.com/Draconic-Inc/Draconic-Evolution)
    - [EMI Loot](https://github.com/fzzyhmstrs/EMI_loot)
    - [EvilCraft](https://github.com/CyclopsMC/EvilCraft)
    - [Find Me](https://github.com/Buuz135/FindMe)
    - [FTB Chunks](https://github.com/FTBTeam/FTB-Chunks)
    - [FTB Library](https://github.com/FTBTeam/FTB-Library)
    - [FTB Quests](https://github.com/FTBTeam/FTB-Quests)
    - [Immersive Engineering](https://github.com/BluSunrize/ImmersiveEngineering)
    - [Industrial Foregoing](https://github.com/InnovativeOnlineIndustries/Industrial-Foregoing)
    - [Iron's Spells 'n Spellbooks](https://github.com/iron431/Irons-Spells-n-Spellbooks)
    - [Irregular Implements](https://github.com/Berry-Club/Irregular-Implements)
    - [JourneyMap](https://github.com/TeamJM/journeymap)
    - [Just Dire Things](https://github.com/Direwolf20-MC/JustDireThings)
    - [Just Enough Professions](https://github.com/Mrbysco/JustEnoughProfessions)
    - [KubeJS](https://github.com/kube-mods/kubejs)
    - [LionfishAPI](https://modrinth.com/mod/lionfish-api)
    - [Lootr](https://github.com/LootrMinecraft/Lootr)
    - [Mekanism](https://github.com/mekanism/Mekanism)
    - [MineColonies](https://github.com/ldtteam/minecolonies)
    - [Modular Force Field System](https://github.com/BuiltBrokenModding/MFFS_Classic)
    - [Mouse Tweaks](https://github.com/YaLTeR/MouseTweaks)
    - [Oritech](https://github.com/Rearth/Oritech)
    - [PneumaticCraft](https://github.com/TeamPneumatic/pnc-repressurized)
    - [Railcraft](https://github.com/railcraft-reborn/railcraft)
    - [Relics](https://github.com/Octo-Studios/relics)
    - [Reliquary](https://github.com/P3pp3rF1y/Reliquary)
    - [Rep AE2 Bridge](https://github.com/unfamily/Replication-AE2-Bridge)
    - [Serene Seasons](https://github.com/Glitchfiend/SereneSeasons)
    - [Smithing Template Viewer](https://github.com/Buuz135/SmithingTemplateViewer)
    - [Super Factory Manager](https://github.com/TeamDman/SuperFactoryManager)
    - [Transfer Labels](https://github.com/Buuz135/Transfer-Labels)
    - [Trophy Manager](https://github.com/JDKDigital/trophymanager)
    - [What Are They Up To](https://github.com/Corosauce/WATUT)
    - [XyCraft Core](https://www.curseforge.com/minecraft/mc-mods/xycraft)

### [malte0811](https://github.com/malte0811)'s [FerriteCore](https://github.com/malte0811/FerriteCore)

Blocks and items share identical data instead of each keeping its own copy, which cuts how much memory the game uses.
Turns itself off when FerriteCore is installed. Each part can be switched off in
`config/papi-ferritecore.properties`.

- Each block keeps one shared table of its states, instead of one table per state
- Block property data is read from that shared table (1.20.5+)
- Identical block shapes are stored once instead of once per block state
- Items with no extra data share one empty data record (1.21+)

###### See the [Wiki](https://github.com/dipilo/Put-A-Plug-In-it-/wiki/Features-&-Versions) for more details on each feature and which versions have it
