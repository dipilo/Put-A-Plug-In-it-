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
import com.google.common.collect.Tables;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class FastmapNeighborTable<S> extends NeighborTableBase<S> {
    private final FastMapStateHolder<S> owner;

    public FastmapNeighborTable(FastMapStateHolder<S> owner) {
        this.owner = owner;
    }

    @Override
    public boolean contains(@Nullable Object rowKey, @Nullable Object columnKey) {
        if (!(columnKey instanceof Comparable<?>) || !(rowKey instanceof Property<?> rowProperty)) {
            return false;
        }
        Comparable<?> valueInState = owner.papi$getStateMap().getValue(owner.papi$getStateIndex(), rowProperty);
        if (valueInState == null || valueInState.equals(columnKey)) {
            return false;
        } else {
            return rowProperty.getPossibleValues().contains(columnKey);
        }
    }

    @Override
    public boolean containsRow(@Nullable Object rowKey) {
        if (!(rowKey instanceof Property<?> rowProperty)) {
            return false;
        } else {
            return owner.papi$getStateMap().getValue(owner.papi$getStateIndex(), rowProperty) != null;
        }
    }

    @Override
    public boolean containsColumn(@Nullable Object columnKey) {
        FastMap<S> map = owner.papi$getStateMap();
        for (int i = 0; i < map.numProperties(); ++i) {
            Map.Entry<Property<?>, Comparable<?>> entry = map.getEntry(i, owner.papi$getStateIndex());
            if (!entry.getValue().equals(columnKey) && entry.getKey().getPossibleValues().contains(columnKey)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean containsValue(@Nullable Object value) {
        if (value == null) {
            return false;
        }
        final FastMap<S> map = owner.papi$getStateMap();
        for (int propIndex = 0; propIndex < map.numProperties(); ++propIndex) {
            if (isNeighbor(map.getKey(propIndex).getProperty(), value)) {
                return true;
            }
        }
        return false;
    }

    private <T extends Comparable<T>> boolean isNeighbor(Property<T> prop, Object potentialNeighbor) {
        final FastMap<S> map = owner.papi$getStateMap();
        final T valueInState = map.getValue(owner.papi$getStateIndex(), prop);
        for (final T neighborValue : prop.getPossibleValues()) {
            if (neighborValue.equals(valueInState)) {
                continue;
            }
            final S neighbor = map.with(owner.papi$getStateIndex(), prop, valueInState);
            if (potentialNeighbor.equals(neighbor)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public S get(@Nullable Object rowKey, @Nullable Object columnKey) {
        if (!(rowKey instanceof Property<?> rowProperty) || !(columnKey instanceof Comparable<?> colComparable)) {
            return null;
        }
        return owner.papi$getStateMap().with(owner.papi$getStateIndex(), rowProperty, colComparable);
    }

    @Override
    public boolean isEmpty() {
        return owner.papi$getStateMap().isSingleState();
    }

    @Override
    public int size() {
        int numNeighbors = 0;
        for (int i = 0; i < owner.papi$getStateMap().numProperties(); ++i) {
            numNeighbors += owner.papi$getStateMap().getKey(i).numValues();
        }
        return numNeighbors;
    }

    @Override
    public Map<Comparable<?>, S> row(@NotNull Property<?> rowKey) {
        final Map<Comparable<?>, S> rowMap = new HashMap<>();
        final Comparable<?> contained = owner.papi$getStateMap().getValue(owner.papi$getStateIndex(), rowKey);
        for (Comparable<?> val : rowKey.getPossibleValues()) {
            if (!val.equals(contained)) {
                rowMap.put(val, owner.papi$getStateMap().with(owner.papi$getStateIndex(), rowKey, val));
            }
        }
        return rowMap;
    }

    @Override
    public Map<Property<?>, S> column(@NotNull Comparable<?> columnKey) {
        final FastMap<S> map = owner.papi$getStateMap();
        final int index = owner.papi$getStateIndex();
        final Map<Property<?>, S> rowMap = new HashMap<>();
        for (int i = 0; i < map.numProperties(); ++i) {
            final Property<?> rowKey = map.getKey(i).getProperty();
            final Comparable<?> contained = map.getValue(index, rowKey);
            for (Comparable<?> val : rowKey.getPossibleValues()) {
                if (!val.equals(contained) && val.equals(columnKey)) {
                    rowMap.put(rowKey, map.with(index, rowKey, val));
                }
            }
        }
        return rowMap;
    }

    @Override
    public Set<Cell<Property<?>, Comparable<?>, S>> cellSet() {
        final FastMap<S> map = owner.papi$getStateMap();
        final int index = owner.papi$getStateIndex();
        final Set<Cell<Property<?>, Comparable<?>, S>> rowMap = new HashSet<>();
        for (int i = 0; i < map.numProperties(); ++i) {
            final Property<?> rowKey = map.getKey(i).getProperty();
            final Comparable<?> contained = map.getValue(index, rowKey);
            for (Comparable<?> val : rowKey.getPossibleValues()) {
                if (!val.equals(contained)) {
                    rowMap.add(Tables.immutableCell(rowKey, val, map.with(index, rowKey, val)));
                }
            }
        }
        return rowMap;
    }

    @Override
    public Set<Property<?>> rowKeySet() {
        return owner.papi$getVanillaPropertyMap().keySet();
    }

    @Override
    public Set<Comparable<?>> columnKeySet() {
        final FastMap<S> map = owner.papi$getStateMap();
        final Set<Comparable<?>> rowMap = new HashSet<>();
        for (int i = 0; i < map.numProperties(); ++i) {
            final Property<?> rowKey = map.getKey(i).getProperty();
            final Comparable<?> contained = map.getValue(owner.papi$getStateIndex(), rowKey);
            for (Comparable<?> val : rowKey.getPossibleValues()) {
                if (!val.equals(contained)) {
                    rowMap.add(val);
                }
            }
        }
        return rowMap;
    }

    @Override
    public Collection<S> values() {
        final FastMap<S> map = owner.papi$getStateMap();
        final int index = owner.papi$getStateIndex();
        final Set<S> rowMap = new HashSet<>();
        for (int i = 0; i < map.numProperties(); ++i) {
            final Property<?> rowKey = map.getKey(i).getProperty();
            final Comparable<?> contained = map.getValue(index, rowKey);
            for (Comparable<?> val : rowKey.getPossibleValues()) {
                if (!val.equals(contained)) {
                    rowMap.add(map.with(index, rowKey, val));
                }
            }
        }
        return rowMap;
    }

    @Override
    public Map<Property<?>, Map<Comparable<?>, S>> rowMap() {
        final FastMap<S> map = owner.papi$getStateMap();
        final Map<Property<?>, Map<Comparable<?>, S>> rowMap = new HashMap<>();
        for (int i = 0; i < map.numProperties(); ++i) {
            final Property<?> rowKey = map.getKey(i).getProperty();
            rowMap.put(rowKey, row(rowKey));
        }
        return rowMap;
    }

    @Override
    public Map<Comparable<?>, Map<Property<?>, S>> columnMap() {
        final Map<Property<?>, Map<Comparable<?>, S>> rowMap = rowMap();
        Map<Comparable<?>, Map<Property<?>, S>> colMap = new HashMap<>();
        for (Map.Entry<Property<?>, Map<Comparable<?>, S>> entry : rowMap.entrySet()) {
            for (Map.Entry<Comparable<?>, S> innerEntry : entry.getValue().entrySet()) {
                colMap.computeIfAbsent(innerEntry.getKey(), $ -> new HashMap<>())
                        .put(entry.getKey(), innerEntry.getValue());
            }
        }
        return colMap;
    }
}
//?}
