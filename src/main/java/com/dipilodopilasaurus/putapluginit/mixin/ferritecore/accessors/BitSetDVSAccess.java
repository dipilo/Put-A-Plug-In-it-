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

import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.BitSet;

@Mixin(BitSetDiscreteVoxelShape.class)
public interface BitSetDVSAccess extends DiscreteVSAccess {
    @Accessor("storage")
    BitSet papi$getStorage();

    @Accessor("xMin")
    int papi$getXMin();

    @Accessor("yMin")
    int papi$getYMin();

    @Accessor("zMin")
    int papi$getZMin();

    @Accessor("xMax")
    int papi$getXMax();

    @Accessor("yMax")
    int papi$getYMax();

    @Accessor("zMax")
    int papi$getZMax();
}
