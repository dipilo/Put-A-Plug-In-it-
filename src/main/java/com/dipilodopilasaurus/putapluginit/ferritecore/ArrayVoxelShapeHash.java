/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from FerriteCore (MIT) by malte0811 - voxel-shape hashing. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.ferritecore;

import com.dipilodopilasaurus.putapluginit.mixin.ferritecore.accessors.ArrayVSAccess;
import it.unimi.dsi.fastutil.Hash;

import java.util.Objects;

public final class ArrayVoxelShapeHash implements Hash.Strategy<ArrayVSAccess> {
    public static final ArrayVoxelShapeHash INSTANCE = new ArrayVoxelShapeHash();

    private ArrayVoxelShapeHash() {
    }

    @Override
    public int hashCode(ArrayVSAccess o) {
        return 31 * Objects.hash(o.papi$getXs(), o.papi$getYs(), o.papi$getZs())
                + DiscreteVoxelShapeHash.INSTANCE.hashCode(o.papi$getShape());
    }

    @Override
    public boolean equals(ArrayVSAccess a, ArrayVSAccess b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return Objects.equals(a.papi$getXs(), b.papi$getXs())
                && Objects.equals(a.papi$getYs(), b.papi$getYs())
                && Objects.equals(a.papi$getZs(), b.papi$getZs())
                && DiscreteVoxelShapeHash.INSTANCE.equals(a.papi$getShape(), b.papi$getShape());
    }
}
