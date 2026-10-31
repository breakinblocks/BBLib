package com.breakinblocks.bblib;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamplesDocTest {
    private static final String DOC = "docs/ui-examples.md";
    private static final String PACKAGE_DIR = "com/breakinblocks/bblib/examples";
    private static final List<String> SOURCE_ROOTS = List.of("common/src/sharedTest/java", "neoforge/src/test/java", "fabric/src/test/java");
    private static final Set<String> NOT_IN_DOC = Set.of("ExampleMenus.java");

    private static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve(DOC))) {
            dir = dir.getParent();
        }
        assertNotNull(dir, DOC + " not found above " + Path.of("").toAbsolutePath());
        return dir;
    }

    private static String normalize(String text) {
        return text.replace("\r\n", "\n").lines().map(String::stripTrailing).reduce("", (a, b) -> a + b + "\n");
    }

    private static String body(Path source) throws IOException {
        String text = normalize(Files.readString(source));
        int start = text.indexOf('\n', text.indexOf("package ")) + 1;
        return text.substring(start).strip();
    }

    @Test
    void everyExampleSourceAppearsInTheDocs() throws IOException {
        Path root = repoRoot();
        String doc = normalize(Files.readString(root.resolve(DOC)));
        List<Path> sources = new ArrayList<>();
        for (String sourceRoot : SOURCE_ROOTS) {
            Path dir = root.resolve(sourceRoot).resolve(PACKAGE_DIR);
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> files = Files.list(dir)) {
                files.filter(p -> p.toString().endsWith(".java"))
                        .filter(p -> !NOT_IN_DOC.contains(p.getFileName().toString()))
                        .forEach(sources::add);
            }
        }
        assertFalse(sources.isEmpty(), "no example sources found under " + root);
        for (Path source : sources) {
            assertTrue(doc.contains(body(source)),
                    root.relativize(source) + " no longer matches its code block in " + DOC + "; update the page to match the source");
        }
    }
}
