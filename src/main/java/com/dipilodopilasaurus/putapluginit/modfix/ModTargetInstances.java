/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the weak instance registry its
 * UpdateablePlayer interface populates from a mod class's constructor. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.modfix;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Weak registry of live instances of third-party mod classes, filled by the {@code @Pseudo} mixins
 * under {@code mixin.modtarget} and drained by the fixes here.
 *
 * <p>Exists because a leak inside a mod's own object graph is sometimes reachable from nowhere else:
 * a GUI widget holds a stale menu, and no static field of the mod points at the widget. Reflection
 * from PAPI's world-change transitions cannot find it, so a one-line constructor injection hands the
 * instance over and the fix does the rest by reflection, exactly as every other {@code modfix} does.
 *
 * <p>References are weak and cleared entries are pruned on every pass, so a registry key that no fix
 * ever reads still cannot grow - which matters, because the registering mixin runs whether or not
 * the fix it feeds is enabled.
 */
public final class ModTargetInstances {
    /** JEI's {@code RecipeTransferButton}; read by {@link JeiTransferButtonFix}. */
    public static final String JEI_TRANSFER_BUTTON = "jei:RecipeTransferButton";

    /** GeckoLib's {@code GeoArmorRenderer}; read by {@code GeckoLibAnimatableFix}. */
    public static final String GECKOLIB_ARMOR_RENDERER = "geckolib:GeoArmorRenderer";

    /** Immersive Engineering's {@code ManualElementMultiblock}; a row in {@link StaleModStateFix}. */
    public static final String IE_MANUAL_MULTIBLOCK = "immersiveengineering:ManualElementMultiblock";

    /** EMI Loot's {@code EntityEmiStack}; a row in {@link StaleModStateFix}. */
    public static final String EMI_LOOT_ENTITY_STACK = "emi_loot:EntityEmiStack";

    /** Iron's Spells 'n Spellbooks' {@code SpellSelectionManager}; a row in {@link StaleModStateFix}. */
    public static final String IRONS_SPELL_SELECTION = "irons_spellbooks:SpellSelectionManager";

    /** LionfishAPI's {@code ModelAnimator}; a row in {@link StaleModStateFix}. */
    public static final String LIONFISH_MODEL_ANIMATOR = "lionfishapi:ModelAnimator";

    /** Oritech's {@code RefineryRenderer}; a row in {@link StaleModStateFix}. */
    public static final String ORITECH_REFINERY_RENDERER = "oritech:RefineryRenderer";

    /** Smithing Template Viewer's {@code SmithingTrimWrapper}; a row in {@link StaleModStateFix}. */
    public static final String STV_TRIM_WRAPPER = "smithingtemplateviewer:SmithingTrimWrapper";

    /** YUNG's Better Caves' {@code LiquidRegions}; read by {@code YungsBetterCavesCacheFix}. */
    public static final String BETTER_CAVES_LIQUID_REGIONS = "bettercaves:LiquidRegions";

    private static final int PRUNE_INTERVAL = 64;

    private static final Map<String, List<WeakReference<Object>>> INSTANCES = new HashMap<>();

    private ModTargetInstances() {
    }

    /** Called from an injected constructor, so it must not touch config, reflection or the game. */
    public static void register(String key, Object instance) {
        synchronized (INSTANCES) {
            List<WeakReference<Object>> bucket = INSTANCES.computeIfAbsent(key, k -> new ArrayList<>());
            if (bucket.size() >= PRUNE_INTERVAL && bucket.size() % PRUNE_INTERVAL == 0) {
                prune(bucket);
            }
            bucket.add(new WeakReference<>(instance));
        }
    }

    /**
     * Applies {@code action} to every live instance under {@code key}. Entries stay registered: an
     * instance the mod still displays is updated in place rather than forgotten, and the next pass
     * finds it again.
     */
    static void forEach(String key, Consumer<Object> action) {
        List<Object> live = new ArrayList<>();
        synchronized (INSTANCES) {
            List<WeakReference<Object>> bucket = INSTANCES.get(key);
            if (bucket == null) {
                return;
            }
            Iterator<WeakReference<Object>> it = bucket.iterator();
            while (it.hasNext()) {
                Object instance = it.next().get();
                if (instance == null) {
                    it.remove();
                } else {
                    live.add(instance);
                }
            }
        }
        // Outside the lock: action reflects into mod code, which must not run holding PAPI's monitor.
        for (Object instance : live) {
            action.accept(instance);
        }
    }

    private static void prune(List<WeakReference<Object>> bucket) {
        bucket.removeIf(ref -> ref.get() == null);
    }
}
