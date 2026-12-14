/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the target, SpellSelectionManager's
 * retained player (iron431/Irons-Spells-n-Spellbooks#556). See NOTICE.md.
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

@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.api.magic.SpellSelectionManager", remap = false)
public class IronsSpellbooksSpellSelectionMixin {
    /** No descriptor: the constructor takes a remapped player type, which cannot be named here. */
    @SuppressWarnings("java:S100") // papi$ is the required Mixin convention for injected members.
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void papi$registerInstance(CallbackInfo ci) {
        ModTargetInstances.register(ModTargetInstances.IRONS_SPELL_SELECTION, this);
    }
}
