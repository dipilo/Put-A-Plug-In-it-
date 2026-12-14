/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the target, NeoForge's stale
 * per-event listener caches (neoforged/Bus#1486). See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.modfix;

import com.dipilodopilasaurus.putapluginit.Config;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * Forces NeoForge's event bus to rebuild the per-event listener arrays it has marked dirty, so the
 * ones holding unregistered listeners are dropped instead of surviving until the next dispatch.
 *
 * <p>A listener removed between worlds only sets a {@code rebuild} flag; the cached array keeps it,
 * and an event nobody fires again never clears it. Asking for the listeners is what rebuilds them.
 *
 * <p>Entirely reflective and NeoForge-only: every other loader, and a NeoForge version that moved
 * these internals, resolves nothing and the fix does not run.
 */
final class NeoForgeListenerCacheFix {
    private static final String NEOFORGE = "net.neoforged.neoforge.common.NeoForge";

    private NeoForgeListenerCacheFix() {
    }

    static void onServerStopped() {
        if (!Config.isNeoForgeRebuildListenerCachesOnServerStopEnabled()) {
            return;
        }
        try {
            rebuildDirtyLists(gameBus());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // Another loader, or a NeoForge version that renamed its bus internals.
        }
    }

    private static Object gameBus() throws ReflectiveOperationException {
        Class<?> neoForge = ModFixReflection.findClass(NEOFORGE);
        if (neoForge == null) {
            return null;
        }
        Field bus = ModFixReflection.declaredField(neoForge, "EVENT_BUS");
        return bus == null ? null : bus.get(null);
    }

    private static void rebuildDirtyLists(Object bus) throws ReflectiveOperationException {
        Field lists = bus == null ? null : ModFixReflection.fieldInHierarchy(bus.getClass(), "listenerLists");
        Object locker = lists == null ? null : lists.get(bus);
        Method readMap = locker == null ? null : ModFixReflection.noArgInHierarchy(locker.getClass(), "getReadMap");
        if (readMap == null || !(readMap.invoke(locker) instanceof Map<?, ?> byEvent)) {
            return;
        }
        for (Object list : byEvent.values()) {
            rebuildIfDirty(list);
        }
    }

    private static void rebuildIfDirty(Object list) throws ReflectiveOperationException {
        Field dirty = list == null ? null : ModFixReflection.fieldInHierarchy(list.getClass(), "rebuild");
        if (dirty == null || !dirty.getBoolean(list)) {
            return;
        }
        Method getListeners = ModFixReflection.noArgInHierarchy(list.getClass(), "getListeners");
        if (getListeners != null) {
            getListeners.invoke(list);
        }
    }
}
