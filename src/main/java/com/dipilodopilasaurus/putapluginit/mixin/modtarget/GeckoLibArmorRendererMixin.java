/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the target, GeoArmorRenderer's
 * per-renderer currentEntity. See NOTICE.md.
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
 * Hands every {@code GeoArmorRenderer} GeckoLib builds to {@link ModTargetInstances} so
 * {@code GeckoLibAnimatableFix} can drop the entity it last rendered.
 *
 * <p>There is no static registry of renderer instances to reach them through, which is what kept
 * this one fix of the three GeckoLib ones unported. Registering from the constructor is the whole
 * job; the release is reflection from the world-change transition, as everywhere else.
 *
 * <p>Nothing here is remapped and nothing is {@code @Shadow}n. Upstream reaches {@code currentEntity}
 * with a {@code @Shadow} whose type is {@code net.minecraft.world.entity.Entity} - a Minecraft
 * descriptor under a class-wide {@code remap = false}, which binds on NeoForge alone.
 */
@Pseudo
@Mixin(targets = "software.bernie.geckolib.renderer.GeoArmorRenderer", remap = false)
public class GeckoLibArmorRendererMixin {
    /** No descriptor: the constructor's parameters differ across GeckoLib 4.x, its name never does. */
    @SuppressWarnings("java:S100") // papi$ is the required Mixin convention for injected members.
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void papi$registerInstance(CallbackInfo ci) {
        ModTargetInstances.register(ModTargetInstances.GECKOLIB_ARMOR_RENDERER, this);
    }
}
