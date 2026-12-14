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

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ArrayVoxelShape.class)
public interface ArrayVSAccess extends VoxelShapeAccess {
    @Accessor("xs")
    DoubleList papi$getXs();

    @Accessor("ys")
    DoubleList papi$getYs();

    @Accessor("zs")
    DoubleList papi$getZs();

    @Accessor("xs")
    @Mutable
    void papi$setXs(DoubleList points);

    @Accessor("ys")
    @Mutable
    void papi$setYs(DoubleList points);

    @Accessor("zs")
    @Mutable
    void papi$setZs(DoubleList points);
}
