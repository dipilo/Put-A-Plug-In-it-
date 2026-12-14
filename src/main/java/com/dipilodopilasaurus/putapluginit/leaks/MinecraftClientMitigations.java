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

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.lang.reflect.Field;

/**
 * Best-effort client-side model-cache mitigations for {@link ClientWorldLeaveCleanup}.
 */
final class MinecraftClientMitigations {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String FASTUTIL_OBJECT2INT_MAP_CLASS = "it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap";

    private static volatile Boolean clientPresent;

    private MinecraftClientMitigations() {
    }

    static boolean tryHasClientWorld() {
        try {
            return clientAvailable() && ClientModelAccess.hasClientLevel();
        } catch (Exception t) {
            return false;
        }
    }

    /**
     * Whether {@link ClientModelAccess} links, cached. It names Minecraft's client classes as types,
     * so touching it on a dedicated server throws rather than answering - which is exactly what the
     * old {@code Class.forName("net.minecraft.client.Minecraft")} returning {@code null} stood in for,
     * and that string was never remapped. Shared with {@link MinecraftClientWatch}.
     */
    static boolean clientAvailable() {
        Boolean cached = clientPresent;
        if (cached != null) {
            return cached;
        }
        boolean present;
        try {
            ClientModelAccess.minecraftOrNull();
            present = true;
        } catch (LinkageError ignored) {
            present = false; // dedicated server
        }
        clientPresent = present;
        return present;
    }

    /** Best-effort, client-only, and only sound with no world loaded - the map repopulates lazily. */
    static ClearResult tryClearModelManagerBlockStateToIntMap() {
        try {
            if (!clientAvailable()) {
                return ClearResult.notClient();
            }

            Object modelManager = ClientModelAccess.modelManagerOrNull();
            if (modelManager == null) {
                return ClearResult.failure("missing ModelManager");
            }

            Object map = findBlockStateToIntMap(modelManager);
            if (map == null) {
                return ClearResult.failure("BlockState->int map not found");
            }

            int before = (int) map.getClass().getMethod("size").invoke(map);
            map.getClass().getMethod("clear").invoke(map);
            int after = (int) map.getClass().getMethod("size").invoke(map);
            LOGGER.info("[papi] Cleared ModelManager BlockState->int map ({} -> {})", before, after);
            return ClearResult.cleared(before, after);
        } catch (Exception t) {
            return ClearResult.failure(t.getClass().getSimpleName() + ": " + safeMsg(t.getMessage()));
        }
    }

    @SuppressWarnings("java:S3011")
    private static void allowReflectiveAccess(Field field) {
        field.trySetAccessible();
    }

    private static Object findBlockStateToIntMap(Object modelManager) {
        for (Field f : modelManager.getClass().getDeclaredFields()) {
            Object value = readFieldValue(modelManager, f);
            if (isBlockStateKeyedObject2IntMap(value)) {
                return value;
            }
        }
        return null;
    }

    private static Object readFieldValue(Object owner, Field field) {
        try {
            allowReflectiveAccess(field);
            return field.get(owner);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static boolean isBlockStateKeyedObject2IntMap(Object value) {
        if (value == null) {
            return false;
        }
        if (!isInstanceOf(value, FASTUTIL_OBJECT2INT_MAP_CLASS)) {
            return false;
        }
        try {
            Object keySet = value.getClass().getMethod("keySet").invoke(value);
            Object iterator = keySet.getClass().getMethod("iterator").invoke(keySet);
            boolean hasNext = (boolean) iterator.getClass().getMethod("hasNext").invoke(iterator);
            if (!hasNext) {
                return false;
            }
            Object firstKey = iterator.getClass().getMethod("next").invoke(iterator);
            return ClientModelAccess.isBlockState(firstKey);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean isInstanceOf(Object value, String className) {
        try {
            Class<?> clazz = Class.forName(className, false, MinecraftClientMitigations.class.getClassLoader());
            return clazz.isInstance(value);
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    private static String safeMsg(String msg) {
        return msg == null ? "" : msg;
    }

    record ClearResult(boolean isClient, boolean cleared, Integer before, Integer after, String message) {
        static ClearResult notClient() {
            return new ClearResult(false, false, null, null, "not client");
        }

        static ClearResult cleared(int before, int after) {
            return new ClearResult(true, true, before, after, null);
        }

        static ClearResult failure(String message) {
            return new ClearResult(true, false, null, null, message);
        }
    }
}
