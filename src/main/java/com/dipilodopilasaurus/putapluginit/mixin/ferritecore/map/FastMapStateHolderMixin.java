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
package com.dipilodopilasaurus.putapluginit.mixin.ferritecore.map;

//? if >=1.21.2 && <26.1 {
/*import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import com.dipilodopilasaurus.putapluginit.ferritecore.map.FastMapStateHolder;
import com.dipilodopilasaurus.putapluginit.ferritecore.map.FastMap;
import com.dipilodopilasaurus.putapluginit.ferritecore.map.StateHolderImpl;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Map;

@Mixin(StateHolder.class)
public abstract class FastMapStateHolderMixin<O, S> implements FastMapStateHolder<S> {
    @Mutable
    @Shadow
    @Final
    private Reference2ObjectArrayMap<Property<?>, Comparable<?>> values;
    @Shadow
    private Map<Property<?>, S[]> neighbours;

    @Shadow @Final protected O owner;
    @Unique
    private int papi$globalTableIndex;
    @Unique
    private FastMap<S> papi$globalTable;

    /^*
     * @author malte0811
     * @reason Neighbor lookup goes through the shared FastMap instead of the per-state table.
     ^/
    @Overwrite
    @SuppressWarnings("unchecked")
    private <T extends Comparable<T>, V extends T> S setValueInternal(
            Property<T> property, V newValue, Comparable<?> oldValue
    ) {
        if (oldValue.equals(newValue)) {
            return (S)this;
        } else {
            S newState = papi$globalTable.with(papi$globalTableIndex, property, newValue);
            if (newState == null) {
                throw new IllegalArgumentException(
                        "Cannot set property " + property + " to " + newValue + " on " + this.owner + ", it is not an allowed value"
                );
            } else {
                return newState;
            }
        }
    }

    /^*
     * @author malte0811
     * @reason Replaces the per-state neighbor table, which is what costs the memory.
     ^/
    @Overwrite
    public void populateNeighbours(Map<Map<Property<?>, Comparable<?>>, S> states) {
        StateHolderImpl.populateNeighbors(states, this);
    }

    @Override
    public FastMap<S> papi$getStateMap() {
        return papi$globalTable;
    }

    @Override
    public int papi$getStateIndex() {
        return papi$globalTableIndex;
    }

    @Override
    public Reference2ObjectMap<Property<?>, Comparable<?>> papi$getVanillaPropertyMap() {
        return values;
    }

    @Override
    public void papi$replacePropertyMap(Reference2ObjectMap<Property<?>, Comparable<?>> newMap) {
        values = (Reference2ObjectArrayMap<Property<?>, Comparable<?>>) newMap;
    }

    @Override
    public void papi$setStateMap(FastMap<S> newValue) {
        papi$globalTable = newValue;
    }

    @Override
    public void papi$setStateIndex(int newValue) {
        papi$globalTableIndex = newValue;
    }

    @Override
    public void papi$setNeighborMap(Map<Property<?>, S[]> table) {
        neighbours = table;
    }

    @Override
    public Map<Property<?>, S[]> papi$getNeighborMap() {
        return neighbours;
    }
}
*///?}
