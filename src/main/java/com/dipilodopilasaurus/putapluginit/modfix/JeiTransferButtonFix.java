/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the leak identified in
 * leaks/client/mods/jei/UntrackedIssue003. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.modfix;

import com.dipilodopilasaurus.putapluginit.Config;

import java.lang.reflect.Field;

/**
 * JEI: on client world change, releases the container menu each {@code RecipeTransferButton} holds.
 *
 * <p>The button caches the menu it was last updated against, so a button left behind by a closed
 * recipe GUI pins that menu, its slots and through them the player and level. Buttons are reachable
 * from no static field of JEI's, so {@code JeiRecipeTransferButtonMixin} registers them instead.
 *
 * <p>Nulls the field rather than calling {@code update(null, null)} as upstream does. That method
 * recomputes the transfer error through {@code Internal.getJeiRuntime()}, which is exactly what a
 * world change is tearing down; the field write frees the same menu and cannot reach into JEI at a
 * moment JEI is not ready for it. JEI's own {@code create}/{@code update} path refills the field for
 * any button still on screen.
 *
 * <p>Probed, never version-gated: {@code parentContainer} exists on the JEI lines that cache the
 * menu, is absent on the two that take it as a parameter instead (1.19.4, 1.20.4), and is gone
 * entirely once JEI replaced the class with {@code RecipeTransferButtonController}, which reads the
 * menu live and so never leaked. A JEI without the field is a no-op, not a failure.
 */
final class JeiTransferButtonFix {
    private static final String MODID = "jei";
    private static final String PARENT_CONTAINER_FIELD = "parentContainer";

    private static volatile boolean triedInit;
    private static volatile boolean available;

    private JeiTransferButtonFix() {
    }

    static void onClientWorldChange() {
        if (!Config.isJeiReleaseTransferButtonMenuEnabled()) {
            return;
        }
        initIfNeeded();
        if (!available) {
            return;
        }
        ModTargetInstances.forEach(ModTargetInstances.JEI_TRANSFER_BUTTON, JeiTransferButtonFix::release);
    }

    private static void initIfNeeded() {
        if (triedInit) {
            return;
        }
        triedInit = true;
        available = ModFixReflection.isModLoaded(MODID);
    }

    /**
     * Resolved per instance, not cached: the mixin binds by class name, so a JEI that subclasses or
     * relocates the button can hand over instances of more than one class.
     */
    private static void release(Object button) {
        Field field = ModFixReflection.declaredField(button.getClass(), PARENT_CONTAINER_FIELD);
        if (field == null) {
            return;
        }
        try {
            field.set(button, null);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A JEI that made the field final or primitive: nothing to release, nothing to report.
        }
    }
}
