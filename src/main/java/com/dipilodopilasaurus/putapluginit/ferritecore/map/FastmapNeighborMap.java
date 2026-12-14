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
/*import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableSet;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class FastmapNeighborMap<S> extends NeighborMapBase<S> {
    private final FastMapStateHolder<S> owner;

    public FastmapNeighborMap(FastMapStateHolder<S> owner) {
        this.owner = owner;
    }

    @Override
    public int size() {
        return owner.papi$getStateMap().numProperties();
    }

    @Override
    public boolean isEmpty() {
        return size() == 0;
    }

    @Override
    public boolean containsKey(Object key) {
        return owner.papi$getStateMap().getPropertySet().contains(key);
    }

    @Override
    public boolean containsValue(Object value) {
        return false;
    }

    @Override
    public S[] get(Object key) {
        if (containsKey(key)) {
            return buildNeighbors((Property<?>) key);
        } else {
            return null;
        }
    }

    @Override
    @NotNull
    public Set<Property<?>> keySet() {
        return owner.papi$getStateMap().getPropertySet();
    }

    @Override
    @NotNull
    public Collection<S[]> values() {
        ImmutableSet.Builder<S[]> builder = ImmutableSet.builder();
        for (Property<?> property : owner.papi$getStateMap().getPropertySet()) {
            builder.add(buildNeighbors(property));
        }
        return builder.build();
    }

    @Override
    @NotNull
    public Set<Entry<Property<?>, S[]>> entrySet() {
        ImmutableSet.Builder<Entry<Property<?>, S[]>> builder = ImmutableSet.builder();
        for (Property<?> property : owner.papi$getStateMap().getPropertySet()) {
            builder.add(new AbstractMap.SimpleEntry<>(property, buildNeighbors(property)));
        }
        return builder.build();
    }

    private <V extends Comparable<V>> S[] buildNeighbors(Property<V> prop) {
        S[] neighbors = (S[]) new Object[prop.getPossibleValues().size()];
        FastMapKey<V> key = Preconditions.checkNotNull(owner.papi$getStateMap().getKeyFor(prop));
        for (int i = 0; i < neighbors.length; ++i) {
            int neighborIndex = key.replaceIn(owner.papi$getStateIndex(), key.toPartialMapIndex(i));
            neighbors[i] = owner.papi$getStateMap().getStateByIndex(neighborIndex);
        }
        return neighbors;
    }
}
*///?}
