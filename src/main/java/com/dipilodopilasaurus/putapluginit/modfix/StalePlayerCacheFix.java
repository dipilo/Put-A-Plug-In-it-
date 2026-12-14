/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the targets, two player-keyed mod
 * caches that keep the ServerPlayer a respawn replaced. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.modfix;

import com.dipilodopilasaurus.putapluginit.Config;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Re-points the mod state that is keyed by player but holds the {@code ServerPlayer} object itself,
 * so the one a respawn replaced is released instead of outliving the player it belonged to.
 *
 * <p>Both act on a player *entering* a level rather than on a loader's clone event, and only when
 * the mod already has an entry under that id - which is what makes the transition safe to derive.
 * A first login has no entry yet, since the mod fills its cache after the player is placed, so the
 * pass does nothing; a respawn or a relog finds the entry from the previous session and re-points
 * it. Nothing is remembered between passes: the entry the mod holds is the state, not PAPI.
 */
public final class StalePlayerCacheFix {
    /** Config-key phase, keyed the same way the stale-state table's two phases are. */
    public static final String PHASE = "repointPlayerCacheOnRespawn";

    private static final String ARS_AFFINITY = "ars_affinity";
    private static final String ENDERSTORAGE = "enderstorage";
    private static final String GENETICS = "geneticsresequenced";

    /** {@code {mod id, display name}} rows this fix covers, for the config surface. */
    private static final String[][] MODS = {
            {ARS_AFFINITY, "Ars Affinity"},
            {ENDERSTORAGE, "EnderStorage"},
            {GENETICS, "Genetics Resequenced"},
    };

    private StalePlayerCacheFix() {
    }

    /** {@code {mod id, display name}} rows the fix covers, for the config surface. */
    public static String[][] mods() {
        return MODS.clone();
    }

    /** @param player the {@code ServerPlayer} that just entered a level, under id {@code uuid} */
    static void onServerPlayerJoin(Object player, UUID uuid) {
        repointArsAffinity(player, uuid);
        rebuildEnderStorageTankCache(player, uuid);
        relistenGeneticsResequenced(player);
    }

    /**
     * Two halves of one bug, both read out of the mod's own source. Its listener set is pruned by
     * {@code serverPlayer == player}, and {@code Entity}'s equality is its entity id - which a respawn
     * changes - so the listener holding the player you were stays in the set for the session, and the
     * player you are never gets one. PAPI drops every listener whose player the game has discarded,
     * then asks the mod to listen again; its own {@code startListening} returns early when it already
     * is, so the second half is safe on any join and not only on a respawn.
     */
    private static void relistenGeneticsResequenced(Object player) {
        if (!Config.isModStaleStateFixEnabled(GENETICS, PHASE) || !ModFixReflection.isModLoaded(GENETICS)) {
            return;
        }
        Class<?> owner = ModFixReflection.findClass("dev.aaronhowser.mods.geneticsresequenced.util.InventoryListener");
        if (owner == null) {
            return; // 1.20.1 and up dropped the class, and the leak with it
        }
        dropDiscardedListeners(owner);
        listenAgain(owner, player);
    }

    /** Kotlin puts a companion's backing field on the outer class, which is where this reads it. */
    private static void dropDiscardedListeners(Class<?> owner) {
        Field field = ModFixReflection.declaredField(owner, "allListeners");
        try {
            if (field != null && field.get(null) instanceof Set<?> listeners) {
                listeners.removeIf(listener -> ServerPlayers.isDiscarded(playerOf(listener)));
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A version that renamed the set, or made it immutable: nothing to prune.
        }
    }

    private static Object playerOf(Object listener) {
        Field field = listener == null ? null : ModFixReflection.declaredField(listener.getClass(), "serverPlayer");
        try {
            return field == null ? null : field.get(listener);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    /** The companion object holds the method; Kotlin keeps its instance in a static field. */
    private static void listenAgain(Class<?> owner, Object player) {
        Field companionField = ModFixReflection.declaredField(owner, "Companion");
        try {
            Object companion = companionField == null ? null : companionField.get(null);
            Method start = companion == null
                    ? null
                    : ModFixReflection.oneArgInHierarchy(companion.getClass(), "startListening", player);
            if (start != null) {
                start.invoke(companion, player);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A version that moved the companion method: the prune above still released the leak.
        }
    }

    /**
     * The cached data object keeps the player it was built for; the mod gives it a setter, so the
     * entry stays and only the reference moves.
     */
    private static void repointArsAffinity(Object player, UUID uuid) {
        if (!Config.isModStaleStateFixEnabled(ARS_AFFINITY, PHASE) || !ModFixReflection.isModLoaded(ARS_AFFINITY)) {
            return;
        }
        Object data = entryIn("com.github.ars_affinity.capability.PlayerAffinityDataProvider", "playerDataCache", uuid);
        if (data == null) {
            return;
        }
        Method setter = ModFixReflection.oneArgInHierarchy(data.getClass(), "setPlayer", player);
        if (setter == null) {
            return;
        }
        try {
            setter.invoke(data, player);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A mod version that renamed or re-typed the setter: nothing to re-point.
        }
    }

    /**
     * This cache exposes no setter, so the entry is replaced with one built for the live player -
     * which is the write upstream makes too. Only an entry that already exists is replaced.
     */
    private static void rebuildEnderStorageTankCache(Object player, UUID uuid) {
        if (!Config.isModStaleStateFixEnabled(ENDERSTORAGE, PHASE) || !ModFixReflection.isModLoaded(ENDERSTORAGE)) {
            return;
        }
        Map<Object, Object> cache = mapIn("codechicken.enderstorage.network.TankSynchroniser", "playerItemTankStates");
        Object stale = cache == null ? null : cache.get(uuid);
        if (stale == null) {
            return;
        }
        try {
            Object fresh = newInstanceFor(stale.getClass(), player);
            if (fresh != null) {
                cache.put(uuid, fresh);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A mod version whose cache no longer takes the player: leave the entry alone.
        }
    }

    private static Object entryIn(String owner, String member, UUID uuid) {
        Map<Object, Object> map = mapIn(owner, member);
        return map == null ? null : map.get(uuid);
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> mapIn(String owner, String member) {
        Field field = ModFixReflection.declaredField(ModFixReflection.findClass(owner), member);
        if (field == null) {
            return null;
        }
        try {
            return field.get(null) instanceof Map<?, ?> map ? (Map<Object, Object>) map : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    /** The cache's own class, not a named one: a mod that moved it is still constructible. */
    @SuppressWarnings("java:S3011") // The mod's cache class is an inner class and not exported.
    private static Object newInstanceFor(Class<?> type, Object player) throws ReflectiveOperationException {
        for (Constructor<?> ctor : type.getDeclaredConstructors()) {
            if (ctor.getParameterCount() == 1 && ctor.getParameterTypes()[0].isInstance(player)) {
                ctor.setAccessible(true);
                return ctor.newInstance(player);
            }
        }
        return null;
    }
}
