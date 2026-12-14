/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.ferritecore;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Read before any mixin applies, so it cannot live in {@code Config}: the loaders' config specs load
 * long after Mixin has decided what to apply.
 */
public final class FerriteCoreOptions {
    private static final Logger LOGGER = LoggerFactory.getLogger("papi-ferritecore");
    private static final Path FILE = Paths.get("config", "papi-ferritecore.properties");

    public static final String NEIGHBOR_LOOKUP = "neighborLookup";
    public static final String PROPERTY_MAP = "propertyMap";
    public static final String BLOCKSTATE_CACHE = "blockstateCacheDeduplication";
    public static final String DATA_COMPONENTS = "dataComponentPatch";

    private static final Map<String, String> COMMENTS = new LinkedHashMap<>();

    static {
        COMMENTS.put(NEIGHBOR_LOOKUP, "Replace each blockstate's neighbor table with one shared lookup per block.");
        COMMENTS.put(PROPERTY_MAP, "Read blockstate properties from that lookup instead of a map per state. Needs " + NEIGHBOR_LOOKUP + ".");
        COMMENTS.put(BLOCKSTATE_CACHE, "Share identical collision shapes and face-sturdiness arrays between blockstates.");
        COMMENTS.put(DATA_COMPONENTS, "Swap empty item component patches for one shared empty map.");
    }

    private static Map<String, Boolean> values;

    private FerriteCoreOptions() {
    }

    public static synchronized boolean isEnabled(String option) {
        if (values == null) {
            values = load();
        }
        Boolean value = values.get(option);
        if (value == null || !value) {
            return false;
        }
        return !PROPERTY_MAP.equals(option) || isEnabled(NEIGHBOR_LOOKUP);
    }

    private static Map<String, Boolean> load() {
        Properties properties = new Properties();
        if (Files.isRegularFile(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                properties.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                LOGGER.warn("Could not read {}, using defaults", FILE, e);
            }
        }
        Map<String, Boolean> loaded = new LinkedHashMap<>();
        boolean missing = false;
        for (String key : COMMENTS.keySet()) {
            String raw = properties.getProperty(key);
            if (raw == null) {
                missing = true;
            }
            loaded.put(key, raw == null || Boolean.parseBoolean(raw.trim()));
        }
        if (missing) {
            write(loaded);
        }
        return loaded;
    }

    private static void write(Map<String, Boolean> loaded) {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                writer.write("# Put A Plug In it! - FerriteCore memory optimizations. Restart to apply.\n");
                writer.write("# All of these are skipped when FerriteCore itself is installed.\n");
                for (Map.Entry<String, Boolean> entry : loaded.entrySet()) {
                    writer.write("\n# " + COMMENTS.get(entry.getKey()) + "\n");
                    writer.write(entry.getKey() + "=" + entry.getValue() + "\n");
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Could not write {}", FILE, e);
        }
    }
}
