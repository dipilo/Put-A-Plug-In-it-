/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the injection point, RecipeTransferButton's
 * constructor, and the weak-registry handover it performs there. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.mixin.modtarget;

import com.dipilodopilasaurus.putapluginit.modfix.ModTargetInstances;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hands every {@code RecipeTransferButton} JEI builds to {@link ModTargetInstances} so
 * {@code JeiTransferButtonFix} can release the menu it holds. No name here is remapped: a mod's own
 * members are the same in every environment, which is why {@code remap = false} is correct and
 * mandatory rather than a shortcut.
 */
@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipeTransferButton", remap = false)
public class JeiRecipeTransferButtonMixin {
    /** No descriptor: the constructor's signature differs across JEI versions, its name never does. */
    @SuppressWarnings("java:S100") // papi$ is the required Mixin convention for injected members.
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void papi$registerInstance(CallbackInfo ci) {
        ModTargetInstances.register(ModTargetInstances.JEI_TRANSFER_BUTTON, this);
    }
}
