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
package com.dipilodopilasaurus.putapluginit.mixin.ferritecore.array;

//? if >=26.1 {
/*import com.dipilodopilasaurus.putapluginit.ferritecore.FerriteCoreOptions;
import com.dipilodopilasaurus.putapluginit.ferritecore.array.FastMapStateHolder;
import com.dipilodopilasaurus.putapluginit.ferritecore.array.FastMap;
import com.dipilodopilasaurus.putapluginit.ferritecore.array.FastMapStateHolderImpl;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// Priority 900 applies the overwrites before other mods inject into the same methods.
@Mixin(value = StateHolder.class, priority = 900)
public abstract class FastMapStateHolderMixin<O, S> implements FastMapStateHolder<S> {
    @Shadow
    @Final
    @Mutable
    private Comparable<?>[] propertyValues;
    @Shadow
    @Final
    protected O owner;

    @Shadow
    public abstract boolean isSingletonState();

    @Unique
    private int papi$globalTableIndex;
    @Unique
    private FastMap<S> papi$globalTable;

    /^*
     * @author malte0811
     * @reason Neighbor lookup goes through the shared FastMap instead of the per-state arrays.
     ^/
    @Overwrite
    private <T extends Comparable<T>, V extends T> S setValueInternal(Property<T> property, int propertyIndex, V value) {
        int valueIndex = property.getInternalIndex(value);
        if (valueIndex < 0) {
            throw new IllegalArgumentException("Cannot set property " + property + " to " + value + " on " + this.owner + ", it is not an allowed value");
        } else {
            return papi$globalTable.with(this.papi$globalTableIndex, propertyIndex, valueIndex);
        }
    }

    /^*
     * @author malte0811
     * @reason Multi-state holders never get neighbor arrays, only the shared FastMap.
     ^/
    @Overwrite
    void initializeNeighbors(S[][] neighbors) {
        if (!this.isSingletonState()) {
            throw new UnsupportedOperationException("Put A Plug In it! replaces neighbor arrays; only single-state holders may initialize them.");
        }
    }

    @Redirect(
            method = {"getNullableValue", "lambda$getValues$0"},
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/level/block/state/StateHolder;propertyValues:[Ljava/lang/Comparable;",
                    opcode = Opcodes.GETFIELD,
                    args = "array=get"
            )
    )
    private Comparable<?> papi$readPropertyValue(Comparable<?>[] values, int index) {
        return FastMapStateHolderImpl.getPropertyValue(values, papi$globalTable, papi$globalTableIndex, index);
    }

    @Override
    public void papi$setStateMap(FastMap<S> stateMap, int tableIndex) {
        papi$globalTable = stateMap;
        papi$globalTableIndex = tableIndex;
        if (FerriteCoreOptions.isEnabled(FerriteCoreOptions.PROPERTY_MAP)) {
            this.propertyValues = null;
        }
    }
}
*///?}
