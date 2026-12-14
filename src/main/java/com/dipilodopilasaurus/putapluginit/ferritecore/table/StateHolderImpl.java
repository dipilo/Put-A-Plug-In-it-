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
import com.google.common.collect.ImmutableTable;
import net.minecraft.world.level.block.state.properties.Property;
//? if >=1.20.5 {
import com.dipilodopilasaurus.putapluginit.ferritecore.FerriteCoreOptions;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMaps;
//?}

import java.util.Map;

public final class StateHolderImpl {
    // Consecutive calls come from one StateDefinition, so its states share the map built for the first.
    private static final ThreadLocal<Map<Map<Property<?>, Comparable<?>>, ?>> LAST_STATE_MAP = new ThreadLocal<>();
    private static final ThreadLocal<FastMap<?>> LAST_FAST_STATE_MAP = new ThreadLocal<>();

    private StateHolderImpl() {
    }

    @SuppressWarnings("unchecked")
    public static <S> void populateNeighbors(Map<Map<Property<?>, Comparable<?>>, S> states, FastMapStateHolder<S> holder) {
        if (states.size() == 1) {
            holder.papi$setNeighborTable(ImmutableTable.of());
            //? if >=1.20.5 {
            holder.papi$replacePropertyMap(Reference2ObjectMaps.emptyMap());
            //?}
            return;
        }
        if (holder.papi$getNeighborTable() != null) {
            throw new IllegalStateException();
        } else if (states == LAST_STATE_MAP.get()) {
            holder.papi$setStateMap((FastMap<S>) LAST_FAST_STATE_MAP.get());
        } else {
            LAST_STATE_MAP.set(states);
            FastMap<S> globalTable = new FastMap<>(holder.papi$getVanillaPropertyMap().keySet(), states);
            holder.papi$setStateMap(globalTable);
            LAST_FAST_STATE_MAP.set(globalTable);
        }
        int index = holder.papi$getStateMap().getIndexOf(holder.papi$getVanillaPropertyMap());
        holder.papi$setStateIndex(index);
        //? if >=1.20.5 {
        if (FerriteCoreOptions.isEnabled(FerriteCoreOptions.PROPERTY_MAP)) {
            holder.papi$replacePropertyMap(new FastMapEntryMap(holder));
        }
        //?}
        holder.papi$setNeighborTable(new FastmapNeighborTable<>(holder));
    }
}
//?}
