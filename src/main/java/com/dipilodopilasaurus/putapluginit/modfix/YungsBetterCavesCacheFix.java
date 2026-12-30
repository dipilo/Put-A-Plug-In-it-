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

import com.dipilodopilasaurus.putapluginit.Config;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** YUNG's Better Caves: bounds the per-chunk liquid cache {@code LiquidRegions} never evicts from. */
final class YungsBetterCavesCacheFix {
    private static final String CACHE_FIELD = "cache";
    private static final int CHECK_INTERVAL_TICKS = 20;

    private static int ticks;

    private YungsBetterCavesCacheFix() {
    }

    static void onServerTickEnd() {
        if (++ticks < CHECK_INTERVAL_TICKS) {
            return;
        }
        ticks = 0;
        if (Config.isYungsBetterCavesBoundLiquidCacheEnabled()) {
            ModTargetInstances.forEach(ModTargetInstances.BETTER_CAVES_LIQUID_REGIONS, YungsBetterCavesCacheFix::bound);
        }
    }

    @SuppressWarnings("java:S3011") // Replacing a third-party cache is what this fix exists to do.
    private static void bound(Object liquidRegions) {
        Field field = ModFixReflection.declaredField(liquidRegions.getClass(), CACHE_FIELD);
        if (field == null || field.getType() != ConcurrentHashMap.class) {
            return;
        }
        try {
            if (field.get(liquidRegions) instanceof ConcurrentHashMap<?, ?> cache && !(cache instanceof BoundedCache)) {
                field.set(liquidRegions, new BoundedCache(cache));
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A version that locked the field down keeps its own cache.
        }
    }

    /**
     * Worldgen threads call {@code containsKey} then {@code get} unlocked, so an entry must outlive that gap.
     * A hit moves it to the current generation, which keeps it for {@link #GENERATION_SIZE} more chunks.
     */
    @SuppressWarnings("java:S2160") // Never compared; the mod only calls the methods overridden here.
    static final class BoundedCache extends ConcurrentHashMap<Object, Object> {
        static final int GENERATION_SIZE = 4096;
        private static final long serialVersionUID = 1L;

        private transient volatile Map<Object, Object> previous;
        private transient volatile Map<Object, Object> current = new ConcurrentHashMap<>();

        BoundedCache(Map<?, ?> seed) {
            previous = new ConcurrentHashMap<>(seed);
        }

        @Override
        public boolean containsKey(Object key) {
            return get(key) != null;
        }

        @Override
        public Object get(Object key) {
            Object value = current.get(key);
            if (value == null) {
                value = previous.get(key);
                if (value != null) {
                    put(key, value);
                }
            }
            return value;
        }

        @Override
        public Object put(Object key, Object value) {
            Object old = current.put(key, value);
            if (current.size() >= GENERATION_SIZE) {
                rotate();
            }
            return old;
        }

        private synchronized void rotate() {
            if (current.size() >= GENERATION_SIZE) {
                previous = current; // before current is replaced, so a reader always finds it in one of the two
                current = new ConcurrentHashMap<>();
            }
        }

        @Override
        public int size() {
            return current.size() + previous.size();
        }

        @Override
        public boolean isEmpty() {
            return size() == 0;
        }

        @Override
        public synchronized void clear() {
            current = new ConcurrentHashMap<>();
            previous = new ConcurrentHashMap<>();
        }
    }
}
