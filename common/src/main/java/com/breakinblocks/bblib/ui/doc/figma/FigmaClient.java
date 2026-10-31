package com.breakinblocks.bblib.ui.doc.figma;

import com.breakinblocks.bblib.platform.Services;
import com.breakinblocks.bblib.ui.doc.UiDocument;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class FigmaClient {
    public static final String API = "https://api.figma.com/v1";
    public static final String TOKEN_ENV = "FIGMA_TOKEN";

    private static final Pattern FILE_PATTERN = Pattern.compile("figma\\.com/(?:design|file|proto|board)/([A-Za-z0-9]+)");
    private static final Pattern NODE_PATTERN = Pattern.compile("[?&]node-id=([^&#]+)");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

    public record Link(String fileKey, @Nullable String nodeId) {
    }

    public record Settings(String token, String lastLink, int scale) {
        public static final Settings DEFAULT = new Settings("", "", 1);
    }

    public static final class FigmaException extends RuntimeException {
        public FigmaException(String message) {
            super(message);
        }
    }

    private FigmaClient() {
    }

    @Nullable
    public static Link parseLink(String text) {
        String trimmed = text.strip();
        Matcher file = FILE_PATTERN.matcher(trimmed);
        String key;
        if (file.find()) {
            key = file.group(1);
        } else if (trimmed.matches("[A-Za-z0-9]{10,}")) {
            key = trimmed;
        } else {
            return null;
        }
        Matcher node = NODE_PATTERN.matcher(trimmed);
        String nodeId = null;
        if (node.find()) nodeId = URLDecoder.decode(node.group(1), StandardCharsets.UTF_8).replace('-', ':');
        return new Link(key, nodeId);
    }

    public static Path settingsFile() {
        return Services.PLATFORM.configDirectory().resolve("bblib").resolve("figma.json");
    }

    public static Settings loadSettings() {
        Path file = settingsFile();
        if (!Files.isRegularFile(file)) return Settings.DEFAULT;
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            return new Settings(
                    json.has("token") ? json.get("token").getAsString() : "",
                    json.has("lastLink") ? json.get("lastLink").getAsString() : "",
                    json.has("scale") ? Math.max(1, json.get("scale").getAsInt()) : 1);
        } catch (IOException | RuntimeException e) {
            return Settings.DEFAULT;
        }
    }

    public static void saveSettings(Settings settings) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("token", settings.token());
        json.addProperty("lastLink", settings.lastLink());
        json.addProperty("scale", settings.scale());
        Path file = settingsFile();
        Files.createDirectories(file.getParent());
        Files.writeString(file, GSON.toJson(json) + "\n", StandardCharsets.UTF_8);
    }

    public static String effectiveToken(String configured) {
        String env = System.getenv(TOKEN_ENV);
        return configured.isBlank() && env != null ? env.strip() : configured.strip();
    }

    public static boolean hasEnvironmentToken() {
        String env = System.getenv(TOKEN_ENV);
        return env != null && !env.isBlank();
    }

    public static CompletableFuture<UiDocument> importFrame(Link link, String token, int scale) {
        if (token.isBlank()) return CompletableFuture.failedFuture(new FigmaException("Set a Figma personal access token first"));
        return fetchFrame(link, token).thenApply(frame -> FigmaImporter.convert(frame, scale));
    }

    public static CompletableFuture<JsonObject> fetchFrame(Link link, String token) {
        if (link.nodeId() != null) {
            String ids = URLEncoder.encode(link.nodeId(), StandardCharsets.UTF_8);
            return get("/files/" + link.fileKey() + "/nodes?ids=" + ids + "&plugin_data=shared", token).thenApply(json -> {
                JsonObject nodes = json.has("nodes") && json.get("nodes").isJsonObject() ? json.getAsJsonObject("nodes") : new JsonObject();
                JsonElement entry = nodes.get(link.nodeId());
                if (entry == null || !entry.isJsonObject() || !entry.getAsJsonObject().has("document")) {
                    throw new FigmaException("Figma has no node " + link.nodeId() + " in that file");
                }
                return entry.getAsJsonObject().getAsJsonObject("document");
            });
        }
        return get("/files/" + link.fileKey() + "?depth=2", token).thenCompose(json -> {
            String first = firstFrameId(json);
            if (first == null) throw new FigmaException("That file has no frames. Copy a link to a frame with Copy link to selection");
            return fetchFrame(new Link(link.fileKey(), first), token);
        });
    }

    @Nullable
    static String firstFrameId(JsonObject file) {
        JsonObject document = file.has("document") && file.get("document").isJsonObject() ? file.getAsJsonObject("document") : null;
        if (document == null || !document.has("children")) return null;
        for (JsonElement page : document.getAsJsonArray("children")) {
            JsonObject pageObject = page.getAsJsonObject();
            if (!pageObject.has("children")) continue;
            for (JsonElement child : pageObject.getAsJsonArray("children")) {
                JsonObject node = child.getAsJsonObject();
                String type = node.has("type") ? node.get("type").getAsString() : "";
                if ((type.equals("FRAME") || type.equals("COMPONENT")) && node.has("id")) return node.get("id").getAsString();
            }
        }
        return null;
    }

    private static CompletableFuture<JsonObject> get(String path, String token) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(API + path))
                .timeout(Duration.ofSeconds(30))
                .header("X-Figma-Token", token)
                .header("Accept", "application/json")
                .GET()
                .build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).thenApply(response -> {
            int status = response.statusCode();
            if (status == 403 || status == 401) throw new FigmaException("Figma refused the token (HTTP " + status + ")");
            if (status == 404) throw new FigmaException("Figma could not find that file or node");
            if (status == 429) throw new FigmaException("Figma rate limit reached, try again in a minute");
            if (status / 100 != 2) throw new FigmaException("Figma returned HTTP " + status);
            JsonElement json = JsonParser.parseString(response.body());
            if (!json.isJsonObject()) throw new FigmaException("Figma returned something that is not JSON");
            return json.getAsJsonObject();
        });
    }

    public static String describe(Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
        if (cause instanceof FigmaException) return cause.getMessage();
        if (cause instanceof java.net.http.HttpTimeoutException) return "Figma did not answer in time";
        if (cause instanceof IOException) return "Could not reach Figma: " + cause.getMessage();
        return cause.getClass().getSimpleName() + ": " + cause.getMessage();
    }
}
