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
package com.dipilodopilasaurus.putapluginit.modfix;

import net.minecraft.client.Minecraft;

/**
 * The client player and level, as types rather than names.
 *
 * <p>Exists because {@code Class.forName("net.minecraft.client.Minecraft")} and a match on
 * {@code "net.minecraft.client.player.LocalPlayer"} are not remapped: both resolve in dev and on
 * mojmap-native NeoForge, and neither resolves on intermediary-named Fabric, where the runtime names
 * are {@code class_310} and {@code class_746}. Every {@code modfix} transition hung off those strings,
 * so the whole per-mod client half silently did nothing on a Fabric client below 26.x. Referencing
 * the types gets them remapped by the loader, which is the same remedy {@code EntityMemoriesLeakFix}
 * already carries.
 *
 * <p>Returns {@code Object}: the callers must stay free of Minecraft types, since they also run on a
 * dedicated server, where this class never loads.
 */
final class ClientMinecraft {
    private ClientMinecraft() {
    }

    static Object player() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.player;
    }

    static Object level() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.level;
    }

    /** The owner of fields mods add to {@code LevelRenderer}; {@code null} before the client is up. */
    static Object levelRenderer() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.levelRenderer;
    }
}
