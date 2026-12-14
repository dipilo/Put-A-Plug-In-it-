# NOTICE — Put A Plug In it! (PAPI)

Copyright (C) 2025–2026 Dipilodopilasaurus and PAPI contributors.

Put A Plug In it! ("PAPI") is licensed under the
**GNU Lesser General Public License, version 3.0 or later (LGPL-3.0-or-later)**.
See [LICENSE](LICENSE) for the full text.

PAPI incorporates, adapts, and interoperates with code and ideas from other open-source memory-optimization and leak-fix mods. This file records the attribution and licensing of that third-party material, as required by their
licenses. Human-readable feature attribution also lives in the [README](README.md); this file is the authoritative legal record.

> Maintainer rule: whenever you bring in code derived from another project, add it here **and** add a per-file header to the affected source files (see [Per-file headers](#per-file-headers) below) **before** committing.

---

## 1. Incorporated / derived code

Code in PAPI that is copied from or directly derived from another project. The original license governs those portions and is preserved.

### MemoryLeakFix — by FX_PR0CESS

- Author: fxmorin (`ca.fxco`)
  - <https://github.com/fxmorin/memoryLeakFix>
- Project: 
  - <https://modrinth.com/mod/memoryleakfix>
  - <https://www.curseforge.com/minecraft/mc-mods/memoryleakfix>
- License: **LGPL-2.1-only**
- **Additional permission required & obtained.** MemoryLeakFix's repository adds: *"I don't allow clients or other mods to merge this mod without permission; if you would like to use this mod in your client or another mod please contact me."* I obtained **explicit written permission from the author, Fx Morin (FX_PR0CESS), by email** to port and merge MemoryLeakFix's code into PAPI. The author's grant (2 Mar 2026): *"Last I checked its using the LGPL-2.1 license, so as long as you give credit. Sure go for it ;)"* — merging is permitted **on the condition that PAPI credits MemoryLeakFix**, which this NOTICE and the per-file headers satisfy.
- Used by PAPI for the following derived features:
  - Biome temperature cache sharing
  - Entity brain-memory cleanup trio
  - TagKey weak intern pool
  - Drowned navigation cleanup
  - Crosshair target / hit-result reset
  - Huge screenshot buffer free-on-failure
  - Texture read-resource buffer free-on-failure (`TextureUtilFreeBufferMixin`, from
    MemoryLeakFix's `readResourcesLeak`)

> **Licensing note (mixed-license combination).** PAPI as a whole is LGPL-3.0-or-later, but MemoryLeakFix is **LGPL-2.1-only**. The files derived from it therefore **cannot be relicensed to LGPLv3**; they remain **LGPL-2.1-only** within this combined work, which LGPL permits. Those files carry an LGPL-2.1-only header rather than the project-default LGPLv3 header. Distribution of the combined work is permitted, and the author additionally granted explicit merge permission (see above).

### AllTheLeaks — by Uncandango

- Author: Uncandango
  - <https://github.com/Uncandango/AllTheLeaks>
- Project: 
  - <https://modrinth.com/mod/all-the-leaks>
  - <https://www.curseforge.com/minecraft/mc-mods/alltheleaks>
- License: **MIT**
- MIT permits incorporation into PAPI's LGPL-3.0-or-later work; the MIT notice is preserved (per-file header + this entry).
- Used by PAPI for the following derived features:
  - `EntityTickList` passive-map clear (release the previous tick's entity backup each tick). 
  PAPI reimplements the technique with a version-stable `TAIL` injection rather than AllTheLeaks' ordinal-based field injection.
  - Expiring a `LivingEntity`'s retained `lastDamageSource` (`minecraft/UntrackedIssue002`), which otherwise pins the attacker and its level (`mixin/alltheleaks/LivingEntityDamageSourceMixin`). 
  Upstream calls the getter from NeoForge's `EntityTickEvent.Post` and relies on its clearing side effect; PAPI injects at `tick`'s `TAIL` and writes the field explicitly, because 26.3 refactored the getter to stop clearing.
  - Draining `DebugSampleSubscriptionTracker`'s request queue (`minecraft/common/UntrackedIssue003`), which vanilla never empties, so every debug-chart subscription is re-applied each tick with a fresh timestamp and the subscriber is pinned after logout (`mixin/alltheleaks/DebugSampleSubscriptionTrackerMixin`). 
  Upstream removes each entry through a MixinExtras `@Local` capture of the iterator; PAPI clears the queue at `handleSubscriptions`' `RETURN`, which is equivalent once the loop has run and needs no MixinExtras dependency.
  - Per-mod client-side leak fixes under `modfix` (harvested from AllTheLeaks' `leaks/client/mods/*`). 
  PAPI reimplements them loader-agnostically via reflection, and derives the respawn / world-unload triggers from client-player/level identity changes on the client tick rather than subscribing to NeoForge-specific events:
    - EMI
      - clear `EmiHistory` on respawn (`emi/UntrackedIssue001`).
    - Jade
      - clear `ObjectDataCenter` + `JadeClient.hideModName` cache on world change / respawn (`jade/UntrackedIssue001`).
    - Iceberg
      - clear `EntityCollector`'s wrapped-level and entity caches and drop `CustomItemRenderer`'s cached display entities on client world unload (`iceberg/Issue76`, `iceberg/UntrackedIssue001`). 
    PAPI reads the renderer fields reflectively rather than through AllTheLeaks' Mixin accessor.
    - JEI
      - clear `RecipeTransferManager.unsupportedContainers` and drop `GrindstoneRecipeMaker.GRINDSTONE_MENU` on world unload and respawn (`jei/UntrackedIssue001`, `jei/UntrackedIssue004`). 
    Upstream drops the menu on `Clone` and `LoggingOut`; PAPI's level-unload transition stands in for the latter.
      - discard `TypedIngredientCodecs`' static codecs and per-type codec map on the same transitions (`jei/UntrackedIssue002`). 
    Upstream clears a different pair of static codecs from its own JEI plugin's runtime-unavailable event; PAPI has no JEI plugin, so it clears the codecs that are still static in current JEI from the world-change transition. Each closes over the `IIngredientManager` of the runtime that built it, and all are lazily rebuilt.
      - release the `AbstractContainerMenu` each `RecipeTransferButton` caches, on the same transitions (`jei/UntrackedIssue003`).
    Derived in two places: `mixin/modtarget/JeiRecipeTransferButtonMixin` takes upstream's injection point (the button's constructor) and `modfix/ModTargetInstances` takes the weak instance registry its `UpdateablePlayer` interface fills there — the buttons are reachable from no static field, so there is nothing for reflection alone to find. The release itself is **not** derived: upstream calls `update(null, null)`, which recomputes the transfer error through a JEI runtime the world change is tearing down, while PAPI nulls `parentContainer` directly.
    - SophisticatedCore
      - invalidate `StorageWrapperRepository` on client level unload (`sophisticatedcore/UntrackedIssue001`, its `LevelEvent.Unload` half only). 
    The `ItemStackKey.CACHE` half of that upstream class is **not** derived: PAPI's `SophisticatedCoreLeakFix` predates it, clears on the tick rather than on `ScreenEvent.Closing`, and covers the server side.
      - re-register `CraftingUpgradeTweakUIPart` on world change when CraftingTweaks is also installed, replacing the singleton still holding the old storage screen (`sophisticatedcore/UntrackedIssue002`).
    - Supplementaries
      - run its static cache-clearing methods on server stop (`supplementaries/UntrackedIssue001`–`003`, merged into one version-tolerant table).
    - Entity Texture Features
      - release the player-texture state held across a respawn and the entity/texture the renderer holds after each render (`entity_texture_features/UntrackedIssue001`, `UntrackedIssue002`). 
    PAPI picks between upstream's two version-gated respawn behaviours on the presence of `ETFPlayerTexture.player` instead of parsing ETF's version, and performs the re-point from the new player alone (a respawn preserves the UUID upstream reads off the old one).
    - Entity Model Features
      - clear the animation iteration context the renderer holds after each render (`entity_model_features/UntrackedIssue001`, `UntrackedIssue002`). Self-gating on the field's presence, so it is inert on EMF 3.0.6+.
    - GeckoLib
      - drop the entity each `GeoArmorRenderer` last rendered (`geckolib/UntrackedIssue002` client, via `mixin/core/main/GeoArmorRendererMixin`).
    Only the target is derived. Upstream `@Shadow`s `currentEntity` - whose type is a Minecraft one, under a class-wide `remap = false`, so it binds on NeoForge alone - and nulls it per render at a field-access ordinal inside `renderToBuffer`. PAPI registers each renderer from its constructor into `modfix/ModTargetInstances` and releases on the world-change transition by reflection: no ordinal, no Minecraft descriptor, and nothing to bind wrongly.
      - keep block-entity animatables from outliving their level in the synced-singleton registry, and clear the `MolangQueries` actor (`geckolib/UntrackedIssue001` common, `geckolib/Issue625` client). 
    Upstream cancels the registration with a Mixin into `SingletonGeoAnimatable` and clears the actor from its own resource-reload event; PAPI removes the offending entries reflectively on world change and server stop instead, which needs no Mixin into a mod class, keeps GeckoLib's networking path working for the current world's block entities, and reaches instances that registered before PAPI was loaded. The registry's three upstream homes and GeckoLib 6's package rename are all probed by name.
    - Stale per-mod state, merged into one table (`modfix/StaleModStateFix`)
      - on client world change: Ars Nouveau (`ars_nouveau/UntrackedIssue001`, `UntrackedIssue002`), Building Gadgets 2, Cooking for Blockheads, Crafting Tweaks, Doggy Talents, Draconic Evolution, EMI Loot (`emi_loot/UntrackedIssue001`), FTB Chunks, FTB Library, Find Me (`findme/Issue43`), Immersive Engineering, Iron's Spells 'n Spellbooks (`irons_spellbooks/Issue556`), Just Dire Things, Just Enough Professions, LionfishAPI, Mekanism (`mekanism/UntrackedIssue001`), Modular Force Field System, MineColonies (`minecolonies/UntrackedIssue001`), Mouse Tweaks, Oritech, PneumaticCraft (`pneumaticcraft/UntrackedIssue001`, its client-handler half), Relics, Reliquary, Rep AE2 Bridge (`rep_ae2_bridge/Issue25`), Serene Seasons (`sereneseasons/UntrackedIssue001` client), Smithing Template Viewer (`smithingtemplateviewer/Issue2`), Transfer Labels (`transfer_labels/Issue7`), Trophy Manager and What Are They Up To (`watut/UntrackedIssue001`) - each `UntrackedIssue001` unless noted.
      - on server stop: Ars Nouveau (`ars_nouveau/Issue1931`), BadPackets, Connectivity, EvilCraft (`evilcraft/Issue1051`), FTB Quests, Industrial Foregoing, Irregular Implements (`irregular_implements/Issue45`), Lootr (`lootr/Issue464`), JourneyMap (`journeymap/Issue774`), Railcraft (`railcraft/Issue241`), Serene Seasons, Super Factory Manager and XyCraft Core - each `UntrackedIssue001` unless noted.
      - six of these are reached through a `@Pseudo` constructor injection rather than a static field, because the mod keeps no registry of the instances that hold the stale reference: EMI Loot's `EntityEmiStack`, Immersive Engineering's `ManualElementMultiblock`, Iron's Spells 'n Spellbooks' `SpellSelectionManager`, LionfishAPI's `ModelAnimator`, Oritech's `RefineryRenderer` and Smithing Template Viewer's `SmithingTrimWrapper` (`mixin/modtarget/*`).
      - two of those release differently from upstream on purpose. **EMI Loot**: upstream builds a replacement entity in the new level, which needs `EntityType#create` - a signature that changed in 1.21.3 - while the field is the mod's own `@Nullable` with every read guarded, so PAPI empties it on the way out and the mod rebuilds. **Iron's Spells 'n Spellbooks**: upstream nulls the field in the constructor and redirects every read to the client's current player, which needs MixinExtras; PAPI re-points the field at that same player on the world change, which lands the mod in the state those redirects would have given it and leaves `null` out of a level, where nothing reads it. Only the target is derived; upstream reaches each through its own `UpdateableLevel` interface and `@Shadow`s the member, several of whose types are Minecraft's under a class-wide `remap = false`, while PAPI registers the instance weakly into `modfix/ModTargetInstances` and reflects on the member by name.
    Two of these release on a transition upstream does not use, and deliberately. **Irregular Implements**: upstream removes each chat detector as its chunk unloads, by overriding a Minecraft method on a mod class - which a class-wide `remap = false` cannot translate; every detector is stale once the server has stopped, so PAPI clears both sets there instead and names nothing of Minecraft's. **Reliquary**: upstream re-points the tooltip context on level load and writes the type's empty constant on unload; PAPI writes that constant on its own world-change transition and finds it by shape - the one constant the field's type declares of its own type - because the constant's name is a Minecraft member and would not survive remapping.

    What is derived is the target set: which field of which mod strands what, and the transition to release it on. The release itself is PAPI's own - plain reflection against a probed field name rather than upstream's trusted-lookup `VarHandle`s and Mixin accessors, and no upstream version range is carried over, because a field that is absent is simply skipped. Where upstream releases per level unload or per player on the server side, PAPI releases on the transitions it derives instead. The level the client moved to is now handed to the table, so the two upstream fixes that *re-point* a field rather than clearing it - Building Gadgets 2's render wrapper and Serene Seasons' field on `LevelRenderer` - are ported as upstream wrote them; the two upstream fixes that reach their target through a *getter* rather than a field - What Are They Up To's particle engine and JourneyMap's retained `MinecraftServer` - are reached the same way, by the getter's name. `journeymap`'s radar map (`journeymap/UntrackedIssue003`) is still not ported: it reaches a map through a getter chain whose field names are not verifiable from the sources PAPI tracks.
  - Dropping the server-script listeners KubeJS leaves on its own event handlers (`kubejs/UntrackedIssue001`), each of which closes over the stopping server's script context (`modfix/KubeJsEventHandlerFix`).
  Upstream clears them from a `ServerStoppedEvent` listener alongside a Mixin and an accessor interface that clear the script manager's Rhino context; PAPI ports the listener half only, by reflection down KubeJS' own chain, because the context half needs an injected member on a mod class that reflection cannot reach. Both package names of the event group are probed.
  - Releasing the getter Athena keeps over every loaded block-state JSON (`athena/UntrackedIssue001`), which is a method reference onto the model bakery's own map (`modfix/AthenaModelJsonFix`).
  Only the target and the ModernFix guard are derived, and the shape is PAPI's own: Athena's setter is *static* on both class names it has had, so this needs no Mixin, where upstream `@Shadow`s it as an instance method and injects at the `TAIL` of a reload method the current Athena does not have. PAPI probes both names, releases on its own world-change transition rather than per reload, and treats unreadable ModernFix internals as "dynamic resources on" and so skips - upstream's probe returns false there and releases anyway.
  - Re-pointing the player-keyed mod caches that hold the `ServerPlayer` object a respawn replaced (`ars_affinity/Issue40`, `enderstorage/UntrackedIssue001`), in `modfix/StalePlayerCacheFix`.
  Only the targets are derived. Upstream subscribes to NeoForge's `PlayerEvent.Clone` and reaches each map through a trusted-lookup `VarHandle`; PAPI derives the transition from a player entering a level, which every loader it ships has a hook for, and acts only where the mod already holds an entry under that id - so a first login, which has no entry yet, is skipped without PAPI remembering anything between passes. `ars_affinity`'s logout half is not ported: PAPI cannot tell a logout from the first half of a respawn without holding state, and removing the entry on a respawn would discard the player's data rather than re-point it.
  - Releasing the inventory listener Genetics Resequenced keeps for the player a respawn replaced (`geneticsresequenced/UntrackedIssue001`), in the same class.
  Only the target is derived; the release is not. Upstream calls the mod's `stopListening` with the *old* player from `PlayerEvent.Clone` and `startListening` from `PlayerRespawnEvent`. PAPI has no old-player reference and needs none: it drops every listener whose player the game has already discarded, which also clears the ones upstream's pair misses, and then calls `startListening` for the live player - the mod's own duplicate guard is what makes that safe on any join rather than only on a respawn.
  - Rebuilding NeoForge's dirty per-event listener caches on server stop (`neoforge/Issue1486`), so the arrays still holding unregistered listeners are dropped (`modfix/NeoForgeListenerCacheFix`).
  Upstream subscribes at `LOWEST` priority to `ServerStoppedEvent` and reaches the bus's `listenerLists` through trusted-lookup `VarHandle`s; PAPI reaches the same three members by probed name from its own loader-agnostic server-stop transition, so every non-NeoForge loader resolves nothing and the fix does not run.
  - The post-render hook both of the above need
    (`mixin/alltheleaks/LivingEntityRenderPostMixin`). AllTheLeaks takes this transition
    from NeoForge's `RenderLivingEvent.Post`; PAPI injects at `RETURN` in `LivingEntityRenderer#render` instead, which is loader-agnostic.

### FerriteCore - by malte0811

- Author: malte0811
  - <https://github.com/malte0811/FerriteCore>
- Project: <https://modrinth.com/mod/ferrite-core>
- License: **MIT** (full text in `licenses/MIT-FerriteCore.txt`)
- MIT permits incorporation into PAPI's LGPL-3.0-or-later work; the MIT notice is preserved (per-file header + this entry + the bundled license text).
- Used by PAPI for the following derived features, each ported from the FerriteCore release for the matching Minecraft line (7.0.3 for <=1.21.1, 8.2.0 for 1.21.2-1.21.11, 9.0.0 for 26.x) and carried forward by PAPI to 26.2-26.4:
  - Shared blockstate neighbor and property lookup (`ferritecore/table`, `ferritecore/map`, `ferritecore/array`, `mixin/ferritecore/{table,map,array}`).
  PAPI always builds the lazily-computed neighbor table instead of FerriteCore's crash-on-access default, finds `StateHolder.values` by its type rather than a per-loader field name, and does not port the property map to Minecraft below 1.20.5, where FerriteCore needed a Guava class-definition workaround.
  - Blockstate cache deduplication (`ferritecore/BlockStateCacheDedup`, `ferritecore/*VoxelShapeHash`, `mixin/ferritecore/BlockStateCacheMixin`, `mixin/ferritecore/accessors/*`).
  PAPI hooks the cache's constructor rather than `BlockStateBase#initCache`, so no field is reached by name.
  - Empty data-component patch sharing (`mixin/ferritecore/PatchedDataComponentMapMixin`), 1.21+.
- Not ported: FerriteCore's opt-in threading-detector and compact-map options, and its client model deduplication (pre-1.21.5 only upstream).
- Every PAPI FerriteCore mixin stands down when FerriteCore itself is installed.

---

## 2. Interoperability / compatibility only (no code derived)

PAPI ships compatibility shims that detect or work around these mods. No source is copied; listed for attribution and clarity.

### ImmediatelyFast — by RaphiMC

- Project: <https://modrinth.com/mod/immediatelyfast>
  - <https://github.com/RaphiMC/ImmediatelyFast>
- License: **GNU LGPL-3.0**
- PAPI prevents a known crash between ImmediatelyFast and MemoryLeakFix, and
  mitigates an ImmediatelyFast screen-freeze on some Intel iGPUs/GPUs.

---

## 3. Planned / reference sources

Mods PAPI intends to adapt features from. Listed here in advance so attribution
is not forgotten; move an entry up to section 1 once code actually lands.

| Mod | Author | License | Compatibility with PAPI (LGPL-3.0-or-later) |
|-----|--------|---------|---------------------------------------------|
| ModernFix | embeddedt | LGPL-3.0 (LICENSE text grants "version 3 or, at your option, any later version"; metadata says `GNU LGPL 3.0`) | Clean — same license family |

(AllTheLeaks and FerriteCore were previously listed here; their code is now incorporated, see section 1.)

---

## Per-file headers

Any source file containing third-party-derived code must carry a header naming
the origin and its license.

For **MemoryLeakFix-derived files**, LGPL-2.1 §1 and §2(b) make four elements
mandatory — the LGPL-2.1-**only** statement, attribution (also the stated condition
of the author's grant), a **notice of change including its date**, and the warranty
disclaimer. The canonical form is the header currently on
`src/main/java/com/dipilodopilasaurus/putapluginit/TagKeyLeakFix.java`; copy it and
change only the date line:

```java
 * Changed by dipilo and PAPI contributors on <YYYY-MM-DD>; modified through <year>.
```

Use the file's **actual first-derivation date** (`git log --diff-filter=A`), not a
blanket project date — a §2(b) notice has to be factually correct. The files derived
on 2026-03-07 / 2026-03-08 are listed in the audit below.

These headers are exempt from the project's normal "keep comments short" rule in
[CLAUDE.md](CLAUDE.md); they are legal notices, not commentary.

For **AllTheLeaks-derived files** (MIT), the project-default LGPL-3.0 header plus a
`Derived from AllTheLeaks (MIT) by Uncandango … See NOTICE.md` provenance line is
sufficient — MIT requires only that the notice be preserved. See
`mixin/alltheleaks/EntityTickListPassiveMixin.java`. **FerriteCore-derived files** (MIT) follow the
same pattern with a `Derived from FerriteCore (MIT) by malte0811 … See NOTICE.md` line.

### Audit — MemoryLeakFix-derived files (LGPL-2.1-only)

Carrying the LGPL-2.1 header as of 2026-07-19. Both the Stonecutter tree and the
`ports/` copies are covered; `src/` and `ports/` twins share a derivation date.

| File (both `src/…` and `ports/forge-1.15.2-1.16.5/src/…` unless noted) | Derived |
| --- | --- |
| `TagKeyLeakFix.java` | 2026-03-07 |
| `EntityMemoriesLeakFix.java` (`src/` only) | 2026-03-07 |
| `mixin/memoryleakfix/BiomeThreadLocalMixin.java` | 2026-03-07 |
| `mixin/memoryleakfix/MinecraftScreenshotMixin.java` (`src/` only) | 2026-03-07 |
| `mixin/memoryleakfix/TextureUtilFreeBufferMixin.java` | 2026-03-07 |
| `TargetEntityLeakFix.java` | 2026-03-08 |
| `extensions/ExtendDrowned.java` (`ports/` only) | 2026-07-19 |
| `mixin/memoryleakfix/DrownedNavigationMixin.java` (`ports/` only) | 2026-07-19 |
| `mixin/memoryleakfix/ServerWorldNavigationMixin.java` (`ports/` only) | 2026-07-19 |

The former `DrownedNavigationLeakFix.java` (both trees) and `MinecraftTargetClearMixin.java`
(`ports/` only) were deleted on 2026-07-19 — the first is superseded by the two Drowned mixins
above, the second was an empty stub superseded by `TargetEntityLeakFix`.

The `ports/` copy of `MinecraftScreenshotMixin.java` was deleted on 2026-07-20: upstream gates the
fix to `minVersion = "1.17.0"` and `grabHugeScreenshot` does not exist anywhere in 1.15.2-1.16.5, so
it could never bind on that island. The `src/` copy remains and keeps its header.

Files containing only original PAPI code do not need a per-file header; they are
covered by the project-wide LGPL-3.0-or-later in [LICENSE](LICENSE).

---

## Full license texts

Bundling a copy of each third-party license (under `licenses/`) is recommended
once their code is incorporated:

- `licenses/LGPL-2.1.txt` — MemoryLeakFix (LGPL-2.1-only)
- `licenses/MIT-FerriteCore.txt` — FerriteCore (preserve malte0811 copyright line)
- `licenses/MIT-AllTheLeaks.txt` — AllTheLeaks (preserve Uncandango copyright line)
- ModernFix and ImmediatelyFast (LGPL-3.0 family) are covered by PAPI's own
  [LICENSE](LICENSE); preserve their copyright notices where code is adapted.
