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
/*import com.dipilodopilasaurus.putapluginit.mixin.ferritecore.array.StateHolderAccess;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Collection;

public final class FastMapStateHolderImpl {
    private FastMapStateHolderImpl() {
    }

    @SuppressWarnings("unchecked")
    public static <S extends StateHolder<?, S>> void initializeFastMap(Collection<S> states) {
        S someState = states.iterator().next();
        FastMap<S> mainMap = new FastMap<>(((StateHolderAccess) someState).papi$getPropertyKeys());
        for (var entry : states) {
            final int index = mainMap.insertAtIndex(entry, S::getValue);
            ((FastMapStateHolder<S>) entry).papi$setStateMap(mainMap, index);
        }
    }

    public static Comparable<?> getPropertyValue(
            Comparable<?>[] vanillaValues, FastMap<?> fastMap, int fastMapIndex, int propertyIndex
    ) {
        // Non-null until the FastMap exists, and always when the property map option is off.
        if (vanillaValues != null) {
            return vanillaValues[propertyIndex];
        } else {
            return getPropertyValue(fastMap, fastMapIndex, propertyIndex);
        }
    }

    public static Comparable<?> getPropertyValue(
            FastMap<?> fastMap, int fastMapIndex, int propertyIndex
    ) {
        int internalIndex = fastMap.getValueIndex(fastMapIndex, propertyIndex);
        return fastMap.getProperties()[propertyIndex].getPossibleValues().get(internalIndex);
    }
}
*///?}
