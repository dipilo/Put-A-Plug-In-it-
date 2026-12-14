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
import com.google.common.collect.Table;
//? if >=1.20.5 {
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
//?}
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Map;

public interface FastMapStateHolder<S> {
    FastMap<S> papi$getStateMap();

    void papi$setStateMap(FastMap<S> newValue);

    int papi$getStateIndex();

    void papi$setStateIndex(int newValue);

    Map<Property<?>, Comparable<?>> papi$getVanillaPropertyMap();

    //? if >=1.20.5 {
    void papi$replacePropertyMap(Reference2ObjectMap<Property<?>, Comparable<?>> newMap);
    //?}

    void papi$setNeighborTable(Table<Property<?>, Comparable<?>, S> table);

    Table<Property<?>, Comparable<?>, S> papi$getNeighborTable();
}
//?}
