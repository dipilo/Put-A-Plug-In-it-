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
package com.dipilodopilasaurus.putapluginit.ferritecore.map;

//? if >=1.21.2 && <26.1 {
/*import net.minecraft.world.level.block.state.properties.Property;

public abstract class FastMapKey<T extends Comparable<T>> {
    private final Property<T> property;

    protected FastMapKey(Property<T> property) {
        this.property = property;
    }

    public abstract T getValue(int mapIndex);

    public final int replaceIn(int mapIndex, Comparable<?> newValue) {
        final int newPartialIndex = toPartialMapIndex(newValue);
        if (newPartialIndex < 0) {
            return -1;
        } else {
            return replaceIn(mapIndex, newPartialIndex);
        }
    }

    public abstract int replaceIn(int mapIndex, int newPartialIndex);

    public final int toPartialMapIndex(Comparable<?> value) {
        final int internalIndex = property.getInternalIndex((T) value);
        if (internalIndex < 0 || internalIndex >= numValues()) {
            return -1;
        } else {
            return toPartialMapIndex(internalIndex);
        }
    }

    public abstract int toPartialMapIndex(int valueIndex);

    abstract int getFactorToNext();

    public final int numValues() {
        return property.getPossibleValues().size();
    }

    public final Property<T> getProperty() {
        return property;
    }

    protected final T byInternalIndex(int internalIndex) {
        return property.getPossibleValues().get(internalIndex);
    }
}
*///?}
