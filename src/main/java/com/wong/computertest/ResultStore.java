package com.wong.computertest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 最近一次测试结果的本地持久化：config/computertest/last-result.json。
 * 只有新的测试完成时才覆盖，退出游戏后仍可查看。
 */
final class ResultStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ResultStore() {
    }

    static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("computertest").resolve("last-result.json");
    }

    static void save(PerformanceSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            JsonObject root = new JsonObject();
            root.addProperty("savedAt", System.currentTimeMillis());
            root.addProperty("payload", snapshot.encode());
            Files.writeString(path, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    static PerformanceSnapshot load() {
        try {
            Path path = file();
            if (!Files.exists(path)) {
                return null;
            }
            String text = Files.readString(path, StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            if (!root.has("payload")) {
                return null;
            }
            return PerformanceSnapshot.decode(root.get("payload").getAsString());
        } catch (Exception ignored) {
            return null;
        }
    }

    static long savedAt() {
        try {
            Path path = file();
            if (!Files.exists(path)) {
                return 0L;
            }
            String text = Files.readString(path, StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();
            return root.has("savedAt") ? root.get("savedAt").getAsLong() : 0L;
        } catch (Exception ignored) {
            return 0L;
        }
    }
}
