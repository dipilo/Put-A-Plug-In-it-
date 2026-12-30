/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.mixin.modtarget;

import com.dipilodopilasaurus.putapluginit.modfix.ModTargetInstances;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hands each {@code LiquidRegions} to {@code YungsBetterCavesCacheFix}; no static field reaches them. */
@Pseudo
@Mixin(targets = "com.yungnickyoung.minecraft.bettercaves.worldgen.liquidregion.LiquidRegions", remap = false)
public class YungsBetterCavesLiquidRegionsMixin {
    @SuppressWarnings("java:S100") // papi$ is the required Mixin convention for injected members.
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void papi$registerInstance(CallbackInfo ci) {
        ModTargetInstances.register(ModTargetInstances.BETTER_CAVES_LIQUID_REGIONS, this);
    }
}
