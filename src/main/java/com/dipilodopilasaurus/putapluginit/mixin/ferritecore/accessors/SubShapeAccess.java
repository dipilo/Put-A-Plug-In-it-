/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from FerriteCore (MIT) by malte0811 - voxel-shape accessors. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.mixin.ferritecore.accessors;

import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import net.minecraft.world.phys.shapes.SubShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SubShape.class)
public interface SubShapeAccess extends DiscreteVSAccess {
    @Accessor("parent")
    DiscreteVoxelShape papi$getParent();

    @Accessor("startX")
    int papi$getStartX();

    @Accessor("startY")
    int papi$getStartY();

    @Accessor("startZ")
    int papi$getStartZ();

    @Accessor("endX")
    int papi$getEndX();

    @Accessor("endY")
    int papi$getEndY();

    @Accessor("endZ")
    int papi$getEndZ();
}
