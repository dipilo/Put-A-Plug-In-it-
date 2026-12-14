/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the technique of keeping block
 * entities out of GeckoLib's synced-singleton registry, and of dropping the
 * MolangQueries actor. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.modfix;

import com.dipilodopilasaurus.putapluginit.Config;
import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.Map;

/**
 * GeckoLib: drops block-entity and entity animatables from the synced-singleton registry on world
 * change and server stop, and clears the MolangQueries actor on the GeckoLib versions that keep one.
 *
 * <p>Harvested from AllTheLeaks (MIT) {@code leaks/common/mods/geckolib/UntrackedIssue001} and
 * {@code leaks/client/mods/geckolib/Issue625}. {@code registerSyncedAnimatable} is meant for items
 * and armor - one instance per {@code Item}, so a process-lifetime registry is correct for them.
 * A block entity that calls it from its constructor instead pins itself, and through it the level it
 * belongs to, for the rest of the process.
 *
 * <p>Upstream cancels the registration; PAPI removes the entries instead, which keeps the networking
 * path working for the current world's block entities - each re-registers from its constructor when
 * the next world loads - and reaches the instances a cancelling fix never sees because it was not
 * installed when they registered.
 */
final class GeckoLibAnimatableFix {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MODID = "geckolib";

    // The registry moved twice and the root package was renamed at GeckoLib 6; probe every home.
    // network.GeckoLibNetwork 4.0-4.2, util.GeckoLibUtil 4.3-4.6, cache.* 4.7+, com.geckolib 6+.
    private static final String[] REGISTRY_HOLDERS = {
            "com.geckolib.cache.SyncedSingletonAnimatableCache",
            "software.bernie.geckolib.cache.SyncedSingletonAnimatableCache",
            "software.bernie.geckolib.util.GeckoLibUtil",
            "software.bernie.geckolib.network.GeckoLibNetwork",
    };
    private static final String[] MOLANG_QUERIES = {
            "com.geckolib.loading.math.MolangQueries",
            "software.bernie.geckolib.loading.math.MolangQueries",
    };

    private static final String SYNCED_FIELD = "SYNCED_ANIMATABLES";
    private static final String IDENTITIES_FIELD = "ANIMATABLE_IDENTITIES";
    private static final String ACTOR_FIELD = "ACTOR";
    private static final String CURRENT_ENTITY_FIELD = "currentEntity";

    private static volatile boolean triedInit;
    private static volatile Field syncedField;
    private static volatile Field identitiesField;
    private static volatile Field molangActorField;

    private GeckoLibAnimatableFix() {
    }

    static void onClientWorldChange() {
        run();
    }

    /** Covers the integrated server: a block entity registered there pins the {@code ServerLevel}. */
    static void onServerStopped() {
        run();
    }

    private static void run() {
        boolean prune = Config.isGeckoLibPruneSyncedAnimatablesOnWorldChangeEnabled();
        boolean clearActor = Config.isGeckoLibClearMolangActorOnWorldChangeEnabled();
        boolean clearArmor = Config.isGeckoLibClearArmorRendererEntityOnWorldChangeEnabled();
        if (!prune && !clearActor && !clearArmor) {
            return;
        }
        initIfNeeded();
        if (prune) {
            pruneSyncedAnimatables();
        }
        if (clearActor) {
            clearMolangActor();
        }
        if (clearArmor) {
            clearArmorRendererEntities();
        }
    }

    /**
     * Drops the entity each {@code GeoArmorRenderer} last rendered, which otherwise pins that entity
     * and its level past a world change. The renderers come from {@code GeckoLibArmorRendererMixin},
     * since GeckoLib keeps no registry of them.
     *
     * <p>Upstream nulls the field per render, from inside {@code renderToBuffer} at a field-access
     * ordinal. PAPI releases on the world change instead: it frees the same level without an
     * ordinal-pinned injection point, and 26.x dropped the field, where this finds nothing and stops.
     */
    private static void clearArmorRendererEntities() {
        ModTargetInstances.forEach(ModTargetInstances.GECKOLIB_ARMOR_RENDERER, GeckoLibAnimatableFix::clearCurrentEntity);
    }

    /** Resolved per instance: GeckoLib subclasses the renderer, and the field sits on the base. */
    private static void clearCurrentEntity(Object renderer) {
        Field field = ModFixReflection.fieldInHierarchy(renderer.getClass(), CURRENT_ENTITY_FIELD);
        if (field == null) {
            return;
        }
        try {
            field.set(renderer, null);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A GeckoLib that made it final or reused the name for a primitive: nothing to release.
        }
    }

    private static void pruneSyncedAnimatables() {
        Field synced = syncedField;
        if (synced == null) {
            return;
        }
        try {
            Map<?, ?> registry = (Map<?, ?>) synced.get(null);
            if (registry == null) {
                return;
            }
            Field identities = identitiesField;
            Map<?, ?> identityMap = identities == null ? null : (Map<?, ?>) identities.get(null);
            // GeckoLib guards the registry on itself; mutating it unsynchronized races its own writers.
            synchronized (registry) {
                for (Iterator<?> it = registry.entrySet().iterator(); it.hasNext(); ) {
                    Object animatable = ((Map.Entry<?, ?>) it.next()).getValue();
                    if (!(animatable instanceof BlockEntity) && !(animatable instanceof Entity)) {
                        continue;
                    }
                    it.remove();
                    forgetIdentity(identityMap, animatable);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            syncedField = null;
            LOGGER.warn("[papi] Failed to prune GeckoLib synced animatables; disabling fix", e);
        }
    }

    private static void forgetIdentity(Map<?, ?> identityMap, Object animatable) {
        if (identityMap == null) {
            return;
        }
        // Keyed on the animatable itself (IdentityHashMap, 4.6 and 6.0+) or on its identity hash
        // (Int2ObjectMap, everywhere else). Only the former retains anything; both go stale.
        identityMap.remove(animatable);
        identityMap.remove(System.identityHashCode(animatable));
    }

    private static void clearMolangActor() {
        Field actor = molangActorField;
        if (actor == null) {
            return;
        }
        try {
            actor.set(null, null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            molangActorField = null;
            LOGGER.warn("[papi] Failed to clear GeckoLib MolangQueries actor; disabling fix", e);
        }
    }

    private static void initIfNeeded() {
        if (triedInit) {
            return;
        }
        synchronized (GeckoLibAnimatableFix.class) {
            if (triedInit) {
                return;
            }
            triedInit = true;

            if (!ModFixReflection.isModLoaded(MODID)) {
                return;
            }
            for (String holder : REGISTRY_HOLDERS) {
                Class<?> owner = ModFixReflection.findClass(holder);
                Field synced = ModFixReflection.declaredField(owner, SYNCED_FIELD);
                if (synced == null) {
                    continue;
                }
                syncedField = synced;
                identitiesField = ModFixReflection.declaredField(owner, IDENTITIES_FIELD);
                break;
            }
            for (String queries : MOLANG_QUERIES) {
                // Absent before 4.6 and from 4.8 on, where GeckoLib passes the actor as a parameter.
                Field actor = ModFixReflection.declaredField(ModFixReflection.findClass(queries), ACTOR_FIELD);
                if (actor != null) {
                    molangActorField = actor;
                    break;
                }
            }
        }
    }
}
