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
/*import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.dipilodopilasaurus.putapluginit.ferritecore.array.FastMapStateHolderImpl;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

@Mixin(StateDefinition.class)
public abstract class StateDefinitionMixin {
    @Redirect(method = "createMultiPropertyStates", at = @At(value = "INVOKE", target = "Ljava/util/Map;forEach(Ljava/util/function/BiConsumer;)V"))
    private static <O, S extends StateHolder<O, S>>
    void papi$initializeFastMapMultiProperty(Map<List<Comparable<?>>, S> states, BiConsumer<?, ?> v) {
        FastMapStateHolderImpl.initializeFastMap(states.values());
    }

    @Redirect(
            method = "createSinglePropertyStates(Ljava/lang/Object;Lnet/minecraft/world/level/block/state/StateDefinition$Factory;Lnet/minecraft/world/level/block/state/properties/Property;)Lcom/google/common/collect/ImmutableList;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/StateHolder;initializeNeighbors([[Ljava/lang/Object;)V")
    )
    private static <S> void papi$skipNeighborArrays(StateHolder<?, ?> instance, S[][] neighbors) {
        // Neighbors come from the FastMap built in the build() wrapper below.
    }

    @WrapOperation(
            method = "createSinglePropertyStates(Ljava/lang/Object;Lnet/minecraft/world/level/block/state/StateDefinition$Factory;Lnet/minecraft/world/level/block/state/properties/Property;)Lcom/google/common/collect/ImmutableList;",
            at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableList$Builder;build()Lcom/google/common/collect/ImmutableList;")
    )
    private static <O, S extends StateHolder<O, S>, T extends Comparable<T>>
    ImmutableList<S> papi$initializeFastMapSingleProperty(
            ImmutableList.Builder<S> instance, Operation<ImmutableList<S>> original,
            O owner, StateDefinition.Factory<O, S> factory, Property<T> property
    ) {
        final var states = original.call(instance);
        FastMapStateHolderImpl.initializeFastMap(states);
        return states;
    }
}
*///?}
