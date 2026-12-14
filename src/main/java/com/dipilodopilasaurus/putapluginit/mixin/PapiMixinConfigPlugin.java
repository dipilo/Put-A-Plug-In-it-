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
package com.dipilodopilasaurus.putapluginit.mixin;

import com.dipilodopilasaurus.putapluginit.ferritecore.FerriteCoreOptions;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class PapiMixinConfigPlugin implements IMixinConfigPlugin {
    private static final String MAIN_MIXIN_PACKAGE = "com.dipilodopilasaurus.putapluginit.mixin";
    private static final String PORTED_MLF_MIXIN_PACKAGE = "com.dipilodopilasaurus.putapluginit.mixin.memoryleakfix.";
    private static final String MODTARGET_MIXIN_PACKAGE = "com.dipilodopilasaurus.putapluginit.mixin.modtarget.";
    private static final String FERRITECORE_PREFIX = "ferritecore.";
    private static final String FERRITECORE_CLASS = "malte0811/ferritecore/mixin/config/FerriteConfig.class";
    private static final String ARRAY_MAP_TYPE = "it/unimi/dsi/fastutil/objects/Reference2ObjectArrayMap";
    private static final String MAP_TYPE = "it/unimi/dsi/fastutil/objects/Reference2ObjectMap";
    private static final String MLF_MOD_ID = "memoryleakfix";
    private static final String EMF_MOD_ID = "entity_model_features";
    private static final String ETF_MOD_ID = "entity_texture_features";
    private boolean checkedMemoryLeakFixPresence;
    private boolean memoryLeakFixPresent;
    private boolean checkedVersion;
    private String minecraftVersion = "";
    private String loadedPackage = "";

    @Override
    public void onLoad(String mixinPackage) {
        loadedPackage = mixinPackage == null ? "" : mixinPackage;
        resolveMinecraftVersion();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        resolveMemoryLeakFixPresence();
        resolveMinecraftVersion();
        if (memoryLeakFixPresent && mixinClassName.startsWith(PORTED_MLF_MIXIN_PACKAGE)) {
            return false;
        }
        if (mixinClassName.startsWith(MODTARGET_MIXIN_PACKAGE)) {
            return isModLoaded(requiredModId(mixinClassName));
        }
        if (!mixinClassName.startsWith(PORTED_MLF_MIXIN_PACKAGE)) {
            // The only injection PAPI makes in a per-entity, per-frame path; skip it when nothing needs it.
            if (mixinClassName.endsWith("LivingEntityRenderPostMixin")) {
                return isModLoaded(EMF_MOD_ID) || isModLoaded(ETF_MOD_ID);
            }
            return true;
        }

        if (mixinClassName.endsWith("TextureUtilFreeBufferMixin")) {
            // 1.19.4 is where vanilla wrapped the read in its own memFree-on-IOException handler.
            return below("1.19.4");
        }

        if (mixinClassName.endsWith("MinecraftScreenshotMixin")) {
            // grabHugeScreenshot is gone from 1.21.5; applying anyway only adds a @Unique field.
            return below("1.21.5");
        }

        return true;
    }

    private boolean shouldApplyFerriteCoreMixin(String name) {
        if (isFerriteCorePresent()) {
            return false; // FerriteCore applies the same changes itself, and two copies would collide
        }
        if (name.startsWith("accessors.")) {
            return true;
        }
        if (name.equals("BlockStateCacheMixin")) {
            return FerriteCoreOptions.isEnabled(FerriteCoreOptions.BLOCKSTATE_CACHE);
        }
        if (name.equals("PatchedDataComponentMapMixin")) {
            return FerriteCoreOptions.isEnabled(FerriteCoreOptions.DATA_COMPONENTS);
        }
        //? if <1.20.5 {
        /*if (!below("1.20.5")) {
            return false; // 1.20.5 retyped StateHolder.values, so this jar's shadow no longer binds
        }
        *///?}
        return FerriteCoreOptions.isEnabled(FerriteCoreOptions.NEIGHBOR_LOOKUP);
    }

    private static boolean isFerriteCorePresent() {
        return isModLoaded("ferritecore")
                || PapiMixinConfigPlugin.class.getClassLoader().getResource(FERRITECORE_CLASS) != null;
    }

    /**
     * The mod each {@code modtarget} mixin needs. {@code @Pseudo} already tolerates a missing target
     * class, so this is not what keeps the mixin from crashing - it keeps PAPI from registering an
     * instance hook for a mod nobody installed, and it is the one place a new mod target is declared.
     */
    private static String requiredModId(String mixinClassName) {
        String simpleName = mixinClassName.substring(MODTARGET_MIXIN_PACKAGE.length());
        if (simpleName.startsWith("Jei")) {
            return "jei";
        }
        if (simpleName.startsWith("EmiLoot")) {
            return "emi_loot";
        }
        if (simpleName.startsWith("GeckoLib")) {
            return "geckolib";
        }
        if (simpleName.startsWith("ImmersiveEngineering")) {
            return "immersiveengineering";
        }
        if (simpleName.startsWith("IronsSpellbooks")) {
            return "irons_spellbooks";
        }
        if (simpleName.startsWith("LionfishApi")) {
            return "lionfishapi";
        }
        if (simpleName.startsWith("Oritech")) {
            return "oritech";
        }
        if (simpleName.startsWith("SmithingTemplateViewer")) {
            return "smithingtemplateviewer";
        }
        return ""; // unknown: isModLoaded("") is false, so an unlisted mixin stays off
    }

    private void resolveMinecraftVersion() {
        if (checkedVersion) {
            return;
        }
        checkedVersion = true;
        String version = System.getProperty("fml.mcVersion");
        if (version == null || version.isEmpty()) {
            version = System.getProperty("minecraft.version");
        }
        if (version == null || version.isEmpty()) {
            version = System.getProperty("minecraftVersion");
        }
        if (version == null || version.isEmpty()) {
            version = System.getProperty("fabric.gameVersion");
        }
        minecraftVersion = version == null ? "" : version;
    }

    private boolean below(String version) {
        return compareVersions(minecraftVersion, version) < 0;
    }

    private static int compareVersions(String left, String right) {
        String[] leftParts = sanitize(left).split("\\.");
        String[] rightParts = sanitize(right).split("\\.");
        int length = Math.max(leftParts.length, rightParts.length);
        for (int index = 0; index < length; index++) {
            int l = index < leftParts.length ? parseInt(leftParts[index]) : 0;
            int r = index < rightParts.length ? parseInt(rightParts[index]) : 0;
            if (l != r) {
                return Integer.compare(l, r);
            }
        }
        return 0;
    }

    private static String sanitize(String value) {
        if (value == null) {
            return "0";
        }
        String base = value.trim();
        int space = base.indexOf(' ');
        if (space >= 0) {
            base = base.substring(0, space);
        }
        return base.replaceAll("[^0-9.]", "");
    }

    private static int parseInt(String part) {
        if (part == null || part.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(part);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    /**
     * Only a positive result is latched. Forge/NeoForge's {@code ModList} is not up when the mixin
     * config loads, so an early probe answers "absent" for a MemoryLeakFix that is in fact installed;
     * re-probing until it says yes keeps that from being cached for the session.
     */
    private void resolveMemoryLeakFixPresence() {
        if (checkedMemoryLeakFixPresence) {
            return;
        }
        memoryLeakFixPresent = isModLoaded(MLF_MOD_ID);
        checkedMemoryLeakFixPresence = memoryLeakFixPresent;
    }

    /**
     * Each probe swallows its own failure: on Fabric the Forge {@code ModList} lookup throws
     * {@code ClassNotFoundException}, and a shared catch would short-circuit the Fabric probe.
     */
    private static boolean isModLoaded(String modId) {
        return isForgeLikeModLoaded("net.minecraftforge.fml.ModList", modId)
                || isForgeLikeModLoaded("net.neoforged.fml.ModList", modId)
                || isFabricModLoaded(modId);
    }

    private static boolean isForgeLikeModLoaded(String modListClassName, String modId) {
        try {
            Class<?> modListClass = Class.forName(modListClassName, false, PapiMixinConfigPlugin.class.getClassLoader());
            Object modList = modListClass.getMethod("get").invoke(null);
            return (boolean) modListClass.getMethod("isLoaded", String.class).invoke(modList, modId);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false; // not this loader, or the mod list is not up yet
        }
    }

    private static boolean isFabricModLoaded(String modId) {
        try {
            Class<?> loaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader", false, PapiMixinConfigPlugin.class.getClassLoader());
            Object loader = loaderClass.getMethod("getInstance").invoke(null);
            return (boolean) loaderClass.getMethod("isModLoaded", String.class).invoke(loader, modId);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false; // not this loader, or the mod list is not up yet
        }
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
        // No target remapping required for this plugin.
    }

    /**
     * Mixins whose target class exists on only some nodes, so they cannot be listed in a config every
     * node ships - Mixin resolves a config's targets before {@code shouldApplyMixin} is ever asked, and
     * a missing one is fatal under {@code required: true}. Stonecutter empties the source outside the
     * range, so the list is compile-time correct and needs no runtime version check.
     */
    @Override
    public List<String> getMixins() {
        if (!MAIN_MIXIN_PACKAGE.equals(loadedPackage)) {
            return Collections.emptyList(); // this plugin also serves papi-modtarget.mixins.json
        }
        List<String> mixins = new ArrayList<>(List.of(
                "ferritecore.accessors.VoxelShapeAccess",
                "ferritecore.accessors.ArrayVSAccess",
                "ferritecore.accessors.DiscreteVSAccess",
                "ferritecore.accessors.BitSetDVSAccess",
                "ferritecore.accessors.SubShapeAccess",
                "ferritecore.BlockStateCacheMixin"
        ));
        //? if >=1.21 && <1.21.9 {
        mixins.add("alltheleaks.DebugSampleSubscriptionTrackerMixin");
        //?}
        //? if >=1.21 {
        mixins.add("ferritecore.PatchedDataComponentMapMixin");
        //?}
        //? if >=26.1 {
        /*mixins.add("ferritecore.array.StateHolderAccess");
        mixins.add("ferritecore.array.FastMapStateHolderMixin");
        mixins.add("ferritecore.array.StateDefinitionMixin");
        *///?} elif >=1.21.2 {
        /*mixins.add("ferritecore.map.FastMapStateHolderMixin");
        *///?} else {
        mixins.add("ferritecore.table.FastMapStateHolderMixin");
        //?}
        // Mixin skips shouldApplyMixin for the mixins listed here, so they are filtered before handing over.
        resolveMinecraftVersion();
        mixins.removeIf(name -> name.startsWith(FERRITECORE_PREFIX)
                && !shouldApplyFerriteCoreMixin(name.substring(FERRITECORE_PREFIX.length())));
        return mixins;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        // No pre-apply bytecode mutation required.
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".ferritecore.map.FastMapStateHolderMixin")
                || mixinClassName.endsWith(".ferritecore.table.FastMapStateHolderMixin")) {
            widenStateHolderValuesType(targetClass);
        }
    }

    /**
     * Vanilla types {@code StateHolder.values} as {@code Reference2ObjectArrayMap}, so the replacement property map
     * fits only once the field and every use of it take the interface. Found as the only instance field of that type.
     */
    private static void widenStateHolderValuesType(ClassNode targetClass) {
        String oldDesc = "L" + ARRAY_MAP_TYPE + ";";
        FieldNode values = null;
        for (FieldNode field : targetClass.fields) {
            // ModernFix 1.21.4 merges a static map of the same type.
            if (field.desc.equals(oldDesc) && (field.access & Opcodes.ACC_STATIC) == 0) {
                if (values != null) {
                    throw new IllegalStateException("Two Reference2ObjectArrayMap fields in " + targetClass.name);
                }
                values = field;
            }
        }
        if (values == null) {
            return; // pre-1.20.5 ImmutableMap field, nothing to widen
        }
        values.desc = "L" + MAP_TYPE + ";";
        if (values.signature != null) {
            values.signature = values.signature.replace(ARRAY_MAP_TYPE, MAP_TYPE);
        }
        for (MethodNode method : targetClass.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof FieldInsnNode fieldInsn && fieldInsn.name.equals(values.name)
                        && fieldInsn.owner.equals(targetClass.name)) {
                    fieldInsn.desc = values.desc;
                } else if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL && insn instanceof MethodInsnNode call
                        && call.owner.equals(ARRAY_MAP_TYPE)) {
                    call.owner = MAP_TYPE;
                    call.setOpcode(Opcodes.INVOKEINTERFACE);
                    call.itf = true;
                } else if (insn.getOpcode() == Opcodes.CHECKCAST && insn instanceof TypeInsnNode cast
                        && cast.desc.equals(ARRAY_MAP_TYPE)) {
                    cast.desc = MAP_TYPE;
                }
            }
        }
    }
}