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

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Shared reflection + loader-detection helpers for the per-mod leak fixes under {@code modfix}.
 *
 * <p>The fixes harvested from AllTheLeaks (MIT) clear caches inside third-party mods that are not on
 * PAPI's compile classpath, so every access is by class-name through reflection and every fix
 * degrades to a no-op when the target mod (or the client) is absent.
 *
 * <p>Mod names only. A Minecraft class or member must never be named here: the string is not remapped
 * and resolves on a mojmap runtime alone. Reach those as types, or off an instance handed in.
 */
final class ModFixReflection {
    private ModFixReflection() {
    }

    /** Loads {@code name}, or {@code null} when the owning mod is absent. */
    static Class<?> findClass(String name) {
        try {
            return Class.forName(name, false, ModFixReflection.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError ignored) {
            return null;
        }
    }

    /** Accessible declared field of {@code owner}, or {@code null} when the mod version renamed it. */
    @SuppressWarnings("java:S3011") // Clearing third-party caches is what these fixes exist to do.
    static Field declaredField(Class<?> owner, String name) {
        if (owner == null) {
            return null;
        }
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException | LinkageError ignored) {
            return null;
        } catch (RuntimeException clientOnly) {
            return null; // field types load with the field table, and a dedicated server refuses client classes
        }
    }

    /** As {@link #declaredField}, walking superclasses — a mod's field is often declared on its base class. */
    static Field fieldInHierarchy(Class<?> owner, String name) {
        for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass()) {
            Field field = declaredField(c, name);
            if (field != null) {
                return field;
            }
        }
        return null;
    }

    /** Accessible no-arg method of {@code owner} or a superclass, or {@code null} when it moved. */
    @SuppressWarnings("java:S3011") // A mod's or loader's own accessor is as often non-public as not.
    static Method noArgInHierarchy(Class<?> owner, String name) {
        for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Method method = c.getDeclaredMethod(name);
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

    /**
     * Accessible one-arg method of {@code owner} or a superclass that accepts {@code arg}; with a
     * {@code null} arg, any one-arg method of that name. {@code null} when the mod renamed it.
     */
    @SuppressWarnings("java:S3011") // A mod's own setter is as often package-private as not.
    static Method oneArgInHierarchy(Class<?> owner, String name, Object arg) {
        for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Method method : c.getDeclaredMethods()) {
                if (takesOnly(method, name, arg)) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        return null;
    }

    private static boolean takesOnly(Method method, String name, Object arg) {
        return method.getName().equals(name)
                && method.getParameterCount() == 1
                && (arg == null || method.getParameterTypes()[0].isInstance(arg));
    }

    /** Calls a static no-arg method if the class and method both exist. Returns false when it did not run. */
    static boolean invokeStaticNoArg(String className, String methodName) {
        Class<?> owner = findClass(className);
        if (owner == null) {
            return false;
        }
        try {
            owner.getMethod(methodName).invoke(null);
            return true;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    /**
     * The object a mod's own {@code @Mod} class was instantiated as, from the loader's mod list, or
     * {@code null} on Fabric and wherever the mod keeps no such object. State a mod puts on that
     * instance rather than in a static is reachable no other way without injecting into the class.
     */
    static Object modObject(String modId) {
        for (String modList : new String[] {"net.neoforged.fml.ModList", "net.minecraftforge.fml.ModList"}) {
            Object found = modObjectFrom(modList, modId);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static Object modObjectFrom(String modListClassName, String modId) {
        try {
            Class<?> modListClass = Class.forName(modListClassName, false, ModFixReflection.class.getClassLoader());
            Object modList = modListClass.getMethod("get").invoke(null);
            Object result = modListClass.getMethod("getModObjectById", String.class).invoke(modList, modId);
            return result instanceof java.util.Optional<?> maybe ? maybe.orElse(null) : result;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            return null; // another loader, or a version that renamed the lookup
        }
    }

    static boolean isModLoaded(String modId) {
        return isForgeLikeLoaded("net.minecraftforge.fml.ModList", modId)
                || isForgeLikeLoaded("net.neoforged.fml.ModList", modId)
                || isFabricLoaded(modId);
    }

    private static boolean isForgeLikeLoaded(String modListClassName, String modId) {
        try {
            Class<?> modListClass = Class.forName(modListClassName, false, ModFixReflection.class.getClassLoader());
            Object modList = modListClass.getMethod("get").invoke(null);
            return (boolean) modListClass.getMethod("isLoaded", String.class).invoke(modList, modId);
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private static boolean isFabricLoaded(String modId) {
        try {
            Class<?> loaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader", false, ModFixReflection.class.getClassLoader());
            Object loader = loaderClass.getMethod("getInstance").invoke(null);
            return (boolean) loaderClass.getMethod("isModLoaded", String.class).invoke(loader, modId);
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }
}
