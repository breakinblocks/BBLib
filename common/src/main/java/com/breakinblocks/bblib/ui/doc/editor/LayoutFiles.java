package com.breakinblocks.bblib.ui.doc.editor;

import com.breakinblocks.bblib.platform.Services;
import com.breakinblocks.bblib.ui.doc.UiLayouts;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class LayoutFiles {
    private static final int SEARCH_DEPTH = 6;

    private LayoutFiles() {
    }

    public static Path gameDirectory() {
        Path config = Services.PLATFORM.configDirectory().toAbsolutePath();
        Path parent = config.getParent();
        return parent != null ? parent : config;
    }

    public static Path saveTarget(ResourceLocation id) {
        Path config = UiLayouts.configFile(id);
        if (Files.isRegularFile(config) || !Services.PLATFORM.isDevelopmentEnvironment()) return config;
        Path assets = findSourceAssets(id.getNamespace());
        return assets == null ? config : assets.resolve(UiLayouts.FOLDER).resolve(id.getPath() + ".json");
    }

    public static boolean isSourceFile(Path file) {
        return !file.toAbsolutePath().normalize().startsWith(Services.PLATFORM.configDirectory().toAbsolutePath().normalize());
    }

    @Nullable
    public static Path findSourceAssets(String namespace) {
        Path dir = gameDirectory();
        for (int i = 0; dir != null && i < SEARCH_DEPTH; i++, dir = dir.getParent()) {
            Path direct = assetsIn(dir, namespace);
            if (direct != null) return direct;
            List<Path> found = new ArrayList<>();
            try (Stream<Path> children = Files.list(dir)) {
                children.filter(Files::isDirectory).forEach(child -> {
                    Path assets = assetsIn(child, namespace);
                    if (assets != null) found.add(assets);
                });
            } catch (IOException e) {
                continue;
            }
            if (!found.isEmpty()) {
                for (Path assets : found) {
                    if (assets.toString().replace('\\', '/').contains("/common/")) return assets;
                }
                return found.get(0);
            }
        }
        return null;
    }

    @Nullable
    private static Path assetsIn(Path project, String namespace) {
        Path assets = project.resolve("src").resolve("main").resolve("resources").resolve("assets").resolve(namespace);
        return Files.isDirectory(assets) ? assets : null;
    }

    public static Path exportFile(ResourceLocation id) {
        return UiLayouts.configDirectory().resolve("exports").resolve(id.getNamespace()).resolve(id.getPath() + ".java");
    }

    public static String describe(Path file) {
        Path absolute = file.toAbsolutePath().normalize();
        Path base = gameDirectory().normalize();
        for (int i = 0; i < SEARCH_DEPTH && base != null; i++, base = base.getParent()) {
            if (absolute.startsWith(base)) return base.relativize(absolute).toString().replace('\\', '/');
        }
        return absolute.toString();
    }
}
