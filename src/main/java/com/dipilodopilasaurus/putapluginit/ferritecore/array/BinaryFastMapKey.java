/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from FerriteCore (MIT) by malte0811 - blockstate neighbor and property lookup. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.ferritecore.array;

//? if >=26.1 {
/*import com.google.common.base.Preconditions;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.Property;

public record BinaryFastMapKey(int numValues, byte firstBitInValue, byte firstBitAfterValue) implements FastMapKey {

    public static BinaryFastMapKey create(int mapFactor, int numValues) {
        Preconditions.checkArgument(Mth.isPowerOfTwo(mapFactor));
        final int addedFactor = Mth.smallestEncompassingPowerOfTwo(numValues);
        Preconditions.checkState(numValues <= addedFactor);
        Preconditions.checkState(addedFactor < 2 * numValues);
        final int setBitInBaseFactor = Mth.log2(mapFactor);
        final int setBitInAddedFactor = Mth.log2(addedFactor);
        Preconditions.checkState(setBitInBaseFactor + setBitInAddedFactor <= 31);
        return new BinaryFastMapKey(
                numValues, (byte) setBitInBaseFactor, (byte) (setBitInBaseFactor + setBitInAddedFactor)
        );
    }

    @Override
    public int replaceIn(int mapIndex, int valueIndex) {
        if (valueIndex >= numValues) {
            return -1;
        }
        final int keepMask = ~lowestNBits(firstBitAfterValue) | lowestNBits(firstBitInValue);
        return (keepMask & mapIndex) | toPartialMapIndex(valueIndex);
    }

    @Override
    public int toPartialMapIndex(int internalIndex) {
        return internalIndex << firstBitInValue;
    }

    @Override
    public int getFactorToNext() {
        return 1 << (firstBitAfterValue - firstBitInValue);
    }

    @Override
    public int getIndexIn(int mapIndex) {
        return (mapIndex >> firstBitInValue) & lowestNBits((byte) (firstBitAfterValue - firstBitInValue));
    }

    private static int lowestNBits(byte n) {
        if (n >= Integer.SIZE) {
            return -1;
        } else {
            return (1 << n) - 1;
        }
    }
}
*///?}
