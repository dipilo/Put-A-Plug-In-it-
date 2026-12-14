/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the target, Athena's retained
 * block-state JSON getter, and the ModernFix guard on it. See NOTICE.md.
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

/**
 * Releases the getter Athena keeps over every loaded block-state JSON, which is a method reference
 * onto the model bakery's own map and so pins that map for the rest of the session.
 *
 * <p>Athena sets it while models are baked and reads it only from there, so it is dead weight
 * afterwards - unless something bakes models later, which is what the ModernFix guard below is for.
 * PAPI releases on the world change rather than at the end of the reload, so the getter outlives
 * baking by as long as the client sits on the title screen: later than upstream, and the later the
 * release, the smaller the chance of taking the getter away from a model that still wants it.
 *
 * <p>Both class names are probed. The getter moved from {@code AthenaDataLoader} to
 * {@code AthenaResourceLoader} in 1.21, and Athena dropped it entirely in 1.21.3 by copying the
 * data in instead - so on 1.21.3 and up neither resolves and the fix is correctly inert.
 */
final class AthenaModelJsonFix {
    private static final String MODID = "athena";

    /** Newest first; a version has one of these, never both. */
    private static final String[] OWNERS = {
            "earth.terrarium.athena.impl.loading.AthenaResourceLoader",
            "earth.terrarium.athena.impl.loading.AthenaDataLoader",
    };

    private static final String MODERNFIX = "modernfix";
    private static final String MODERNFIX_PLUGIN = "org.embeddedt.modernfix.core.ModernFixMixinPlugin";

    /**
     * ModernFix resolves an option by walking the dotted prefixes of this string, so what answers is
     * the {@code perf.dynamic_resources} rule and the leaf class need not still exist - it does not,
     * above 1.21.1.
     */
    private static final String DYNAMIC_RESOURCES = "perf.dynamic_resources.BlockModelShaperMixin";

    private AthenaModelJsonFix() {
    }

    static void onClientWorldChange() {
        if (!Config.isAthenaReleaseModelJsonGetterEnabled() || !ModFixReflection.isModLoaded(MODID)) {
            return;
        }
        if (modelsMayBakeLater()) {
            return;
        }
        for (String owner : OWNERS) {
            releaseGetterOn(ModFixReflection.findClass(owner));
        }
    }

    /** Athena null-guards the getter it reads, on both class names, so handing it null is safe. */
    private static void releaseGetterOn(Class<?> owner) {
        Method setter = owner == null ? null : ModFixReflection.oneArgInHierarchy(owner, "setGetter", null);
        if (setter == null) {
            return;
        }
        try {
            setter.invoke(null, (Object) null);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A version that made the setter an instance method: nothing to release from here.
        }
    }

    /**
     * Whether ModernFix's dynamic resources are on, which defers baking into the world and makes the
     * getter live rather than stale. Unreadable internals count as on: taking the getter away from a
     * mod that still bakes models breaks block rendering, which is worse than keeping the leak.
     */
    private static boolean modelsMayBakeLater() {
        if (!ModFixReflection.isModLoaded(MODERNFIX)) {
            return false;
        }
        Field instance = ModFixReflection.declaredField(ModFixReflection.findClass(MODERNFIX_PLUGIN), "instance");
        if (instance == null) {
            return true;
        }
        try {
            Object plugin = instance.get(null);
            Method probe = plugin == null
                    ? null
                    : ModFixReflection.oneArgInHierarchy(plugin.getClass(), "isOptionEnabled", DYNAMIC_RESOURCES);
            return probe == null || Boolean.TRUE.equals(probe.invoke(plugin, DYNAMIC_RESOURCES));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return true;
        }
    }
}
