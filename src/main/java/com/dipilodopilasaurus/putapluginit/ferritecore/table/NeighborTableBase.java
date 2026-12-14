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
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class NeighborTableBase<S> implements Table<Property<?>, Comparable<?>, S> {

    @Override
    public void clear() {
        crashOnModify();
    }

    @Override
    public final S put(@NotNull Property<?> rowKey, @NotNull Comparable<?> columnKey, @NotNull S value) {
        return crashOnModify();
    }

    @Override
    public final void putAll(@NotNull Table<? extends Property<?>, ? extends Comparable<?>, ? extends S> table) {
        crashOnModify();
    }

    @Override
    public final S remove(@Nullable Object rowKey, @Nullable Object columnKey) {
        return crashOnModify();
    }

    private static <T> T crashOnModify() {
        throw new UnsupportedOperationException(
                "A mod tried to modify a blockstate neighbor table, which Put A Plug In it! makes read-only. Set "
                        + "neighborLookup=false in config/papi-ferritecore.properties to work around it"
        );
    }
}
//?}
