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

import java.util.UUID;

/**
 * Loader-agnostic dispatcher for the per-mod client-side leak fixes.
 *
 * <p>Derives AllTheLeaks' two loader-specific events from the client tick instead of wiring them per
 * loader: a player identity change from one non-null value to another is its {@code Clone}, a level
 * identity change or disappearance is its client-side {@code LevelEvent.Unload}. Only
 * {@code identityHashCode} ints are kept between ticks — holding the objects would itself leak.
 *
 * <p>The player and level come from {@link ClientMinecraft}, which reaches them as types. Resolving
 * them by name here is what kept this whole dispatcher dormant on a Fabric client below 26.x.
 */
public final class ModFixes {
    private static int lastPlayerId;
    private static boolean lastPlayerPresent;
    private static int lastLevelId;
    private static boolean lastLevelPresent;

    private ModFixes() {
    }

    public static void onClientTickEnd() {
        Object player = ClientMinecraft.player();
        Object level = ClientMinecraft.level();

        int playerId = player == null ? 0 : System.identityHashCode(player);
        boolean playerPresent = player != null;
        if (playerPresent && lastPlayerPresent && playerId != lastPlayerId) {
            dispatchClientRespawn(player, level);
        }

        int levelId = level == null ? 0 : System.identityHashCode(level);
        boolean levelPresent = level != null;
        if (lastLevelPresent && (!levelPresent || levelId != lastLevelId)) {
            dispatchClientLevelUnload(level);
        }

        lastPlayerId = playerId;
        lastPlayerPresent = playerPresent;
        lastLevelId = levelId;
        lastLevelPresent = levelPresent;
    }

    public static void onServerTickEnd() {
        YungsBetterCavesCacheFix.onServerTickEnd();
    }

    /**
     * Server-stop cleanup. Unlike the client transitions above this cannot be derived from a tick,
     * so each entrypoint wires it to its own loader event (Fabric {@code ServerLifecycleEvents.SERVER_STOPPED},
     * Forge/NeoForge {@code ServerStoppedEvent}).
     */
    public static void onServerStopped() {
        SupplementariesCacheFix.onServerStopped();
        GeckoLibAnimatableFix.onServerStopped();
        KubeJsEventHandlerFix.onServerStopped();
        NeoForgeListenerCacheFix.onServerStopped();
        StaleModStateFix.onServerStopped();
    }

    /**
     * A server player entering a level, which is where the mod caches keyed by player id but holding
     * the player object get re-pointed. Derived rather than taken from a loader's clone event: the
     * entity-join hook exists on every loader PAPI ships, and a cache entry that already exists
     * under that id is what tells a respawn apart from a first login.
     *
     * <p>Called for every entity, so the player check comes first and costs an {@code instanceof}.
     */
    public static void onServerEntityJoin(Object entity) {
        UUID uuid = ServerPlayers.uuidOf(entity);
        if (uuid != null) {
            StalePlayerCacheFix.onServerPlayerJoin(entity, uuid);
        }
    }

    /**
     * Post-render cleanup for the fixes whose target state lives on the renderer itself. Called from
     * {@code LivingEntityRenderPostMixin} once per living-entity render, so everything downstream
     * resolves its reflection once and does nothing but a field write per call.
     */
    public static void onLivingEntityRenderPost(Object renderer) {
        EmfRenderContextFix.onLivingEntityRenderPost(renderer);
        EtfTextureFix.onLivingEntityRenderPost(renderer);
    }

    private static void dispatchClientRespawn(Object player, Object level) {
        AthenaModelJsonFix.onClientWorldChange();
        EmiHistoryFix.onClientRespawn();
        JadeCacheFix.onClientRespawn();
        JeiCacheFix.onClientWorldChange();
        JeiTransferButtonFix.onClientWorldChange();
        EtfTextureFix.onClientRespawn(player);
        SophisticatedCoreCraftingUiFix.onClientWorldChange();
        GeckoLibAnimatableFix.onClientWorldChange();
        StaleModStateFix.onClientWorldChange(level);
    }

    private static void dispatchClientLevelUnload(Object level) {
        AthenaModelJsonFix.onClientWorldChange();
        JadeCacheFix.onClientLevelUnload();
        IcebergCacheFix.onClientLevelUnload();
        JeiCacheFix.onClientWorldChange();
        JeiTransferButtonFix.onClientWorldChange();
        SophisticatedCoreWrapperFix.onClientLevelUnload();
        SophisticatedCoreCraftingUiFix.onClientWorldChange();
        GeckoLibAnimatableFix.onClientWorldChange();
        StaleModStateFix.onClientWorldChange(level);
    }
}
