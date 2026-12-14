/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from FerriteCore (MIT) by malte0811 - blockstate cache deduplication. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.ferritecore;

import com.dipilodopilasaurus.putapluginit.mixin.ferritecore.accessors.ArrayVSAccess;
import it.unimi.dsi.fastutil.booleans.BooleanArrays;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.function.Function;

public final class BlockStateCacheDedup {
    private static final Map<ArrayVSAccess, ArrayVSAccess> COLLISION_SHAPES =
            new Object2ObjectOpenCustomHashMap<>(ArrayVoxelShapeHash.INSTANCE);
    private static final Map<boolean[], boolean[]> FACE_STURDY =
            new Object2ObjectOpenCustomHashMap<>(BooleanArrays.HASH_STRATEGY);

    private BlockStateCacheDedup() {
    }

    // Integrated server and client can both rebuild block caches at once.
    public static synchronized VoxelShape collisionShape(VoxelShape shape) {
        if (!(shape instanceof ArrayVSAccess access)) {
            return shape;
        }
        ArrayVSAccess canonical = COLLISION_SHAPES.computeIfAbsent(access, Function.identity());
        replaceInternals(canonical, access);
        return (VoxelShape) canonical;
    }

    public static synchronized boolean[] faceSturdy(boolean[] faceSturdy) {
        return faceSturdy == null ? null : FACE_STURDY.computeIfAbsent(faceSturdy, Function.identity());
    }

    // Mods keep their own copy of the same shape, so the duplicate's arrays are swapped for the canonical ones too.
    private static void replaceInternals(ArrayVSAccess keep, ArrayVSAccess replace) {
        if (keep == replace) {
            return;
        }
        replace.papi$setXs(keep.papi$getXs());
        replace.papi$setYs(keep.papi$getYs());
        replace.papi$setZs(keep.papi$getZs());
        replace.papi$setFaces(keep.papi$getFaces());
        replace.papi$setShape(keep.papi$getShape());
    }
}
