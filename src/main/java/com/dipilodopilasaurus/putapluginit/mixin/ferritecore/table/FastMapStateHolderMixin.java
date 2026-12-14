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
package com.dipilodopilasaurus.putapluginit.mixin.ferritecore.table;

//? if <1.21.2 {
import com.dipilodopilasaurus.putapluginit.ferritecore.table.FastMap;
import com.dipilodopilasaurus.putapluginit.ferritecore.table.FastMapStateHolder;
import com.dipilodopilasaurus.putapluginit.ferritecore.table.StateHolderImpl;
import com.google.common.collect.Table;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
//? if >=1.20.5 {
import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import org.spongepowered.asm.mixin.Mutable;
//?} else {
/*import com.google.common.collect.ImmutableMap;
*///?}

import java.util.Map;

@Mixin(StateHolder.class)
public abstract class FastMapStateHolderMixin<O, S> implements FastMapStateHolder<S> {
    //? if >=1.20.5 {
    @Mutable
    @Shadow
    @Final
    private Reference2ObjectArrayMap<Property<?>, Comparable<?>> values;
    //?} else {
    /*@Shadow
    @Final
    private ImmutableMap<Property<?>, Comparable<?>> values;
    *///?}

    @Shadow
    private Table<Property<?>, Comparable<?>, S> neighbours;

    @Unique
    private int papi$globalTableIndex;
    @Unique
    private FastMap<S> papi$globalTable;

    //? if >=1.19.3 {
    @Redirect(
            method = {"setValue", "trySetValue"},
    //?} else {
    /*@Redirect(
            method = "setValue",
    *///?}
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/Table;get(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                    remap = false
            )
    )
    private Object papi$getNeighborFromFastMap(Table<?, ?, ?> ignore, Object rowKey, Object columnKey) {
        return this.papi$globalTable.with(this.papi$globalTableIndex, (Property<?>) rowKey, columnKey);
    }

    /**
     * @author malte0811
     * @reason Replaces the per-state neighbor table, which is what costs the memory.
     */
    @Overwrite
    public void populateNeighbours(Map<Map<Property<?>, Comparable<?>>, S> states) {
        StateHolderImpl.populateNeighbors(states, this);
    }

    @Override
    public FastMap<S> papi$getStateMap() {
        return papi$globalTable;
    }

    @Override
    public void papi$setStateMap(FastMap<S> newValue) {
        papi$globalTable = newValue;
    }

    @Override
    public int papi$getStateIndex() {
        return papi$globalTableIndex;
    }

    @Override
    public void papi$setStateIndex(int newValue) {
        papi$globalTableIndex = newValue;
    }

    @Override
    public Map<Property<?>, Comparable<?>> papi$getVanillaPropertyMap() {
        return values;
    }

    //? if >=1.20.5 {
    @Override
    @SuppressWarnings("unchecked")
    public void papi$replacePropertyMap(Reference2ObjectMap<Property<?>, Comparable<?>> newMap) {
        // Cast is rewritten away with the field type in PapiMixinConfigPlugin#postApply.
        values = (Reference2ObjectArrayMap<Property<?>, Comparable<?>>) newMap;
    }
    //?}

    @Override
    public void papi$setNeighborTable(Table<Property<?>, Comparable<?>, S> table) {
        neighbours = table;
    }

    @Override
    public Table<Property<?>, Comparable<?>, S> papi$getNeighborTable() {
        return neighbours;
    }
}
//?}
