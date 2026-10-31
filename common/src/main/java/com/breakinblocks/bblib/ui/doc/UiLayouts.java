package com.breakinblocks.bblib.ui.doc;

import com.breakinblocks.bblib.BBLib;
import com.breakinblocks.bblib.platform.Services;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

public final class UiLayouts {
    public static final String FOLDER = "bblib/ui";

    private static volatile Map<ResourceLocation, UiDocument> resources = Map.of();

    private UiLayouts() {
    }

    public static void setResources(Map<ResourceLocation, JsonElement> json) {
        Map<ResourceLocation, UiDocument> parsed = new LinkedHashMap<>();
        json.forEach((id, element) -> {
            try {
                parsed.put(id, UiDocument.fromJson(element.getAsJsonObject()));
            } catch (RuntimeException e) {
                BBLib.LOGGER.error("Could not read UI layout {}", id, e);
            }
        });
        resources = Collections.unmodifiableMap(parsed);
        BBLib.LOGGER.info("Loaded {} UI layouts from resource packs", parsed.size());
    }

    public static synchronized void update(ResourceLocation id, UiDocument document) {
        Map<ResourceLocation, UiDocument> copy = new LinkedHashMap<>(resources);
        copy.put(id, document);
        resources = Collections.unmodifiableMap(copy);
    }

    public static Map<ResourceLocation, UiDocument> resources() {
        return resources;
    }

    public static Path configDirectory() {
        return Services.PLATFORM.configDirectory().resolve(FOLDER);
    }

    public static Path configFile(ResourceLocation id) {
        return configDirectory().resolve(id.getNamespace()).resolve(id.getPath() + ".json");
    }

    @Nullable
    public static UiDocument get(ResourceLocation id) {
        Path file = configFile(id);
        if (Files.isRegularFile(file)) {
            try {
                return read(file);
            } catch (IOException | RuntimeException e) {
                BBLib.LOGGER.error("Could not read UI layout {}", file, e);
            }
        }
        UiDocument document = resources.get(id);
        return document == null ? null : document.copy();
    }

    public static Set<ResourceLocation> ids() {
        Set<ResourceLocation> ids = new TreeSet<>(resources.keySet());
        Path dir = configDirectory();
        if (Files.isDirectory(dir)) {
            try (Stream<Path> files = Files.walk(dir)) {
                files.filter(p -> p.toString().endsWith(".json")).forEach(p -> {
                    Path relative = dir.relativize(p);
                    if (relative.getNameCount() < 2) return;
                    String namespace = relative.getName(0).toString();
                    String path = relative.subpath(1, relative.getNameCount()).toString().replace('\\', '/');
                    ResourceLocation id = ResourceLocation.tryParse(namespace + ":" + path.substring(0, path.length() - 5));
                    if (id != null) ids.add(id);
                });
            } catch (IOException e) {
                BBLib.LOGGER.error("Could not list UI layouts in {}", dir, e);
            }
        }
        return ids;
    }

    public static UiBuilder builder(UiDocument document) {
        return new UiBuilder(document);
    }

    public static BuiltUi build(UiDocument document) {
        return new UiBuilder(document).build();
    }

    public static UiDocument read(Path file) throws IOException {
        return UiDocument.fromJsonString(Files.readString(file, StandardCharsets.UTF_8));
    }

    public static void write(Path file, UiDocument document) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, document.toJsonString() + "\n", StandardCharsets.UTF_8);
    }
}
