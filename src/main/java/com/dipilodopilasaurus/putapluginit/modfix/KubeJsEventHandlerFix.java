/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the target, KubeJS' server event
 * handlers still holding the stopped server's scripts. See NOTICE.md.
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
 * Drops the server-script listeners KubeJS leaves registered on its own event handlers when a server
 * stops, each of which closes over the script context of the server that is going away.
 *
 * <p>Reflection throughout, because the chain is all KubeJS' own: the {@code ServerEvents} group, the
 * handler map it exposes, and each handler's {@code clear} taking KubeJS' {@code ScriptType.SERVER}.
 * Two package names are probed - the group moved from {@code bindings.event} to
 * {@code plugin.builtin.event} - and a version with neither resolves nothing.
 *
 * <p>Upstream also clears the script manager's Rhino context through a Mixin and an accessor
 * interface on KubeJS' own class. That half is not here: it needs an injected member on a mod class
 * that PAPI has no way to reach by reflection, and the listener half is what keeps the scripts alive.
 */
final class KubeJsEventHandlerFix {
    private static final String MODID = "kubejs";

    /** Newest first; a version has one of these, never both. */
    private static final String[] SERVER_EVENTS = {
            "dev.latvian.mods.kubejs.plugin.builtin.event.ServerEvents",
            "dev.latvian.mods.kubejs.bindings.event.ServerEvents",
    };

    private static final String SCRIPT_TYPE = "dev.latvian.mods.kubejs.script.ScriptType";

    private KubeJsEventHandlerFix() {
    }

    static void onServerStopped() {
        if (!Config.isKubeJsClearServerEventHandlersEnabled() || !ModFixReflection.isModLoaded(MODID)) {
            return;
        }
        Object serverScripts = scriptTypeServer();
        if (serverScripts == null) {
            return;
        }
        for (String owner : SERVER_EVENTS) {
            clearHandlersOf(ModFixReflection.findClass(owner), serverScripts);
        }
    }

    private static void clearHandlersOf(Class<?> owner, Object serverScripts) {
        Field group = ModFixReflection.declaredField(owner, "GROUP");
        try {
            Object handlers = group == null ? null : invokeNoArg(group.get(null), "getHandlers");
            if (handlers instanceof Map<?, ?> byName) {
                byName.values().forEach(handler -> clearHandler(handler, serverScripts));
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A version that renamed the group or its accessor: nothing reachable to clear.
        }
    }

    private static void clearHandler(Object handler, Object serverScripts) {
        Method clear = handler == null
                ? null
                : ModFixReflection.oneArgInHierarchy(handler.getClass(), "clear", serverScripts);
        if (clear == null) {
            return;
        }
        try {
            clear.invoke(handler, serverScripts);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // One handler refusing to clear must not stop the rest.
        }
    }

    /** KubeJS' own enum constant, so naming it is safe - a mod's members are never remapped. */
    private static Object scriptTypeServer() {
        Field constant = ModFixReflection.declaredField(ModFixReflection.findClass(SCRIPT_TYPE), "SERVER");
        try {
            return constant == null ? null : constant.get(null);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Object invokeNoArg(Object target, String name) throws ReflectiveOperationException {
        Method method = target == null ? null : ModFixReflection.noArgInHierarchy(target.getClass(), name);
        return method == null ? null : method.invoke(target);
    }
}
