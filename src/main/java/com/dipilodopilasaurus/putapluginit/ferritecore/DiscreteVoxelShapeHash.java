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

import com.dipilodopilasaurus.putapluginit.mixin.ferritecore.accessors.BitSetDVSAccess;
import com.dipilodopilasaurus.putapluginit.mixin.ferritecore.accessors.DiscreteVSAccess;
import com.dipilodopilasaurus.putapluginit.mixin.ferritecore.accessors.SubShapeAccess;
import it.unimi.dsi.fastutil.Hash;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;

import java.util.Objects;

public final class DiscreteVoxelShapeHash implements Hash.Strategy<DiscreteVoxelShape> {
    public static final DiscreteVoxelShapeHash INSTANCE = new DiscreteVoxelShapeHash();

    private DiscreteVoxelShapeHash() {
    }

    @Override
    public int hashCode(DiscreteVoxelShape shape) {
        DiscreteVSAccess o = (DiscreteVSAccess) shape;
        int result = o.papi$getXSize();
        result = 31 * result + o.papi$getYSize();
        result = 31 * result + o.papi$getZSize();
        if (o instanceof SubShapeAccess sub) {
            result = 31 * result + sub.papi$getStartX();
            result = 31 * result + sub.papi$getStartY();
            result = 31 * result + sub.papi$getStartZ();
            result = 31 * result + sub.papi$getEndX();
            result = 31 * result + sub.papi$getEndY();
            result = 31 * result + sub.papi$getEndZ();
            return 31 * result + hashCode(sub.papi$getParent());
        } else if (o instanceof BitSetDVSAccess bits) {
            result = 31 * result + bits.papi$getXMin();
            result = 31 * result + bits.papi$getYMin();
            result = 31 * result + bits.papi$getZMin();
            result = 31 * result + bits.papi$getXMax();
            result = 31 * result + bits.papi$getYMax();
            result = 31 * result + bits.papi$getZMax();
            return 31 * result + Objects.hashCode(bits.papi$getStorage());
        }
        return 31 * result + Objects.hashCode(o);
    }

    @Override
    public boolean equals(DiscreteVoxelShape left, DiscreteVoxelShape right) {
        if (left == right) {
            return true;
        }
        if (left == null || right == null || left.getClass() != right.getClass()) {
            return false;
        }
        DiscreteVSAccess a = (DiscreteVSAccess) left;
        DiscreteVSAccess b = (DiscreteVSAccess) right;
        if (a.papi$getXSize() != b.papi$getXSize() || a.papi$getYSize() != b.papi$getYSize()
                || a.papi$getZSize() != b.papi$getZSize()) {
            return false;
        }
        if (a instanceof SubShapeAccess subA) {
            SubShapeAccess subB = (SubShapeAccess) b;
            return subA.papi$getStartX() == subB.papi$getStartX()
                    && subA.papi$getStartY() == subB.papi$getStartY()
                    && subA.papi$getStartZ() == subB.papi$getStartZ()
                    && subA.papi$getEndX() == subB.papi$getEndX()
                    && subA.papi$getEndY() == subB.papi$getEndY()
                    && subA.papi$getEndZ() == subB.papi$getEndZ()
                    && equals(subA.papi$getParent(), subB.papi$getParent());
        } else if (a instanceof BitSetDVSAccess bitsA) {
            BitSetDVSAccess bitsB = (BitSetDVSAccess) b;
            return bitsA.papi$getXMin() == bitsB.papi$getXMin()
                    && bitsA.papi$getYMin() == bitsB.papi$getYMin()
                    && bitsA.papi$getZMin() == bitsB.papi$getZMin()
                    && bitsA.papi$getXMax() == bitsB.papi$getXMax()
                    && bitsA.papi$getYMax() == bitsB.papi$getYMax()
                    && bitsA.papi$getZMax() == bitsB.papi$getZMax()
                    && bitsA.papi$getStorage().equals(bitsB.papi$getStorage());
        }
        return left.equals(right);
    }
}
