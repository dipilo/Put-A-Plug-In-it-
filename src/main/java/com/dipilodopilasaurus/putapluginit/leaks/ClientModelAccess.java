/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.leaks;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Every Minecraft type the model-cache mitigations and the {@code /papi leak} model report need,
 * reached as a type rather than by name.
 *
 * <p>Both callers used to name these classes as strings, which bound on a mojmap runtime alone, so
 * they reported and cleared nothing on a Fabric client below 26.x. The names also hid a second
 * failure no mapping affects: the baked-model type is {@code BakedModel} up to 1.21.4 and
 * {@code ResolvedModel} from 1.21.5, so from 1.21.5 up the string matched nothing on *any* loader.
 * Multipart moved twice more - {@code resources.model} to {@code renderer.block.model.multipart} at
 * 1.21.5, then to {@code renderer.block.dispatch.multipart} at 26.1. Each band is gated at build
 * time, so a node compiles against the type it actually ships and a further move is a compile error
 * rather than a silent zero.
 *
 * <p>The gated branches name their types inline: three conditional import blocks would say the same
 * thing twice.
 *
 * <p>Loading this class on a dedicated server throws {@link LinkageError}. The callers probe for that
 * once and read it as "not a client", which is what naming {@code Minecraft} as a string used to buy
 * them.
 */
final class ClientModelAccess {
    private ClientModelAccess() {
    }

    static Object minecraftOrNull() {
        return Minecraft.getInstance();
    }

    static boolean hasClientLevel() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && minecraft.level != null;
    }

    static Object modelManagerOrNull() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.getModelManager();
    }

    static boolean isBlockState(Object value) {
        return value instanceof BlockState;
    }

    /** A value of the maps the mitigations clear and the report describes. */
    static boolean isModel(Object value) {
        //? if >=1.21.5 {
        /*return value instanceof net.minecraft.client.resources.model.ResolvedModel;
        *///?} else {
        return value instanceof net.minecraft.client.resources.model.BakedModel;
        //?}
    }

    /** Counted separately in the report: one multipart value holds every variant it can pick from. */
    static boolean isMultiPartModel(Object value) {
        //? if >=26.1 {
        /*return value instanceof net.minecraft.client.renderer.block.dispatch.multipart.MultiPartModel;
        *///?} elif >=1.21.5 {
        /*return value instanceof net.minecraft.client.renderer.block.model.multipart.MultiPartModel;
        *///?} else {
        return value instanceof net.minecraft.client.resources.model.MultiPartBakedModel;
        //?}
    }
}
