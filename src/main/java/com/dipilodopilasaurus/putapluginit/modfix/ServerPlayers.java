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

import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * Reaches the one piece of server-player identity the per-mod fixes need, as a type rather than by
 * name - the entity-join hook hands PAPI an {@code Object} and most of what arrives is not a player.
 */
final class ServerPlayers {
    private ServerPlayers() {
    }

    /** {@code entity}'s id when it is a server player, else {@code null}. */
    static UUID uuidOf(Object entity) {
        return entity instanceof ServerPlayer player ? player.getUUID() : null;
    }

    /** Whether {@code entity} is a server player the game has already taken out of its level. */
    static boolean isDiscarded(Object entity) {
        return entity instanceof ServerPlayer player && player.isRemoved();
    }
}
