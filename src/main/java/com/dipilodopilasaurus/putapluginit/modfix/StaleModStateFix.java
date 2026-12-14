/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the target set below (which mod
 * field strands what, and on which transition to release it) is taken from its
 * per-mod leak fixes. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.modfix;

import com.dipilodopilasaurus.putapluginit.Config;

import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * One table for every harvested fix that reduces to releasing a stale reference held in a mod's own
 * static state, on a transition PAPI already derives.
 *
 * <p>A per-mod class of its own buys nothing for these: each is a single field holding the last
 * screen, slot, entity or level-keyed map the mod looked at, and the release is the same four or five
 * operations every time. The table is the feature; adding a mod is a row, which is what makes
 * working through AllTheLeaks' remaining target list tractable at all. A mod whose leak needs
 * conditions, an argument, or state PAPI would have to track still gets its own class.
 *
 * <p>Probed, never version-gated: a target whose mod is absent, whose class moved, or whose field was
 * renamed or removed is dropped at init and the rest still run. That also covers the versions where
 * the mod fixed the leak itself - the field is usually gone with it - so there is no upstream version
 * range to mirror here.
 */
public final class StaleModStateFix {
    /** What to do with the resolved field. */
    private enum Act {
        /** Null the reference. */
        NULL,
        /** {@code clear()} the collection or map it holds. */
        CLEAR,
        /** {@code invalidateAll()} the Guava cache it holds. */
        INVALIDATE,
        /** Zero an {@code int} that counts against a reference being released. */
        ZERO,
        /** Replace the value with a fresh instance of its own type. */
        REPLACE,
        /** Call a static no-arg method the mod provides for this; {@code member} names it. */
        CALL,
        /** Point the field at the level the client moved to, which is {@code null} on the way out. */
        REPOINT,
        /** Replace an {@code ItemStack} with the empty one, which is what the mod's own code expects. */
        EMPTY_STACK,
        /**
         * Invoke the one-arg instance method {@code member} names, passing the level when it fits the
         * parameter and {@code null} otherwise - so a setter is re-pointed and a cache is dropped.
         */
        CALL_ONE_ARG,
        /**
         * Replace the value with the one constant the field's own type declares of that type - the
         * shape every vanilla "empty" singleton has. Safer than nulling where the mod reads the field
         * back without checking, which is why upstream writes the constant rather than {@code null}.
         */
        CANONICAL_EMPTY,
        /**
         * Point the field at the client's current player, which is {@code null} out of a level. The
         * re-point is what upstream achieves by redirecting every read of the field, so the mod keeps
         * working in-world instead of meeting a {@code null} it does not expect.
         */
        REPOINT_PLAYER
    }

    /** How the instance {@code member} lives on is reached. */
    private enum Via {
        /** {@code member} is static on {@code owner}. */
        STATIC,
        /** A static field of {@code owner} holds it. */
        HOLDER_FIELD,
        /** The client's {@code LevelRenderer}, which mods add fields to; {@code owner} is unused. */
        LEVEL_RENDERER,
        /** A static no-arg getter of {@code owner} returns it; {@code holder} names the getter. */
        STATIC_GETTER,
        /** Every live instance the mod built, from {@link ModTargetInstances}; {@code holder} is the key. */
        MOD_INSTANCE,
        /** The object the loader built the mod's own {@code @Mod} class as; {@code owner} is unused. */
        MOD_OBJECT
    }

    /** Which half of a world change a target is released on. */
    private enum When {
        ALWAYS,
        /** Only on the way out of a level, where the level handed in is {@code null}. */
        LEAVING,
        /** Only on arrival in a level. */
        ARRIVING
    }

    /**
     * @param holder static field of {@code owner} holding the instance {@code member} lives on, for
     *               {@link Via#HOLDER_FIELD}; {@code null} otherwise
     */
    private record Target(String modId, Via via, String owner, String holder, String member, Act act, When when) {
        /** {@code member} is static on {@code owner}. */
        Target(String modId, String owner, String member, Act act) {
            this(modId, Via.STATIC, owner, null, member, act, When.ALWAYS);
        }

        /** {@code member} lives on the instance {@code holder} holds. */
        Target(String modId, String owner, String holder, String member, Act act) {
            this(modId, Via.HOLDER_FIELD, owner, holder, member, act, When.ALWAYS);
        }

        Target on(When phase) {
            return new Target(modId, via, owner, holder, member, act, phase);
        }

        static Target onLevelRenderer(String modId, String member, Act act) {
            return new Target(modId, Via.LEVEL_RENDERER, null, null, member, act, When.ALWAYS);
        }

        /** {@code member} lives on whatever the static no-arg {@code getter} of {@code owner} returns. */
        static Target behindGetter(String modId, String owner, String getter, String member, Act act) {
            return new Target(modId, Via.STATIC_GETTER, owner, getter, member, act, When.ALWAYS);
        }

        /** {@code member} lives on every instance registered under {@code key}. */
        static Target onEachInstance(String modId, String key, String member, Act act) {
            return new Target(modId, Via.MOD_INSTANCE, null, key, member, act, When.ALWAYS);
        }

        /** {@code member} lives on the mod's own loader-built object, whatever class that is. */
        static Target onModObject(String modId, String member, Act act) {
            return new Target(modId, Via.MOD_OBJECT, null, null, member, act, When.ALWAYS);
        }
    }

    /**
     * The instance is read on every pass, never captured here: a mod may replace what its holder
     * field points at between world loads, and a fix holding the old one would clear the wrong object
     * and pin it besides - which is the opposite of this mod's job.
     */
    private record Resolved(String modId, Via via, String key, Field holder, Field field, String member, Act act,
                            Method method, When when) {
    }

    /**
     * {@code {mod id, display name}} per phase; the config surface is derived from these, so a row
     * added below needs no edit in {@link Config}.
     */
    @SuppressWarnings("java:S1192") // A mod id repeats across its rows; hoisting each to a constant is what the table exists to avoid.
    private static final String[][] CLIENT_MODS = {
            {"ars_nouveau", "Ars Nouveau"},
            {"buildinggadgets2", "Building Gadgets 2"},
            {"cookingforblockheads", "Cooking for Blockheads"},
            {"craftingtweaks", "Crafting Tweaks"},
            {"doggytalents", "Doggy Talents"},
            {"draconicevolution", "Draconic Evolution"},
            {"emi_loot", "EMI Loot"},
            {"findme", "Find Me"},
            {"ftbchunks", "FTB Chunks"},
            {"ftblibrary", "FTB Library"},
            {"immersiveengineering", "Immersive Engineering"},
            {"irons_spellbooks", "Iron's Spells 'n Spellbooks"},
            {"justdirethings", "Just Dire Things"},
            {"justenoughprofessions", "Just Enough Professions"},
            {"lionfishapi", "LionfishAPI"},
            {"mekanism", "Mekanism"},
            {"mffs", "Modular Force Field System"},
            {"minecolonies", "MineColonies"},
            {"mousetweaks", "Mouse Tweaks"},
            {"oritech", "Oritech"},
            {"pneumaticcraft", "PneumaticCraft"},
            {"relics", "Relics"},
            {"reliquary", "Reliquary"},
            {"rep_ae2_bridge", "Rep AE2 Bridge"},
            {"sereneseasons", "Serene Seasons"},
            {"smithingtemplateviewer", "Smithing Template Viewer"},
            {"transfer_labels", "Transfer Labels"},
            {"trophymanager", "Trophy Manager"},
            {"watut", "What Are They Up To"},
    };

    @SuppressWarnings("java:S1192") // A mod id repeats across its rows; hoisting each to a constant is what the table exists to avoid.
    private static final String[][] SERVER_MODS = {
            {"ars_nouveau", "Ars Nouveau"},
            {"badpackets", "BadPackets"},
            {"connectivity", "Connectivity"},
            {"evilcraft", "EvilCraft"},
            {"ftbquests", "FTB Quests"},
            {"industrialforegoing", "Industrial Foregoing"},
            {"irregular_implements", "Irregular Implements"},
            {"journeymap", "JourneyMap"},
            {"lootr", "Lootr"},
            {"railcraft", "Railcraft"},
            {"sereneseasons", "Serene Seasons"},
            {"sfm", "Super Factory Manager"},
            {"xycraft_core", "XyCraft Core"},
    };

    /** Released when the client leaves or swaps the level it was in. */
    @SuppressWarnings("java:S1192") // A mod id repeats across its rows; hoisting each to a constant is what the table exists to avoid.
    private static final Target[] CLIENT_TARGETS = {
            new Target("ars_nouveau", "com.hollingsworth.arsnouveau.client.gui.GuiEntityInfoHUD", "lastHovered", Act.NULL),
            new Target("ars_nouveau", "com.hollingsworth.arsnouveau.client.events.ClientEvents", "slotUnderMouse", Act.NULL),
            // Upstream's two halves exactly: drop the wrapper on the way out so the mod rebuilds it,
            // re-point the level it wraps on arrival. Nulling the level inside a wrapper the mod kept
            // would hand it a state it never produces itself.
            new Target("buildinggadgets2", "com.direwolf20.buildinggadgets2.client.renderer.VBORenderer", "fakeRenderingWorld", Act.NULL).on(When.LEAVING),
            new Target("buildinggadgets2", "com.direwolf20.buildinggadgets2.client.renderer.VBORenderer", "fakeRenderingWorld", "realWorld", Act.REPOINT).on(When.ARRIVING),
            new Target("cookingforblockheads", "net.blay09.mods.cookingforblockheads.client.render.CowJarRenderer", "entity", Act.NULL),
            new Target("craftingtweaks", "net.blay09.mods.craftingtweaks.client.CraftingTweaksClient", "unpleasantButton", Act.NULL),
            new Target("doggytalents", "doggytalents.client.screen.widget.DogInventoryButton", "inventoryButton", Act.NULL),
            new Target("draconicevolution", "com.brandon3055.draconicevolution.items.MobSoul", "renderEntityMap", Act.CLEAR),
            // Leaving only, and null rather than upstream's replacement entity: the field is the
            // mod's own @Nullable and every read of it is guarded, so an emptied stack is a state it
            // already handles, while building a replacement needs EntityType#create - whose signature
            // changed in 1.21.3 and would put a version band on a row that does not need one.
            Target.onEachInstance("emi_loot", ModTargetInstances.EMI_LOOT_ENTITY_STACK, "entity", Act.NULL).on(When.LEAVING),
            // Not null: the mod reads this field to decide whether anything is being searched for, and
            // treats the empty stack as "nothing" - which is the value its own fix sets.
            new Target("findme", "com.buuz135.findme.FindMeModClient", "lastRenderedStack", Act.EMPTY_STACK).on(When.LEAVING),
            new Target("ftbchunks", "dev.ftb.mods.ftbchunks.client.FTBChunksClient", "INSTANCE", "mapIcons", Act.CLEAR),
            // Upstream re-points on arrival only. PAPI nulls on the way out as well, on the Serene
            // Seasons precedent: out of a level the manual cannot be open, and the field still holding
            // the old ClientLevel is the retention being fixed.
            Target.onEachInstance("immersiveengineering", ModTargetInstances.IE_MANUAL_MULTIBLOCK, "level", Act.REPOINT),
            // Upstream nulls this in the constructor and then redirects every read to the client's
            // current player, which needs MixinExtras. Re-pointing to that same player on the world
            // change lands the mod in the state those redirects would have given it, and out of a
            // level the player is null there too - which is the reference being released.
            Target.onEachInstance("irons_spellbooks", ModTargetInstances.IRONS_SPELL_SELECTION, "player", Act.REPOINT_PLAYER),
            new Target("ftblibrary", "dev.ftb.mods.ftblibrary.ui.GuiHelper", "BLANK_GUI", "prevScreen", Act.NULL),
            new Target("justdirethings", "com.direwolf20.justdirethings.client.blockentityrenders.InventoryHolderBER", "mockPlayer", Act.NULL),
            new Target("justenoughprofessions", "com.mrbysco.justenoughprofessions.VillagerCache", "cachedVillager", Act.NULL),
            // The animator's own update(entity) is what releases the entity it last posed; the level
            // never fits that parameter, so every pass passes null.
            Target.onEachInstance("lionfishapi", ModTargetInstances.LIONFISH_MODEL_ANIMATOR, "update", Act.CALL_ONE_ARG),
            new Target("mekanism", "mekanism.common.lib.transmitter.TransmitterNetworkRegistry", "clearClientNetworks", Act.CALL),
            new Target("mffs", "dev.su5ed.mffs.util.FrequencyGrid", "CLIENT_INSTANCE", Act.REPLACE),
            new Target("minecolonies", "com.minecolonies.core.compatibility.jei.GenericRecipeCategory", "entityCache", Act.INVALIDATE),
            new Target("minecolonies", "com.minecolonies.core.compatibility.jei.JobBasedRecipeCategory", "citizenCache", Act.INVALIDATE),
            new Target("mousetweaks", "yalter.mousetweaks.Main", "openScreen", Act.NULL),
            new Target("mousetweaks", "yalter.mousetweaks.Main", "oldSelectedSlot", Act.NULL),
            new Target("mousetweaks", "yalter.mousetweaks.Main", "handler", Act.NULL),
            Target.onEachInstance("oritech", ModTargetInstances.ORITECH_REFINERY_RENDERER, "tankHeights", Act.CLEAR),
            new Target("pneumaticcraft", "me.desht.pneumaticcraft.common.pneumatic_armor.CommonArmorHandler", "clientHandler", "playerHandlers", Act.CLEAR),
            new Target("relics", "it.hurts.sskirillss.relics.client.handlers.DescriptionHandler", "slot", Act.NULL),
            new Target("relics", "it.hurts.sskirillss.relics.client.handlers.DescriptionHandler", "ticksCount", Act.ZERO),
            new Target("relics", "it.hurts.sskirillss.relics.client.handlers.DescriptionHandler", "ticksCountOld", Act.ZERO),
            new Target("rep_ae2_bridge", "net.unfamily.repae2bridge.block.entity.RepAE2BridgeBlockEntity", "activeBridges", Act.CLEAR),
            // Reassigned on every tooltip, so the stale one only outlives the last render - but what
            // it wraps is the level. Upstream writes the type's empty constant rather than null,
            // because the mod reads the field back without checking it; the field only exists above
            // 1.21, where Reliquary started keeping one.
            new Target("reliquary", "reliquary.util.TooltipBuilder", "context", Act.CANONICAL_EMPTY),
            // SereneSeasons adds this field to LevelRenderer, so the name is the mod's and stable; the
            // class is Minecraft's and must not be named, which is why it comes from ClientMinecraft.
            // Upstream re-points on arrival only. PAPI also nulls on the way out: out of a level
            // nothing renders rain, and leaving the field set is the retention being fixed.
            Target.onLevelRenderer("sereneseasons", "renderSnowAndRain_level", Act.REPOINT),
            // Leaving only: upstream drops the stand out of a level and builds a replacement in the new
            // one. PAPI does the half that releases - rebuilding a posed ArmorStand is the mod's work.
            Target.onEachInstance("smithingtemplateviewer", ModTargetInstances.STV_TRIM_WRAPPER, "armorStand", Act.NULL).on(When.LEAVING),
            new Target("transfer_labels", "com.buuz135.transfer_labels.storage.client.LabelClientStorage", "LABELS", Act.CLEAR),
            new Target("trophymanager", "cy.jdkdigital.trophymanager.common.blockentity.TrophyBlockEntity", "cachedEntities", Act.CLEAR),
            // The engine is behind a static getter rather than a field, which is why this one waited
            // for Via.STATIC_GETTER; its setLevel takes the level, so one pass re-points and releases.
            Target.behindGetter("watut", "com.corosus.watut.PlayerStatusManagerClient", "getParticleEngine", "setLevel", Act.CALL_ONE_ARG),
    };

    /** Released when the integrated or dedicated server stops. */
    @SuppressWarnings("java:S1192") // A mod id repeats across its rows; hoisting each to a constant is what the table exists to avoid.
    private static final Target[] SERVER_TARGETS = {
            new Target("ars_nouveau", "com.hollingsworth.arsnouveau.api.registry.AlakarkinosConversionRegistry", "LOOT_PARAMS", Act.NULL),
            new Target("badpackets", "lol.bai.badpackets.impl.registry.ChannelRegistry", "PLAY_C2S", "handlers", Act.CLEAR),
            new Target("connectivity", "com.connectivity.networkstats.NetworkStatGatherer", "connectionPacketData", Act.CLEAR),
            new Target("evilcraft", "org.cyclops.evilcraft.enchantment.entityeffect.EnchantmentEntityEffectHealFromDamage", "lastDamageEvent", Act.NULL),
            // The handler is an enum singleton, so its three collected-task caches are reachable
            // without a mixin. It clears them itself on the way into its own shutdown and the unload
            // that follows refills them, which is why upstream re-clears after that point; PAPI's
            // server-stop transition is already later than both, and nulling a null field is a no-op.
            new Target("ftbquests", "dev.ftb.mods.ftbquests.FTBQuestsEventHandler", "INSTANCE", "killTasks", Act.NULL),
            new Target("ftbquests", "dev.ftb.mods.ftbquests.FTBQuestsEventHandler", "INSTANCE", "interactionTasks", Act.NULL),
            new Target("ftbquests", "dev.ftb.mods.ftbquests.FTBQuestsEventHandler", "INSTANCE", "autoSubmitTasks", Act.NULL),
            new Target("industrialforegoing", "com.buuz135.industrial.block.generator.tile.MycelialReactorTile", "REACTOR_POSITIONS", Act.CLEAR),
            // Upstream removes each detector as its chunk unloads, which needs an override of a
            // Minecraft method on a mod class - the remap trap. Every detector is stale once the
            // server has stopped, so clearing both sets then releases the same references without
            // naming anything of Minecraft's. Newer Irregular Implements holds them weakly and the
            // package moved with it, so neither name resolves there.
            new Target("irregular_implements", "dev.aaronhowser.mods.irregular_implements.block.block_entity.ChatDetectorBlockEntity", "detectors", Act.CLEAR),
            new Target("irregular_implements", "dev.aaronhowser.mods.irregular_implements.block.block_entity.GlobalChatDetectorBlockEntity", "globalDetectors", Act.CLEAR),
            Target.behindGetter("journeymap", "journeymap.common.Journeymap", "getInstance", "server", Act.NULL),
            // On the mod's own object, which is the only place this lives - Lootr keeps no static
            // holder, and that is why upstream injects into the class instead of reflecting at it.
            // Naming no class also covers the per-loader copies of it; newer Lootr registers the
            // command without keeping one, so the field is simply absent there.
            Target.onModObject("lootr", "COMMAND_LOOTR", Act.NULL),
            new Target("railcraft", "mods.railcraft.charge.ChargeProviderImpl", "DISTRIBUTION", "networks", Act.CLEAR),
            new Target("sereneseasons", "sereneseasons.season.SeasonHandler", "lastDayTimes", Act.CLEAR),
            new Target("sereneseasons", "sereneseasons.season.SeasonHandler", "updateTicks", Act.CLEAR),
            new Target("sfm", "ca.teamdman.sfm.common.watertanknetwork.WaterNetworkManager", "clear", Act.CALL),
            new Target("xycraft_core", "tv.soaryn.xycraft.core.utils.FakePlayerUtils", "FAKE_PLAYERS", Act.CLEAR),
    };

    /** Config-key phases; a mod can appear in both halves and then has a key for each. */
    public static final String CLIENT_PHASE = "clearStaleClientStateOnWorldChange";
    public static final String SERVER_PHASE = "clearStaleServerStateOnServerStop";

    @SuppressWarnings("java:S3077") // Published once at first pass and read-only after; the list itself is never mutated.
    private static volatile List<Resolved> client;
    @SuppressWarnings("java:S3077") // Published once at first pass and read-only after; the list itself is never mutated.
    private static volatile List<Resolved> server;

    private StaleModStateFix() {
    }

    /** {@code {mod id, display name}} rows the client half covers, for the config surface. */
    public static String[][] clientMods() {
        return CLIENT_MODS.clone();
    }

    /** {@code {mod id, display name}} rows the server half covers, for the config surface. */
    public static String[][] serverMods() {
        return SERVER_MODS.clone();
    }

    /** @param level the level the client moved to, or {@code null} on the way out of one */
    static void onClientWorldChange(Object level) {
        if (client == null) {
            client = resolve(CLIENT_TARGETS);
        }
        run(client, CLIENT_PHASE, level);
    }

    static void onServerStopped() {
        if (server == null) {
            server = resolve(SERVER_TARGETS);
        }
        run(server, SERVER_PHASE, null);
    }

    private static void run(List<Resolved> targets, String phase, Object level) {
        boolean leaving = level == null;
        for (Resolved target : targets) {
            if (!dueNow(target, leaving) || !Config.isModStaleStateFixEnabled(target.modId(), phase)) {
                continue;
            }
            try {
                apply(target, level);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // A mod that made the member final, primitive or read-only since: nothing to release.
            }
        }
    }

    private static boolean dueNow(Resolved target, boolean leaving) {
        return switch (target.when()) {
            case LEAVING -> leaving;
            case ARRIVING -> !leaving;
            case ALWAYS -> true;
        };
    }

    private static void apply(Resolved target, Object level) throws ReflectiveOperationException {
        if (target.act() == Act.CALL) {
            target.method().invoke(null);
            return;
        }
        if (target.via() == Via.MOD_INSTANCE) {
            ModTargetInstances.forEach(target.key(), instance -> applyLateBound(target, instance, level));
            return;
        }
        if (target.via() == Via.STATIC_GETTER) {
            applyLateBound(target, target.method().invoke(null), level);
            return;
        }
        if (target.via() == Via.MOD_OBJECT) {
            applyLateBound(target, ModFixReflection.modObject(target.modId()), level);
            return;
        }
        Field field = target.field();
        Object owner = Modifier.isStatic(field.getModifiers()) ? null : instanceOf(target);
        if (owner == null && !Modifier.isStatic(field.getModifiers())) {
            return; // the holder is empty this pass; nothing is being retained through it
        }
        act(target.act(), field, owner, level);
    }

    /**
     * The owning instance arrives per pass, so the member is located against its own class here. A
     * subclass may declare it, and a mod that moved or removed it is skipped like any other miss.
     */
    private static void applyLateBound(Resolved target, Object owner, Object level) {
        if (owner == null) {
            return;
        }
        try {
            if (target.act() == Act.CALL_ONE_ARG) {
                callOneArg(owner, target.member(), level);
                return;
            }
            Field field = ModFixReflection.fieldInHierarchy(owner.getClass(), target.member());
            if (field != null) {
                act(target.act(), field, owner, level);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A mod version that made the member final, primitive or read-only: nothing to release.
        }
    }

    @SuppressWarnings("java:S3011") // Writing a mod's own stale field is what every row here exists to do.
    private static void act(Act act, Field field, Object owner, Object level) throws ReflectiveOperationException {
        switch (act) {
            case NULL -> field.set(owner, null);
            case ZERO -> field.setInt(owner, 0);
            case REPLACE -> field.set(owner, newInstanceOf(field.getType()));
            case REPOINT -> field.set(owner, field.getType().isInstance(level) ? level : null);
            case EMPTY_STACK -> field.set(owner, ItemStack.EMPTY);
            case CANONICAL_EMPTY -> setCanonicalEmpty(field, owner);
            case REPOINT_PLAYER -> setIfTyped(field, owner, ClientMinecraft.player());
            case CLEAR -> invokeOnValue(field.get(owner), "clear");
            case INVALIDATE -> invokeOnValue(field.get(owner), "invalidateAll");
            default -> { /* CALL and CALL_ONE_ARG reach their target by method, not by field. */ }
        }
    }

    /**
     * Found by shape rather than by name: the constant is a Minecraft member, and a name would not
     * survive remapping. More than one candidate is left alone, since guessing which is "empty" is
     * worse than keeping the reference.
     */
    private static void setCanonicalEmpty(Field field, Object owner) throws ReflectiveOperationException {
        Class<?> type = field.getType();
        Field only = null;
        for (Field candidate : type.getFields()) {
            if (declaresOwnType(candidate, type)) {
                if (only != null) {
                    return;
                }
                only = candidate;
            }
        }
        if (only != null) {
            field.set(owner, only.get(null));
        }
    }

    private static boolean declaresOwnType(Field candidate, Class<?> type) {
        return candidate.getType() == type && Modifier.isStatic(candidate.getModifiers());
    }

    /** {@code null} always fits; anything else only when the field would accept it. */
    private static void setIfTyped(Field field, Object owner, Object value) throws ReflectiveOperationException {
        if (value == null || field.getType().isInstance(value)) {
            field.set(owner, value);
        }
    }

    /** The level when the parameter accepts it, else {@code null} - a re-point and a drop, one shape. */
    private static void callOneArg(Object owner, String name, Object level) throws ReflectiveOperationException {
        Method takesLevel = ModFixReflection.oneArgInHierarchy(owner.getClass(), name, level);
        if (takesLevel != null) {
            takesLevel.invoke(owner, level);
            return;
        }
        Method takesAnything = ModFixReflection.oneArgInHierarchy(owner.getClass(), name, null);
        if (takesAnything != null) {
            takesAnything.invoke(owner, (Object) null);
        }
    }

    /** Read per pass, for the reason on {@link Resolved}. */
    private static Object instanceOf(Resolved target) throws ReflectiveOperationException {
        return switch (target.via()) {
            case HOLDER_FIELD -> target.holder().get(null);
            case LEVEL_RENDERER -> ClientMinecraft.levelRenderer();
            // These reach their owner per pass, in applyLateBound, and never arrive here.
            case STATIC, STATIC_GETTER, MOD_INSTANCE, MOD_OBJECT -> null;
        };
    }

    @SuppressWarnings("java:S3011") // The mod's own cache class is often not exported.
    private static Object newInstanceOf(Class<?> type) throws ReflectiveOperationException {
        var ctor = type.getDeclaredConstructor();
        ctor.setAccessible(true);
        return ctor.newInstance();
    }

    /**
     * Invoked through an interface wherever one declares it: a Guava cache or an immutable-wrapper
     * implementation class is package-private in a named module, and calling it on the class throws.
     */
    private static void invokeOnValue(Object value, String methodName) throws ReflectiveOperationException {
        if (value == null) {
            return;
        }
        for (Class<?> iface : interfacesOf(value.getClass())) {
            try {
                iface.getMethod(methodName).invoke(value);
                return;
            } catch (NoSuchMethodException ignored) {
                // Not the interface that declares it; try the next.
            }
        }
        value.getClass().getMethod(methodName).invoke(value);
    }

    private static List<Class<?>> interfacesOf(Class<?> type) {
        List<Class<?>> out = new ArrayList<>();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            collectInterfaces(c, out);
        }
        return out;
    }

    private static void collectInterfaces(Class<?> type, List<Class<?>> out) {
        for (Class<?> iface : type.getInterfaces()) {
            if (out.contains(iface)) {
                continue;
            }
            out.add(iface);
            collectInterfaces(iface, out);
        }
    }

    private static List<Resolved> resolve(Target[] targets) {
        List<Resolved> out = new ArrayList<>();
        for (Target target : targets) {
            if (!ModFixReflection.isModLoaded(target.modId())) {
                continue;
            }
            Resolved resolved = switch (target.via()) {
                case LEVEL_RENDERER -> resolveOnLevelRenderer(target);
                case MOD_INSTANCE, MOD_OBJECT -> lateBound(target, null);
                case STATIC_GETTER -> resolveBehindGetter(target);
                default -> resolveOnClass(target);
            };
            if (resolved != null) {
                out.add(resolved);
            }
        }
        return out;
    }

    private static Resolved lateBound(Target target, Method getter) {
        return new Resolved(target.modId(), target.via(), target.holder(), null, null, target.member(), target.act(),
                getter, target.when());
    }

    private static Resolved resolveOnClass(Target target) {
        Class<?> owner = ModFixReflection.findClass(target.owner());
        if (owner == null) {
            return null;
        }
        if (target.act() == Act.CALL) {
            Method call = staticNoArg(owner, target.member());
            return call == null ? null
                    : new Resolved(target.modId(), target.via(), null, null, null, target.member(), Act.CALL, call, target.when());
        }
        return resolveField(target, owner);
    }

    /** The getter resolves now; what it returns, and the member on it, only exist per pass. */
    private static Resolved resolveBehindGetter(Target target) {
        Class<?> owner = ModFixReflection.findClass(target.owner());
        if (owner == null) {
            return null;
        }
        Method getter = staticNoArg(owner, target.holder());
        return getter == null ? null : lateBound(target, getter);
    }

    /**
     * The field belongs to a mod but is declared on Minecraft's {@code LevelRenderer}, so the owning
     * instance comes from {@link ClientMinecraft} rather than a named class. Resolution needs that
     * instance, and has it: the first pass runs on a world change, which cannot happen before the
     * client and its renderer are up.
     */
    private static Resolved resolveOnLevelRenderer(Target target) {
        Object renderer;
        try {
            renderer = ClientMinecraft.levelRenderer();
        } catch (LinkageError ignored) {
            return null; // dedicated server
        }
        if (renderer == null) {
            return null;
        }
        Field field = ModFixReflection.fieldInHierarchy(renderer.getClass(), target.member());
        if (field == null) {
            return null;
        }
        return new Resolved(target.modId(), target.via(), null, null, field, target.member(), target.act(), null, target.when());
    }

    private static Resolved resolveField(Target target, Class<?> owner) {
        Field holder = null;
        Class<?> declaring = owner;
        if (target.via() == Via.HOLDER_FIELD) {
            holder = ModFixReflection.declaredField(owner, target.holder());
            if (holder == null) {
                return null;
            }
            Object instance;
            try {
                instance = holder.get(null);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return null;
            }
            if (instance == null) {
                return null; // nothing built yet; the member cannot be located from a class alone
            }
            declaring = instance.getClass();
        }

        Field field = ModFixReflection.fieldInHierarchy(declaring, target.member());
        if (field == null) {
            return null;
        }
        if (writesField(target.act()) && Modifier.isFinal(field.getModifiers()) && Modifier.isStatic(field.getModifiers())) {
            return null; // A static final cannot be rewritten by reflection; the reference stays.
        }
        return new Resolved(target.modId(), target.via(), null, holder, field, target.member(), target.act(), null, target.when());
    }

    private static boolean writesField(Act act) {
        return act == Act.NULL || act == Act.ZERO || act == Act.REPLACE || act == Act.REPOINT
                || act == Act.EMPTY_STACK || act == Act.CANONICAL_EMPTY || act == Act.REPOINT_PLAYER;
    }

    /** Declared, not public: a mod's own cleanup method is as often package-private as not. */
    @SuppressWarnings("java:S3011") // Calling a mod's non-public cleanup method is the fix.
    private static Method staticNoArg(Class<?> owner, String name) {
        for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Method method = c.getDeclaredMethod(name);
                if (!Modifier.isStatic(method.getModifiers())) {
                    return null;
                }
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException | LinkageError ignored) {
                // Declared further up, or renamed in this version.
            } catch (RuntimeException clientOnly) {
                return null; // parameter types load with the method table, and a dedicated server refuses client classes
            }
        }
        return null;
    }
}
