/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the target, EMI Loot's
 * EntityEmiStack holding the entity it displays. See NOTICE.md.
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

/** Both package names, since EMI Loot moved the class into {@code util.stack}; only one ever exists. */
@Pseudo
@Mixin(targets = {
        "fzzyhmstrs.emi_loot.util.stack.EntityEmiStack",
        "fzzyhmstrs.emi_loot.util.EntityEmiStack",
}, remap = false)
public class EmiLootEntityStackMixin {
    /** No descriptor: both constructors take a remapped entity type, which cannot be named here. */
    @SuppressWarnings("java:S100") // papi$ is the required Mixin convention for injected members.
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void papi$registerInstance(CallbackInfo ci) {
        ModTargetInstances.register(ModTargetInstances.EMI_LOOT_ENTITY_STACK, this);
    }
}
