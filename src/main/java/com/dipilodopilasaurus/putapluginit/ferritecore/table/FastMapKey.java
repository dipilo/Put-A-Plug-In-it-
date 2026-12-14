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
package com.dipilodopilasaurus.putapluginit.ferritecore.table;

//? if <1.21.2 {
import net.minecraft.world.level.block.state.properties.Property;

public abstract class FastMapKey<T extends Comparable<T>> {
    private final PropertyIndexer<T> indexer;

    protected FastMapKey(Property<T> property) {
        this.indexer = PropertyIndexer.makeIndexer(property);
    }

    public abstract T getValue(int mapIndex);

    abstract int replaceIn(int mapIndex, Comparable<?> newValue);

    abstract int toPartialMapIndex(Comparable<?> value);

    abstract int getFactorToNext();

    public final int numValues() {
        return indexer.numValues();
    }

    public final Property<T> getProperty() {
        return indexer.getProperty();
    }

    protected final int getInternalIndex(Comparable<?> value) {
        return indexer.toIndex((T) value);
    }

    protected final T byInternalIndex(int internalIndex) {
        return indexer.byIndex(internalIndex);
    }
}
//?}
